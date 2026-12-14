
"""
Purpose: Test hosted LLM connectivity using OpenRouter.
Stage: 5A.2

This test uses fictional, non-sensitive input.
"""

import os
import time

from dotenv import load_dotenv
from openai import OpenAI

# STEP 1: Load local environment variables.
load_dotenv()

api_key = os.getenv("OPENROUTER_API_KEY")
model = os.getenv("OPENROUTER_MODEL", "openrouter/free")

if not api_key or api_key == "your_actual_key_here":
    raise RuntimeError(
        "OPENROUTER_API_KEY is missing from .env"
    )

# STEP 2: Configure the OpenAI-compatible client.
client = OpenAI(
    base_url="https://openrouter.ai/api/v1",
    api_key=api_key,
    timeout=30.0,
    max_retries=0,
)

# STEP 3: Prepare a simple wellness question.
messages = [
    {
        "role": "system",
        "content": (
            "You are MindBloom, a supportive wellness assistant. "
            "Provide general, practical wellness information. "
            "Do not diagnose medical or mental-health conditions. "
            "Keep the response concise."
        ),
    },
    {
        "role": "user",
        "content": (
            "Suggest three simple ways to relax after a busy day."
        ),
    },
]


# STEP 4: Send a test request.
start_time = time.perf_counter()

response = client.chat.completions.create(
    model=model,
    messages=messages,
    max_tokens=500,
    temperature=0.4,
    extra_body={
        "reasoning": {
            "enabled": False
        }
    }
)

elapsed = time.perf_counter() - start_time

# STEP 5: Inspect the completion metadata.
if not response.choices:
    raise RuntimeError("The provider returned no choices.")

choice = response.choices[0]
message = choice.message
usage = response.usage

print("Model:", response.model)
print("Elapsed seconds:", round(elapsed, 2))
print("Finish reason:", choice.finish_reason)

if usage:
    print("Prompt tokens:", usage.prompt_tokens)
    print("Completion tokens:", usage.completion_tokens)

    details = usage.completion_tokens_details
    if details:
        print("Reasoning tokens:", details.reasoning_tokens)

print("Tool calls:", len(message.tool_calls or []))
print("Refusal present:", bool(message.refusal))

# Do not print private reasoning, API keys, or request headers.
answer = message.content

if isinstance(answer, str) and answer.strip():
    print("\nMindBloom response:")
    print(answer)
else:
    print("\nNo visible answer generated.")
    print("Inspect finish reason and token usage above.")
