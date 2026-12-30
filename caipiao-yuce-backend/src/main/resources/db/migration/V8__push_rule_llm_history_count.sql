-- 定时推送规则新增 LLM 分析最近期数配置，默认 200 期
ALTER TABLE `t_push_rule`
    ADD COLUMN `llm_history_count` INT NOT NULL DEFAULT 200 COMMENT 'LLM 分析最近期数 (默认 200，过大可信度下降)' AFTER `candidate_count`;
