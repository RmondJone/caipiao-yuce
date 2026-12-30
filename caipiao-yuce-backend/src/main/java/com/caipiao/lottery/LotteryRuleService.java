package com.caipiao.lottery;

import com.caipiao.common.exception.BusinessException;
import com.caipiao.common.response.ResultCode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

@Service
public class LotteryRuleService {

    public List<Integer> validateAndNormalizeFront(LotteryType type, List<Integer> numbers) {
        return validateAndNormalizeFront(type, numbers, false);
    }

    public List<Integer> validateAndNormalizeFront(LotteryType type, List<Integer> numbers, boolean allowMultiple) {
        return validateNumbers(type, numbers, type.getFrontCount(), type.getFrontMax(), type.getFrontLabel(), allowMultiple);
    }

    public List<Integer> validateAndNormalizeBack(LotteryType type, List<Integer> numbers) {
        return validateAndNormalizeBack(type, numbers, false);
    }

    public List<Integer> validateAndNormalizeBack(LotteryType type, List<Integer> numbers, boolean allowMultiple) {
        return validateNumbers(type, numbers, type.getBackCount(), type.getBackMax(), type.getBackLabel(), allowMultiple);
    }

    private List<Integer> validateNumbers(LotteryType type, List<Integer> numbers, int expectedCount, int max, String label, boolean allowMultiple) {
        boolean countInvalid = numbers == null
                || (allowMultiple ? numbers.size() < expectedCount : numbers.size() != expectedCount);
        if (countInvalid) {
            throw new BusinessException(
                    ResultCode.LOTTERY_NUMBER_INVALID.getCode(),
                    type.getDisplayName() + label + (allowMultiple
                            ? "至少选择 " + expectedCount + " 个号码"
                            : "必须选择 " + expectedCount + " 个号码")
            );
        }
        TreeSet<Integer> unique = new TreeSet<>();
        for (Integer num : numbers) {
            if (num == null || num < 1 || num > max) {
                throw new BusinessException(
                        ResultCode.LOTTERY_NUMBER_INVALID.getCode(),
                        type.getDisplayName() + label + "号码必须在 1~" + max + " 之间"
                );
            }
            if (!unique.add(num)) {
                throw new BusinessException(
                        ResultCode.LOTTERY_NUMBER_INVALID.getCode(),
                        type.getDisplayName() + label + "号码不能重复: " + num
                );
            }
        }
        return new ArrayList<>(unique);
    }

    public int countMatches(Collection<Integer> source, Collection<Integer> target) {
        if (source == null || target == null) {
            return 0;
        }
        int count = 0;
        for (Integer num : source) {
            if (target.contains(num)) {
                count++;
            }
        }
        return count;
    }

    public PrizeJudgeResult judge(
            LotteryType type,
            List<Integer> userFront,
            List<Integer> userBack,
            List<Integer> drawFront,
            List<Integer> drawBack
    ) {
        int matchedFront = countMatches(userFront, drawFront);
        int matchedBack = countMatches(userBack, drawBack);
        String prizeLevel = resolvePrizeLevel(type, matchedFront, matchedBack);
        boolean won = !"未中奖".equals(prizeLevel);
        return PrizeJudgeResult.builder()
                .matchedFront(matchedFront)
                .matchedBack(matchedBack)
                .won(won)
                .prizeLevel(prizeLevel)
                .prizeRule(buildHitDescription(type, matchedFront, matchedBack, prizeLevel))
                .build();
    }

    private String buildHitDescription(LotteryType type, int matchedFront, int matchedBack, String prizeLevel) {
        String hit = "命中" + type.getFrontLabel() + " " + matchedFront + " 个、"
                + type.getBackLabel() + " " + matchedBack + " 个";
        if ("未中奖".equals(prizeLevel)) {
            return hit + "，未达到中奖条件";
        }
        return hit + "，中得" + prizeLevel;
    }

    private String resolvePrizeLevel(LotteryType type, int front, int back) {
        if (type == LotteryType.SSQ) {
            return resolveSsqPrize(front, back);
        }
        return resolveDltPrize(front, back);
    }

    private String resolveSsqPrize(int front, int back) {
        if (front == 6 && back == 1) {
            return "一等奖";
        }
        if (front == 6 && back == 0) {
            return "二等奖";
        }
        if (front == 5 && back == 1) {
            return "三等奖";
        }
        if ((front == 5 && back == 0) || (front == 4 && back == 1)) {
            return "四等奖";
        }
        if ((front == 4 && back == 0) || (front == 3 && back == 1)) {
            return "五等奖";
        }
        if (back == 1 && (front == 2 || front == 1 || front == 0)) {
            return "六等奖";
        }
        return "未中奖";
    }

    private String resolveDltPrize(int front, int back) {
        if (front == 5 && back == 2) {
            return "一等奖";
        }
        if (front == 5 && back == 1) {
            return "二等奖";
        }
        if (front == 5 && back == 0) {
            return "三等奖";
        }
        if (front == 4 && back == 2) {
            return "四等奖";
        }
        if (front == 4 && back == 1) {
            return "五等奖";
        }
        if (front == 3 && back == 2) {
            return "六等奖";
        }
        if (front == 4 && back == 0) {
            return "七等奖";
        }
        if ((front == 3 && back == 1) || (front == 2 && back == 2)) {
            return "八等奖";
        }
        if ((front == 3 && back == 0) || (front == 1 && back == 2)
                || (front == 2 && back == 1) || (front == 0 && back == 2)) {
            return "九等奖";
        }
        return "未中奖";
    }

    public String toCsv(Collection<Integer> numbers) {
        if (numbers == null || numbers.isEmpty()) {
            return "";
        }
        List<Integer> sorted = new ArrayList<>(numbers);
        Collections.sort(sorted);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(sorted.get(i));
        }
        return sb.toString();
    }

    public List<Integer> fromCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return new ArrayList<>();
        }
        List<Integer> result = new ArrayList<>();
        for (String part : csv.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try {
                    result.add(Integer.parseInt(trimmed));
                } catch (NumberFormatException ignored) {
                    // 忽略非法片段
                }
            }
        }
        Collections.sort(result);
        return result;
    }
}
