"""向量检索接口（智能搜索 / 相似合同召回）。"""
from fastapi import APIRouter

from app.models.schemas import SearchHit, SearchRequest

router = APIRouter()


@router.post("/query", response_model=list[SearchHit])
async def query(req: SearchRequest):
    """对供应商、合同、资质、风险数据做语义检索。

    TODO: 调用 app.services.vector_service（Milvus）实现。
    """
    return []
