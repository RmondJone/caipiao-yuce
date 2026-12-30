package com.caipiao.controller;

import com.caipiao.common.response.Result;
import com.caipiao.domain.dto.push.PushConfigResponseDto;
import com.caipiao.domain.dto.push.PushExecuteParamDto;
import com.caipiao.domain.dto.push.PushExecuteResultDto;
import com.caipiao.domain.dto.push.PushTestParamDto;
import com.caipiao.domain.dto.push.PushTestResultDto;
import com.caipiao.domain.dto.push.SavePushConfigParamDto;
import com.caipiao.service.PredictionPushService;
import com.caipiao.service.PushConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "定时预测推送接口")
@RestController
@RequestMapping("/api/push")
@RequiredArgsConstructor
public class AppPushController {

    private final PushConfigService pushConfigService;
    private final PredictionPushService predictionPushService;

    @Operation(summary = "查询定时预测推送配置 (敏感信息已脱敏)")
    @GetMapping("/config")
    public Result<PushConfigResponseDto> getConfig() {
        return Result.success(pushConfigService.getConfig());
    }

    @Operation(summary = "保存定时预测推送配置 (钉钉 / 飞书)")
    @PostMapping("/config/save")
    public Result<Void> saveConfig(@Valid @RequestBody SavePushConfigParamDto param) {
        pushConfigService.saveConfig(param);
        return Result.success();
    }

    @Operation(summary = "发送推送测试消息")
    @PostMapping("/test")
    public Result<PushTestResultDto> testPush(@Valid @RequestBody PushTestParamDto param) {
        return Result.success(predictionPushService.sendTest(param.getChannel()));
    }

    @Operation(summary = "立即执行一次预测并推送到已启用渠道")
    @PostMapping("/execute")
    public Result<PushExecuteResultDto> execute(@RequestBody(required = false) PushExecuteParamDto param) {
        PushExecuteParamDto effective = param != null ? param : new PushExecuteParamDto();
        return Result.success(predictionPushService.runPush(effective.getLotteryTypes()));
    }
}
