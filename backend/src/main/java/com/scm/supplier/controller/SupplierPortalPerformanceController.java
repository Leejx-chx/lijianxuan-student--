package com.scm.supplier.controller;

import com.scm.common.exception.BusinessException;
import com.scm.common.response.Result;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.SupplierPerformanceFeedbackResponse;
import com.scm.supplier.service.SupplierPerformanceFeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "供应商门户绩效反馈")
@RestController
@RequestMapping("/api/portal/performance")
public class SupplierPortalPerformanceController {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_CURRENT_USER_ID = "X-Current-User-Id";
    private static final String HEADER_USERNAME = "X-Username";
    private static final String HEADER_CURRENT_USERNAME = "X-Current-Username";

    private final SupplierPerformanceFeedbackService feedbackService;

    public SupplierPortalPerformanceController(SupplierPerformanceFeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @Operation(summary = "查看当前供应商自身绩效反馈")
    @GetMapping
    public Result<SupplierPerformanceFeedbackResponse> getMine(HttpServletRequest request) {
        return Result.success(feedbackService.getMine(
                resolveCurrentUserId(request),
                resolveCurrentUsername(request)));
    }

    @Operation(summary = "按供应商ID查看绩效反馈（含行级权限校验）")
    @GetMapping("/{supplierId}")
    public Result<SupplierPerformanceFeedbackResponse> getBySupplierId(
            HttpServletRequest request,
            @PathVariable Long supplierId) {
        return Result.success(feedbackService.getBySupplierId(
                resolveCurrentUserId(request),
                resolveCurrentUsername(request), supplierId));
    }

    private Long resolveCurrentUserId(HttpServletRequest request) {
        String value = request.getHeader(HEADER_USER_ID);
        if (!StringUtils.hasText(value)) {
            value = request.getHeader(HEADER_CURRENT_USER_ID);
        }
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "用户标识格式错误");
        }
    }

    private String resolveCurrentUsername(HttpServletRequest request) {
        String value = request.getHeader(HEADER_USERNAME);
        if (!StringUtils.hasText(value)) {
            value = request.getHeader(HEADER_CURRENT_USERNAME);
        }
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
