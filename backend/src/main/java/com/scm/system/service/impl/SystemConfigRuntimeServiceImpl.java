package com.scm.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scm.system.dto.SystemConfigView;
import com.scm.system.entity.SystemConfig;
import com.scm.system.mapper.SystemConfigMapper;
import com.scm.system.service.SystemConfigRuntimeService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SystemConfigRuntimeServiceImpl implements SystemConfigRuntimeService {

    public static final String KEY_WARNING_DAYS = "warning_days";
    public static final String KEY_QUALIFICATION_UPLOAD_FORMATS = "qualification_upload_formats";
    public static final String KEY_CONTRACT_UPLOAD_FORMATS = "contract_upload_formats";
    public static final String KEY_MAX_UPLOAD_SIZE_MB = "max_upload_size_mb";
    public static final String KEY_AI_MANUAL_MODE_ENABLED = "ai_manual_mode_enabled";

    private static final String GROUP_SYSTEM = "SYSTEM";
    private static final String TYPE_NUMBER = "NUMBER";
    private static final String TYPE_LIST = "LIST";
    private static final String TYPE_BOOLEAN = "BOOLEAN";

    private static final int DEFAULT_WARNING_DAYS = 30;
    private static final int DEFAULT_MAX_UPLOAD_SIZE_MB = 10;
    private static final List<String> DEFAULT_QUALIFICATION_UPLOAD_FORMATS = List.of("jpg", "jpeg", "png", "pdf");
    private static final List<String> DEFAULT_CONTRACT_UPLOAD_FORMATS = List.of("pdf", "doc", "docx");

    private final SystemConfigMapper systemConfigMapper;

    public SystemConfigRuntimeServiceImpl(SystemConfigMapper systemConfigMapper) {
        this.systemConfigMapper = systemConfigMapper;
    }

    @Override
    @Cacheable(cacheNames = "systemConfig", key = "'current'")
    public synchronized SystemConfigView getCurrentConfig() {
        ensureDefaults();
        return buildView(loadConfigMap());
    }

    @Override
    @CacheEvict(cacheNames = "systemConfig", key = "'current'")
    public synchronized SystemConfigView save(SystemConfigView config) {
        SystemConfigView normalized = normalize(config);
        Map<String, SystemConfig> map = loadConfigMap();
        upsert(map, KEY_WARNING_DAYS, String.valueOf(normalized.getWarningDays()), TYPE_NUMBER, "预警阈值", "资质到期预警提前天数");
        upsert(map, KEY_QUALIFICATION_UPLOAD_FORMATS, String.join(",", normalized.getQualificationUploadFormats()), TYPE_LIST, "资质允许上传格式", "资质文件上传格式白名单");
        upsert(map, KEY_CONTRACT_UPLOAD_FORMATS, String.join(",", normalized.getContractUploadFormats()), TYPE_LIST, "合同允许上传格式", "合同文件上传格式白名单");
        upsert(map, KEY_MAX_UPLOAD_SIZE_MB, String.valueOf(normalized.getMaxUploadSizeMb()), TYPE_NUMBER, "文件大小限制", "单文件上传大小限制（MB）");
        upsert(map, KEY_AI_MANUAL_MODE_ENABLED, String.valueOf(Boolean.TRUE.equals(normalized.getAiManualModeEnabled())), TYPE_BOOLEAN, "AI降级开关", "AI不可用时是否强制切换人工审核");
        return buildView(loadConfigMap());
    }

    @Override
    public int getWarningDays() {
        return getCurrentConfig().getWarningDays();
    }

    @Override
    public int getMaxUploadSizeMb() {
        return getCurrentConfig().getMaxUploadSizeMb();
    }

    @Override
    public long getMaxUploadSizeBytes() {
        return getMaxUploadSizeMb() * 1024L * 1024L;
    }

    @Override
    public List<String> getQualificationUploadFormats() {
        return getCurrentConfig().getQualificationUploadFormats();
    }

    @Override
    public List<String> getContractUploadFormats() {
        return getCurrentConfig().getContractUploadFormats();
    }

    @Override
    public boolean isAiManualModeEnabled() {
        return Boolean.TRUE.equals(getCurrentConfig().getAiManualModeEnabled());
    }

    private void ensureDefaults() {
        Map<String, SystemConfig> map = loadConfigMap();
        upsertIfMissing(map, KEY_WARNING_DAYS, String.valueOf(DEFAULT_WARNING_DAYS), TYPE_NUMBER, "预警阈值", "资质到期预警提前天数");
        upsertIfMissing(map, KEY_QUALIFICATION_UPLOAD_FORMATS, String.join(",", DEFAULT_QUALIFICATION_UPLOAD_FORMATS), TYPE_LIST, "资质允许上传格式", "资质文件上传格式白名单");
        upsertIfMissing(map, KEY_CONTRACT_UPLOAD_FORMATS, String.join(",", DEFAULT_CONTRACT_UPLOAD_FORMATS), TYPE_LIST, "合同允许上传格式", "合同文件上传格式白名单");
        upsertIfMissing(map, KEY_MAX_UPLOAD_SIZE_MB, String.valueOf(DEFAULT_MAX_UPLOAD_SIZE_MB), TYPE_NUMBER, "文件大小限制", "单文件上传大小限制（MB）");
        upsertIfMissing(map, KEY_AI_MANUAL_MODE_ENABLED, "false", TYPE_BOOLEAN, "AI降级开关", "AI不可用时是否强制切换人工审核");
    }

    private SystemConfigView buildView(Map<String, SystemConfig> map) {
        SystemConfigView view = new SystemConfigView();
        view.setWarningDays(parseInt(readValue(map, KEY_WARNING_DAYS), DEFAULT_WARNING_DAYS));
        view.setQualificationUploadFormats(parseFormats(readValue(map, KEY_QUALIFICATION_UPLOAD_FORMATS), DEFAULT_QUALIFICATION_UPLOAD_FORMATS));
        view.setContractUploadFormats(parseFormats(readValue(map, KEY_CONTRACT_UPLOAD_FORMATS), DEFAULT_CONTRACT_UPLOAD_FORMATS));
        view.setMaxUploadSizeMb(parseInt(readValue(map, KEY_MAX_UPLOAD_SIZE_MB), DEFAULT_MAX_UPLOAD_SIZE_MB));
        view.setAiManualModeEnabled(Boolean.parseBoolean(readValue(map, KEY_AI_MANUAL_MODE_ENABLED)));
        return normalize(view);
    }

    private SystemConfigView normalize(SystemConfigView source) {
        SystemConfigView target = source == null ? new SystemConfigView() : source;

        if (target.getWarningDays() == null || target.getWarningDays() < 1) {
            target.setWarningDays(DEFAULT_WARNING_DAYS);
        }
        if (target.getMaxUploadSizeMb() == null || target.getMaxUploadSizeMb() < 1) {
            target.setMaxUploadSizeMb(DEFAULT_MAX_UPLOAD_SIZE_MB);
        }
        if (target.getQualificationUploadFormats() == null || target.getQualificationUploadFormats().isEmpty()) {
            target.setQualificationUploadFormats(DEFAULT_QUALIFICATION_UPLOAD_FORMATS);
        } else {
            target.setQualificationUploadFormats(normalizeFormats(target.getQualificationUploadFormats()));
        }
        if (target.getContractUploadFormats() == null || target.getContractUploadFormats().isEmpty()) {
            target.setContractUploadFormats(DEFAULT_CONTRACT_UPLOAD_FORMATS);
        } else {
            target.setContractUploadFormats(normalizeFormats(target.getContractUploadFormats()));
        }
        if (target.getAiManualModeEnabled() == null) {
            target.setAiManualModeEnabled(Boolean.FALSE);
        }
        return target;
    }

    private Map<String, SystemConfig> loadConfigMap() {
        return systemConfigMapper.selectList(Wrappers.<SystemConfig>lambdaQuery())
                .stream()
                .collect(Collectors.toMap(SystemConfig::getConfigKey, item -> item, (left, right) -> right, LinkedHashMap::new));
    }

    private void upsertIfMissing(Map<String, SystemConfig> map,
                                 String key,
                                 String value,
                                 String type,
                                 String name,
                                 String description) {
        if (!map.containsKey(key)) {
            upsert(map, key, value, type, name, description);
        }
    }

    private void upsert(Map<String, SystemConfig> map,
                        String key,
                        String value,
                        String type,
                        String name,
                        String description) {
        SystemConfig entity = map.get(key);
        if (entity == null) {
            entity = new SystemConfig();
            entity.setConfigKey(key);
            entity.setConfigValue(value);
            entity.setValueType(type);
            entity.setConfigGroup(GROUP_SYSTEM);
            entity.setConfigName(name);
            entity.setDescription(description);
            systemConfigMapper.insert(entity);
            map.put(key, entity);
            return;
        }
        entity.setConfigValue(value);
        entity.setValueType(type);
        entity.setConfigGroup(GROUP_SYSTEM);
        entity.setConfigName(name);
        entity.setDescription(description);
        systemConfigMapper.updateById(entity);
    }

    private String readValue(Map<String, SystemConfig> map, String key) {
        SystemConfig item = map.get(key);
        return item == null ? null : item.getConfigValue();
    }

    private int parseInt(String value, int defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private List<String> parseFormats(String value, List<String> defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        List<String> parsed = Arrays.stream(value.split(","))
                .map(item -> item.trim().toLowerCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        return parsed.isEmpty() ? defaultValue : parsed;
    }

    private List<String> normalizeFormats(List<String> formats) {
        return formats.stream()
                .map(item -> item == null ? "" : item.trim().toLowerCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }
}
