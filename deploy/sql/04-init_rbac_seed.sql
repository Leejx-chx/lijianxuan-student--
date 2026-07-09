USE scm_platform;

-- Cleanup stale logical-deleted RBAC relation rows left by older versions.
-- These rows still occupy unique keys such as (user_id, role_id) and
-- (role_id, permission_id), which can cause duplicate-key errors when
-- reseeding or updating role assignments.
DELETE FROM sys_user_role
WHERE deleted = 1;

DELETE FROM sys_role_permission
WHERE deleted = 1;

-- Cleanup accidental duplicate relation rows and keep the latest one.
DELETE ur_keep
FROM sys_user_role ur_keep
JOIN sys_user_role ur_drop
  ON ur_keep.user_id = ur_drop.user_id
 AND ur_keep.role_id = ur_drop.role_id
 AND ur_keep.id < ur_drop.id;

DELETE rp_keep
FROM sys_role_permission rp_keep
JOIN sys_role_permission rp_drop
  ON rp_keep.role_id = rp_drop.role_id
 AND rp_keep.permission_id = rp_drop.permission_id
 AND rp_keep.id < rp_drop.id;

-- Normalize remaining relation rows to active state for current RBAC logic.
UPDATE sys_user_role
SET deleted = 0
WHERE deleted <> 0;

UPDATE sys_role_permission
SET deleted = 0
WHERE deleted <> 0;

INSERT INTO sys_role (id, role_code, role_name, role_status, remark)
SELECT 1001, 'ADMIN', '系统管理员', 'ACTIVE', '拥有全部系统管理权限'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 1001 OR role_code = 'ADMIN');

INSERT INTO sys_role (id, role_code, role_name, role_status, remark)
SELECT 1002, 'PURCHASER', '采购员', 'ACTIVE', '可查看供应商和合同，执行合同审核'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 1002 OR role_code = 'PURCHASER');

INSERT INTO sys_role (id, role_code, role_name, role_status, remark)
SELECT 1003, 'SUPPLIER', '供应商', 'ACTIVE', '可访问供应商门户和自身合同'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 1003 OR role_code = 'SUPPLIER');

INSERT INTO sys_role (id, role_code, role_name, role_status, remark)
SELECT 1004, 'EXECUTIVE', '企业管理者', 'ACTIVE', '可访问决策看板和高管仪表盘'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 1004 OR role_code = 'EXECUTIVE');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2001, NULL, 'dashboard:view', '系统主页', 'MENU', 'dashboard', 'view', '/dashboard', 10
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2001 OR permission_code = 'dashboard:view');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2002, NULL, 'dashboard:executive:view', '决策看板', 'MENU', 'dashboard', 'view', '/executive', 20
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2002 OR permission_code = 'dashboard:executive:view');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2003, NULL, 'supplier:view', '供应商管理', 'MENU', 'supplier', 'view', '/supplier', 30
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2003 OR permission_code = 'supplier:view');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2004, NULL, 'supplier:qualification:audit', '资质审核', 'BUTTON', 'supplier', 'audit', '/api/suppliers/qualifications/*/audit', 40
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2004 OR permission_code = 'supplier:qualification:audit');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2005, NULL, 'supplier:account:status', '供应商账号状态维护', 'BUTTON', 'supplier', 'status', '/api/suppliers/*/status', 50
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2005 OR permission_code = 'supplier:account:status');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2006, NULL, 'contract:view', '合同中心', 'MENU', 'contract', 'view', '/contract', 60
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2006 OR permission_code = 'contract:view');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2007, NULL, 'contract:view:self', '我的合同', 'MENU', 'contract', 'view:self', '/contract', 70
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2007 OR permission_code = 'contract:view:self');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2008, NULL, 'contract:edit', '合同编辑', 'BUTTON', 'contract', 'edit', '/api/contracts', 80
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2008 OR permission_code = 'contract:edit');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2009, NULL, 'contract:review', '合同审核', 'BUTTON', 'contract', 'review', '/api/contracts/*/parse', 90
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2009 OR permission_code = 'contract:review');

-- 2026-06-20：「AI 搜索」功能经评估后裁剪（结构化筛选已覆盖需求，避免过度工程），
-- 故移除 search:view 权限定义及其角色映射（原 id 2010 / 3006 / 3019）。详见开发日志_移除AI搜索功能_2026-06-20。

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2011, NULL, 'portal:view', '供应商门户', 'MENU', 'portal', 'view', '/portal', 110
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2011 OR permission_code = 'portal:view');

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, permission_type, resource_scope, action_scope, path, sort)
SELECT 2012, NULL, 'system:rbac:manage', 'RBAC 权限配置', 'MENU', 'system', 'manage', '/system/user', 120
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE id = 2012 OR permission_code = 'system:rbac:manage');

INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3001, 1001, 2012 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2012);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3002, 1002, 2001 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1002 AND permission_id = 2001);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3003, 1002, 2003 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1002 AND permission_id = 2003);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3004, 1002, 2006 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1002 AND permission_id = 2006);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3005, 1002, 2009 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1002 AND permission_id = 2009);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3007, 1003, 2007 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1003 AND permission_id = 2007);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3008, 1003, 2011 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1003 AND permission_id = 2011);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3009, 1004, 2001 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1004 AND permission_id = 2001);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3010, 1004, 2002 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1004 AND permission_id = 2002);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3011, 1001, 2001 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2001);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3012, 1001, 2002 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2002);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3013, 1001, 2003 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2003);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3014, 1001, 2004 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2004);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3015, 1001, 2005 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2005);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3016, 1001, 2006 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2006);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3017, 1001, 2008 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2008);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3018, 1001, 2009 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2009);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3020, 1001, 2011 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1001 AND permission_id = 2011);

-- 2026-06-20 修复：企业管理者(EXECUTIVE, 1004)决策看板靠前端聚合 /api/suppliers + /api/contracts，
-- 原种子只给了 dashboard:view / dashboard:executive:view，缺 supplier:view / contract:view，
-- 导致这两个接口返回 2003 无访问权限 → 看板全部显示 0。按设计企业管理者应可“只读查看供应商/合同”，
-- 故补这两个只读权限（不含编辑/审查），同时让左侧“供应商管理/合同中心”菜单正常显示。
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3021, 1004, 2003 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1004 AND permission_id = 2003);
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 3022, 1004, 2006 WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission WHERE role_id = 1004 AND permission_id = 2006);

INSERT INTO sys_user_role (id, user_id, role_id)
SELECT 4001, u.id, 1001 FROM sys_user u
WHERE u.username = 'admin'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = 1001);

INSERT INTO sys_user_role (id, user_id, role_id)
SELECT 4002, u.id, 1002 FROM sys_user u
WHERE (u.username = 'purchaser' OR UPPER(u.user_type) IN ('PURCHASER', 'BUYER'))
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = 1002);

INSERT INTO sys_user_role (id, user_id, role_id)
SELECT 4003, u.id, 1003 FROM sys_user u
WHERE (u.username = 'supplier_demo' OR UPPER(u.user_type) = 'SUPPLIER')
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = 1003);

INSERT INTO sys_user_role (id, user_id, role_id)
SELECT 4004, u.id, 1004 FROM sys_user u
WHERE (u.username = 'executive' OR UPPER(u.user_type) = 'EXECUTIVE')
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = 1004);