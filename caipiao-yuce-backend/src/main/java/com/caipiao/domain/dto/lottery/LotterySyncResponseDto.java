package com.caipiao.domain.dto.lottery;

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
@Schema(description = "开奖数据同步总响应 DTO")
public class LotterySyncResponseDto {

    @Schema(description = "各彩种同步结果")
    private List<LotterySyncResultItemDto> results;
}
