package com.scm.system.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scm.audit.entity.OperationLog;
import com.scm.audit.mapper.OperationLogMapper;
import com.scm.common.auth.CurrentUser;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.system.dto.SystemConfigUpdateRequest;
import com.scm.system.dto.SystemConfigView;
import com.scm.system.service.SystemConfigRuntimeService;
import com.scm.system.service.SystemConfigService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SystemConfigServiceImpl implements SystemConfigService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final SystemConfigRuntimeService runtimeService;
    private final OperationLogMapper operationLogMapper;
    private final ObjectMapper objectMapper;

    public SystemConfigServiceImpl(SystemConfigRuntimeService runtimeService,
                                   OperationLogMapper operationLogMapper,
                                   ObjectMapper objectMapper) {
        this.runtimeService = runtimeService;
        this.operationLogMapper = operationLogMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public SystemConfigView getCurrentConfig() {
        return runtimeService.getCurrentConfig();
    }

    @Override
    @Transactional
    public SystemConfigView updateConfig(SystemConfigUpdateRequest request, CurrentUser currentUser) {
        requireAdmin(currentUser);

        SystemConfigView before = runtimeService.getCurrentConfig();
        SystemConfigView after = new SystemConfigView();
        after.setWarningDays(request.getWarningDays());
        after.setQualificationUploadFormats(normalizeFormats(request.getQualificationUploadFormats()));
        after.setContractUploadFormats(normalizeFormats(request.getContractUploadFormats()));
        after.setMaxUploadSizeMb(request.getMaxUploadSizeMb());
        after.setAiManualModeEnabled(Boolean.TRUE.equals(request.getAiManualModeEnabled()));

        if (after.getQualificationUploadFormats().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "资质允许上传格式不能为空");
        }
        if (after.getContractUploadFormats().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "合同允许上传格式不能为空");
        }

        SystemConfigView saved = runtimeService.save(after);
        recordOperationLog(before, saved, currentUser);
        return saved;
    }

    private void requireAdmin(CurrentUser currentUser) {
        if (currentUser == null || !ROLE_ADMIN.equalsIgnoreCase(currentUser.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅系统管理员可维护系统关键配置");
        }
    }

    private List<String> normalizeFormats(List<String> formats) {
        return formats.stream()
                .map(item -> item == null ? "" : item.trim().toLowerCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    private void recordOperationLog(SystemConfigView before, SystemConfigView after, CurrentUser currentUser) {
        LocalDateTime now = LocalDateTime.now();
        OperationLog log = new OperationLog();
        log.setOperatorId(currentUser.getUserId());
        log.setOperatorRole(currentUser.getRole());
        log.setOperationType("SYSTEM_CONFIG_UPDATE");
        log.setBizType("SYSTEM_CONFIG");
        log.setBeforeValue(toJson(before));
        log.setAfterValue(toJson(after));
        log.setOperationResult("SUCCESS");
        log.setOperationTime(now);
        log.setCreatedTime(now);
        log.setTraceId(UUID.randomUUID().toString().replace("-", ""));
        operationLogMapper.insert(log);
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException ex) {
            return String.valueOf(obj);
        }
    }
}
