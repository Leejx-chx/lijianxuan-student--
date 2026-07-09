package com.scm.supplier.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.common.response.Result;
import com.scm.supplier.dto.SupplierRiskAssessmentCreateRequest;
import com.scm.supplier.dto.SupplierRiskAssessmentUpdateRequest;
import com.scm.supplier.entity.SupplierRiskAssessment;
import com.scm.supplier.service.SupplierRiskAssessmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "供应商风险评估")
@RestController
@RequestMapping("/api/supplier-risk-assessments")
public class SupplierRiskAssessmentController {

    private final SupplierRiskAssessmentService supplierRiskAssessmentService;

    public SupplierRiskAssessmentController(SupplierRiskAssessmentService supplierRiskAssessmentService) {
        this.supplierRiskAssessmentService = supplierRiskAssessmentService;
    }

    @Operation(summary = "创建供应商风险评估")
    @PostMapping
    public Result<SupplierRiskAssessment> create(@Valid @RequestBody SupplierRiskAssessmentCreateRequest request) {
        return Result.success(supplierRiskAssessmentService.createAssessment(request));
    }

    @Operation(summary = "更新供应商风险评估")
    @PutMapping("/{id}")
    public Result<SupplierRiskAssessment> update(@PathVariable Long id,
                                                 @Valid @RequestBody SupplierRiskAssessmentUpdateRequest request) {
        return Result.success(supplierRiskAssessmentService.updateAssessment(id, request));
    }

    @Operation(summary = "删除供应商风险评估")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(supplierRiskAssessmentService.deleteAssessment(id));
    }

    @Operation(summary = "分页查询供应商风险评估")
    @GetMapping
    public Result<IPage<SupplierRiskAssessment>> page(@RequestParam(defaultValue = "1") long current,
                                                      @RequestParam(defaultValue = "10") long size,
                                                      @RequestParam(required = false) Long supplierId) {
        return Result.success(supplierRiskAssessmentService.pageAssessments(current, size, supplierId));
    }

    @Operation(summary = "查询供应商风险评估详情")
    @GetMapping("/{id}")
    public Result<SupplierRiskAssessment> getById(@PathVariable Long id) {
        return Result.success(supplierRiskAssessmentService.getById(id));
    }
}
