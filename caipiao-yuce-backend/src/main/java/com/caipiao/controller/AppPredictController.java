package com.caipiao.controller;

import com.caipiao.common.response.Result;
import com.caipiao.common.security.AuthPrincipal;
import com.caipiao.domain.dto.prediction.PredictGenerateParamDto;
import com.caipiao.domain.dto.prediction.PredictGenerateResponseDto;
import com.caipiao.domain.dto.prediction.PredictionHistoryClearParamDto;
import com.caipiao.domain.dto.prediction.PredictionHistoryParamDto;
import com.caipiao.domain.dto.prediction.PredictionHistoryDetailParamDto;
import com.caipiao.domain.dto.prediction.PredictionHistoryResponseDto;
import com.caipiao.domain.dto.prediction.PredictionRecordResponseDto;
import com.caipiao.service.PredictionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "号码预测接口")
@RestController
@RequestMapping("/api/predict")
@RequiredArgsConstructor
public class AppPredictController {

    private final PredictionService predictionService;

    @Operation(summary = "生成下期号码预测 (本地统计 + 可选大模型融合)")
    @PostMapping("/generate")
    public Result<PredictGenerateResponseDto> generate(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody PredictGenerateParamDto param
    ) {
        return Result.success(predictionService.generate(principal.getUserId(), param));
    }

    @Operation(summary = "分页查询当前用户的预测历史")
    @PostMapping("/history")
    public Result<PredictionHistoryResponseDto> history(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestBody(required = false) PredictionHistoryParamDto param
    ) {
        PredictionHistoryParamDto effective = param != null ? param : new PredictionHistoryParamDto();
        return Result.success(predictionService.history(principal.getUserId(), effective));
    }

    @Operation(summary = "查询单条预测历史详情 (含完整 LLM 提示词与备选组合)")
    @PostMapping("/history/detail")
    public Result<PredictionRecordResponseDto> historyDetail(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody PredictionHistoryDetailParamDto param
    ) {
        return Result.success(predictionService.historyDetail(principal.getUserId(), param));
    }

    @Operation(summary = "一键清空当前用户的预测历史")
    @PostMapping("/history/clear")
    public Result<Void> clearHistory(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestBody(required = false) PredictionHistoryClearParamDto param
    ) {
        predictionService.clearHistory(principal.getUserId(), param);
        return Result.success();
    }
}
