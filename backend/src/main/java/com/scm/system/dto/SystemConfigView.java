package com.scm.system.dto;

import lombok.Data;

import java.util.List;

@Data
public class SystemConfigView {

    private Integer warningDays;

    private List<String> qualificationUploadFormats;

    private List<String> contractUploadFormats;

    private Integer maxUploadSizeMb;

    private Boolean aiManualModeEnabled;
}
