package com.scm.common.auth;

import lombok.Data;

@Data
public class CurrentUser {

    private Long userId;

    private String username;

    private String role;

    private Long supplierId;

    public boolean isSupplier() {
        return "SUPPLIER".equalsIgnoreCase(role);
    }
}
