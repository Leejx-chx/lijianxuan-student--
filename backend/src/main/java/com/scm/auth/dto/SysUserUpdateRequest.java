package com.scm.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新用户请求。
 */
@Data
public class SysUserUpdateRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    private String password;

    @NotBlank(message = "姓名不能为空")
    private String realName;

    private String phone;

    @Email(message = "邮箱格式不正确")
    private String email;

    @NotBlank(message = "用户类型不能为空")
    private String userType;

    @NotBlank(message = "账号状态不能为空")
    private String accountStatus;

    private Long supplierId;
}
