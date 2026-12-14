
"""
Purpose: Call OpenRouter through an OpenAI-compatible API.

Keep provider-specific logic out of FastAPI route handlers.
"""

import os
import time

from dotenv import load_dotenv
from openai import AsyncOpenAI

from app.prompts import WELLNESS_SYSTEM_PROMPT, build_rag_prompt

load_dotenv()

API_KEY = os.getenv("OPENROUTER_API_KEY")
MODEL = os.getenv("OPENROUTER_MODEL")

if not API_KEY:
    raise RuntimeError("OPENROUTER_API_KEY is not configured.")

if not MODEL:
    raise RuntimeError("OPENROUTER_MODEL is not configured.")

# Reuse the HTTP client across requests.
# AsyncOpenAI allows the service to await hosted model responses without blocking the event loop.
client = AsyncOpenAI(
    base_url="https://openrouter.ai/api/v1",
    api_key=API_KEY,
    timeout=30.0,
    max_retries=0,
)


async def generate_wellness_answer(
    message: str,
    retrieved_passages: list[dict],
) -> dict:
    """
    Generate a wellness answer grounded in retrieved passages.

    The caller is responsible for retrieving relevant passages.
    """

    start_time = time.perf_counter()

    # STEP 1: Construct the RAG prompt.
    rag_prompt = build_rag_prompt(
        question=message,
        retrieved_passages=retrieved_passages,
    )

    # STEP 2: Call the hosted model.
    response = await client.chat.completions.create(
        model=MODEL,
        messages=[
            {
                "role": "system",
                "content": WELLNESS_SYSTEM_PROMPT,
            },
            {
                "role": "user",
                "content": rag_prompt,
            },
        ],
        max_tokens=500,
        temperature=0.4,
        extra_body={
            "reasoning": {
                "enabled": False
            }
        },
    )

    # STEP 3: Validate the provider response.
    if not response.choices:
        raise ValueError("LLM returned no choices.")

    answer = response.choices[0].message.content

    if not isinstance(answer, str) or not answer.strip():
        raise ValueError("LLM returned no visible answer.")

    elapsed = time.perf_counter() - start_time

    # STEP 4: Return unique source filenames.
    sources = list(dict.fromkeys(
        passage["source"]
        for passage in retrieved_passages
    ))

    return {
        "answer": answer.strip(),
        "model": response.model or MODEL,
        "sources": sources,
        "latency_seconds": round(elapsed, 2),
    }
