package com.scm.auth.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RbacAuditLogItem {

    private Long id;
    private Long operatorId;
    private String operatorRole;
    private String operationType;
    private String bizType;
    private Long bizId;
    private String beforeValue;
    private String afterValue;
    private String operationResult;
    private String failReason;
    private LocalDateTime operationTime;
    private String traceId;
}
