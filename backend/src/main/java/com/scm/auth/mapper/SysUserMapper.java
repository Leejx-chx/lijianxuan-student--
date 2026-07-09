package com.scm.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scm.auth.entity.SysUser;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 系统用户 Mapper。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 物理删除同 username 的逻辑删除残行。
     * 逻辑删除（deleted=1）的行仍占用 username 唯一键，直接重建会撞唯一键抛 SQL 异常
     * （前端表现为 9999 系统繁忙）。建账号前先清掉这种“尸体”，让同名账号可正常重建。
     */
    @Delete("DELETE FROM sys_user WHERE username = #{username} AND deleted = 1")
    int physicalDeleteSoftDeletedByUsername(@Param("username") String username);
}
