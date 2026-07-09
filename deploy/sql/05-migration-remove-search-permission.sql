USE scm_platform;

-- 2026-06-20 迁移：移除已裁剪的「AI 搜索」功能遗留的 search:view 权限及其角色映射。
--
-- 背景：04-init_rbac_seed.sql 是“只插入、不删除”的幂等种子脚本，删除项不会随 04 重跑而生效。
-- 已有库里仍残留 search:view（原 permission id 2010，曾分配给 ADMIN/PURCHASER），
-- 会出现在 RBAC 权限配置页的「检索能力 / AI 搜索」分组里。本脚本一次性清理它。
--
-- 幂等：可重复执行；按 permission_code 关联删除，不依赖具体 id。
-- 安全：前端已删除 canSearch 引用，后端无 @PreAuthorize('search:view')，删除无副作用。

DELETE rp
FROM sys_role_permission rp
JOIN sys_permission p ON p.id = rp.permission_id
WHERE p.permission_code = 'search:view';

DELETE FROM sys_permission
WHERE permission_code = 'search:view';
