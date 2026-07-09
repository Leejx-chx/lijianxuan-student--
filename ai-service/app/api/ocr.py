"""OCR qualification recognition endpoints."""
from fastapi import APIRouter, File, Form, UploadFile

from app.models.schemas import OcrRecognizeRequest, OcrResult
from app.services.ocr_service import recognize_qualification

router = APIRouter()


@router.post("/recognize", response_model=OcrResult)
async def recognize(
    file: UploadFile = File(...),
    supplier_name: str | None = Form(default=None),
    supplier_credit_code: str | None = Form(default=None),
    warning_days: int | None = Form(default=None),
):
    """Recognize qualification documents and generate warning signals."""

    request = OcrRecognizeRequest(
        supplier_name=supplier_name,
        supplier_credit_code=supplier_credit_code,
        warning_days=warning_days or 30,
    )
    return recognize_qualification(file, request)
