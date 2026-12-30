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
@Schema(description = "开奖记录分页响应 DTO")
public class LotteryDrawPageResponseDto {

    @Schema(description = "总记录数")
    private Long total;

    @Schema(description = "当前页码")
    private Long page;

    @Schema(description = "每页条数")
    private Long size;

    @Schema(description = "总页数")
    private Long pages;

    @Schema(description = "开奖记录列表")
    private List<LotteryDrawResponseDto> list;
}
