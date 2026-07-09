"""Application settings for the AI service."""
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_prefix="AI_", env_file=".env")

    port: int = 8000

    # Milvus vector store
    milvus_host: str = "localhost"
    milvus_port: int = 19530

    # OCR settings
    ocr_lang: str = "ch"
    ocr_mode: str = "mock"
    ocr_warning_days: int = 30
    enable_paddle: bool = False
    ocr_use_gpu: bool = False
    ocr_pdf_max_pages: int = 3
    ocr_render_scale: float = 2.0

    # LLM contract review settings. The endpoint should be OpenAI-compatible:
    # POST {llm_base_url}/chat/completions
    llm_enabled: bool = False
    llm_base_url: str = "https://api.openai.com/v1"
    llm_api_key: str | None = None
    llm_model: str = "gpt-4o-mini"
    llm_timeout_seconds: int = 30
    llm_max_contract_chars: int = 6000


settings = Settings()
