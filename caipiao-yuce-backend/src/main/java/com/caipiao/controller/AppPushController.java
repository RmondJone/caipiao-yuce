package com.caipiao.controller;

import com.caipiao.common.response.Result;
import com.caipiao.domain.dto.push.DeletePushRuleParamDto;
import com.caipiao.domain.dto.push.PushConfigResponseDto;
import com.caipiao.domain.dto.push.PushExecuteParamDto;
import com.caipiao.domain.dto.push.PushExecuteResultDto;
import com.caipiao.domain.dto.push.PushTestParamDto;
import com.caipiao.domain.dto.push.PushTestResultDto;
import com.caipiao.domain.dto.push.SavePushChannelConfigParamDto;
import com.caipiao.domain.dto.push.SavePushRuleParamDto;
import com.caipiao.service.PredictionPushService;
import com.caipiao.service.PushConfigService;
import com.caipiao.service.PushRuleService;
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
    private final PushRuleService pushRuleService;
    private final PredictionPushService predictionPushService;

    @Operation(summary = "查询推送渠道配置与定时推送规则列表 (敏感信息已脱敏)")
    @GetMapping("/config")
    public Result<PushConfigResponseDto> getConfig() {
        return Result.success(pushRuleService.getConfig());
    }

    @Operation(summary = "保存推送渠道配置 (钉钉 / 飞书 Webhook 与加签密钥)")
    @PostMapping("/channel/save")
    public Result<Void> saveChannelConfig(@Valid @RequestBody SavePushChannelConfigParamDto param) {
        pushConfigService.saveChannels(param);
        return Result.success();
    }

    @Operation(summary = "新增或编辑定时预测推送规则")
    @PostMapping("/rule/save")
    public Result<Void> saveRule(@Valid @RequestBody SavePushRuleParamDto param) {
        pushRuleService.saveRule(param);
        return Result.success();
    }

    @Operation(summary = "删除定时预测推送规则")
    @PostMapping("/rule/delete")
    public Result<Void> deleteRule(@Valid @RequestBody DeletePushRuleParamDto param) {
        pushRuleService.deleteRule(param.getId());
        return Result.success();
    }

    @Operation(summary = "发送推送测试消息 (可直接使用入参中的 Webhook/密钥测试，无需先保存)")
    @PostMapping("/test")
    public Result<PushTestResultDto> testPush(@Valid @RequestBody PushTestParamDto param) {
        return Result.success(predictionPushService.sendTest(param.getChannel(), param.getWebhook(), param.getSecret()));
    }

    @Operation(summary = "立即执行指定规则：生成预测并推送到已配置渠道")
    @PostMapping("/execute")
    public Result<PushExecuteResultDto> execute(@Valid @RequestBody PushExecuteParamDto param) {
        return Result.success(predictionPushService.runRule(param.getRuleId()));
    }
}
