# Changelog: iteration-2 follow-up fixes
# 变更说明：迭代二遗留项收口

> 2026-06-16 · Group 11 · Verified 4 "leftover" items against real code/DB; 2 were mis-recorded, 2 fixed.
> 对照真实代码/数据库复核迭代二 4 项遗留：2 项为误记、2 项已修复。

## Verified / 核实
- **AI review fallback (P0)**: already implemented. `ContractAiReviewServiceImpl.parseAndSave` catch block writes a MANUAL review record + sets contract to MANUAL_REVIEW + returns "转人工". Docs were stale. 已实现转人工降级，文档过时。
- **supplier_demo login (P1)**: no such account; the real supplier account is `supplier` (login works). Doc naming error. 账号名笔误，应为 `supplier`。

## Fixed / 修复
- **Risk weights (P3 recalibration)** — `RiskScoreServiceImpl.java`: three-factor weights `0.5/0.3/0.2` → **`0.4/0.3/0.3`**. EN: now that performance (US-1.4) and fulfillment (US-2.4) carry real data, reduce qualification dominance and raise the other two. 绩效/履约有真实数据后重新校准，资质不再独大。
- **Unreviewed shown as "low risk" (P2)** — `ContractDetailView.vue`: the AI review card tag now uses `reviewLabel/reviewTagType(contract)` (which return "待审查" for `reviewStatus==='PENDING'`) instead of `overallLevel` directly. List view already handled it; detail card did not. 详情页未审查显示「待审查」而非「低风险」。

## Verified / 验证
- backend `mvn clean package` ✓; frontend `npm run build` ✓.
- Risk score recomputed with new weights (44→45). 评分按新权重重算。
- Browser: PENDING contract detail shows "待审查", no "低风险". 浏览器确认。
- All three services restarted (8080/8000/5173).

## Docs updated / 文档同步
迭代3启动说明(第0节)、改进说明、会议纪要、测试用例 同步更正这 4 项。
