package com.caipiao.domain.dto.match;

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
@Schema(description = "号码与历史开奖匹配查询响应 DTO")
public class MatchHistoryResponseDto {

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "彩票类型名称")
    private String lotteryTypeName;

    @Schema(description = "匹配号码前区")
    private List<Integer> frontNumbers;

    @Schema(description = "匹配号码后区")
    private List<Integer> backNumbers;

    @Schema(description = "历史开奖总期数")
    private Integer totalDraws;

    @Schema(description = "本次实际参与比对的期数")
    private Integer scopeDraws;

    @Schema(description = "至少命中 1 个号码的期数")
    private Integer anyMatchCount;

    @Schema(description = "满足最小命中过滤条件的期数")
    private Integer matchedCount;

    @Schema(description = "前区最大命中个数")
    private Integer maxFrontMatch;

    @Schema(description = "后区最大命中个数")
    private Integer maxBackMatch;

    @Schema(description = "命中组合分布")
    private List<MatchDistributionItemDto> distribution;

    @Schema(description = "匹配明细记录 (按命中个数降序、期号降序，最多返回 200 条)")
    private List<MatchRecordDto> records;
}
