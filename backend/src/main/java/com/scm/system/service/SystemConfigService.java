package com.scm.system.service;

import com.scm.common.auth.CurrentUser;
import com.scm.system.dto.SystemConfigUpdateRequest;
import com.scm.system.dto.SystemConfigView;

public interface SystemConfigService {

    SystemConfigView getCurrentConfig();

    SystemConfigView updateConfig(SystemConfigUpdateRequest request, CurrentUser currentUser);
}
