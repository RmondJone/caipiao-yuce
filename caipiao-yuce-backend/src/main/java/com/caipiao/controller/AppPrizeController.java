package com.caipiao.controller;

import com.caipiao.common.response.Result;
import com.caipiao.domain.dto.prize.PrizeCheckParamDto;
import com.caipiao.domain.dto.prize.PrizeCheckResponseDto;
import com.caipiao.service.PrizeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "中奖查询接口")
@RestController
@RequestMapping("/api/prize")
@RequiredArgsConstructor
public class AppPrizeController {

    private final PrizeService prizeService;

    @Operation(summary = "查询指定/最新一期是否中奖")
    @PostMapping("/check")
    public Result<PrizeCheckResponseDto> check(@Valid @RequestBody PrizeCheckParamDto param) {
        return Result.success(prizeService.check(param));
    }
}
