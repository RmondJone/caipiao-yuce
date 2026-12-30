-- 预测记录新增大模型请求提示词字段，用于在历史详情中查看实际发送给大模型的内容
ALTER TABLE `t_prediction_record`
    ADD COLUMN `llm_request_prompt` LONGTEXT NULL COMMENT '实际发送给大模型的完整提示词 (system + user)' AFTER `llm_reply`;
