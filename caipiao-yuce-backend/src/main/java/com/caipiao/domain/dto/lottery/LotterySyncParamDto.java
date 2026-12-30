package com.caipiao.domain.dto.lottery;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "开奖数据手动同步入参 DTO")
public class LotterySyncParamDto {

    @Schema(description = "彩票类型 (为空则同步全部彩种)", example = "SSQ")
    private String lotteryType;

    @Schema(description = "抓取页数 (每页100期，为空则读取系统配置)", example = "2")
    private Integer pages;
}
