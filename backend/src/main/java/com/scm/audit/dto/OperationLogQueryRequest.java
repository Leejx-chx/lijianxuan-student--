package com.scm.audit.dto;

import lombok.Data;

/**
 * 审计日志分页查询请求。
 *
 * @author 赵泽全
 */
@Data
public class OperationLogQueryRequest {

    /** 操作人 ID */
    private Long operatorId;

    /** 操作类型：LOGIN / QUALIFICATION_AUDIT / CONTRACT_REVIEW 等 */
    private String operationType;

    /** 业务类型：AUTH / QUALIFICATION / CONTRACT 等 */
    private String bizType;

    /** 开始时间（yyyy-MM-dd HH:mm:ss） */
    private String startTime;

    /** 结束时间（yyyy-MM-dd HH:mm:ss） */
    private String endTime;

    /** 操作结果：SUCCESS / FAIL */
    private String operationResult;
}
