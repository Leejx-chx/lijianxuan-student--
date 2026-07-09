package com.scm.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("system_config")
@EqualsAndHashCode(callSuper = true)
public class SystemConfig extends BaseEntity {

    @TableField("config_key")
    private String configKey;

    @TableField("config_value")
    private String configValue;

    @TableField("value_type")
    private String valueType;

    @TableField("config_group")
    private String configGroup;

    @TableField("config_name")
    private String configName;

    @TableField("description")
    private String description;
}
