package com.caipiao.domain.dto.lottery;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "单个彩种同步结果 DTO")
public class LotterySyncResultItemDto {

    @Schema(description = "彩票类型", example = "SSQ")
    private String lotteryType;

    @Schema(description = "是否同步成功")
    private Boolean success;

    @Schema(description = "抓取到的期数")
    private Integer fetched;

    @Schema(description = "新增期数")
    private Integer inserted;

    @Schema(description = "更新期数")
    private Integer updated;

    @Schema(description = "扫描页数")
    private Integer pagesScanned;

    @Schema(description = "结果说明或错误信息")
    private String message;
}
