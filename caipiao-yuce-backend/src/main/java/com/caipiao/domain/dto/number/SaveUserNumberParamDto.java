package com.caipiao.domain.dto.number;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "保存用户常用号码入参 DTO")
public class SaveUserNumberParamDto {

    @NotBlank(message = "彩票类型不能为空")
    @Schema(description = "彩票类型: SSQ / DLT", example = "SSQ")
    private String lotteryType;

    @Schema(description = "关联期号 (可空)", example = "2026151")
    private String issue;

    @NotEmpty(message = "前区号码不能为空")
    @Schema(description = "前区号码")
    private List<Integer> frontNumbers;

    @NotEmpty(message = "后区号码不能为空")
    @Schema(description = "后区号码")
    private List<Integer> backNumbers;

    @Schema(description = "备注", example = "每周固定号")
    private String note;
}
