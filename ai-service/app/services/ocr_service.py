"""OCR service with mock mode and deferred PaddleOCR integration."""
from __future__ import annotations

from dataclasses import dataclass
from datetime import date, datetime
from io import BytesIO
from pathlib import Path
import re

from fastapi import UploadFile

from app.core.config import settings
from app.models.schemas import OcrRecognizeRequest, OcrResult

SUPPORTED_EXTENSIONS = {".jpg", ".jpeg", ".png", ".pdf"}
CREDIT_CODE_PATTERN = re.compile(r"\b[0-9A-Z]{18}\b")
LOOSE_CREDIT_CODE_PATTERN = re.compile(r"((?:[0-9A-Z]\s*){18})")
CREDIT_LABEL_PATTERN = re.compile(
    r"(?:Unified Social Credit Code|Credit Code|信用代码|统一社会信用代码)\s*[:：]?\s*(.+)",
    re.IGNORECASE,
)
DATE_PATTERNS = (
    re.compile(r"(20\d{2})[-/.](\d{1,2})[-/.](\d{1,2})"),
    re.compile(r"(20\d{2})(\d{2})(\d{2})"),
)
COMPANY_PATTERN = re.compile(r"([A-Za-z0-9()_\-\u4e00-\u9fff]+(?:Company|Ltd|Inc|Corp|\u516c\u53f8))")


@dataclass
class RecognizedFields:
    company_name: str | None
    unified_social_credit_code: str | None
    expiry_date: str | None
    raw_text: str
    confidence: float
    ocr_mode: str
    processing_message: str | None = None
    reliable: bool = True


_PADDLE_ENGINE = None


def recognize_qualification(file: UploadFile, request: OcrRecognizeRequest) -> OcrResult:
    """Recognize qualification fields and evaluate warning status."""

    suffix = Path(file.filename or "").suffix.lower()
    normalized_type = suffix.lstrip(".")
    if suffix not in SUPPORTED_EXTENSIONS:
        return OcrResult(
            file_name=file.filename,
            file_type=normalized_type or None,
            supported=False,
            ocr_mode=settings.ocr_mode,
            warning_status="manual_review_required",
            warning_message="Unsupported file type. Upload jpg, png or pdf.",
            manual_review_required=True,
        )

    recognized = _recognize(file)
    result = OcrResult(
        company_name=recognized.company_name,
        unified_social_credit_code=recognized.unified_social_credit_code,
        expiry_date=recognized.expiry_date,
        raw_text=recognized.raw_text,
        confidence=recognized.confidence,
        file_name=file.filename,
        file_type=normalized_type,
        supported=True,
        ocr_mode=recognized.ocr_mode,
        processing_message=recognized.processing_message,
    )
    _apply_checks(result, request)
    return result


def _recognize(file: UploadFile) -> RecognizedFields:
    if settings.ocr_mode.lower() == "paddle":
        return _recognize_with_paddle(file)
    return _recognize_with_mock(file)


def _recognize_with_paddle(file: UploadFile) -> RecognizedFields:
    """Run real OCR through PaddleOCR when runtime dependencies are available."""

    if not settings.enable_paddle:
        return _recognize_with_mock(
            file,
            forced_mode="mock",
            processing_message=(
                "PaddleOCR mode requested but AI_ENABLE_PADDLE is false. "
                "Falling back to mock OCR."
            ),
            reliable=False,
        )

    try:
        ocr_engine = _get_paddle_engine()
    except Exception as exc:
        return _recognize_with_mock(
            file,
            forced_mode="mock",
            processing_message=f"PaddleOCR initialization failed: {exc}",
            reliable=False,
        )

    try:
        raw_text, confidence = _run_paddle_ocr(file, ocr_engine)
    except Exception as exc:
        return _recognize_with_mock(
            file,
            forced_mode="mock",
            processing_message=f"PaddleOCR execution failed: {exc}",
            reliable=False,
        )

    return RecognizedFields(
        company_name=_extract_company_name(raw_text),
        unified_social_credit_code=_extract_credit_code(raw_text),
        expiry_date=_extract_expiry_date(raw_text),
        raw_text=raw_text,
        confidence=confidence,
        ocr_mode="paddle",
        processing_message="PaddleOCR recognition completed successfully.",
        reliable=True,
    )


