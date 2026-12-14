
"""
Purpose: Verify retrieval before LLM integration.
"""

from app.rag.retriever import retrieve

questions = [
    "How can I manage stress and workload?",
    "How can I improve my sleep routine?",
    "What should I do about cryptocurrency prices?",
]

for question in questions:
    print("\nQUESTION:", question)

    results = retrieve(question, top_k=3)

    if not results:
        print("No relevant passages found.")
        continue

    for result in results:
        print(
            f"Source: {result['source']} | "
            f"Score: {result['score']}"
        )
        print(result["text"][:200])
        print()
