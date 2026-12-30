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
@Schema(description = "立即执行预测推送结果响应 DTO")
public class PushExecuteResultDto {

    @Schema(description = "整体是否成功")
    private Boolean success;

    @Schema(description = "执行结果摘要")
    private String message;

    @Schema(description = "执行时间", example = "2026-12-30 09:00:00")
    private String executedAt;

    @Schema(description = "各彩种预测结果列表")
    private List<PushLotteryResultDto> lotteryResults;

    @Schema(description = "各推送渠道执行结果列表")
    private List<PushChannelResultDto> channelResults;
}
