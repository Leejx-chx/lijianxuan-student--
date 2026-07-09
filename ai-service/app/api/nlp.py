"""NLP 合同解析接口。"""
from fastapi import APIRouter
from decimal import Decimal, InvalidOperation
import re

from app.models.schemas import ContractParseRequest, ContractParseResult
from app.services.nlp_service import merge_llm_contract_review

router = APIRouter()


CN_NUM = {
    "零": 0,
    "壹": 1,
    "一": 1,
    "贰": 2,
    "二": 2,
    "两": 2,
    "叁": 3,
    "三": 3,
    "肆": 4,
    "四": 4,
    "伍": 5,
    "五": 5,
    "陆": 6,
    "六": 6,
    "柒": 7,
    "七": 7,
    "捌": 8,
    "八": 8,
    "玖": 9,
    "九": 9,
}

RISK_ORDER = {"HIGH": 0, "MEDIUM": 1, "INFO": 2, "LOW": 3}


def normalize_name(value: str | None) -> str:
    if not value:
        return ""
    return re.sub(r"[\s（）()《》“”\"'，,。；;：:]", "", value)


def decimal_from_text(value: str | None) -> Decimal | None:
    if not value:
        return None
    cleaned = value.replace(",", "").strip()
    multiplier = Decimal("1")
    if "万" in cleaned:
        multiplier = Decimal("10000")
    match = re.search(r"([0-9]+(?:\.[0-9]+)?)", cleaned)
    if not match:
        return None
    try:
        return Decimal(match.group(1)) * multiplier
    except InvalidOperation:
        return None


def parse_small_chinese_integer(text: str) -> int | None:
    if not text:
        return None
    total = 0
    section = 0
    number = 0
    has_digit = False
    for char in text:
        if char in CN_NUM:
            number = CN_NUM[char]
            has_digit = True
        elif char in ("拾", "十"):
            section += (number or 1) * 10
            number = 0
        elif char in ("佰", "百"):
            section += (number or 1) * 100
            number = 0
        elif char in ("仟", "千"):
            section += (number or 1) * 1000
            number = 0
        elif char == "万":
            total += (section + number) * 10000
            section = 0
            number = 0
        else:
            return None
    result = total + section + number
    return result if has_digit else None


def parse_chinese_amount(text: str) -> Decimal | None:
    match = re.search(r"[人民币]?([零壹贰叁肆伍陆柒捌玖一二三四五六七八九十拾百佰千仟万]+)元", text)
    if not match:
        return None
    value = parse_small_chinese_integer(match.group(1))
    return Decimal(value) if value is not None else None


def add_risk(risk_points: list[dict], level: str, type_: str, title: str, description: str, suggestion: str):
    risk_points.append({
        "level": level,
        "type": type_,
        "title": title,
        "description": description,
        "suggestion": suggestion
    })


def overall_level(risk_points: list[dict]) -> str:
    if any(item["level"] == "HIGH" for item in risk_points):
        return "HIGH"
    if any(item["level"] == "MEDIUM" for item in risk_points):
        return "MEDIUM"
    return "LOW"


