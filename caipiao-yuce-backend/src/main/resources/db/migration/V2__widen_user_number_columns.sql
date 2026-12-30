-- 兼容复式投注号码，拓宽号码簿号码字段长度
ALTER TABLE `t_user_number`
    MODIFY COLUMN `front_numbers` VARCHAR(255) NOT NULL COMMENT '前区号码',
    MODIFY COLUMN `back_numbers` VARCHAR(128) NOT NULL COMMENT '后区号码';
