-- 新增可配置的大模型思考强度项，默认 low
INSERT IGNORE INTO `t_system_config` (`config_group`, `config_key`, `config_value`, `is_encrypted`, `description`) VALUES
('LLM', 'LLM_THINKING_EFFORT', 'low', 0, '大模型思考强度: low / medium / high (默认 low，对 MiniMax 等支持自适应思考的模型生效)');
