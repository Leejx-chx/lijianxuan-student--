package com.scm.contract.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.common.auth.CurrentUserResolver;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.Result;
import com.scm.common.response.ResultCode;
import com.scm.contract.dto.ContractCreateRequest;
import com.scm.contract.dto.ContractParseRequest;
import com.scm.contract.dto.ContractQueryRequest;
import com.scm.contract.dto.ContractUpdateRequest;
import com.scm.contract.entity.Contract;
import com.scm.contract.entity.ContractReviewRecord;
import com.scm.contract.service.ContractAiReviewService;
import com.scm.contract.service.ContractService;
import com.scm.contract.service.ContractTextExtractor;
import com.scm.system.service.SystemConfigRuntimeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Tag(name = "合同管理")
@RestController
@RequestMapping("/api/contracts")
public class ContractController {

    private final ContractService contractService;
    private final ContractAiReviewService contractAiReviewService;
    private final CurrentUserResolver currentUserResolver;
    private final ContractTextExtractor contractTextExtractor;
    private final SystemConfigRuntimeService systemConfigRuntimeService;

    public ContractController(ContractService contractService,
                              ContractAiReviewService contractAiReviewService,
                              CurrentUserResolver currentUserResolver,
                              ContractTextExtractor contractTextExtractor,
                              SystemConfigRuntimeService systemConfigRuntimeService) {
        this.contractService = contractService;
        this.contractAiReviewService = contractAiReviewService;
        this.currentUserResolver = currentUserResolver;
        this.contractTextExtractor = contractTextExtractor;
        this.systemConfigRuntimeService = systemConfigRuntimeService;
    }

    @Operation(summary = "创建合同")
    @PostMapping
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:edit')")
    public Result<Contract> create(@Valid @RequestBody ContractCreateRequest request) {
        return Result.success(contractService.createContract(request));
    }

    @Operation(summary = "上传合同文件")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:edit')")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        return Result.success(storeContractFile(file));
    }

    @Operation(summary = "更新合同")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:edit')")
    public Result<Contract> update(@PathVariable Long id, @Valid @RequestBody ContractUpdateRequest request) {
        return Result.success(contractService.updateContract(id, request));
    }

    @Operation(summary = "分页查询合同")
    @GetMapping
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:view') || @rbacPermissionService.hasPermission('contract:view:self')")
    public Result<IPage<Contract>> page(
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String supplierName,
            @RequestParam(required = false) java.math.BigDecimal minAmount,
            @RequestParam(required = false) java.math.BigDecimal maxAmount,
            @RequestParam(required = false) String contractStatus,
            @RequestParam(required = false) String reviewStatus,
            @RequestParam(required = false) String riskLevel) {
        ContractQueryRequest query = new ContractQueryRequest();
        query.setKeyword(keyword);
        query.setSupplierId(supplierId);
        query.setSupplierName(supplierName);
        query.setMinAmount(minAmount);
        query.setMaxAmount(maxAmount);
        query.setContractStatus(contractStatus);
        query.setReviewStatus(reviewStatus);
        query.setRiskLevel(riskLevel);
        return Result.success(contractService.pageContracts(current, size, query, currentUserResolver.resolve(request)));
    }

    @Operation(summary = "查询合同详情")
    @GetMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:view') || @rbacPermissionService.hasPermission('contract:view:self')")
    public Result<Contract> getById(HttpServletRequest request, @PathVariable Long id) {
        return Result.success(contractService.getContractById(id, currentUserResolver.resolve(request)));
    }

    @Operation(summary = "获取合同全文预览")
    @GetMapping("/{id}/text")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:view') || @rbacPermissionService.hasPermission('contract:view:self')")
    public Result<String> getContractText(HttpServletRequest request, @PathVariable Long id) {
        Contract contract = contractService.getContractById(id, currentUserResolver.resolve(request));
        return Result.success(contractTextExtractor.extractText(contract.getFileUrl()));
    }

    @Operation(summary = "删除合同")
    @DeleteMapping("/{id}")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:edit')")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(contractService.deleteContract(id));
    }

    @Operation(summary = "触发AI合同审查（异步），返回审查中占位")
    @PostMapping("/{id}/parse")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:review')")
    public Result<ContractReviewRecord> parse(@PathVariable Long id,
                                              @Valid @RequestBody ContractParseRequest request) {
        request.setContractId(id);
        return Result.success(contractAiReviewService.parseAndSave(request));
    }

    @Operation(summary = "查询合同审查结果（前端轮询用）")
    @GetMapping("/{id}/review-result")
    @PreAuthorize("@rbacPermissionService.hasPermission('contract:review')")
    public Result<ContractReviewRecord> reviewResult(@PathVariable Long id) {
        return Result.success(contractAiReviewService.getReviewResult(id));
    }

    private Map<String, Object> storeContractFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请上传合同文件");
        }
        if (file.getSize() > systemConfigRuntimeService.getMaxUploadSizeBytes()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "合同文件大小不能超过 " + systemConfigRuntimeService.getMaxUploadSizeMb() + "MB");
        }

        String originalName = file.getOriginalFilename() == null ? "contract" : file.getOriginalFilename();
        String safeName = Paths.get(originalName).getFileName().toString();
        String extension = "";
        int dot = safeName.lastIndexOf('.');
        if (dot >= 0 && dot < safeName.length() - 1) {
            extension = safeName.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if (!systemConfigRuntimeService.getContractUploadFormats().contains(extension)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "合同文件格式不支持，请上传 " + String.join("、", systemConfigRuntimeService.getContractUploadFormats()) + " 文件");
        }

        try {
            String storedName = UUID.randomUUID().toString().replace("-", "") + "_" + safeName;
            Path dir = Paths.get(System.getProperty("user.dir"), "uploads", "contracts");
            Files.createDirectories(dir);
            Files.write(dir.resolve(storedName), file.getBytes());
            return Map.of(
                    "fileUrl", "/uploads/contracts/" + storedName,
                    "fileName", safeName,
                    "fileSize", file.getSize(),
                    "manualModeEnabled", systemConfigRuntimeService.isAiManualModeEnabled(),
                    "message", systemConfigRuntimeService.isAiManualModeEnabled()
                            ? "当前已开启人工审核模式，合同后续将按人工审核流程继续办理。"
                            : "合同上传成功"
            );
        } catch (IOException e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR.getCode(), "保存合同文件失败");
        }
    }
}
