package com.caipiao.domain.dto.push;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "立即执行预测推送入参 DTO")
public class PushExecuteParamDto {

    @Schema(description = "指定本次预测的彩种列表 (为空则使用推送配置中的彩种)", example = "[\"SSQ\",\"DLT\"]")
    private List<String> lotteryTypes;
}
