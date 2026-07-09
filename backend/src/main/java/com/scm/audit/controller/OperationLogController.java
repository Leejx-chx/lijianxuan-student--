package com.scm.audit.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.audit.dto.OperationLogQueryRequest;
import com.scm.audit.entity.OperationLog;
import com.scm.audit.service.OperationLogService;
import com.scm.common.auth.CurrentUser;
import com.scm.common.auth.CurrentUserResolver;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.Result;
import com.scm.common.response.ResultCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 审计日志查询接口。
 * <p>
 * 仅系统管理员（ADMIN）可访问，支持按操作人、操作类型、
 * 业务类型、时间范围、操作结果分页筛选。
 * </p>
 *
 * @author 赵泽全
 */
@Tag(name = "审计日志")
@RestController
@RequestMapping("/api")
public class OperationLogController {

    private final OperationLogService operationLogService;
    private final CurrentUserResolver currentUserResolver;

    public OperationLogController(OperationLogService operationLogService,
                                  CurrentUserResolver currentUserResolver) {
        this.operationLogService = operationLogService;
        this.currentUserResolver = currentUserResolver;
    }

    @Operation(summary = "分页查询审计日志（仅管理员）")
    @GetMapping("/operation-logs")
    public Result<IPage<OperationLog>> page(
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String operationResult) {

        CurrentUser currentUser = currentUserResolver.resolve(request);
        if (currentUser == null || !"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(),
                    "仅系统管理员可查看审计日志");
        }

        OperationLogQueryRequest query = new OperationLogQueryRequest();
        query.setOperatorId(operatorId);
        query.setOperationType(operationType);
        query.setBizType(bizType);
        query.setStartTime(startTime);
        query.setEndTime(endTime);
        query.setOperationResult(operationResult);

        return Result.success(operationLogService.pageQuery(current, size, query));
    }
}
