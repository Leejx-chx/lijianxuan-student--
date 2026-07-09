package com.scm.supplier.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.common.auth.CurrentUser;
import com.scm.common.auth.CurrentUserResolver;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.Result;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.RiskProfile;
import com.scm.supplier.dto.SupplierCreateRequest;
import com.scm.supplier.dto.SupplierStatusUpdateRequest;
import com.scm.supplier.dto.SupplierUpdateRequest;
import com.scm.supplier.entity.Supplier;
import com.scm.supplier.service.RiskScoreService;
import com.scm.supplier.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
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

@Tag(name = "供应商管理")
@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService supplierService;
    private final RiskScoreService riskScoreService;
    private final CurrentUserResolver currentUserResolver;

    public SupplierController(SupplierService supplierService,
                              RiskScoreService riskScoreService,
                              CurrentUserResolver currentUserResolver) {
        this.supplierService = supplierService;
        this.riskScoreService = riskScoreService;
        this.currentUserResolver = currentUserResolver;
    }

    @Operation(summary = "创建供应商档案")
    @PostMapping
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<Supplier> create(@Valid @RequestBody SupplierCreateRequest request) {
        return Result.success(supplierService.createSupplier(request));
    }

    @Operation(summary = "更新供应商档案")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<Supplier> update(@PathVariable Long id, @Valid @RequestBody SupplierUpdateRequest request) {
        return Result.success(supplierService.updateSupplier(id, request));
    }

    @Operation(summary = "冻结/解冻供应商账号")
    @PutMapping("/{id}/status")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:account:status')")
    public Result<Supplier> updateStatus(HttpServletRequest httpRequest,
                                         @PathVariable Long id,
                                         @Valid @RequestBody SupplierStatusUpdateRequest request) {
        CurrentUser currentUser = currentUserResolver.resolve(httpRequest);
        if (currentUser == null || !"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅系统管理员可冻结或解冻供应商账号");
        }
        return Result.success(supplierService.updateSupplierStatus(id, request.getSupplierStatus(), currentUser));
    }

    @Operation(summary = "分页查询供应商")
    @GetMapping
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<IPage<Supplier>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String qualificationStatus,
            @RequestParam(required = false) String supplierStatus) {
        return Result.success(supplierService.pageSuppliers(
                current,
                size,
                keyword,
                riskLevel,
                qualificationStatus,
                supplierStatus));
    }

    @Operation(summary = "查询供应商详情")
    @GetMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<Supplier> getById(@PathVariable Long id) {
        return Result.success(supplierService.getById(id));
    }

    @Operation(summary = "删除供应商档案")
    @DeleteMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(supplierService.deleteSupplier(id));
    }

    @Operation(summary = "计算并查询供应商综合风险画像")
    @GetMapping("/{id}/risk")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<RiskProfile> risk(@PathVariable Long id) {
        return Result.success(riskScoreService.evaluate(id));
    }
}
