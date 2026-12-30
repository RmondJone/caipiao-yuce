package com.caipiao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_lottery_draw")
@Schema(description = "彩票开奖记录实体")
public class LotteryDraw implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "彩票类型: SSQ-双色球, DLT-大乐透")
    private String lotteryType;

    @Schema(description = "开奖期号 (7位)")
    private String issue;

    @Schema(description = "开奖日期")
    private LocalDate drawDate;

    @Schema(description = "前区号码 (逗号分隔升序)")
    private String frontNumbers;

    @Schema(description = "后区号码 (逗号分隔升序)")
    private String backNumbers;

    @Schema(description = "本期销售额")
    private String sales;

    @Schema(description = "奖池滚存")
    private String poolMoney;

    @Schema(description = "奖级明细 JSON")
    private String prizeDetail;

    @Schema(description = "数据来源")
    private String source;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
