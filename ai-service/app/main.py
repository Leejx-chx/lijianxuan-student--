"""FastAPI entrypoint for the SCM AI service."""
from fastapi import FastAPI

from app.api import nlp, ocr, search
from app.core.config import settings

app = FastAPI(
    title="SCM AI Service",
    description="OCR, NLP and vector search service for the SCM platform.",
    version="1.0.0",
)

app.include_router(ocr.router, prefix="/ocr", tags=["OCR"])
app.include_router(nlp.router, prefix="/nlp", tags=["NLP"])
app.include_router(search.router, prefix="/search", tags=["Search"])


@app.get("/health", tags=["System"])
def health():
    return {"status": "ok", "service": "scm-ai-service"}


if __name__ == "__main__":
    import uvicorn

    uvicorn.run("app.main:app", host="0.0.0.0", port=settings.port, reload=True)
