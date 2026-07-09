package com.scm.supplier.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.common.response.Result;
import com.scm.supplier.dto.SupplierRiskWarningCreateRequest;
import com.scm.supplier.dto.SupplierRiskWarningUpdateRequest;
import com.scm.supplier.entity.SupplierRiskWarning;
import com.scm.supplier.service.SupplierRiskWarningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "供应商风险预警")
@RestController
@RequestMapping("/api/supplier-risk-warnings")
public class SupplierRiskWarningController {

    private final SupplierRiskWarningService supplierRiskWarningService;

    public SupplierRiskWarningController(SupplierRiskWarningService supplierRiskWarningService) {
        this.supplierRiskWarningService = supplierRiskWarningService;
    }

    @Operation(summary = "创建供应商风险预警")
    @PostMapping
    public Result<SupplierRiskWarning> create(@Valid @RequestBody SupplierRiskWarningCreateRequest request) {
        return Result.success(supplierRiskWarningService.createWarning(request));
    }

    @Operation(summary = "更新供应商风险预警")
    @PutMapping("/{id}")
    public Result<SupplierRiskWarning> update(@PathVariable Long id,
                                              @Valid @RequestBody SupplierRiskWarningUpdateRequest request) {
        return Result.success(supplierRiskWarningService.updateWarning(id, request));
    }

    @Operation(summary = "删除供应商风险预警")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(supplierRiskWarningService.deleteWarning(id));
    }

    @Operation(summary = "分页查询供应商风险预警")
    @GetMapping
    public Result<IPage<SupplierRiskWarning>> page(@RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) Long supplierId) {
        return Result.success(supplierRiskWarningService.pageWarnings(current, size, supplierId));
    }

    @Operation(summary = "查询供应商风险预警详情")
    @GetMapping("/{id}")
    public Result<SupplierRiskWarning> getById(@PathVariable Long id) {
        return Result.success(supplierRiskWarningService.getById(id));
    }
}
