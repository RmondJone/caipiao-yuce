package com.caipiao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("t_user_number")
@Schema(description = "用户常用号码簿实体")
public class UserNumber implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "所属用户ID")
    private Long userId;

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "指定期号 (可空)")
    private String issue;

    @Schema(description = "前区号码")
    private String frontNumbers;

    @Schema(description = "后区号码")
    private String backNumbers;

    @Schema(description = "备注")
    private String note;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    @Schema(description = "最近一次中奖核验的开奖期号")
    private String lastCheckedIssue;

    @Schema(description = "最近一次核验是否中奖: 0-否, 1-是")
    private Integer won;

    @Schema(description = "最近一次核验中奖奖级 (未中奖为空)")
    private String prizeLevel;

    @Schema(description = "中奖通知状态: 0-待通知/通知失败, 1-已通知, 2-无需通知")
    private Integer winNotified;

    @Schema(description = "中奖通知结果摘要")
    private String winNotifyResult;

    @Schema(description = "中奖核验时间")
    private LocalDateTime winCheckedTime;
}
