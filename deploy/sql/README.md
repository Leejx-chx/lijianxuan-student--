# 数据库脚本执行顺序

> 数据库：`scm_platform`（MySQL 8，utf8mb4）。**严格按编号从小到大依次执行**。
> 全新库执行 01→05 即可；老库（迭代一/二建过表）重点补 02、03、04、05。

| 顺序 | 脚本 | 作用 | 幂等 |
| --- | --- | --- | --- |
| 1 | `01-init_core_tables.sql` | 建全部核心业务表（含 `supplier.qualification_status`、RBAC 各表、`operation_log` 等，共 17 张） | `CREATE TABLE IF NOT EXISTS`（只建表、不补列） |
| 2 | `02-migration-align-columns.sql` | 老库列对齐：给 `supplier_performance` 补 `deduction_reason`、`improvement_direction` | 是（先查 information_schema 再 ALTER） |
| 3 | `03-add_system_config.sql` | 新增系统配置表 `system_config`（系统参数 + AI 降级开关） | `CREATE TABLE IF NOT EXISTS` |
| 4 | `04-init_rbac_seed.sql` | RBAC 种子数据：角色、权限、角色-权限、用户-角色映射 | 是（`WHERE NOT EXISTS`） |
| 5 | `05-migration-remove-search-permission.sql` | 移除已裁剪的「AI 搜索」遗留权限 `search:view`（04 只插不删，删除项需本脚本生效） | 是（按 permission_code 删除，可重复跑） |

## 注意事项
- **老库缺列问题**：`01` 用的是 `CREATE TABLE IF NOT EXISTS`，对已存在的旧表**不会补列**。若从迭代一/二的旧库升级，除跑 `02` 外，还需确认 `supplier.qualification_status` 已存在（迭代一旧库可能缺，需手动 `ALTER` 或重建该表）。
- **04 依赖 01**：RBAC 种子写入 `sys_role / sys_permission / sys_role_permission / sys_user_role`，这些表由 `01` 创建；用户-角色映射还依赖 `sys_user` 中已有 admin/purchaser/supplier/executive 账号。
- 执行命令示例（注意 UTF-8）：
  ```bash
  mysql -u root -p --default-character-set=utf8mb4 -D scm_platform -e "source 01-init_core_tables.sql"
  # 依次 02、03、04
  ```
- 本地库密码通过环境变量覆盖：`MYSQL_PASSWORD`（见 `application-dev.yml`）。
