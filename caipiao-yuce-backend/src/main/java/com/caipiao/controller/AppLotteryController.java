package com.caipiao.controller;

import com.caipiao.common.response.Result;
import com.caipiao.domain.dto.lottery.LotteryDrawPageParamDto;
import com.caipiao.domain.dto.lottery.LotteryDrawPageResponseDto;
import com.caipiao.domain.dto.lottery.LotteryDrawResponseDto;
import com.caipiao.domain.dto.lottery.LotterySyncParamDto;
import com.caipiao.domain.dto.lottery.LotterySyncResponseDto;
import com.caipiao.domain.dto.lottery.LotteryTypeResponseDto;
import com.caipiao.lottery.LotteryType;
import com.caipiao.service.LotteryDrawService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@Tag(name = "开奖数据接口")
@RestController
@RequestMapping("/api/lottery")
@RequiredArgsConstructor
public class AppLotteryController {

    private final LotteryDrawService lotteryDrawService;

    @Operation(summary = "获取支持的彩种与规则元数据")
    @GetMapping("/types")
    public Result<List<LotteryTypeResponseDto>> listTypes() {
        List<LotteryTypeResponseDto> list = new ArrayList<>();
        for (LotteryType type : LotteryType.values()) {
            list.add(LotteryTypeResponseDto.builder()
                    .code(type.getCode())
                    .displayName(type.getDisplayName())
                    .frontLabel(type.getFrontLabel())
                    .backLabel(type.getBackLabel())
                    .frontCount(type.getFrontCount())
                    .frontMax(type.getFrontMax())
                    .backCount(type.getBackCount())
                    .backMax(type.getBackMax())
                    .description(type.getDescription())
                    .build());
        }
        return Result.success(list);
    }

    @Operation(summary = "手动同步开奖数据")
    @PostMapping("/sync")
    public Result<LotterySyncResponseDto> sync(@RequestBody(required = false) LotterySyncParamDto param) {
        String type = param != null ? param.getLotteryType() : null;
        Integer pages = param != null ? param.getPages() : null;
        return Result.success(lotteryDrawService.sync(type, pages));
    }

    @Operation(summary = "分页查询历史开奖记录")
    @PostMapping("/draws")
    public Result<LotteryDrawPageResponseDto> pageDraws(@Valid @RequestBody LotteryDrawPageParamDto param) {
        LotteryType type = LotteryType.fromCode(param.getLotteryType());
        return Result.success(lotteryDrawService.pageDraws(type, param.getPage(), param.getSize()));
    }

    @Operation(summary = "查询最新一期开奖结果")
    @GetMapping("/latest")
    public Result<LotteryDrawResponseDto> latest(@RequestParam("lotteryType") String lotteryType) {
        LotteryType type = LotteryType.fromCode(lotteryType);
        return Result.success(lotteryDrawService.toDto(lotteryDrawService.requireLatest(type)));
    }

    @Operation(summary = "按彩种与期号查询开奖结果")
    @GetMapping("/issue")
    public Result<LotteryDrawResponseDto> byIssue(
            @RequestParam("lotteryType") String lotteryType,
            @RequestParam("issue") String issue
    ) {
        LotteryType type = LotteryType.fromCode(lotteryType);
        return Result.success(lotteryDrawService.toDto(lotteryDrawService.requireByIssue(type, issue)));
    }
}