def _recognize_with_mock(
    file: UploadFile,
    forced_mode: str | None = None,
    processing_message: str | None = None,
    reliable: bool = True,
) -> RecognizedFields:
    raw_text = _build_mock_raw_text(file.filename or "")
    return RecognizedFields(
        company_name=_extract_company_name(raw_text),
        unified_social_credit_code=_extract_credit_code(raw_text),
        expiry_date=_extract_expiry_date(raw_text),
        raw_text=raw_text,
        confidence=0.82,
        ocr_mode=forced_mode or "mock",
        processing_message=processing_message or "Mock OCR mode is enabled.",
        reliable=reliable,
    )


def _build_mock_raw_text(file_name: str) -> str:
    base_name = Path(file_name).stem
    candidates = [item for item in re.split(r"[_\-\s]+", base_name) if item]
    company_name = next(
        (item for item in candidates if "Company" in item or "Ltd" in item or "公司" in item),
        "DemoSupplyChainCompanyLtd",
    )
    credit_code = next(
        (item.upper() for item in candidates if len(item) == 18 and item.isalnum()),
        "91350100MA8MOCK001",
    )
    expiry = next((item for item in candidates if re.fullmatch(r"20\d{6}", item)), None)
    expiry_text = _format_expiry(expiry) if expiry else "2026-12-31"
    return (
        f"Company Name: {company_name}\n"
        f"Unified Social Credit Code: {credit_code}\n"
        f"Expiry Date: {expiry_text}\n"
        "Note: mock OCR mode is enabled for the base implementation."
    )


def _get_paddle_engine():
    global _PADDLE_ENGINE
    if _PADDLE_ENGINE is not None:
        return _PADDLE_ENGINE

    try:
        from paddleocr import PaddleOCR  # type: ignore
    except Exception as exc:
        raise RuntimeError(
            "paddleocr is not installed, or paddle runtime dependencies are unavailable"
        ) from exc

    _PADDLE_ENGINE = PaddleOCR(
        use_angle_cls=True,
        lang=settings.ocr_lang,
        use_gpu=settings.ocr_use_gpu,
        enable_mkldnn=False,
        cpu_threads=1,
        show_log=False,
    )
    return _PADDLE_ENGINE


def _run_paddle_ocr(file: UploadFile, ocr_engine) -> tuple[str, float]:
    suffix = Path(file.filename or "").suffix.lower()
    file_bytes = _read_upload_bytes(file)
    page_results: list[tuple[str, float]] = []

    if suffix == ".pdf":
        for image in _render_pdf_pages(file_bytes):
            texts, scores = _extract_lines_from_ocr_result(ocr_engine.ocr(image, cls=True))
            if texts:
                page_results.append(("\n".join(texts), _average(scores)))
    else:
        image = _load_image_array(file_bytes)
        texts, scores = _extract_lines_from_ocr_result(ocr_engine.ocr(image, cls=True))
        if texts:
            page_results.append(("\n".join(texts), _average(scores)))

    if not page_results:
        raise RuntimeError("no text was recognized from the uploaded file")

    combined_text = "\n".join(text for text, _ in page_results if text.strip())
    combined_scores = [score for _, score in page_results]
    return combined_text, _average(combined_scores)


def _read_upload_bytes(file: UploadFile) -> bytes:
    file.file.seek(0)
    data = file.file.read()
    file.file.seek(0)
    return data


def _load_image_array(file_bytes: bytes):
    try:
        import numpy as np  # type: ignore
        from PIL import Image  # type: ignore
    except Exception as exc:
        raise RuntimeError("numpy and pillow are required for image OCR") from exc

    image = Image.open(BytesIO(file_bytes)).convert("RGB")
    return np.array(image)


def _render_pdf_pages(file_bytes: bytes) -> list:
    try:
        import fitz  # type: ignore
        import numpy as np  # type: ignore
        from PIL import Image  # type: ignore
    except Exception as exc:
        raise RuntimeError(
            "PyMuPDF, numpy and pillow are required for PDF OCR"
        ) from exc

    document = fitz.open(stream=file_bytes, filetype="pdf")
    images = []
    try:
        max_pages = min(settings.ocr_pdf_max_pages, document.page_count)
        matrix = fitz.Matrix(settings.ocr_render_scale, settings.ocr_render_scale)
        for index in range(max_pages):
            page = document.load_page(index)
            pix = page.get_pixmap(matrix=matrix, alpha=False)
            image = Image.frombytes("RGB", [pix.width, pix.height], pix.samples)
            images.append(np.array(image))
    finally:
        document.close()
    return images


