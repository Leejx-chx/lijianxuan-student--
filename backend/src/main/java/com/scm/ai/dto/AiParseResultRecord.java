package com.scm.ai.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * AI 解析结果实体。
 */
@Data
@TableName("ai_parse_result")
@EqualsAndHashCode(callSuper = true)
public class AiParseResultRecord extends BaseEntity {

    @TableField("biz_type")
    private String bizType;

    @TableField("biz_id")
    private Long bizId;

    @TableField("source_file_id")
    private Long sourceFileId;

    @TableField("engine_type")
    private String engineType;

    @TableField("parsed_result")
    private String parsedResult;

    private BigDecimal confidence;

    @TableField("parse_status")
    private String parseStatus;
}
