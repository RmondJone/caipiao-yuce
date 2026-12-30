package com.caipiao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("t_prediction_record")
@Schema(description = "号码预测记录实体")
public class PredictionRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "操作用户ID")
    private Long userId;

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "预测目标期号")
    private String targetIssue;

    @Schema(description = "推荐前区号码")
    private String frontNumbers;

    @Schema(description = "推荐后区号码")
    private String backNumbers;

    @Schema(description = "备选号码组合 JSON")
    private String alternativesJson;

    @Schema(description = "本地算法候选 JSON")
    private String localCandidatesJson;

    @Schema(description = "是否使用大模型: 0-否, 1-是")
    private Integer llmUsed;

    @Schema(description = "大模型厂商")
    private String llmProvider;

    @Schema(description = "大模型名称")
    private String llmModel;

    @Schema(description = "大模型置信度 0-100")
    private Integer llmConfidence;

    @Schema(description = "大模型分析理由")
    private String llmReasoning;

    @Schema(description = "用户自定义预测提示词")
    private String llmPrompt;

    @Schema(description = "大模型原始返回内容")
    private String llmReply;

    @Schema(description = "实际发送给大模型的完整提示词")
    private String llmRequestPrompt;

    @Schema(description = "大模型未使用或调用解析失败原因")
    private String llmError;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "是否已完成中奖核验: 0-否, 1-是")
    private Integer winChecked;

    @Schema(description = "是否中奖: 0-否, 1-是")
    private Integer won;

    @Schema(description = "中奖奖级 (未中奖为空)")
    private String prizeLevel;

    @Schema(description = "中奖通知状态: 0-待通知/通知失败, 1-已通知, 2-无需通知")
    private Integer winNotified;

    @Schema(description = "中奖通知结果摘要")
    private String winNotifyResult;

    @Schema(description = "中奖核验时间")
    private LocalDateTime winCheckedTime;
}
