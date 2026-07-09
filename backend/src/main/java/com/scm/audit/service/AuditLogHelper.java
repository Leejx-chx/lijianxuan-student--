package com.scm.audit.service;

import com.scm.audit.entity.OperationLog;
import com.scm.audit.mapper.OperationLogMapper;
import com.scm.common.auth.CurrentUser;
import com.scm.common.auth.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 审计日志写入工具。
 * <p>
 * 将关键操作（登录、资质审核、合同审查等）统一写入 operation_log 表。
 * 参照已有审计写入范例（SupplierPerformanceFeedbackServiceImpl、
 * SupplierServiceImpl），封装公共字段填充逻辑，调用方只需传入业务参数。
 * </p>
 *
 * <p><b>重要</b>：审计写入失败不会阻断业务——内部已 try-catch 并打 error 日志。</p>
 * <p><b>事务隔离</b>：审计写入使用 REQUIRES_NEW 传播级别，独立于调用方业务事务提交。
 * 即使业务事务回滚，审计日志也不会丢失。</p>
 *
 * @author 赵泽全
 * @see com.scm.audit.entity.OperationLog
 */
@Slf4j
@Component
public class AuditLogHelper {

    private final OperationLogMapper operationLogMapper;
    private final HttpServletRequest request;
    private final CurrentUserResolver currentUserResolver;

    public AuditLogHelper(OperationLogMapper operationLogMapper,
                          HttpServletRequest request,
                          CurrentUserResolver currentUserResolver) {
        this.operationLogMapper = operationLogMapper;
        this.request = request;
        this.currentUserResolver = currentUserResolver;
    }

    /**
     * 写入审计日志（自动从当前 HTTP 请求解析操作人）。
     *
     * @param operationType  操作类型（LOGIN / QUALIFICATION_APPROVE / CONTRACT_AI_REVIEW 等）
     * @param bizType        业务类型（AUTH / QUALIFICATION / CONTRACT 等）
     * @param bizId          业务对象 ID
     * @param beforeValue    变更前值（JSON 或 k=v 摘要，可为 null）
     * @param afterValue     变更后值（JSON 或 k=v 摘要，可为 null）
     * @param operationResult 操作结果（SUCCESS / FAIL）
     * @param failReason     失败原因（仅 FAIL 时传入，SUCCESS 时传 null）
     */
    public void audit(String operationType, String bizType, Long bizId,
                      String beforeValue, String afterValue,
                      String operationResult, String failReason) {
        CurrentUser user = currentUserResolver.resolve(request);
        audit(user.getUserId(), user.getRole(), operationType, bizType, bizId,
                beforeValue, afterValue, operationResult, failReason);
    }

    /**
     * 写入成功审计（自动解析操作人）。
     */
    public void auditSuccess(String operationType, String bizType, Long bizId,
                             String beforeValue, String afterValue) {
        audit(operationType, bizType, bizId, beforeValue, afterValue, "SUCCESS", null);
    }

    /**
     * 写入失败审计（自动解析操作人）。
     */
    public void auditFailure(String operationType, String bizType, Long bizId,
                             String beforeValue, String afterValue, String failReason) {
        audit(operationType, bizType, bizId, beforeValue, afterValue, "FAIL", failReason);
    }

    /**
     * 写入审计日志（显式指定操作人信息）。
     * <p>
     * 用于操作人可能未完全解析的场景（如登录失败时用户名不存在），
     * 或调用方已有 CurrentUser 对象无需重复解析的场景。
     * </p>
     *
     * @param operatorId     操作人 ID（可为 null，如登录失败时用户不存在）
     * @param operatorRole   操作人角色（可为 null）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void audit(Long operatorId, String operatorRole,
                      String operationType, String bizType, Long bizId,
                      String beforeValue, String afterValue,
                      String operationResult, String failReason) {
        try {
            LocalDateTime now = LocalDateTime.now();
            OperationLog entity = new OperationLog();
            entity.setOperatorId(operatorId);
            entity.setOperatorRole(operatorRole);
            entity.setOperationType(operationType);
            entity.setBizType(bizType);
            entity.setBizId(bizId);
            entity.setBeforeValue(beforeValue);
            entity.setAfterValue(afterValue);
            entity.setOperationResult(operationResult);
            entity.setFailReason(failReason);
            entity.setOperationTime(now);
            entity.setCreatedTime(now);
            entity.setTraceId(UUID.randomUUID().toString().replace("-", ""));
            operationLogMapper.insert(entity);
        } catch (Exception e) {
            log.error("审计日志写入失败: operationType={}, bizType={}, bizId={}",
                    operationType, bizType, bizId, e);
        }
    }

    /**
     * 写入成功审计（显式指定操作人）。
     */
    public void auditSuccess(Long operatorId, String operatorRole,
                             String operationType, String bizType, Long bizId,
                             String beforeValue, String afterValue) {
        audit(operatorId, operatorRole, operationType, bizType, bizId,
                beforeValue, afterValue, "SUCCESS", null);
    }

    /**
     * 写入失败审计（显式指定操作人）。
     */
    public void auditFailure(Long operatorId, String operatorRole,
                             String operationType, String bizType, Long bizId,
                             String beforeValue, String afterValue, String failReason) {
        audit(operatorId, operatorRole, operationType, bizType, bizId,
                beforeValue, afterValue, "FAIL", failReason);
    }
}