@router.post("/parse-contract", response_model=ContractParseResult)
async def parse_contract(req: ContractParseRequest):
    """抽取合同关键条款：乙方、金额、关键日期、付款方式、违约责任等。

    TODO: 调用 app.services.nlp_service（HanLP + 规则模板）实现。
    """
    text = req.text or ""
    key_dates = re.findall(r"\d{4}[-/年]\d{1,2}[-/月]\d{1,2}日?", text)

    amount_match = re.search(r"([0-9,]+(?:\.[0-9]+)?\s*(?:万元|元))", text)
    amount_text = amount_match.group(1) if amount_match else None
    text_amount = decimal_from_text(amount_text)
    cn_amount = parse_chinese_amount(text)
    contract_amount = decimal_from_text(req.contract_amount)

    payment_match = re.search(r"(预付|月结|验收后\d+日内付款|付款方式[:：]?.{0,40})", text)
    liability_match = re.search(r"(违约责任[:：]?.{0,60})", text)
    party_b_match = re.search(r"(乙方|供应商)[:：]?\s*([^\n，,。；;]{2,30})", text)
    party_b = party_b_match.group(2).strip() if party_b_match else None

    risk_points = []

    if "尽快付款" in text or "另行协商付款" in text:
        add_risk(
            risk_points,
            "HIGH",
            "付款条款",
            "付款条件表述模糊",
            "合同中存在“尽快付款”或“另行协商”等不明确表述。",
            "建议补充明确付款时间与触发条件。"
        )

    if req.supplier_name and party_b and normalize_name(req.supplier_name) not in normalize_name(party_b):
        add_risk(
            risk_points,
            "HIGH",
            "供应商一致性",
            "合同乙方与关联供应商不匹配",
            f"合同乙方识别为“{party_b}”，系统关联供应商为“{req.supplier_name}”。",
            "建议核对合同乙方主体，确认后再进入签署或归档。"
        )

    if contract_amount is not None and text_amount is not None:
        amount_to_compare = text_amount
        if cn_amount is not None and cn_amount != amount_to_compare:
            add_risk(
                risk_points,
                "MEDIUM",
                "金额一致性",
                "合同金额大小写不一致",
                f"文本数字金额为 {amount_to_compare}，中文大写金额约为 {cn_amount}。",
                "建议人工复核合同金额大小写并修订一致。"
            )
        if amount_to_compare is not None and amount_to_compare != contract_amount:
            add_risk(
                risk_points,
                "MEDIUM",
                "金额一致性",
                "合同文本金额与系统登记金额不一致",
                f"合同文本金额约为 {amount_to_compare}，系统登记金额为 {contract_amount}。",
                "建议核对系统合同金额与原文金额，避免归档数据错误。"
            )

    if "违约责任" not in text:
        add_risk(
            risk_points,
            "MEDIUM",
            "完整性",
            "缺少违约责任条款",
            "合同正文中未识别到明确的违约责任内容。",
            "建议补充违约责任与争议处理条款。"
        )

    if not payment_match:
        add_risk(
            risk_points,
            "INFO",
            "完整性",
            "缺少付款方式",
            "合同正文中未识别到明确付款方式或付款节点。",
            "建议补充付款方式、付款期限和验收触发条件。"
        )

    if not re.search(r"(签章|盖章|签字|签署|法定代表人|授权代表)", text):
        add_risk(
            risk_points,
            "INFO",
            "完整性",
            "缺少签章或签署信息",
            "合同正文中未识别到签章、盖章或授权签署相关描述。",
            "建议确认合同签章页完整并保留签署凭证。"
        )

    if not risk_points:
        add_risk(
            risk_points,
            "INFO",
            "完整性",
            "关键条款已初步识别",
            "当前文本已识别基础合同要素，未发现明显高风险表达。",
            "仍建议人工复核关键商务条款。"
        )

    risk_points.sort(key=lambda item: RISK_ORDER.get(item["level"], 99))
    risk_level = overall_level(risk_points)
    summary = "AI 已完成合同关键条款初步解析。"
    if risk_level == "HIGH":
        summary = "检测到高风险主体一致性或付款责任表述问题，建议立即人工复核。"
    elif risk_level == "MEDIUM":
        summary = "发现部分关键条款缺失或表述不充分，建议补充后再签署。"

    rule_result = {
        "risk_level": risk_level,
        "review_summary": summary,
        "risk_points": risk_points,
        "contract_name": req.contract_name or "AI解析合同",
        "party_b": party_b,
        "amount": amount_text,
        "key_dates": key_dates,
        "payment_method": payment_match.group(1) if payment_match else None,
        "liability": liability_match.group(1) if liability_match else None,
    }
    contract_context = {
        "contract_no": req.contract_no,
        "contract_name": req.contract_name,
        "supplier_name": req.supplier_name,
        "contract_amount": req.contract_amount,
        "text": text,
    }
    llm_result = merge_llm_contract_review(contract_context, rule_result)
    if llm_result:
        risk_level = llm_result["risk_level"]
        summary = f"{llm_result['review_summary']}（已结合规则初筛与大模型判别）"
        risk_points = llm_result["risk_points"] or risk_points

    return ContractParseResult(
        contract_name=req.contract_name or "AI解析合同",
        party_b=party_b,
        amount=amount_text,
        key_dates=key_dates,
        payment_method=payment_match.group(1) if payment_match else None,
        liability=liability_match.group(1) if liability_match else None,
        risk_level=risk_level,
        review_summary=summary,
        risk_points=risk_points
    )
