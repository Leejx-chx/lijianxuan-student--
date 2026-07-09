package com.scm.auth.security;

import org.springframework.util.StringUtils;

public final class RoleCodeNormalizer {

    private RoleCodeNormalizer() {
    }

    public static String normalize(String roleCode) {
        if (!StringUtils.hasText(roleCode)) {
            return roleCode;
        }
        if ("BUYER".equalsIgnoreCase(roleCode)) {
            return "PURCHASER";
        }
        return roleCode.trim().toUpperCase();
    }
}
