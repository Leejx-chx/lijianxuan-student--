package com.scm.auth.dto;

import lombok.Data;

@Data
public class UserProfileResponse {

    private Long userId;

    private String username;

    private String realName;

    private String phone;

    private String email;

    private String userType;

    private String accountStatus;

    private Long supplierId;
}
