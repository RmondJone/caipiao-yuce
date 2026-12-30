package com.caipiao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("t_push_rule")
@Schema(description = "定时预测推送规则实体")
public class PushRule implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "规则名称")
    private String name;

    @Schema(description = "是否启用: 0-否, 1-是")
    private Integer enabled;

    @Schema(description = "推送星期 (1-7 逗号分隔，1=周一 ... 7=周日)")
    private String weekdays;

    @Schema(description = "推送时间 (HH:mm)")
    private String pushTime;

    @Schema(description = "预测彩种 (逗号分隔，SSQ/DLT)")
    private String lotteryTypes;

    @Schema(description = "是否启用大模型融合: 0-否, 1-是")
    private Integer includeLlm;

    @Schema(description = "本地候选注数 (1~10)")
    private Integer candidateCount;

    @Schema(description = "LLM 分析最近期数 (默认 200)")
    private Integer llmHistoryCount;

    @Schema(description = "推送渠道 (逗号分隔，DINGTALK/FEISHU)")
    private String channels;

    @Schema(description = "最近一次推送执行时间")
    private LocalDateTime lastPushTime;

    @Schema(description = "最近一次推送执行结果摘要")
    private String lastPushResult;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
