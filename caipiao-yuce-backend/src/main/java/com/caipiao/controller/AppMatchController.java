package com.caipiao.controller;

import com.caipiao.common.response.Result;
import com.caipiao.domain.dto.match.MatchHistoryParamDto;
import com.caipiao.domain.dto.match.MatchHistoryResponseDto;
import com.caipiao.service.MatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "历史号码匹配接口")
@RestController
@RequestMapping("/api/match")
@RequiredArgsConstructor
public class AppMatchController {

    private final MatchService matchService;

    @Operation(summary = "将输入号码与历史开奖逐期比对并统计命中分布")
    @PostMapping("/history")
    public Result<MatchHistoryResponseDto> matchHistory(@Valid @RequestBody MatchHistoryParamDto param) {
        return Result.success(matchService.matchHistory(param));
    }
}
