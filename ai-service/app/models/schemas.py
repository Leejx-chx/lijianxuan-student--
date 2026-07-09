"""Request and response schemas for the AI service."""
from pydantic import BaseModel, Field


class OcrResult(BaseModel):
    """Structured qualification OCR result with warning state."""

    company_name: str | None = None
    unified_social_credit_code: str | None = None
    expiry_date: str | None = None
    raw_text: str | None = None
    confidence: float | None = None
    file_name: str | None = None
    file_type: str | None = None
    supported: bool = True
    ocr_mode: str = "mock"
    match_supplier_name: bool | None = None
    match_credit_code: bool | None = None
    warning_status: str = "manual_review_required"
    warning_message: str | None = None
    manual_review_required: bool = True
    processing_message: str | None = None


class OcrRecognizeRequest(BaseModel):
    """Optional metadata used for supplier consistency checks."""

    supplier_name: str | None = None
    supplier_credit_code: str | None = None
    warning_days: int = Field(default=30, ge=1, le=365)


class ContractParseRequest(BaseModel):
    text: str
    supplier_name: str | None = None
    contract_amount: str | None = None
    contract_no: str | None = None
    contract_name: str | None = None


class ContractParseResult(BaseModel):
    """Structured contract parsing result."""

    contract_name: str | None = None
    party_b: str | None = None
    amount: str | None = None
    key_dates: list[str] = []
    payment_method: str | None = None
    liability: str | None = None
    risk_level: str = "LOW"
    review_summary: str | None = None
    risk_points: list[dict] = []


class SearchRequest(BaseModel):
    query: str
    top_k: int = 10


class SearchHit(BaseModel):
    source_type: str
    source_id: str
    score: float
    snippet: str | None = None
