package com.scm.supplier.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.common.response.Result;
import com.scm.supplier.dto.SupplierQualificationCreateRequest;
import com.scm.supplier.dto.SupplierQualificationUpdateRequest;
import com.scm.supplier.entity.SupplierQualification;
import com.scm.supplier.service.SupplierQualificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "供应商资质")
@RestController
@RequestMapping("/api/supplier-qualifications")
public class SupplierQualificationController {

    private final SupplierQualificationService supplierQualificationService;

    public SupplierQualificationController(SupplierQualificationService supplierQualificationService) {
        this.supplierQualificationService = supplierQualificationService;
    }

    @Operation(summary = "创建供应商资质")
    @PostMapping
    public Result<SupplierQualification> create(@Valid @RequestBody SupplierQualificationCreateRequest request) {
        return Result.success(supplierQualificationService.createQualification(request));
    }

    @Operation(summary = "更新供应商资质")
    @PutMapping("/{id}")
    public Result<SupplierQualification> update(@PathVariable Long id,
                                                @Valid @RequestBody SupplierQualificationUpdateRequest request) {
        return Result.success(supplierQualificationService.updateQualification(id, request));
    }

    @Operation(summary = "删除供应商资质")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(supplierQualificationService.deleteQualification(id));
    }

    @Operation(summary = "分页查询供应商资质")
    @GetMapping
    public Result<IPage<SupplierQualification>> page(@RequestParam(defaultValue = "1") long current,
                                                     @RequestParam(defaultValue = "10") long size,
                                                     @RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) Long supplierId) {
        return Result.success(supplierQualificationService.pageQualifications(current, size, keyword, supplierId));
    }

    @Operation(summary = "查询供应商资质详情")
    @GetMapping("/{id}")
    public Result<SupplierQualification> getById(@PathVariable Long id) {
        return Result.success(supplierQualificationService.getById(id));
    }
}
