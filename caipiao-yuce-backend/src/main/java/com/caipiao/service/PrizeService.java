package com.caipiao.service;

import com.caipiao.domain.dto.lottery.PrizeGradeDto;
import com.caipiao.domain.dto.prize.PrizeCheckParamDto;
import com.caipiao.domain.dto.prize.PrizeCheckResponseDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import com.caipiao.lottery.PrizeJudgeResult;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PrizeService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final LotteryDrawService lotteryDrawService;
    private final LotteryRuleService lotteryRuleService;
    private final ObjectMapper objectMapper;

    public PrizeCheckResponseDto check(PrizeCheckParamDto param) {
        LotteryType type = LotteryType.fromCode(param.getLotteryType());
        List<Integer> userFront = lotteryRuleService.validateAndNormalizeFront(type, param.getFrontNumbers(), true);
        List<Integer> userBack = lotteryRuleService.validateAndNormalizeBack(type, param.getBackNumbers(), true);

        LotteryDraw draw = (param.getIssue() == null || param.getIssue().isBlank())
                ? lotteryDrawService.requireLatest(type)
                : lotteryDrawService.requireByIssue(type, param.getIssue().trim());

        List<Integer> drawFront = lotteryRuleService.fromCsv(draw.getFrontNumbers());
        List<Integer> drawBack = lotteryRuleService.fromCsv(draw.getBackNumbers());

        PrizeJudgeResult judge = lotteryRuleService.judge(type, userFront, userBack, drawFront, drawBack);
        List<Integer> matchedFront = intersection(userFront, drawFront);
        List<Integer> matchedBack = intersection(userBack, drawBack);

        List<PrizeGradeDto> prizeDetail = new ArrayList<>();
        if (draw.getPrizeDetail() != null && !draw.getPrizeDetail().isBlank()) {
            try {
                prizeDetail = objectMapper.readValue(draw.getPrizeDetail(), new TypeReference<List<PrizeGradeDto>>() {});
            } catch (Exception ignored) {
                // 解析失败返回空列表
            }
        }

        return PrizeCheckResponseDto.builder()
                .lotteryType(type.getCode())
                .lotteryTypeName(type.getDisplayName())
                .issue(draw.getIssue())
                .drawDate(draw.getDrawDate() != null ? draw.getDrawDate().toString() : null)
                .userFrontNumbers(userFront)
                .userBackNumbers(userBack)
                .drawFrontNumbers(drawFront)
                .drawBackNumbers(drawBack)
                .matchedFrontNumbers(matchedFront)
                .matchedBackNumbers(matchedBack)
                .matchedFrontCount(judge.getMatchedFront())
                .matchedBackCount(judge.getMatchedBack())
                .won(judge.isWon())
                .prizeLevel(judge.getPrizeLevel())
                .prizeRule(judge.getPrizeRule())
                .prizeDetail(prizeDetail)
                .checkedAt(LocalDateTime.now().format(DATE_TIME_FORMATTER))
                .build();
    }

    private List<Integer> intersection(List<Integer> source, List<Integer> target) {
        List<Integer> result = new ArrayList<>();
        for (Integer num : source) {
            if (target.contains(num)) {
                result.add(num);
            }
        }
        return result;
    }
}
