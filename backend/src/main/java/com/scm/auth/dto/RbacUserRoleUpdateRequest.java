package com.scm.auth.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class RbacUserRoleUpdateRequest {

    @NotNull(message = "角色ID列表不能为空")
    private List<Long> roleIds;
}