def _extract_lines_from_ocr_result(result) -> tuple[list[str], list[float]]:
    texts: list[str] = []
    scores: list[float] = []

    if not isinstance(result, list):
        return texts, scores

    pages = result
    if pages and isinstance(pages[0], list) and pages and pages[0] and isinstance(pages[0][0], list):
        # PaddleOCR often returns a page list where each page contains lines.
        iterable_pages = pages
    else:
        iterable_pages = [pages]

    for page in iterable_pages:
        for item in page or []:
            if not isinstance(item, (list, tuple)) or len(item) < 2:
                continue
            line_info = item[1]
            if not isinstance(line_info, (list, tuple)) or len(line_info) < 2:
                continue
            text = str(line_info[0]).strip()
            score = float(line_info[1])
            if text:
                texts.append(text)
                scores.append(score)
    return texts, scores


def _average(values: list[float]) -> float:
    if not values:
        return 0.0
    return round(sum(values) / len(values), 4)


def _format_expiry(value: str) -> str:
    return f"{value[:4]}-{value[4:6]}-{value[6:]}"


def _extract_company_name(raw_text: str) -> str | None:
    match = COMPANY_PATTERN.search(raw_text)
    return match.group(1) if match else None


def _extract_credit_code(raw_text: str) -> str | None:
    for line in raw_text.splitlines():
        label_match = CREDIT_LABEL_PATTERN.search(line)
        if not label_match:
            continue
        normalized_value = re.sub(r"[^0-9A-Z]", "", label_match.group(1).upper())
        if len(normalized_value) >= 18:
            return normalized_value[:18]

    match = CREDIT_CODE_PATTERN.search(raw_text.upper())
    return match.group(0) if match else None


def _extract_expiry_date(raw_text: str) -> str | None:
    for pattern in DATE_PATTERNS:
        match = pattern.search(raw_text)
        if not match:
            continue
        year, month, day = match.groups()
        try:
            return date(int(year), int(month), int(day)).isoformat()
        except ValueError:
            return None
    return None


def _apply_checks(result: OcrResult, request: OcrRecognizeRequest) -> None:
    if result.ocr_mode == "mock" and settings.ocr_mode.lower() == "paddle":
        result.warning_status = "manual_review_required"
        result.warning_message = (
            result.processing_message
            or "PaddleOCR is unavailable. Manual review required."
        )
        result.manual_review_required = True
        return

    result.match_supplier_name = _compare_string(result.company_name, request.supplier_name)
    result.match_credit_code = _compare_string(
        result.unified_social_credit_code,
        request.supplier_credit_code,
    )

    warning_days = request.warning_days or settings.ocr_warning_days
    missing_core_fields = not all(
        [result.company_name, result.unified_social_credit_code, result.expiry_date]
    )
    if missing_core_fields:
        result.warning_status = "manual_review_required"
        result.warning_message = "Core fields are incomplete. Manual review required."
        result.manual_review_required = True
        return

    if result.match_supplier_name is False or result.match_credit_code is False:
        result.warning_status = "mismatch"
        result.warning_message = "Recognized fields do not match supplier master data."
        result.manual_review_required = True
        return

    expiry_date = _parse_iso_date(result.expiry_date)
    if expiry_date is None:
        result.warning_status = "manual_review_required"
        result.warning_message = "Expiry date parsing failed. Manual review required."
        result.manual_review_required = True
        return

    days_to_expire = (expiry_date - date.today()).days
    if days_to_expire < 0:
        result.warning_status = "expired"
        result.warning_message = "Qualification has expired."
        result.manual_review_required = True
        return

    if days_to_expire <= warning_days:
        result.warning_status = "expiring_soon"
        result.warning_message = f"Qualification will expire in {days_to_expire} day(s)."
        result.manual_review_required = False
        return

    result.warning_status = "normal"
    result.warning_message = "Qualification is valid and no near-term risk was found."
    result.manual_review_required = False


def _compare_string(actual: str | None, expected: str | None) -> bool | None:
    if not expected:
        return None
    if not actual:
        return False
    return actual.strip().upper() == expected.strip().upper()


def _parse_iso_date(value: str | None) -> date | None:
    if not value:
        return None
    try:
        return datetime.strptime(value, "%Y-%m-%d").date()
    except ValueError:
        return None
