package com.caipiao.domain.dto.push;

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
@Schema(description = "定时预测推送规则 DTO")
public class PushRuleDto {

    @Schema(description = "规则ID")
    private Long id;

    @Schema(description = "规则名称", example = "每日预测推荐")
    private String name;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "推送星期: 1=周一 ... 7=周日", example = "[1,3,5]")
    private List<Integer> weekdays;

    @Schema(description = "推送时间 (HH:mm)", example = "09:00")
    private String pushTime;

    @Schema(description = "参与预测的彩种列表", example = "[\"SSQ\",\"DLT\"]")
    private List<String> lotteryTypes;

    @Schema(description = "是否启用大模型融合分析")
    private Boolean includeLlm;

    @Schema(description = "本地候选注数 (1~10)", example = "5")
    private Integer candidateCount;

    @Schema(description = "LLM 分析最近期数 (默认 200)", example = "200")
    private Integer llmHistoryCount;

    @Schema(description = "推送渠道列表", example = "[\"DINGTALK\",\"FEISHU\"]")
    private List<String> channels;

    @Schema(description = "最近一次推送执行时间", example = "2026-12-30 09:00:00")
    private String lastPushTime;

    @Schema(description = "最近一次推送执行结果摘要")
    private String lastPushResult;
}
