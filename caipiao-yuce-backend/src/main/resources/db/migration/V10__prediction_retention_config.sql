-- 预测历史记录保留天数配置 (0 表示不自动清理)
INSERT IGNORE INTO `t_system_config` (`config_group`, `config_key`, `config_value`, `is_encrypted`, `description`) VALUES
('PREDICTION', 'PREDICTION_RETENTION_DAYS', '90', 0, '预测历史记录保留天数 (默认 90 天，0 表示不自动清理)');

-- 为按创建时间清理历史记录补充索引
ALTER TABLE `t_prediction_record`
    ADD KEY `idx_prediction_create_time` (`create_time`);
