"""NLP contract review helpers.

The contract review flow is intentionally two-stage:

1. Deterministic rule checks generate auditable baseline findings.
2. Optional OpenAI-compatible LLM review receives the contract context and
   baseline findings, then returns a normalized JSON decision.

If the external LLM is not configured or fails, the caller keeps the rule result
so the demo and integration flow remain available.
"""

from __future__ import annotations

import json
import logging
from urllib import error, request

from app.core.config import settings

logger = logging.getLogger(__name__)


def llm_available() -> bool:
    return bool(settings.llm_enabled and settings.llm_api_key)


def merge_llm_contract_review(contract_context: dict, rule_result: dict) -> dict | None:
    """Call an OpenAI-compatible chat completion endpoint.

    Returns normalized review JSON when successful. Returns ``None`` when LLM is
    disabled, unavailable, or returns invalid JSON.
    """

    if not llm_available():
        logger.info(
            "LLM review skipped: enabled=%s, has_api_key=%s",
            settings.llm_enabled,
            bool(settings.llm_api_key),
        )
        return None

    prompt_payload = {
        "contract_context": contract_context,
        "rule_review_result": rule_result,
        "contract_text": contract_context.get("text", "")[: settings.llm_max_contract_chars],
    }
    body = {
        "model": settings.llm_model,
        "temperature": 0.1,
        "messages": [
            {
                "role": "system",
                "content": (
                    "你是供应链合同审查助手。请基于合同信息、合同正文和规则初筛结果进行二次判别。"
                    "只返回 JSON，不要 Markdown。JSON 字段必须包含："
                    "risk_level(HIGH/MEDIUM/LOW), review_summary, risk_points。"
                    "risk_points 是数组，每项包含 level,type,title,description,suggestion。"
                    "不要删除规则已发现的明确风险，除非说明其为误报。"
                ),
            },
            {
                "role": "user",
                "content": json.dumps(prompt_payload, ensure_ascii=False),
            },
        ],
    }
    endpoint = settings.llm_base_url.rstrip("/") + "/chat/completions"
    http_request = request.Request(
        endpoint,
        data=json.dumps(body, ensure_ascii=False).encode("utf-8"),
        headers={
            "Authorization": f"Bearer {settings.llm_api_key}",
            "Content-Type": "application/json",
        },
        method="POST",
    )

    try:
        with request.urlopen(http_request, timeout=settings.llm_timeout_seconds) as response:
            payload = json.loads(response.read().decode("utf-8"))
        content = payload["choices"][0]["message"]["content"]
        parsed = _parse_json_content(content)
        normalized = _normalize_llm_result(parsed)
        logger.info(
            "LLM review merged successfully: model=%s, endpoint=%s, risk_level=%s, risk_points=%s",
            settings.llm_model,
            endpoint,
            normalized["risk_level"],
            len(normalized["risk_points"]),
        )
        return normalized
    except (KeyError, ValueError, TimeoutError, error.URLError, error.HTTPError, json.JSONDecodeError) as exc:
        logger.warning(
            "LLM review failed, falling back to rule result: model=%s, endpoint=%s, error=%s",
            settings.llm_model,
            endpoint,
            exc,
        )
        return None


def _parse_json_content(content: str) -> dict:
    text = content.strip()
    if text.startswith("```"):
        text = text.strip("`")
        if text.startswith("json"):
            text = text[4:]
    start = text.find("{")
    end = text.rfind("}")
    if start >= 0 and end >= start:
        text = text[start : end + 1]
    return json.loads(text)


def _normalize_llm_result(parsed: dict) -> dict:
    risk_level = str(parsed.get("risk_level") or "LOW").upper()
    if risk_level not in {"HIGH", "MEDIUM", "LOW"}:
        risk_level = "LOW"

    points = parsed.get("risk_points")
    if not isinstance(points, list):
        points = []

    normalized_points = []
    for index, point in enumerate(points):
        if not isinstance(point, dict):
            continue
        level = str(point.get("level") or "INFO").upper()
        if level not in {"HIGH", "MEDIUM", "LOW", "INFO"}:
            level = "INFO"
        normalized_points.append(
            {
                "level": level,
                "type": str(point.get("type") or "模型判别"),
                "title": str(point.get("title") or f"模型风险点 {index + 1}"),
                "description": str(point.get("description") or ""),
                "suggestion": str(point.get("suggestion") or "建议人工复核确认。"),
            }
        )

    return {
        "risk_level": risk_level,
        "review_summary": str(parsed.get("review_summary") or "大模型已完成合同风险判别。"),
        "risk_points": normalized_points,
    }
