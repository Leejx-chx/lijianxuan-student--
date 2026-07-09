package com.scm.auth.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class RbacCurrentUserProfileResponse {

    private Long userId;
    private String username;
    private String role;
    private List<String> roleCodes = new ArrayList<>();
    private Long supplierId;
    private List<String> permissions = new ArrayList<>();
    private List<String> dataScopes = new ArrayList<>();
}
