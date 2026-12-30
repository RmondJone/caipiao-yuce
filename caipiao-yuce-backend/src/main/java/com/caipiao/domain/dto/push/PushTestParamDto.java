package com.caipiao.domain.dto.push;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "推送测试入参 DTO")
public class PushTestParamDto {

    @NotBlank(message = "推送渠道不能为空")
    @Schema(description = "推送渠道编码: DINGTALK-钉钉, FEISHU-飞书", example = "DINGTALK")
    private String channel;
}
