-- 预测记录新增中奖核验与中奖通知字段
ALTER TABLE `t_prediction_record`
    ADD COLUMN `win_checked` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已完成中奖核验: 0-否, 1-是' AFTER `create_time`,
    ADD COLUMN `won` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否中奖: 0-否, 1-是' AFTER `win_checked`,
    ADD COLUMN `prize_level` VARCHAR(32) NULL COMMENT '中奖奖级 (未中奖为空)' AFTER `won`,
    ADD COLUMN `win_notified` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '中奖通知状态: 0-待通知/通知失败, 1-已通知, 2-无需通知' AFTER `prize_level`,
    ADD COLUMN `win_notify_result` VARCHAR(512) NULL COMMENT '中奖通知结果摘要' AFTER `win_notified`,
    ADD COLUMN `win_checked_time` DATETIME NULL COMMENT '中奖核验时间' AFTER `win_notify_result`;
