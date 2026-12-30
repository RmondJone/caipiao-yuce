package com.caipiao.domain.dto.prediction;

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
@Schema(description = "号码组合 DTO")
public class NumberCombinationDto {

    @Schema(description = "前区号码")
    private List<Integer> frontNumbers;

    @Schema(description = "后区号码")
    private List<Integer> backNumbers;
}
