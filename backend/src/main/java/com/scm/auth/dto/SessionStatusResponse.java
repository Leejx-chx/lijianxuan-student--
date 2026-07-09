package com.scm.auth.dto;

import lombok.Data;

@Data
public class SessionStatusResponse {

    private String username;

    private String displayName;

    private String role;

    private Long supplierId;

    private String accountStatus;

    private Boolean active;
}
