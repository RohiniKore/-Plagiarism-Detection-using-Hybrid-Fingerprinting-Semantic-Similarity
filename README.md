# Hybrid Syntactic-Semantic Plagiarism Detector

A Java full-stack plagiarism detection system that combines **Winnowing**
(lexical fingerprint matching) with **sentence-embedding similarity** to
catch both copy-paste plagiarism and paraphrased plagiarism that
syntactic-only tools miss.

```
hybrid_score = alpha * syntactic_score + (1 - alpha) * semantic_score
```

`alpha` is tunable per comparison, letting you sweep it (0, 0.3, 0.5, 0.7,
1.0) and compare precision/recall/F1 against a labeled corpus — the core
experiment for a paper built around this project.

## Architecture

```
React frontend  --->  Spring Boot backend  --->  Python semantic microservice
(upload, compare,      (Winnowing engine,          (Sentence-BERT embeddings,
 score report)          hybrid scoring,              cosine similarity,
                         document storage)            FastAPI)
```

- **backend/** — Spring Boot 3 / Java 21. Extracts text (Apache Tika),
  tokenizes and generates Winnowing fingerprints, calls the semantic
  service, fuses the two scores, and persists accounts, documents, and
  comparison history to PostgreSQL.
- **semantic-service/** — FastAPI + `sentence-transformers`
  (`all-MiniLM-L6-v2`). Encodes each document's sentences and aggregates
  pairwise cosine similarity into a document-level score using a
  symmetric best-match F1 (the same greedy-matching idea BERTScore uses).
- **frontend/** — React + Vite. Upload two documents, tune `alpha`, and
  view the syntactic/semantic/hybrid score breakdown plus the top
  matching sentence pairs.

## Running it locally

### 1. Semantic microservice (start first)

```bash
cd semantic-service
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --port 8000
```

The first run downloads the `all-MiniLM-L6-v2` model from Hugging Face
(~90MB) — needs outbound internet access once; it's cached locally after
that.

### 2. Backend

Requires a PostgreSQL server on `localhost:5432` (create the database once:
`createdb -U postgres plagiarismdb`, or `CREATE DATABASE plagiarismdb;` via
`psql`). Connection settings are in `backend/src/main/resources/application.yml`
(`spring.datasource.*`) — defaults to `postgres`/`postgres`, override to match
your local setup.

```bash
cd backend
mvn spring-boot:run
```

Runs on `http://localhost:8080`. Tables (`user_accounts`, `documents`,
`comparison_results`, `password_reset_tokens`) are created/updated
automatically on startup (`spring.jpa.hibernate.ddl-auto: update`).

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Runs on `http://localhost:5173` and proxies `/api` requests to the
backend.

## API

| Endpoint | Description |
|---|---|
| `POST /api/documents/upload` | Multipart file upload; extracts text and stores the document. |
| `GET /api/documents` | List uploaded documents. |
| `POST /api/comparisons/compare` | Body: `{sourceDocumentId, targetDocumentId, alpha?}`. Returns syntactic, semantic, and hybrid scores plus detail (matched fingerprints, top sentence matches). |
| `GET /api/comparisons` | Comparison history. |

## Tuning

`backend/src/main/resources/application.yml`:

```yaml
plagiarism:
  winnowing:
    kgram-size: 5      # words per k-gram
    window-size: 4     # Winnowing window size
  hybrid:
    default-alpha: 0.5 # used when a request omits alpha
```

## Methodology notes (for the paper)

- **Syntactic engine**: classic Winnowing (Schleimer, Wilkerson & Aiken,
  2003) — k-gram hashing + sliding-window fingerprint selection, compared
  via Jaccard similarity. Robust to minor local edits, but blind to
  paraphrasing.
- **Semantic engine**: Sentence-BERT embeddings + symmetric best-match
  cosine-similarity F1 (inspired by BERTScore, Zhang et al. 2020) — catches
  paraphrased plagiarism that shares no surface vocabulary.
- **Experiment design**: run comparisons at `alpha` in `{0, 0.3, 0.5, 0.7,
  1.0}` against a labeled corpus (e.g. the [PAN Plagiarism Detection
  Corpus](https://pan.webis.de/data.html)) and report precision/recall/F1
  per configuration. The expected result — and the paper's core claim — is
  that a blended `alpha` outperforms either method alone specifically on
  paraphrased-plagiarism pairs.
- Suggested title: *"A Hybrid Syntactic-Semantic Model for Plagiarism
  Detection in Academic Documents."*

## Detection features

Beyond the three headline scores, each comparison classifies every flagged
sentence pair and surfaces it in the UI (in-text highlight + a matching card
in the sidebar):

- **Match type** — `VERBATIM` (high word-overlap, near-identical wording) vs
  `PARAPHRASE` (semantically close, low word-overlap), computed per sentence
  pair from the semantic service's lexical-overlap + cosine-similarity
  signals.
- **Citation-aware flagging** — a match is marked `cited` if the source
  sentence is quoted or immediately followed by a citation marker
  (`(Author, Year)` or `[n]`), so properly attributed overlap can be told
  apart from uncredited copying (see `PreprocessingService.isCited`).

## Adversarial paraphrase-evasion demo

`experiments/paraphrase_demo.py` runs a naive synonym-substitution
paraphrase of a sample paragraph through the live API and prints the
syntactic/semantic/hybrid scores at `alpha` = 1.0, 0.5, and 0.0. It's a
self-contained script (no external paraphrasing model or internet access)
that demonstrates the paper's core claim: pure syntactic matching collapses
once wording changes, while the semantic and blended hybrid scores stay
high because meaning is preserved.

```bash
# with backend (8080) and semantic-service (8000) already running
python experiments/paraphrase_demo.py
```

## Tests

```bash
# Winnowing algorithm correctness
cd backend && mvn test

# Semantic aggregation math (no model download needed)
cd semantic-service && pip install pytest && pytest
```
