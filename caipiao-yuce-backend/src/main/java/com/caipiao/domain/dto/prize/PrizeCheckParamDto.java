package com.caipiao.domain.dto.prize;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "中奖查询入参 DTO")
public class PrizeCheckParamDto {

    @NotBlank(message = "彩票类型不能为空")
    @Schema(description = "彩票类型: SSQ / DLT", example = "SSQ")
    private String lotteryType;

    @Schema(description = "查询期号 (为空则查询最新一期)", example = "2026150")
    private String issue;

    @NotEmpty(message = "前区号码不能为空")
    @Schema(description = "前区号码 (SSQ红球6个 / DLT前区5个)", example = "[5,7,15,18,27,32]")
    private List<Integer> frontNumbers;

    @NotEmpty(message = "后区号码不能为空")
    @Schema(description = "后区号码 (SSQ蓝球1个 / DLT后区2个)", example = "[3]")
    private List<Integer> backNumbers;
}
