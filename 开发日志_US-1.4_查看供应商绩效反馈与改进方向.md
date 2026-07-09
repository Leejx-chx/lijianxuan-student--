# US-1.4 查看供应商绩效反馈与改进方向开发日志

日期：2026-06-14

## 目标

依据迭代2启动说明，补齐供应商绩效反馈与改进方向能力，使供应商门户可查看自身绩效、风险状态、问题说明和改进建议，并让管理端供应商详情页的“绩效记录”标签页读取真实绩效数据。

## 本地改动范围

- 后端绩效维护 DTO 增加 `deductionReason`、`improvementDirection` 字段，便于录入扣分原因与改进方向。
- 后端绩效维护服务在创建/更新记录时写入扣分原因与改进方向。
- 前端新增 `src/api/performanceService.ts`，封装 `GET /api/supplier-performances?supplierId=`。
- 前端供应商详情页“绩效记录”标签页改为调用真实绩效接口，并展示扣分原因、改进方向。
- 供应商门户沿用远端新增的 `src/api/portalService.ts`，调用 `GET /api/portal/performance` 展示当前供应商自身绩效反馈。

## 接口约定

### 供应商门户

```text
GET /api/portal/performance
GET /api/portal/performance/{supplierId}
```

用于供应商用户查看自身绩效反馈。后端会校验当前用户是否为供应商账号，并拒绝访问其他供应商数据，越权时写入 `operation_log`。

### 管理端供应商详情

```text
GET /api/supplier-performances?current=1&size=50&supplierId={supplierId}
```

用于供应商详情页展示该供应商绩效记录。

## 验收点对应

- 供应商用户只看自身绩效：后端 `SupplierPerformanceFeedbackServiceImpl` 校验 `sys_user.supplier_id`。
- 展示绩效下滑项：后端按分数低于 80 或绩效等级关键字识别下滑项。
- 展示扣分原因和改进方向：后端返回 `deductionReason`、`improvementDirection`，前端门户和详情页均展示。
- 越权审计日志：后端写入 `operation_log`，操作类型为 `SUPPLIER_PERFORMANCE_ACCESS_DENIED`。

## 说明

当前前端整体 `npm run build` 仍会被合同履约模块的缺失导出阻断，报错位置在 `contractService.ts`，不属于本工作项改动范围。本工作项代码未修改合同模块。
