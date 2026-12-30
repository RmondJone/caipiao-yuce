package com.caipiao.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caipiao.brain.llm.LlmClientRouter;
import com.caipiao.brain.llm.LlmHealthCheckService;
import com.caipiao.brain.llm.LlmProvider;
import com.caipiao.common.response.Result;
import com.caipiao.config.dynamic.DynamicConfigService;
import com.caipiao.domain.dto.config.CheckLlmConfigParamDto;
import com.caipiao.domain.dto.config.LlmCheckResultResponseDto;
import com.caipiao.domain.dto.config.LlmProviderItemDto;
import com.caipiao.domain.dto.config.LlmProviderListResponseDto;
import com.caipiao.domain.dto.config.SaveSystemConfigParamDto;
import com.caipiao.domain.dto.config.SystemConfigListResponseDto;
import com.caipiao.domain.entity.SystemConfig;
import com.caipiao.mapper.SystemConfigMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Tag(name = "系统动态配置与大模型接入接口")
@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class AppConfigController {

    private final DynamicConfigService configService;
    private final SystemConfigMapper systemConfigMapper;
    private final LlmHealthCheckService llmHealthCheckService;
    private final LlmClientRouter llmClientRouter;

    @Operation(summary = "查询所有运行时配置(敏感信息已脱敏)")
    @GetMapping("/list")
    public Result<SystemConfigListResponseDto> listConfigs() {
        List<SystemConfig> list = systemConfigMapper.selectList(new LambdaQueryWrapper<>());
        Map<String, String> maskedMap = configService.getAllConfigMasked();

        List<SystemConfigListResponseDto.SystemConfigItemDto> dtos = new ArrayList<>();
        for (SystemConfig cfg : list) {
            String maskedVal = maskedMap.getOrDefault(cfg.getConfigKey(), "******");
            dtos.add(SystemConfigListResponseDto.SystemConfigItemDto.builder()
                    .configGroup(cfg.getConfigGroup())
                    .configKey(cfg.getConfigKey())
                    .configValue(maskedVal)
                    .isEncrypted(cfg.getIsEncrypted())
                    .description(cfg.getDescription())
                    .build());
        }
        return Result.success(SystemConfigListResponseDto.builder().list(dtos).build());
    }

    @Operation(summary = "查询所有支持的大模型厂商及其当前配置")
    @GetMapping("/llm-providers")
    public Result<LlmProviderListResponseDto> listLlmProviders() {
        Map<String, String> maskedMap = configService.getAllConfigMasked();
        List<LlmProviderItemDto> providers = new ArrayList<>();
        for (LlmProvider provider : LlmProvider.values()) {
            String maskedKey = maskedMap.getOrDefault(provider.getApiKeyConfigKey(), "");
            boolean configured = !configService.getConfig(provider.getApiKeyConfigKey(), "").isBlank();
            providers.add(LlmProviderItemDto.builder()
                    .provider(provider.getCode())
                    .displayName(provider.getDisplayName())
                    .apiKeyConfigKey(provider.getApiKeyConfigKey())
                    .baseUrlConfigKey(provider.getBaseUrlConfigKey())
                    .modelConfigKey(provider.getModelConfigKey())
                    .apiKeyMasked(configured ? maskedKey : "")
                    .apiKeyConfigured(configured)
                    .baseUrl(llmClientRouter.resolveBaseUrl(provider))
                    .modelName(llmClientRouter.resolveModel(provider))
                    .defaultBaseUrl(provider.getDefaultBaseUrl())
                    .defaultModel(provider.getDefaultModel())
                    .build());
        }
        return Result.success(LlmProviderListResponseDto.builder()
                .llmEnabled(llmClientRouter.isLlmEnabled())
                .activeProvider(llmClientRouter.getActiveProvider().getCode())
                .thinkingEffort(llmClientRouter.getThinkingEffort())
                .providers(providers)
                .build());
    }

    @Operation(summary = "保存或热更新系统配置项 (大模型Key/URL等)")
    @PostMapping("/save")
    public Result<Void> saveConfig(@Valid @RequestBody SaveSystemConfigParamDto param) {
        boolean encrypt = param.getIsEncrypted() != null && param.getIsEncrypted() == 1;
        configService.updateConfig(
                param.getConfigGroup(),
                param.getConfigKey(),
                param.getConfigValue(),
                encrypt,
                param.getDescription()
        );
        return Result.success();
    }

    @Operation(summary = "检测大模型是否可用")
    @PostMapping("/check-llm")
    public Result<LlmCheckResultResponseDto> checkLlm(@Valid @RequestBody CheckLlmConfigParamDto param) {
        return Result.success(llmHealthCheckService.checkLlmHealth(param));
    }
}
