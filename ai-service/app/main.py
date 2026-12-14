
"""
Purpose: FastAPI application entry point.
"""

from fastapi import FastAPI, HTTPException
from openai import APIConnectionError, APIStatusError, APITimeoutError

from app.schemas import ChatRequest, ChatResponse
from app.llm_client import generate_wellness_answer
from app.rag.retriever import retrieve

app = FastAPI(
    title="MindBloom AI Service",
    version="0.1.0",
    description="Internal wellness AI service prototype",
)


@app.get("/health")
async def health():
    """
    Report whether the FastAPI process is running.
    This does not verify OpenRouter availability.
    """
    return {
        "status": "healthy",
        "service": "MindBloom AI",
    }


@app.post("/ai/chat", response_model=ChatResponse)
async def chat(request: ChatRequest):
    """
    Generate a wellness response through OpenRouter.
    """

    if not request.message.strip():
        raise HTTPException(
            status_code=422,
            detail="Message cannot be blank.",
        )

    try:
        
        # STEP 1: Retrieve relevant wellness passages.
        retrieved_passages = retrieve(
            query=request.message.strip(),
            top_k=3,
        )

        # STEP 2: Generate an answer using the retrieved context.
        return await generate_wellness_answer(
            message=request.message.strip(),
            retrieved_passages=retrieved_passages,
        )


    except (APIConnectionError, APITimeoutError):
        raise HTTPException(
            status_code=503,
            detail="AI provider temporarily unavailable.",
        )

    except APIStatusError as error:
        # Do not expose provider response bodies or credentials.
        if error.status_code == 429:
            raise HTTPException(
                status_code=503,
                detail="AI service rate limit reached.",
            )

        raise HTTPException(
            status_code=502,
            detail="AI provider request failed.",
        )

    except ValueError:
        raise HTTPException(
            status_code=502,
            detail="AI provider returned an invalid response.",
        )
