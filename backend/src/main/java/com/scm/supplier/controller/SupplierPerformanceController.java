package com.scm.supplier.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.common.response.Result;
import com.scm.supplier.dto.SupplierPerformanceCreateRequest;
import com.scm.supplier.dto.SupplierPerformanceUpdateRequest;
import com.scm.supplier.entity.SupplierPerformance;
import com.scm.supplier.service.SupplierPerformanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "供应商绩效")
@RestController
@RequestMapping("/api/supplier-performances")
public class SupplierPerformanceController {

    private final SupplierPerformanceService supplierPerformanceService;

    public SupplierPerformanceController(SupplierPerformanceService supplierPerformanceService) {
        this.supplierPerformanceService = supplierPerformanceService;
    }

    @Operation(summary = "创建供应商绩效记录")
    @PostMapping
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:account:status')")
    public Result<SupplierPerformance> create(@Valid @RequestBody SupplierPerformanceCreateRequest request) {
        return Result.success(supplierPerformanceService.createPerformance(request));
    }

    @Operation(summary = "更新供应商绩效记录")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:account:status')")
    public Result<SupplierPerformance> update(@PathVariable Long id,
                                              @Valid @RequestBody SupplierPerformanceUpdateRequest request) {
        return Result.success(supplierPerformanceService.updatePerformance(id, request));
    }

    @Operation(summary = "删除供应商绩效记录")
    @DeleteMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:account:status')")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(supplierPerformanceService.deletePerformance(id));
    }

    @Operation(summary = "分页查询供应商绩效记录")
    @GetMapping
    public Result<IPage<SupplierPerformance>> page(@RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) Long supplierId) {
        return Result.success(supplierPerformanceService.pagePerformances(current, size, supplierId));
    }

    @Operation(summary = "查询供应商绩效记录详情")
    @GetMapping("/{id}")
    public Result<SupplierPerformance> getById(@PathVariable Long id) {
        return Result.success(supplierPerformanceService.getById(id));
    }
}
