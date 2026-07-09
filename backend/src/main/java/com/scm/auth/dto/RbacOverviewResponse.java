package com.scm.auth.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class RbacOverviewResponse {

    private List<UserItem> users = new ArrayList<>();

    private List<RoleItem> roles = new ArrayList<>();

    private List<PermissionItem> permissions = new ArrayList<>();

    @Data
    public static class UserItem {
        private Long id;
        private String username;
        private String realName;
        private String userType;
        private String accountStatus;
        private Long supplierId;
        private List<Long> roleIds = new ArrayList<>();
        private List<String> roleCodes = new ArrayList<>();
    }

    @Data
    public static class RoleItem {
        private Long id;
        private String roleCode;
        private String roleName;
        private String roleStatus;
        private String remark;
        private List<Long> permissionIds = new ArrayList<>();
        private List<String> permissionCodes = new ArrayList<>();
    }

    @Data
    public static class PermissionItem {
        private Long id;
        private Long parentId;
        private String permissionCode;
        private String permissionName;
        private String permissionType;
        private String resourceScope;
        private String actionScope;
        private String path;
    }
}
