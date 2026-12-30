package com.caipiao.domain.dto.prediction;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "预测历史记录 DTO")
public class PredictionRecordResponseDto {

    @Schema(description = "记录ID")
    private Long id;

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "彩票类型名称")
    private String lotteryTypeName;

    @Schema(description = "预测目标期号")
    private String targetIssue;

    @Schema(description = "推荐前区号码")
    private List<Integer> frontNumbers;

    @Schema(description = "推荐后区号码")
    private List<Integer> backNumbers;

    @Schema(description = "是否使用 LLM")
    private Boolean llmUsed;

    @Schema(description = "大模型厂商")
    private String llmProvider;

    @Schema(description = "大模型名称")
    private String llmModel;

    @Schema(description = "大模型置信度")
    private Integer llmConfidence;

    @Schema(description = "大模型理由")
    private String llmReasoning;

    @Schema(description = "用户自定义预测提示词")
    private String llmPrompt;

    @Schema(description = "大模型原始返回内容")
    private String llmReply;

    @Schema(description = "实际发送给大模型的完整提示词 (仅在历史详情接口返回)")
    private String llmRequestPrompt;

    @Schema(description = "大模型备选组合")
    private List<NumberCombinationDto> llmAlternatives;

    @Schema(description = "大模型未使用或调用解析失败原因")
    private String llmError;

    @Schema(description = "本地候选列表")
    private List<PredictionCandidateDto> localCandidates;

    @Schema(description = "目标期号是否已开奖")
    private Boolean drawn;

    @Schema(description = "是否中奖（未开奖时为 false）")
    private Boolean won;

    @Schema(description = "中奖奖级", example = "三等奖")
    private String prizeLevel;

    @Schema(description = "中奖规则说明")
    private String prizeRule;

    @Schema(description = "开奖日期")
    private String drawDate;

    @Schema(description = "开奖号码前区")
    private List<Integer> drawFrontNumbers;

    @Schema(description = "开奖号码后区")
    private List<Integer> drawBackNumbers;

    @Schema(description = "命中前区号码")
    private List<Integer> matchedFrontNumbers;

    @Schema(description = "命中后区号码")
    private List<Integer> matchedBackNumbers;

    @Schema(description = "前区命中个数")
    private Integer matchedFrontCount;

    @Schema(description = "后区命中个数")
    private Integer matchedBackCount;

    @Schema(description = "创建时间")
    private String createTime;
}
