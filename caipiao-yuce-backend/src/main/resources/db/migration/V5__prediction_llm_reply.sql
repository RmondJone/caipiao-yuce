-- 预测记录新增大模型预测提示词、原始回复与失败原因字段
ALTER TABLE `t_prediction_record`
    ADD COLUMN `llm_prompt` VARCHAR(2000) NULL COMMENT '用户自定义预测提示词' AFTER `llm_reasoning`,
    ADD COLUMN `llm_reply` MEDIUMTEXT NULL COMMENT '大模型原始返回内容' AFTER `llm_prompt`,
    ADD COLUMN `llm_error` VARCHAR(512) NULL COMMENT '大模型未使用或调用解析失败原因' AFTER `llm_reply`;
