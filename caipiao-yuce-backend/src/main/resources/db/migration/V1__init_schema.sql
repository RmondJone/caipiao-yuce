-- 彩预测系统初始化表结构
CREATE TABLE IF NOT EXISTS `t_sys_user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `username` VARCHAR(64) NOT NULL UNIQUE COMMENT '管理员用户名',
    `password_hash` VARCHAR(255) NOT NULL COMMENT 'BCrypt 密码哈希',
    `totp_secret` VARCHAR(255) NULL COMMENT '2FA TOTP 密钥 (AES-256-GCM 加密)',
    `totp_enabled` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否启用 2FA: 0-未启用, 1-已启用',
    `token_version` INT NOT NULL DEFAULT 1 COMMENT '令牌版本号 (改密或全局登出时递增)',
    `last_login_time` DATETIME NULL COMMENT '最后登录时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统管理员用户与2FA认证表';

CREATE TABLE IF NOT EXISTS `t_system_config` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `config_group` VARCHAR(64) NOT NULL COMMENT '配置分组: LLM, LOTTERY',
    `config_key` VARCHAR(128) NOT NULL UNIQUE COMMENT '配置项键名',
    `config_value` TEXT NOT NULL COMMENT '配置项值 (敏感信息采用 AES-256 加密)',
    `is_encrypted` TINYINT(1) DEFAULT 0 COMMENT '是否加密: 0-明文, 1-密文',
    `description` VARCHAR(255) COMMENT '配置项说明',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统运行时动态配置表';

CREATE TABLE IF NOT EXISTS `t_lottery_draw` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `lottery_type` VARCHAR(16) NOT NULL COMMENT '彩票类型: SSQ-双色球, DLT-大乐透',
    `issue` VARCHAR(16) NOT NULL COMMENT '开奖期号 (7位，如 2026150)',
    `draw_date` DATE NULL COMMENT '开奖日期',
    `front_numbers` VARCHAR(64) NOT NULL COMMENT '前区号码 (SSQ红球6个 / DLT前区5个，逗号分隔升序)',
    `back_numbers` VARCHAR(32) NOT NULL COMMENT '后区号码 (SSQ蓝球1个 / DLT后区2个，逗号分隔升序)',
    `sales` VARCHAR(32) NULL COMMENT '本期销售额',
    `pool_money` VARCHAR(32) NULL COMMENT '奖池滚存',
    `prize_detail` TEXT NULL COMMENT '奖级明细 JSON',
    `source` VARCHAR(32) NULL COMMENT '数据来源',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_lottery_issue` (`lottery_type`, `issue`),
    KEY `idx_lottery_type_date` (`lottery_type`, `draw_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='彩票开奖记录表';

CREATE TABLE IF NOT EXISTS `t_prediction_record` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '操作用户ID',
    `lottery_type` VARCHAR(16) NOT NULL COMMENT '彩票类型',
    `target_issue` VARCHAR(16) NULL COMMENT '预测目标期号',
    `front_numbers` VARCHAR(64) NOT NULL COMMENT '推荐前区号码',
    `back_numbers` VARCHAR(32) NOT NULL COMMENT '推荐后区号码',
    `alternatives_json` TEXT NULL COMMENT '备选号码组合 JSON',
    `local_candidates_json` TEXT NULL COMMENT '本地算法候选 JSON',
    `llm_used` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否使用大模型: 0-否, 1-是',
    `llm_provider` VARCHAR(32) NULL COMMENT '大模型厂商',
    `llm_model` VARCHAR(128) NULL COMMENT '大模型名称',
    `llm_confidence` INT NULL COMMENT '大模型置信度 0-100',
    `llm_reasoning` TEXT NULL COMMENT '大模型分析理由',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY `idx_prediction_user_time` (`user_id`, `create_time`),
    KEY `idx_prediction_type` (`lottery_type`, `target_issue`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='号码预测记录表';

CREATE TABLE IF NOT EXISTS `t_user_number` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '所属用户ID',
    `lottery_type` VARCHAR(16) NOT NULL COMMENT '彩票类型',
    `issue` VARCHAR(16) NULL COMMENT '指定期号 (可空)',
    `front_numbers` VARCHAR(64) NOT NULL COMMENT '前区号码',
    `back_numbers` VARCHAR(32) NOT NULL COMMENT '后区号码',
    `note` VARCHAR(255) NULL COMMENT '备注',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY `idx_user_number_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户常用号码簿';

-- LLM 动态配置种子数据
INSERT IGNORE INTO `t_system_config` (`config_group`, `config_key`, `config_value`, `is_encrypted`, `description`) VALUES
('LLM', 'LLM_ENABLED', 'false', 0, '是否启用大模型融合预测: true/false'),
('LLM', 'LLM_PROVIDER', 'DEEPSEEK', 0, '当前启用的大模型厂商标识'),
('LLM', 'DEEPSEEK_API_KEY', '', 1, 'DeepSeek API Key'),
('LLM', 'DEEPSEEK_BASE_URL', 'https://api.deepseek.com/v1', 0, 'DeepSeek API 基础地址'),
('LLM', 'DEEPSEEK_MODEL_NAME', 'deepseek-chat', 0, 'DeepSeek 选用模型'),
('LLM', 'OPENAI_API_KEY', '', 1, 'OpenAI API Key'),
('LLM', 'OPENAI_BASE_URL', 'https://api.openai.com/v1', 0, 'OpenAI API 基础地址'),
('LLM', 'OPENAI_MODEL_NAME', 'gpt-4o', 0, 'OpenAI 选用模型'),
('LLM', 'CLAUDE_API_KEY', '', 1, 'Claude API Key'),
('LLM', 'CLAUDE_BASE_URL', 'https://api.anthropic.com', 0, 'Claude API 基础地址'),
('LLM', 'CLAUDE_MODEL_NAME', 'claude-3-5-sonnet-20241022', 0, 'Claude 选用模型'),
('LLM', 'GLM_API_KEY', '', 1, '智谱 GLM API Key'),
('LLM', 'GLM_BASE_URL', 'https://open.bigmodel.cn/api/anthropic', 0, 'GLM API 基础地址'),
('LLM', 'GLM_MODEL_NAME', 'glm-5.3', 0, 'GLM 选用模型'),
('LLM', 'MINIMAX_API_KEY', '', 1, 'MiniMax API Key'),
('LLM', 'MINIMAX_BASE_URL', 'https://api.minimax.cn/anthropic', 0, 'MiniMax API 基础地址'),
('LLM', 'MINIMAX_MODEL_NAME', 'MiniMax-M3', 0, 'MiniMax 选用模型'),
('LLM', 'KIMI_API_KEY', '', 1, 'Kimi API Key'),
('LLM', 'KIMI_BASE_URL', 'https://api.moonshot.cn/v1', 0, 'Kimi API 基础地址'),
('LLM', 'KIMI_MODEL_NAME', 'kimi-k3.1-pro', 0, 'Kimi 选用模型'),
('LLM', 'GEMINI_API_KEY', '', 1, 'Google Gemini API Key'),
('LLM', 'GEMINI_BASE_URL', 'https://generativelanguage.googleapis.com', 0, 'Gemini API 基础地址'),
('LLM', 'GEMINI_MODEL_NAME', 'gemini-1.5-pro', 0, 'Gemini 选用模型'),
('LOTTERY', 'LOTTERY_SYNC_MAX_PAGES', '5', 0, '单次手动同步最多抓取的页数 (每页100期)');
