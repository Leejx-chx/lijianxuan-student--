package com.scm.supplier.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.audit.entity.OperationLog;
import com.scm.audit.mapper.OperationLogMapper;
import com.scm.auth.entity.SysUser;
import com.scm.auth.mapper.SysUserMapper;
import com.scm.auth.service.AuthSessionService;
import com.scm.common.auth.CurrentUser;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.SupplierCreateRequest;
import com.scm.supplier.dto.SupplierUpdateRequest;
import com.scm.supplier.entity.Supplier;
import com.scm.supplier.mapper.SupplierMapper;
import com.scm.supplier.service.SupplierService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 供应商服务实现。
 */
@Service
public class SupplierServiceImpl extends ServiceImpl<SupplierMapper, Supplier> implements SupplierService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_FROZEN = "FROZEN";

    private final SysUserMapper sysUserMapper;
    private final OperationLogMapper operationLogMapper;
    private final AuthSessionService authSessionService;

    public SupplierServiceImpl(SysUserMapper sysUserMapper,
                               OperationLogMapper operationLogMapper,
                               AuthSessionService authSessionService) {
        this.sysUserMapper = sysUserMapper;
        this.operationLogMapper = operationLogMapper;
        this.authSessionService = authSessionService;
    }

    @Override
    public Supplier createSupplier(SupplierCreateRequest request) {
        boolean existed = lambdaQuery().eq(Supplier::getCreditCode, request.getCreditCode()).count() > 0;
        if (existed) {
            throw new BusinessException(ResultCode.SUPPLIER_ALREADY_EXISTS);
        }

        Supplier entity = new Supplier();
        entity.setSupplierCode(request.getSupplierCode());
        entity.setSupplierName(request.getSupplierName());
        entity.setCreditCode(request.getCreditCode());
        entity.setContactPerson(request.getContactPerson());
        entity.setContactPhone(request.getContactPhone());
        entity.setContactEmail(request.getContactEmail());
        entity.setMainProducts(request.getMainProducts());
        entity.setSupplierStatus("PENDING");
        entity.setRiskLevel("LOW");
        entity.setRiskScore(BigDecimal.ZERO);
        save(entity);
        return entity;
    }

    @Override
    public Supplier updateSupplier(Long id, SupplierUpdateRequest request) {
        Supplier entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }

        boolean creditCodeExisted = lambdaQuery()
                .eq(Supplier::getCreditCode, request.getCreditCode())
                .ne(Supplier::getId, id)
                .count() > 0;
        if (creditCodeExisted) {
            throw new BusinessException(ResultCode.SUPPLIER_ALREADY_EXISTS);
        }

        boolean supplierCodeExisted = lambdaQuery()
                .eq(Supplier::getSupplierCode, request.getSupplierCode())
                .ne(Supplier::getId, id)
                .count() > 0;
        if (supplierCodeExisted) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该供应商编号已存在");
        }

        entity.setSupplierCode(request.getSupplierCode());
        entity.setSupplierName(request.getSupplierName());
        entity.setCreditCode(request.getCreditCode());
        entity.setContactPerson(request.getContactPerson());
        entity.setContactPhone(request.getContactPhone());
        entity.setContactEmail(request.getContactEmail());
        entity.setMainProducts(request.getMainProducts());
        entity.setSupplierStatus(request.getSupplierStatus());
        entity.setRiskLevel(request.getRiskLevel());
        entity.setRiskScore(request.getRiskScore() == null ? BigDecimal.ZERO : request.getRiskScore());
        updateById(entity);
        return entity;
    }

    @Override
    public Supplier updateSupplierStatus(Long id, String supplierStatus) {
        Supplier entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (!StringUtils.hasText(supplierStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请提供要设置的账号状态");
        }
        String normalized = supplierStatus.trim().toUpperCase();
        if (!"ACTIVE".equals(normalized) && !"FROZEN".equals(normalized)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "账号状态只能为启用(ACTIVE)或冻结(FROZEN)");
        }
        entity.setSupplierStatus(normalized);
        updateById(entity);
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Supplier updateSupplierStatus(Long id, String supplierStatus, CurrentUser operator) {
        Supplier entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        String normalized = normalizeAccountStatus(supplierStatus);
        String accountStatus = toAccountStatus(normalized);
        String beforeSupplierStatus = entity.getSupplierStatus();
        List<SysUser> linkedUsers = sysUserMapper.selectList(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getSupplierId, id));
        String beforeUserStatus = userStatusSnapshot(linkedUsers, false, accountStatus);

        entity.setSupplierStatus(normalized);
        updateById(entity);

        sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getSupplierId, id)
                .set(SysUser::getAccountStatus, accountStatus));
        if (STATUS_FROZEN.equals(accountStatus)) {
            authSessionService.revokeBySupplierId(id);
        }

        writeStatusAuditLog(id, beforeSupplierStatus, normalized, beforeUserStatus,
                userStatusSnapshot(linkedUsers, true, accountStatus), operator);
        return entity;
    }

    private String normalizeAccountStatus(String supplierStatus) {
        if (!StringUtils.hasText(supplierStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "Supplier account status is required");
        }
        String normalized = supplierStatus.trim().toUpperCase();
        if (!STATUS_ACTIVE.equals(normalized) && !STATUS_FROZEN.equals(normalized)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "Supplier account status must be ACTIVE or FROZEN");
        }
        return normalized;
    }

    private String toAccountStatus(String supplierStatus) {
        return STATUS_FROZEN.equals(supplierStatus) ? STATUS_FROZEN : STATUS_ACTIVE;
    }

    private String userStatusSnapshot(List<SysUser> users, boolean useNextStatus, String nextStatus) {
        if (users == null || users.isEmpty()) {
            return "[]";
        }
        return users.stream()
                .map(user -> user.getUsername() + ":" + (useNextStatus ? nextStatus : user.getAccountStatus()))
                .collect(Collectors.joining(",", "[", "]"));
    }

    private void writeStatusAuditLog(Long supplierId,
                                     String beforeSupplierStatus,
                                     String afterSupplierStatus,
                                     String beforeUserStatus,
                                     String afterUserStatus,
                                     CurrentUser operator) {
        LocalDateTime now = LocalDateTime.now();
        OperationLog log = new OperationLog();
        log.setOperatorId(operator == null ? null : operator.getUserId());
        log.setOperatorRole(operator == null ? null : operator.getRole());
        log.setOperationType("SUPPLIER_ACCOUNT_STATUS_CHANGE");
        log.setBizType("SUPPLIER");
        log.setBizId(supplierId);
        log.setBeforeValue("supplierStatus=" + beforeSupplierStatus + ";accountStatus=" + beforeUserStatus);
        log.setAfterValue("supplierStatus=" + afterSupplierStatus + ";accountStatus=" + afterUserStatus);
        log.setOperationResult("SUCCESS");
        log.setOperationTime(now);
        log.setTraceId("SUPPLIER_STATUS_" + supplierId + "_" + System.currentTimeMillis());
        log.setCreatedTime(now);
        operationLogMapper.insert(log);
    }

    @Override
    public boolean deleteSupplier(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return removeById(id);
    }

    @Override
    public IPage<Supplier> pageSuppliers(long current,
                                         long size,
                                         String keyword,
                                         String riskLevel,
                                         String qualificationStatus,
                                         String supplierStatus) {
        Page<Supplier> page = new Page<>(current, size);
        return page(page, Wrappers.<Supplier>lambdaQuery()
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(Supplier::getSupplierName, keyword)
                        .or()
                        .like(Supplier::getSupplierCode, keyword)
                        .or()
                        .like(Supplier::getCreditCode, keyword))
                .eq(StringUtils.hasText(riskLevel), Supplier::getRiskLevel, normalizeEnum(riskLevel))
                .eq(StringUtils.hasText(qualificationStatus), Supplier::getQualificationStatus, normalizeEnum(qualificationStatus))
                .eq(StringUtils.hasText(supplierStatus), Supplier::getSupplierStatus, normalizeEnum(supplierStatus))
                .orderByDesc(Supplier::getId));
    }

    private String normalizeEnum(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }
}
