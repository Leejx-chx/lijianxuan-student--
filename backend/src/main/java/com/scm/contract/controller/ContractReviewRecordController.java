package com.scm.contract.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.common.response.Result;
import com.scm.contract.dto.ContractReviewRecordCreateRequest;
import com.scm.contract.dto.ContractReviewRecordUpdateRequest;
import com.scm.contract.entity.ContractReviewRecord;
import com.scm.contract.service.ContractReviewRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "合同审查记录")
@RestController
@RequestMapping("/api/contract-review-records")
public class ContractReviewRecordController {

    private final ContractReviewRecordService contractReviewRecordService;

    public ContractReviewRecordController(ContractReviewRecordService contractReviewRecordService) {
        this.contractReviewRecordService = contractReviewRecordService;
    }

    @Operation(summary = "创建合同审查记录")
    @PostMapping
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:review')")
    public Result<ContractReviewRecord> create(@Valid @RequestBody ContractReviewRecordCreateRequest request) {
        return Result.success(contractReviewRecordService.createReviewRecord(request));
    }

    @Operation(summary = "更新合同审查记录")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:review')")
    public Result<ContractReviewRecord> update(@PathVariable Long id,
                                               @Valid @RequestBody ContractReviewRecordUpdateRequest request) {
        return Result.success(contractReviewRecordService.updateReviewRecord(id, request));
    }

    @Operation(summary = "删除合同审查记录")
    @DeleteMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:review')")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(contractReviewRecordService.deleteReviewRecord(id));
    }

    @Operation(summary = "分页查询合同审查记录")
    @GetMapping
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:review')")
    public Result<IPage<ContractReviewRecord>> page(@RequestParam(defaultValue = "1") long current,
                                                    @RequestParam(defaultValue = "10") long size,
                                                    @RequestParam(required = false) Long contractId) {
        return Result.success(contractReviewRecordService.pageReviewRecords(current, size, contractId));
    }

    @Operation(summary = "查询合同审查记录详情")
    @GetMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:review')")
    public Result<ContractReviewRecord> getById(@PathVariable Long id) {
        return Result.success(contractReviewRecordService.getById(id));
    }
}
