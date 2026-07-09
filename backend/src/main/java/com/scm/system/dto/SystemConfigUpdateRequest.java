package com.scm.system.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class SystemConfigUpdateRequest {

    @NotNull(message = "预警阈值不能为空")
    @Min(value = 1, message = "预警阈值不能小于1天")
    @Max(value = 365, message = "预警阈值不能大于365天")
    private Integer warningDays;

    @NotEmpty(message = "资质允许上传格式不能为空")
    private List<String> qualificationUploadFormats;

    @NotEmpty(message = "合同允许上传格式不能为空")
    private List<String> contractUploadFormats;

    @NotNull(message = "文件大小限制不能为空")
    @Min(value = 1, message = "文件大小限制不能小于1MB")
    @Max(value = 100, message = "文件大小限制不能大于100MB")
    private Integer maxUploadSizeMb;

    @NotNull(message = "AI降级开关不能为空")
    private Boolean aiManualModeEnabled;
}
