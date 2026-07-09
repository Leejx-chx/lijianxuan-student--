package com.scm.ai.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * AI 任务记录实体。
 */
@Data
@TableName("ai_task")
@EqualsAndHashCode(callSuper = true)
public class AiTaskRecord extends BaseEntity {

    @TableField("task_type")
    private String taskType;

    @TableField("biz_type")
    private String bizType;

    @TableField("biz_id")
    private Long bizId;

    @TableField("task_status")
    private String taskStatus;

    @TableField("retry_count")
    private Integer retryCount;

    @TableField("start_time")
    private LocalDateTime startTime;

    @TableField("end_time")
    private LocalDateTime endTime;

    @TableField("error_message")
    private String errorMessage;
}
