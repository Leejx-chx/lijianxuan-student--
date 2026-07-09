package com.scm.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JwtUserClaims {

    private Long userId;

    private String username;

    private String role;

    private Long supplierId;
}
