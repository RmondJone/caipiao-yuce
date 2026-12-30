-- 定时预测推送配置种子数据 (钉钉 / 飞书)
INSERT IGNORE INTO `t_system_config` (`config_group`, `config_key`, `config_value`, `is_encrypted`, `description`) VALUES
('PUSH', 'PUSH_ENABLED', 'false', 0, '定时预测推送总开关: true/false'),
('PUSH', 'PUSH_TIME', '09:00', 0, '每日定时预测推送时间 (HH:mm，24小时制)'),
('PUSH', 'PUSH_LOTTERY_TYPES', 'SSQ,DLT', 0, '定时预测推送的彩种列表 (逗号分隔)'),
('PUSH', 'PUSH_INCLUDE_LLM', 'true', 0, '定时预测是否启用大模型融合分析: true/false'),
('PUSH', 'PUSH_CANDIDATE_COUNT', '5', 0, '定时预测本地候选注数 (1~10)'),
('PUSH', 'PUSH_DINGTALK_ENABLED', 'false', 0, '是否启用钉钉机器人推送: true/false'),
('PUSH', 'PUSH_DINGTALK_WEBHOOK', '', 1, '钉钉自定义机器人 Webhook 地址'),
('PUSH', 'PUSH_DINGTALK_SECRET', '', 1, '钉钉机器人加签密钥 (可空)'),
('PUSH', 'PUSH_FEISHU_ENABLED', 'false', 0, '是否启用飞书机器人推送: true/false'),
('PUSH', 'PUSH_FEISHU_WEBHOOK', '', 1, '飞书自定义机器人 Webhook 地址'),
('PUSH', 'PUSH_FEISHU_SECRET', '', 1, '飞书机器人签名校验密钥 (可空)'),
('PUSH', 'PUSH_LAST_TIME', '', 0, '最近一次预测推送执行时间'),
('PUSH', 'PUSH_LAST_RESULT', '', 0, '最近一次预测推送执行结果摘要');
