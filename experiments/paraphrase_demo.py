"""
Adversarial paraphrase-evasion demo.

Demonstrates the core claim behind the hybrid scoring formula: pure
syntactic (n-gram/Winnowing-style) matching collapses under light
paraphrasing, while the semantic (embedding) component -- and therefore
the blended hybrid score -- stays high. Uses a small hardcoded
synonym-substitution map; no external paraphrasing model or internet
access required.

Requires the backend (port 8080) and semantic-service (port 8000) to
already be running -- see the project README.
"""

import json
import urllib.error
import urllib.request
import uuid

BACKEND_URL = "http://localhost:8080"

SOURCE_TEXT = (
    "Artificial intelligence is transforming the software industry at an "
    "unprecedented pace. Researchers continue to publish groundbreaking "
    "papers on novel neural network architectures that push the boundaries "
    "of what automated systems can accomplish today. Despite these "
    "advances, deploying large models in production remains challenging "
    "due to computational cost and latency requirements."
)

# Naive word-level synonym substitution -- enough to break exact n-gram
# overlap while preserving meaning, simulating how a student might evade
# a purely lexical plagiarism checker.
SYNONYMS = {
    "transforming": "reshaping",
    "unprecedented": "unmatched",
    "researchers": "scientists",
    "continue": "keep",
    "publish": "release",
    "groundbreaking": "pioneering",
    "papers": "studies",
    "novel": "new",
    "push": "extend",
    "boundaries": "limits",
    "automated": "autonomous",
    "systems": "platforms",
    "accomplish": "achieve",
    "advances": "progress",
    "deploying": "rolling out",
    "large": "sizable",
    "models": "systems",
    "production": "live environments",
    "remains": "stays",
    "challenging": "difficult",
    "computational": "compute",
    "cost": "expense",
    "latency": "response-time",
    "requirements": "constraints",
}


def paraphrase(text: str) -> str:
    words = text.split(" ")
    result = []
    for word in words:
        stripped = word.strip(".,")
        suffix = word[len(stripped):]
        lower = stripped.lower()
        if lower in SYNONYMS:
            replacement = SYNONYMS[lower]
            if stripped[:1].isupper():
                replacement = replacement[:1].upper() + replacement[1:]
            result.append(replacement + suffix)
        else:
            result.append(word)
    return " ".join(result)


def upload_document(text: str, filename: str) -> int:
    boundary = uuid.uuid4().hex
    body = (
        f"--{boundary}\r\n"
        f'Content-Disposition: form-data; name="file"; filename="{filename}"\r\n'
        f"Content-Type: text/plain\r\n\r\n"
        f"{text}\r\n"
        f"--{boundary}--\r\n"
    ).encode("utf-8")

    request = urllib.request.Request(
        f"{BACKEND_URL}/api/documents/upload",
        data=body,
        method="POST",
        headers={"Content-Type": f"multipart/form-data; boundary={boundary}"},
    )
    with urllib.request.urlopen(request) as response:
        return json.loads(response.read())["documentId"]


def compare(source_id: int, target_id: int, alpha: float) -> dict:
    payload = json.dumps(
        {"sourceDocumentId": source_id, "targetDocumentId": target_id, "alpha": alpha}
    ).encode("utf-8")
    request = urllib.request.Request(
        f"{BACKEND_URL}/api/comparisons/compare",
        data=payload,
        method="POST",
        headers={"Content-Type": "application/json"},
    )
    with urllib.request.urlopen(request) as response:
        return json.loads(response.read())


def main():
    paraphrased_text = paraphrase(SOURCE_TEXT)

    print("Original:\n  " + SOURCE_TEXT)
    print("\nParaphrased (naive synonym substitution):\n  " + paraphrased_text)

    try:
        source_id = upload_document(SOURCE_TEXT, "original.txt")
        target_id = upload_document(paraphrased_text, "paraphrased.txt")
    except urllib.error.URLError as e:
        raise SystemExit(f"Could not reach the backend at {BACKEND_URL}. Is it running? ({e})")

    print(f"\n{'alpha':>6} | {'syntactic':>10} | {'semantic':>9} | {'hybrid':>7}")
    print("-" * 42)
    for alpha in (1.0, 0.5, 0.0):
        result = compare(source_id, target_id, alpha)
        print(
            f"{alpha:>6.2f} | {result['syntacticScore']:>10.2%} | "
            f"{result['semanticScore']:>9.2%} | {result['hybridScore']:>7.2%}"
        )

    print(
        "\nAt alpha=1.0 (pure syntactic) the score should collapse once wording "
        "changes; semantic (alpha=0.0) and the blended hybrid score should stay "
        "high, since meaning is preserved -- the paper's core argument for "
        "blending over either method alone."
    )


if __name__ == "__main__":
    main()
