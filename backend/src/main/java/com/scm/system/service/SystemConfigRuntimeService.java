package com.scm.system.service;

import com.scm.system.dto.SystemConfigView;

import java.util.List;

public interface SystemConfigRuntimeService {

    SystemConfigView getCurrentConfig();

    SystemConfigView save(SystemConfigView config);

    int getWarningDays();

    int getMaxUploadSizeMb();

    long getMaxUploadSizeBytes();

    List<String> getQualificationUploadFormats();

    List<String> getContractUploadFormats();

    boolean isAiManualModeEnabled();
}
