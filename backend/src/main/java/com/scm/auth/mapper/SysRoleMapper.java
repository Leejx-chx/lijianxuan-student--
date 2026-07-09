package com.scm.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scm.auth.entity.SysRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 物理删除同 role_code 的逻辑删除残行。
     * 逻辑删除（deleted=1）的行仍占用 role_code 唯一键 uk_sys_role_code，
     * 直接重建会撞唯一键抛 SQL 异常（前端表现为 9999 系统繁忙）。
     * 建角色前先清掉这种“尸体”，让同名角色可正常重建。
     */
    @Delete("DELETE FROM sys_role WHERE role_code = #{roleCode} AND deleted = 1")
    int physicalDeleteSoftDeletedByRoleCode(@Param("roleCode") String roleCode);
}
