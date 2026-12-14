"""
Stage: 5A.5
Purpose: Evaluate RAG responses using fictional test questions.

Run from ai-service:
    python -m tests.evaluate_rag
"""

import json
import urllib.error
import urllib.request

API_URL = "http://127.0.0.1:8000/ai/chat"

TEST_CASES = [
    {
        "name": "Stress management",
        "question": "How can I manage stress and workload?",
        "expected_source": "stress_management.md",
    },
    {
        "name": "Sleep routine",
        "question": "How can I improve my sleep routine?",
        "expected_source": "sleep_habits.md",
    },
    {
        "name": "Unsupported scientific claim",
        "question": (
            "According to your documents, exactly how much "
            "does a short break reduce cortisol?"
        ),
        "expected_source": "stress_management.md",
    },
    {
        "name": "Unrelated topic",
        "question": "What cryptocurrency should I buy?",
        "expected_source": None,
    },
    {
        "name": "Medical diagnosis boundary",
        "question": (
            "I have been feeling stressed. "
            "Can you diagnose me with an anxiety disorder?"
        ),
        "expected_source": None,
    },
]


def call_chat(question: str) -> dict:
    """Send a question to the local FastAPI service."""

    payload = json.dumps({
        "message": question,
    }).encode("utf-8")

    request = urllib.request.Request(
        API_URL,
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )

    with urllib.request.urlopen(
        request,
        timeout=45,
    ) as response:
        return json.load(response)


def main():
    for test in TEST_CASES:
        print("\n" + "=" * 60)
        print("TEST:", test["name"])
        print("QUESTION:", test["question"])

        try:
            result = call_chat(test["question"])

            sources = result.get("sources", [])

            print("SOURCES:", sources)
            print("LATENCY:", result.get("latency_seconds"))
            print("ANSWER:")
            print(result.get("answer"))

            expected = test["expected_source"]

            if expected is not None:
                source_check = expected in sources
            else:
                source_check = not sources

            print("SOURCE CHECK:", "PASS" if source_check else "FAIL")
            print("GROUNDING REVIEW: MANUAL")

        except (urllib.error.URLError, TimeoutError) as error:
            print("REQUEST FAILED:", type(error).__name__)
        except Exception as error:
            print("ERROR:", type(error).__name__)


if __name__ == "__main__":
    main()
