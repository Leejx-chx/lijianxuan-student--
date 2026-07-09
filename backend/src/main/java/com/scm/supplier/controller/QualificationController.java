package com.scm.supplier.controller;

import com.scm.common.response.Result;
import com.scm.supplier.dto.QualificationAuditRequest;
import com.scm.supplier.dto.QualificationOcrResult;
import com.scm.supplier.entity.SupplierQualification;
import com.scm.supplier.service.QualificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "供应商资质")
@RestController
@RequestMapping("/api/suppliers")
public class QualificationController {

    private final QualificationService qualificationService;

    public QualificationController(QualificationService qualificationService) {
        this.qualificationService = qualificationService;
    }

    @Operation(summary = "上传资质并进行AI识别入库")
    @PostMapping(value = "/{supplierId}/qualifications/recognize", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<QualificationOcrResult> recognize(@PathVariable Long supplierId,
                                                     @RequestParam("file") MultipartFile file) {
        return Result.success(qualificationService.recognizeAndSave(supplierId, file));
    }

    @Operation(summary = "查询单条资质的识别结果（前端轮询用）")
    @GetMapping("/qualifications/{qualificationId}/result")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<QualificationOcrResult> result(@PathVariable Long qualificationId) {
        return Result.success(qualificationService.getResult(qualificationId));
    }

    @Operation(summary = "查询供应商资质列表")
    @GetMapping("/{supplierId}/qualifications")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:view')")
    public Result<List<SupplierQualification>> list(@PathVariable Long supplierId) {
        return Result.success(qualificationService.listBySupplier(supplierId));
    }

    @Operation(summary = "资质人工审核")
    @PutMapping("/qualifications/{qualificationId}/audit")
    @PreAuthorize("@rbacPermissionService.hasPermission('supplier:qualification:audit')")
    public Result<SupplierQualification> audit(@PathVariable Long qualificationId,
                                               @Valid @RequestBody QualificationAuditRequest request) {
        return Result.success(qualificationService.audit(qualificationId, request.getPass(), request.getRemark()));
    }
}
