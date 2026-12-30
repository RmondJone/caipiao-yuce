-- 定时预测推送规则表：支持按周几 + 时间配置多条推送规则
CREATE TABLE IF NOT EXISTS `t_push_rule` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `name` VARCHAR(64) NOT NULL COMMENT '规则名称',
    `enabled` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否启用: 0-否, 1-是',
    `weekdays` VARCHAR(32) NOT NULL COMMENT '推送星期 (1-7 逗号分隔，1=周一 ... 7=周日)',
    `push_time` VARCHAR(8) NOT NULL COMMENT '推送时间 (HH:mm，24小时制)',
    `lottery_types` VARCHAR(64) NOT NULL COMMENT '预测彩种 (逗号分隔，SSQ/DLT)',
    `include_llm` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用大模型融合: 0-否, 1-是',
    `candidate_count` INT NOT NULL DEFAULT 5 COMMENT '本地候选注数 (1~10)',
    `channels` VARCHAR(64) NOT NULL COMMENT '推送渠道 (逗号分隔，DINGTALK/FEISHU)',
    `last_push_time` DATETIME NULL COMMENT '最近一次推送执行时间',
    `last_push_result` VARCHAR(512) NULL COMMENT '最近一次推送执行结果摘要',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY `idx_push_rule_enabled` (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定时预测推送规则表';

-- 将旧的单条推送配置迁移为一条默认规则 (仅在规则表为空时执行)
INSERT INTO `t_push_rule` (`name`, `enabled`, `weekdays`, `push_time`, `lottery_types`, `include_llm`, `candidate_count`, `channels`, `create_time`, `update_time`)
SELECT
    '每日预测推荐',
    CASE WHEN (SELECT `config_value` FROM `t_system_config` WHERE `config_key` = 'PUSH_ENABLED' LIMIT 1) = 'true' THEN 1 ELSE 0 END,
    '1,2,3,4,5,6,7',
    COALESCE(NULLIF((SELECT `config_value` FROM `t_system_config` WHERE `config_key` = 'PUSH_TIME' LIMIT 1), ''), '09:00'),
    COALESCE(NULLIF((SELECT `config_value` FROM `t_system_config` WHERE `config_key` = 'PUSH_LOTTERY_TYPES' LIMIT 1), ''), 'SSQ,DLT'),
    CASE WHEN (SELECT `config_value` FROM `t_system_config` WHERE `config_key` = 'PUSH_INCLUDE_LLM' LIMIT 1) = 'false' THEN 0 ELSE 1 END,
    CAST(COALESCE(NULLIF((SELECT `config_value` FROM `t_system_config` WHERE `config_key` = 'PUSH_CANDIDATE_COUNT' LIMIT 1), ''), '5') AS UNSIGNED),
    COALESCE(NULLIF(CONCAT_WS(',',
        CASE WHEN (SELECT `config_value` FROM `t_system_config` WHERE `config_key` = 'PUSH_DINGTALK_ENABLED' LIMIT 1) = 'true' THEN 'DINGTALK' END,
        CASE WHEN (SELECT `config_value` FROM `t_system_config` WHERE `config_key` = 'PUSH_FEISHU_ENABLED' LIMIT 1) = 'true' THEN 'FEISHU' END
    ), ''), 'DINGTALK,FEISHU'),
    NOW(),
    NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `t_push_rule`);
