-- ============================================================
-- 数据库列对齐迁移脚本（幂等，可重复运行）
-- ------------------------------------------------------------
-- 背景：早先用旧版建表脚本创建过数据库的成员，库里的表会缺少后来新增的列。
--       由于 01-init_core_tables.sql 用的是 CREATE TABLE IF NOT EXISTS，
--       它只会建缺失的「表」，不会给已存在的「表」补「列」，于是表结构落后于代码，
--       触发风险重算等功能时会报 "Unknown column 'xxx'"（前端表现为「系统繁忙」）。
--
-- 作用：把已存在的表补齐到与最新 01-init_core_tables.sql 一致的列。
--       每条都先判断列是否已存在，已存在则跳过——所以可以放心重复运行，不会报错。
--
-- 用法（任选其一，在 scm_platform 库上执行）：
--   1) 命令行：mysql -uroot -p scm_platform < 02-migration-align-columns.sql
--   2) Navicat / DataGrip / Workbench / IDEA 数据库控制台：打开本文件，整体运行
--   建议先跑 01-init_core_tables.sql（补齐缺失的「表」），再跑本脚本（补齐缺失的「列」）。
--
-- 当前已知漂移：
--   1) （2026-06-15）supplier_performance 缺 deduction_reason、improvement_direction 两列。
--   2) （2026-06-17）supplier 缺 qualification_status 列（及其索引）——迭代三 Supplier 实体
--      新增了该字段，旧库未补列会导致供应商查询全部报 "Unknown column 'qualification_status'"。
--   以后如再发现缺列，按同样格式往下追加即可。
-- ============================================================

-- supplier_performance.deduction_reason（扣分原因）
SET @sql := IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS
         WHERE TABLE_SCHEMA = DATABASE()
           AND TABLE_NAME = 'supplier_performance'
           AND COLUMN_NAME = 'deduction_reason'),
  'SELECT ''supplier_performance.deduction_reason 已存在，跳过'' AS msg',
  'ALTER TABLE supplier_performance ADD COLUMN deduction_reason VARCHAR(512) DEFAULT NULL COMMENT ''扣分原因'' AFTER evaluation_remark'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- supplier_performance.improvement_direction（改进方向）
SET @sql := IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS
         WHERE TABLE_SCHEMA = DATABASE()
           AND TABLE_NAME = 'supplier_performance'
           AND COLUMN_NAME = 'improvement_direction'),
  'SELECT ''supplier_performance.improvement_direction 已存在，跳过'' AS msg',
  'ALTER TABLE supplier_performance ADD COLUMN improvement_direction VARCHAR(512) DEFAULT NULL COMMENT ''改进方向'' AFTER deduction_reason'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- supplier.qualification_status（资质状态：PENDING/VALID/EXPIRING/EXPIRED）
SET @sql := IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS
         WHERE TABLE_SCHEMA = DATABASE()
           AND TABLE_NAME = 'supplier'
           AND COLUMN_NAME = 'qualification_status'),
  'SELECT ''supplier.qualification_status 已存在，跳过'' AS msg',
  'ALTER TABLE supplier ADD COLUMN qualification_status VARCHAR(32) NOT NULL DEFAULT ''PENDING'' COMMENT ''资质状态：PENDING/VALID/EXPIRING/EXPIRED'' AFTER risk_score'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- supplier 的 qualification_status 索引（与 01-init_core_tables.sql 保持一致）
SET @sql := IF(
  EXISTS(SELECT 1 FROM information_schema.STATISTICS
         WHERE TABLE_SCHEMA = DATABASE()
           AND TABLE_NAME = 'supplier'
           AND INDEX_NAME = 'idx_supplier_qualification_status'),
  'SELECT ''idx_supplier_qualification_status 已存在，跳过'' AS msg',
  'ALTER TABLE supplier ADD KEY idx_supplier_qualification_status (qualification_status)'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
