
"""
Purpose: Retrieve relevant wellness passages.

Implementation:
- Standard-library TF-IDF
- Cosine similarity
- No local LLM or external embedding service
"""

import math
import re
from collections import Counter
from pathlib import Path

KNOWLEDGE_DIR = (
    Path(__file__).resolve().parents[2] / "knowledge"
)

STOP_WORDS = {
    "the", "a", "an", "and", "or", "to", "of", "in",
    "is", "are", "for", "on", "with", "i", "my",
    "how", "can", "do", "what", "after",
}


def tokenize(text: str) -> list[str]:
    """Convert text into normalized search terms."""
    words = re.findall(r"[a-z]+", text.lower())

    return [
        word for word in words
        if word not in STOP_WORDS
    ]



def load_documents() -> list[dict]:
    """
    Load Markdown passages while retaining section headings.

    Headings help retrieval match queries about topics such as
    stress management, workload, and sleep routines.
    """
    documents = []

    for path in sorted(KNOWLEDGE_DIR.glob("*.md")):
        content = path.read_text(encoding="utf-8")
        paragraphs = re.split(r"\n\s*\n", content)

        current_heading = path.stem.replace("_", " ")
        chunk_index = 0

        for paragraph in paragraphs:
            paragraph = paragraph.strip()

            if not paragraph:
                continue

            if paragraph.startswith("#"):
                current_heading = paragraph.lstrip("#").strip()
                continue

            documents.append({
                "source": path.name,
                "chunk_id": chunk_index,
                "text": f"{current_heading}\n{paragraph}",
            })

            chunk_index += 1

    return documents



def retrieve(
    query: str,
    top_k: int = 3,
) -> list[dict]:
    """
    Rank document passages using TF-IDF cosine similarity.

    Returns only passages with positive similarity.
    """

    documents = load_documents()

    if not documents:
        return []

    tokenized_docs = [
        tokenize(doc["text"]) for doc in documents
    ]

    query_tokens = tokenize(query)

    if not query_tokens:
        return []

    # Calculate document frequency for each term.
    document_frequency = Counter()

    for tokens in tokenized_docs:
        document_frequency.update(set(tokens))

    document_count = len(documents)

    def idf(term: str) -> float:
        return math.log(
            (document_count + 1) /
            (document_frequency[term] + 1)
        ) + 1

    def vectorize(tokens: list[str]) -> dict[str, float]:
        counts = Counter(tokens)

        return {
            term: count * idf(term)
            for term, count in counts.items()
        }

    query_vector = vectorize(query_tokens)

    def cosine_similarity(
        vector_a: dict[str, float],
        vector_b: dict[str, float],
    ) -> float:

        dot_product = sum(
            weight * vector_b.get(term, 0.0)
            for term, weight in vector_a.items()
        )

        norm_a = math.sqrt(
            sum(value ** 2 for value in vector_a.values())
        )

        norm_b = math.sqrt(
            sum(value ** 2 for value in vector_b.values())
        )

        if norm_a == 0 or norm_b == 0:
            return 0.0

        return dot_product / (norm_a * norm_b)

    scored = []

    for document, tokens in zip(documents, tokenized_docs):
        score = cosine_similarity(
            query_vector,
            vectorize(tokens),
        )

        if score > 0:
            scored.append({
                **document,
                "score": round(score, 4),
            })

    scored.sort(
        key=lambda item: item["score"],
        reverse=True,
    )

    return scored[:top_k]
