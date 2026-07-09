# Changelog: 删除冗余的 resources 建表脚本
# Remove redundant schema script under backend resources

> 2026-06-17 · 第 11 组 · 清理重复的 SQL 建表脚本,统一以 `deploy/sql/` 为唯一权威来源。

## 删除内容 / Removed
- `backend/src/main/resources/sql/init_core_tables.sql`(同时移除随之变空的 `sql/` 目录)。

## 原因 / Why
1. **运行时根本不加载**:`application.yml` / `application-dev.yml` 没有任何 `spring.sql.init` 配置(无 `mode: always`、无 `schema-locations`),`pom.xml` 也无 Flyway / Liquibase。该文件名为 `sql/init_core_tables.sql`,Spring 的脚本初始化只认 classpath 根的 `schema.sql`/`data.sql`,故它从不被执行——建表一直靠手动跑脚本。
2. **重复且会漂移**:它与 `deploy/sql/01-init_core_tables.sql` 抬头完全一致、同为 17 张表,属于重复副本。两份各自漂移正是"哪份是准的、线上库为何缺列"这类问题的根源(例:线上库曾缺 `qualification_status`、`system_config`)。
3. 全项目无任何代码/配置引用它(仅一处开发日志 md 和 `.idea` 的 IDE 元数据提及)。

## 删除前已核对零损失 / Verified no loss before deletion
- `diff -w` 对比 resources 版与 `deploy/sql/01-init_core_tables.sql`:resources 版仅多出 `supplier_performance` 的 `deduction_reason`、`improvement_direction` 两列。
- 这两列已由 `deploy/sql/02-migration-align-columns.sql` 幂等补齐。
- 故 `deploy/sql`(01 + 02-migration-align-columns + 02-add_system_config)完整覆盖 resources 版全部内容,且额外包含 `system_config` 表。删除不丢任何东西。

## 结论 / Result
- 数据库 schema 的唯一权威来源统一为 **`deploy/sql/`**(与 SRS §9.6 一致)。
- 此删除不影响后端运行(该文件本就不参与启动建表)。

## 当前 deploy/sql 状态(2026-06-17 复核)/ Current state
脚本编号已理顺,内容齐备,唯一权威来源:
- `01-init_core_tables.sql`:全量建表(含 `supplier.qualification_status`,line 79)。
- `02-migration-align-columns.sql`:补 `supplier_performance.deduction_reason`、`improvement_direction`。
- `03-add_system_config.sql`:新增 `system_config` 表(原 `02-` 命名已改为 `03-`,不再与 02 冲突)。

## 关联待办(仅运维动作,代码无事可做)/ Related TODO
- 确保全体成员在各自数据库上执行 `02-`、`03-` 迁移(线上演示库此前为跑测试已手动补齐 `qualification_status` 等列)。
