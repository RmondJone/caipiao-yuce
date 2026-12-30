package com.caipiao.domain.dto.push;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "保存定时预测推送规则入参 DTO (id 为空则新增，否则编辑)")
public class SavePushRuleParamDto {

    @Schema(description = "规则ID (为空则新增，否则编辑)", example = "1")
    private Long id;

    @NotBlank(message = "规则名称不能为空")
    @Schema(description = "规则名称", example = "每周一三五预测")
    private String name;

    @Schema(description = "是否启用", example = "true")
    private Boolean enabled = true;

    @NotEmpty(message = "请至少选择一天推送")
    @Schema(description = "推送星期: 1=周一 ... 7=周日", example = "[1,3,5]")
    private List<Integer> weekdays;

    @NotBlank(message = "推送时间不能为空")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "推送时间格式需为 HH:mm，例如 09:00")
    @Schema(description = "推送时间 (HH:mm，24小时制)", example = "09:00")
    private String pushTime;

    @NotEmpty(message = "请至少选择一个预测彩种")
    @Schema(description = "参与预测的彩种列表: SSQ / DLT", example = "[\"SSQ\",\"DLT\"]")
    private List<String> lotteryTypes;

    @Schema(description = "是否启用大模型融合分析", example = "true")
    private Boolean includeLlm = true;

    @Min(value = 1, message = "本地候选注数最少为 1")
    @Max(value = 10, message = "本地候选注数最多为 10")
    @Schema(description = "本地候选注数 (1~10)", example = "5")
    private Integer candidateCount = 5;

    @Min(value = 1, message = "LLM 分析期数最少为 1")
    @Max(value = 5000, message = "LLM 分析期数最多为 5000")
    @Schema(description = "LLM 分析最近期数 (默认 200，超过 200 时分析准确度与可信度会降低)", example = "200")
    private Integer llmHistoryCount = 200;

    @NotEmpty(message = "请至少选择一个推送渠道")
    @Schema(description = "推送渠道列表: DINGTALK / FEISHU", example = "[\"DINGTALK\"]")
    private List<String> channels;
}
