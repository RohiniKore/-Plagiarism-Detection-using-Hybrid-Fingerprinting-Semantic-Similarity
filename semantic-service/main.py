"""
Semantic similarity microservice for the hybrid plagiarism detector.

Encodes each document's sentences with a pretrained Sentence-BERT model and
aggregates pairwise cosine similarities into a single document-level score
using a symmetric best-match F1 (the same greedy-matching idea BERTScore
uses for text generation evaluation, applied here to catch paraphrased --
not just lexically identical -- plagiarism).
"""

import re
from functools import lru_cache

import numpy as np
from fastapi import FastAPI
from pydantic import BaseModel
from sentence_transformers import SentenceTransformer, util
from transformers import pipeline

MODEL_NAME = "sentence-transformers/all-MiniLM-L6-v2"

# RoBERTa fine-tuned on the HC3 dataset (human vs. ChatGPT answers to the same
# questions) -- a real trained classifier, not a hand-rolled heuristic. It
# generalizes reasonably to other LLMs' output (shared statistical patterns
# from autoregressive generation) but was trained specifically on ChatGPT, so
# treat it as an "AI-writing likelihood" signal, not proof of which tool (if
# any) produced a given text.
AI_DETECTOR_MODEL = "Hello-SimpleAI/chatgpt-detector-roberta"
AI_DETECTOR_MAX_CHARS = 2000  # keep inference fast; RoBERTa truncates at 512 tokens anyway

# A pair is classified VERBATIM if its word-overlap ratio clears this bar
# (near-identical wording survives lowercasing/punctuation stripping); anything
# below that but still semantically close is a PARAPHRASE candidate.
VERBATIM_LEXICAL_THRESHOLD = 0.6
SEMANTIC_MATCH_THRESHOLD = 0.5
# Upper bound on returned matches so long documents don't blow up the response.
MAX_MATCHES = 50

_WORD_RE = re.compile(r"[a-z0-9]+")

app = FastAPI(title="Semantic Similarity Service")


def lexical_overlap(a: str, b: str) -> float:
    """Word-set Jaccard overlap between two sentences, in [0, 1]."""
    words_a = set(_WORD_RE.findall(a.lower()))
    words_b = set(_WORD_RE.findall(b.lower()))
    if not words_a or not words_b:
        return 0.0
    return len(words_a & words_b) / len(words_a | words_b)


@lru_cache(maxsize=1)
def get_model() -> SentenceTransformer:
    return SentenceTransformer(MODEL_NAME)


@lru_cache(maxsize=1)
def get_ai_detector():
    # Loaded lazily on first /ai-detect call (not at startup) so it doesn't
    # add to boot time for requests that never use it -- same reasoning as
    # get_model() above. First call downloads ~500MB from Hugging Face.
    return pipeline("text-classification", model=AI_DETECTOR_MODEL, top_k=None)


class SimilarityRequest(BaseModel):
    sentences_a: list[str]
    sentences_b: list[str]


class SentencePairMatch(BaseModel):
    sentence_a: str
    best_match_b: str
    similarity: float
    lexical_overlap: float
    match_type: str
    sentence_a_index: int
    sentence_b_index: int


class SimilarityResponse(BaseModel):
    semantic_score: float
    a_to_b_score: float
    b_to_a_score: float
    top_matches: list[SentencePairMatch]


class AiDetectRequest(BaseModel):
    text: str


class AiDetectResponse(BaseModel):
    ai_probability: float
    label: str


@app.get("/health")
def health():
    return {"status": "ok", "model": MODEL_NAME}


def aggregate_similarity(sim_matrix: np.ndarray) -> tuple[float, float, float, np.ndarray]:
    """
    Symmetric best-match F1 over a (len(A) x len(B)) cosine-similarity matrix.
    Returns (semantic_score, a_to_b_score, b_to_a_score, best_b_for_a).
    """
    best_b_for_a = sim_matrix.max(axis=1)
    a_to_b_score = float(np.mean(best_b_for_a))

    best_a_for_b = sim_matrix.max(axis=0)
    b_to_a_score = float(np.mean(best_a_for_b))

    if a_to_b_score + b_to_a_score == 0:
        semantic_score = 0.0
    else:
        semantic_score = 2 * a_to_b_score * b_to_a_score / (a_to_b_score + b_to_a_score)

    return semantic_score, a_to_b_score, b_to_a_score, best_b_for_a


@app.post("/similarity", response_model=SimilarityResponse)
def similarity(request: SimilarityRequest):
    sentences_a = [s for s in request.sentences_a if s.strip()]
    sentences_b = [s for s in request.sentences_b if s.strip()]

    if not sentences_a or not sentences_b:
        return SimilarityResponse(
            semantic_score=0.0, a_to_b_score=0.0, b_to_a_score=0.0, top_matches=[]
        )

    model = get_model()
    embeddings_a = model.encode(sentences_a, convert_to_tensor=True, normalize_embeddings=True)
    embeddings_b = model.encode(sentences_b, convert_to_tensor=True, normalize_embeddings=True)

    sim_matrix = util.cos_sim(embeddings_a, embeddings_b).cpu().numpy()
    semantic_score, a_to_b_score, b_to_a_score, best_b_for_a = aggregate_similarity(sim_matrix)

    candidates = []
    for i in range(len(sentences_a)):
        j = int(sim_matrix[i].argmax())
        overlap = lexical_overlap(sentences_a[i], sentences_b[j])
        similarity = float(best_b_for_a[i])
        if similarity < SEMANTIC_MATCH_THRESHOLD and overlap < VERBATIM_LEXICAL_THRESHOLD:
            continue
        match_type = "VERBATIM" if overlap >= VERBATIM_LEXICAL_THRESHOLD else "PARAPHRASE"
        candidates.append(
            SentencePairMatch(
                sentence_a=sentences_a[i],
                best_match_b=sentences_b[j],
                similarity=similarity,
                lexical_overlap=overlap,
                match_type=match_type,
                sentence_a_index=i,
                sentence_b_index=j,
            )
        )

    top_matches = sorted(candidates, key=lambda m: -m.similarity)[:MAX_MATCHES]

    return SimilarityResponse(
        semantic_score=semantic_score,
        a_to_b_score=a_to_b_score,
        b_to_a_score=b_to_a_score,
        top_matches=top_matches,
    )


def pick_ai_label(scores: list[dict]) -> dict:
    """
    Binary classifier; whichever label isn't "human" is the AI-likelihood
    score. Matched by substring rather than an exact name so this survives
    label spelling differences across model versions.
    """
    return next((s for s in scores if "human" not in s["label"].lower()), scores[0])


@app.post("/ai-detect", response_model=AiDetectResponse)
def ai_detect(request: AiDetectRequest):
    text = request.text.strip()
    if not text:
        return AiDetectResponse(ai_probability=0.0, label="empty")

    detector = get_ai_detector()
    scores = detector(text[:AI_DETECTOR_MAX_CHARS], truncation=True)[0]
    ai_entry = pick_ai_label(scores)
    return AiDetectResponse(ai_probability=float(ai_entry["score"]), label=ai_entry["label"])
