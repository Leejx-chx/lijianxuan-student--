CREATE TABLE IF NOT EXISTS system_config (
    id BIGINT PRIMARY KEY COMMENT '主键ID',
    config_key VARCHAR(128) NOT NULL COMMENT '配置key',
    config_value VARCHAR(1024) DEFAULT NULL COMMENT '配置值',
    value_type VARCHAR(32) NOT NULL DEFAULT 'STRING' COMMENT '值类型:STRING/NUMBER/BOOLEAN/LIST',
    config_group VARCHAR(64) NOT NULL DEFAULT 'SYSTEM' COMMENT '配置分组',
    config_name VARCHAR(128) NOT NULL COMMENT '配置名称',
    description VARCHAR(255) DEFAULT NULL COMMENT '配置说明',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除:0未删/1已删',
    UNIQUE KEY uk_system_config_key (config_key),
    KEY idx_system_config_group (config_group)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';
