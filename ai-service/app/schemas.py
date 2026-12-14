
"""
Purpose: Define request and response schemas.
"""

from pydantic import BaseModel, Field

# Pydantic validates the incoming JSON before your endpoint processes it.
class ChatRequest(BaseModel):
    # Limit input length to reduce abuse and unnecessary token usage.
    message: str = Field(min_length=1, max_length=1000) #validation attribute


class ChatResponse(BaseModel):
    answer: str
    model: str
    sources: list[str] = Field(default_factory=list)
    latency_seconds: float
