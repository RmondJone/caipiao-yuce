package com.caipiao.brain.llm;

import com.caipiao.domain.dto.config.CheckLlmConfigParamDto;
import com.caipiao.domain.dto.config.LlmCheckResultResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LlmHealthCheckService {

    private final LlmClientRouter llmClientRouter;

    public LlmCheckResultResponseDto checkLlmHealth(CheckLlmConfigParamDto param) {
        LlmProvider provider = LlmProvider.fromCode(param.getProvider());
        LlmChatResult result = llmClientRouter.chat(
                provider,
                param.getApiKey(),
                param.getBaseUrl(),
                param.getModelName(),
                "你是一个大模型连通性检测助手，只做简短回复。",
                "请只回复两个字母：OK"
        );
        return LlmCheckResultResponseDto.builder()
                .available(result.isSuccess())
                .provider(provider.getCode())
                .modelName(result.getModel())
                .baseUrl(result.getBaseUrl())
                .responseTimeMs(result.getElapsedMs())
                .message(result.isSuccess() ? "大模型握手成功，连通正常！" : "大模型连接失败: " + result.getError())
                .build();
    }
}
