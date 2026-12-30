package com.caipiao.service;

import com.caipiao.domain.dto.match.MatchDistributionItemDto;
import com.caipiao.domain.dto.match.MatchHistoryParamDto;
import com.caipiao.domain.dto.match.MatchHistoryResponseDto;
import com.caipiao.domain.dto.match.MatchRecordDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import com.caipiao.lottery.PrizeJudgeResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchService {

    private static final int MAX_RECORDS = 200;

    private final LotteryDrawService lotteryDrawService;
    private final LotteryRuleService lotteryRuleService;

    public MatchHistoryResponseDto matchHistory(MatchHistoryParamDto param) {
        LotteryType type = LotteryType.fromCode(param.getLotteryType());
        List<Integer> front = lotteryRuleService.validateAndNormalizeFront(type, param.getFrontNumbers(), true);
        List<Integer> back = lotteryRuleService.validateAndNormalizeBack(type, param.getBackNumbers(), true);

        List<LotteryDraw> allDraws = lotteryDrawService.getAllAsc(type);
        int totalDraws = allDraws.size();
        int lastN = param.getLastN() == null ? 0 : Math.max(0, param.getLastN());
        List<LotteryDraw> scope = lastN > 0 && totalDraws > lastN
                ? new ArrayList<>(allDraws.subList(totalDraws - lastN, totalDraws))
                : allDraws;

        int minFront = param.getMinFrontMatch() == null ? 0 : Math.max(0, param.getMinFrontMatch());
        int minBack = param.getMinBackMatch() == null ? 0 : Math.max(0, param.getMinBackMatch());

        int[][] counts = new int[type.getFrontCount() + 1][type.getBackCount() + 1];
        List<MatchRecordDto> matchedRecords = new ArrayList<>();
        int anyMatchCount = 0;
        int matchedCount = 0;
        int maxFrontMatch = 0;
        int maxBackMatch = 0;

        for (LotteryDraw draw : scope) {
            List<Integer> drawFront = lotteryRuleService.fromCsv(draw.getFrontNumbers());
            List<Integer> drawBack = lotteryRuleService.fromCsv(draw.getBackNumbers());
            PrizeJudgeResult judge = lotteryRuleService.judge(type, front, back, drawFront, drawBack);
            List<Integer> matchedFront = intersection(front, drawFront);
            List<Integer> matchedBack = intersection(back, drawBack);
            int f = judge.getMatchedFront();
            int b = judge.getMatchedBack();
            counts[f][b]++;
            maxFrontMatch = Math.max(maxFrontMatch, f);
            maxBackMatch = Math.max(maxBackMatch, b);
            if (f + b > 0) {
                anyMatchCount++;
            }
            if (f >= minFront && b >= minBack && (f + b > 0)) {
                matchedCount++;
                matchedRecords.add(MatchRecordDto.builder()
                        .issue(draw.getIssue())
                        .drawDate(draw.getDrawDate() != null ? draw.getDrawDate().toString() : null)
                        .drawFrontNumbers(drawFront)
                        .drawBackNumbers(drawBack)
                        .matchedFrontNumbers(matchedFront)
                        .matchedBackNumbers(matchedBack)
                        .matchedFrontCount(f)
                        .matchedBackCount(b)
                        .prizeLevel(judge.getPrizeLevel())
                        .won(judge.isWon())
                        .build());
            }
        }

        matchedRecords.sort(Comparator
                .comparingInt(MatchRecordDto::getMatchedFrontCount).reversed()
                .thenComparing(Comparator.comparingInt(MatchRecordDto::getMatchedBackCount).reversed())
                .thenComparing(MatchRecordDto::getIssue, Comparator.reverseOrder()));
        List<MatchRecordDto> limitedRecords = matchedRecords.size() > MAX_RECORDS
                ? new ArrayList<>(matchedRecords.subList(0, MAX_RECORDS))
                : matchedRecords;

        List<MatchDistributionItemDto> distribution = new ArrayList<>();
        for (int f = type.getFrontCount(); f >= 0; f--) {
            for (int b = type.getBackCount(); b >= 0; b--) {
                if (counts[f][b] > 0) {
                    distribution.add(MatchDistributionItemDto.builder()
                            .label(type.getFrontLabel() + " " + f + " 个 + " + type.getBackLabel() + " " + b + " 个")
                            .frontMatch(f)
                            .backMatch(b)
                            .count(counts[f][b])
                            .build());
                }
            }
        }

        return MatchHistoryResponseDto.builder()
                .lotteryType(type.getCode())
                .lotteryTypeName(type.getDisplayName())
                .frontNumbers(front)
                .backNumbers(back)
                .totalDraws(totalDraws)
                .scopeDraws(scope.size())
                .anyMatchCount(anyMatchCount)
                .matchedCount(matchedCount)
                .maxFrontMatch(maxFrontMatch)
                .maxBackMatch(maxBackMatch)
                .distribution(distribution)
                .records(limitedRecords)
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
