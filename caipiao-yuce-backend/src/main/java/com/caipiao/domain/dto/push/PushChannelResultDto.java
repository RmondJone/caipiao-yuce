package com.caipiao.domain.dto.push;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "推送渠道执行结果 DTO")
public class PushChannelResultDto {

    @Schema(description = "渠道编码: DINGTALK / FEISHU", example = "DINGTALK")
    private String channel;

    @Schema(description = "渠道显示名称", example = "钉钉")
    private String displayName;

    @Schema(description = "是否发送成功")
    private Boolean success;

    @Schema(description = "执行结果说明")
    private String message;
}
