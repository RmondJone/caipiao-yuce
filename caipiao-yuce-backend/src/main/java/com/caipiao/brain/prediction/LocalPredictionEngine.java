package com.caipiao.brain.prediction;

import com.caipiao.domain.dto.prediction.NumberStatDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class LocalPredictionEngine {

    private static final String[][] STRATEGIES = {
            {"HOT", "热号延续", "优先选择近期出现频率较高的号码，顺应短期热度趋势"},
            {"COLD", "冷号回补", "优先选择当前遗漏期数较长的号码，博取冷号回补"},
            {"BALANCE", "冷热均衡", "综合出现频率与遗漏期数加权，兼顾热号延续与冷号回补"},
            {"OMISSION", "遗漏回补", "重点关注长期未开出的号码，按遗漏期数加权抽取"},
            {"WEIGHTED_RANDOM", "加权随机", "在冷热权重基础上引入确定性随机扰动，避免号码过度集中"}
    };

    private final LotteryRuleService lotteryRuleService;

    public LocalPredictionResult generate(
            LotteryType type,
            List<LotteryDraw> recentDesc,
            int candidateCount,
            String targetIssue
    ) {
        int sampleSize = recentDesc.size();
        int frontMax = type.getFrontMax();
        int backMax = type.getBackMax();

        int[] frontFreq = new int[frontMax + 1];
        int[] backFreq = new int[backMax + 1];
        int[] frontOmission = new int[frontMax + 1];
        int[] backOmission = new int[backMax + 1];
        Arrays.fill(frontOmission, sampleSize);
        Arrays.fill(backOmission, sampleSize);

        for (int i = 0; i < sampleSize; i++) {
            LotteryDraw draw = recentDesc.get(i);
            for (Integer num : lotteryRuleService.fromCsv(draw.getFrontNumbers())) {
                if (num >= 1 && num <= frontMax) {
                    frontFreq[num]++;
                    if (frontOmission[num] == sampleSize) {
                        frontOmission[num] = i;
                    }
                }
            }
            for (Integer num : lotteryRuleService.fromCsv(draw.getBackNumbers())) {
                if (num >= 1 && num <= backMax) {
                    backFreq[num]++;
                    if (backOmission[num] == sampleSize) {
                        backOmission[num] = i;
                    }
                }
            }
        }

        List<NumberStatDto> frontStats = buildStats(frontFreq, frontOmission, frontMax, sampleSize);
        List<NumberStatDto> backStats = buildStats(backFreq, backOmission, backMax, sampleSize);

        double[] frontFreqW = normalizeFrequency(frontFreq, frontMax);
        double[] backFreqW = normalizeFrequency(backFreq, backMax);
        double[] frontOmissionW = normalizeOmission(frontOmission, frontMax, sampleSize);
        double[] backOmissionW = normalizeOmission(backOmission, backMax, sampleSize);

        String seedBase = type.getCode() + ":" + (targetIssue != null ? targetIssue : "") + ":" + sampleSize;
        List<PredictionCandidateDto> candidates = new ArrayList<>();
        for (int idx = 0; idx < candidateCount; idx++) {
            String[] strategy = STRATEGIES[idx % STRATEGIES.length];
            int round = idx / STRATEGIES.length;
            Random random = new Random(seedBase.hashCode() * 31L + idx * 97L);
            double[] frontWeights = buildWeights(strategy[0], frontFreqW, frontOmissionW, frontMax, random, round);
            double[] backWeights = buildWeights(strategy[0], backFreqW, backOmissionW, backMax, random, round);
            List<Integer> front = pickNumbers(frontMax, type.getFrontCount(), frontWeights, random);
            List<Integer> back = pickNumbers(backMax, type.getBackCount(), backWeights, random);
            double score = computeScore(frontWeights, front) * 0.7 + computeScore(backWeights, back) * 0.3;
            candidates.add(PredictionCandidateDto.builder()
                    .strategy(strategy[0])
                    .strategyName(strategy[1])
                    .frontNumbers(front)
                    .backNumbers(back)
                    .score(roundOne(score))
                    .explanation(strategy[2])
                    .build());
        }

        return LocalPredictionResult.builder()
                .candidates(candidates)
                .frontStats(frontStats)
                .backStats(backStats)
                .sampleCount(sampleSize)
                .engineDesc("基于最近 " + sampleSize + " 期开奖数据的冷热号频率、当前遗漏期数与加权随机本地统计引擎")
                .build();
    }

    private List<NumberStatDto> buildStats(int[] freq, int[] omission, int max, int sampleSize) {
        List<Integer> order = new ArrayList<>();
        for (int n = 1; n <= max; n++) {
            order.add(n);
        }
        List<Integer> byFreq = new ArrayList<>(order);
        byFreq.sort(Comparator.comparingInt((Integer n) -> freq[n]).reversed().thenComparingInt(n -> n));
        int hotCount = Math.max(1, max / 3);
        Set<Integer> hotSet = new HashSet<>(byFreq.subList(0, Math.min(hotCount, max)));
        Set<Integer> coldSet = new HashSet<>(byFreq.subList(Math.max(0, max - hotCount), max));

        List<NumberStatDto> stats = new ArrayList<>();
        for (int n = 1; n <= max; n++) {
            String level = hotSet.contains(n) ? "热" : (coldSet.contains(n) ? "冷" : "温");
            stats.add(NumberStatDto.builder()
                    .number(n)
                    .frequency(freq[n])
                    .omission(Math.min(omission[n], sampleSize))
                    .level(level)
                    .build());
        }
        return stats;
    }

    private double[] normalizeFrequency(int[] freq, int max) {
        int maxFreq = 1;
        for (int n = 1; n <= max; n++) {
            maxFreq = Math.max(maxFreq, freq[n]);
        }
        double[] result = new double[max + 1];
        for (int n = 1; n <= max; n++) {
            result[n] = (double) (freq[n] + 1) / (maxFreq + 1);
        }
        return result;
    }

    private double[] normalizeOmission(int[] omission, int max, int sampleSize) {
        int maxOmission = Math.max(1, sampleSize);
        double[] result = new double[max + 1];
        for (int n = 1; n <= max; n++) {
            result[n] = (double) omission[n] / maxOmission;
        }
        return result;
    }

    private double[] buildWeights(String strategy, double[] freqW, double[] omissionW, int max, Random random, int round) {
        double[] weights = new double[max + 1];
        for (int n = 1; n <= max; n++) {
            double value;
            switch (strategy) {
                case "HOT" -> value = 0.4 + freqW[n] * 2.2 + omissionW[n] * 0.3;
                case "COLD" -> value = 0.4 + omissionW[n] * 2.2 + freqW[n] * 0.3;
                case "BALANCE" -> value = 0.3 + freqW[n] * 1.4 + omissionW[n] * 1.4;
                case "OMISSION" -> value = 0.3 + omissionW[n] * 2.6;
                default -> value = 0.5 + freqW[n] * 1.2 + omissionW[n] * 0.8 + random.nextDouble() * 0.8;
            }
            if (round > 0) {
                value *= 0.7 + random.nextDouble() * 0.6;
            }
            weights[n] = Math.max(0.05, value);
        }
        return weights;
    }

    private List<Integer> pickNumbers(int max, int count, double[] weights, Random random) {
        boolean[] used = new boolean[max + 1];
        List<Integer> selected = new ArrayList<>();
        while (selected.size() < count) {
            double total = 0;
            for (int n = 1; n <= max; n++) {
                if (!used[n]) {
                    total += weights[n];
                }
            }
            double target = random.nextDouble() * total;
            double cumulative = 0;
            int chosen = -1;
            for (int n = 1; n <= max; n++) {
                if (used[n]) {
                    continue;
                }
                cumulative += weights[n];
                if (cumulative >= target) {
                    chosen = n;
                    break;
                }
            }
            if (chosen == -1) {
                for (int n = 1; n <= max; n++) {
                    if (!used[n]) {
                        chosen = n;
                        break;
                    }
                }
            }
            if (chosen == -1) {
                break;
            }
            used[chosen] = true;
            selected.add(chosen);
        }
        selected.sort(Integer::compareTo);
        return selected;
    }

    private double computeScore(double[] weights, List<Integer> picked) {
        double maxWeight = 0;
        for (int i = 1; i < weights.length; i++) {
            maxWeight = Math.max(maxWeight, weights[i]);
        }
        if (maxWeight <= 0 || picked.isEmpty()) {
            return 50;
        }
        double sum = 0;
        for (Integer num : picked) {
            sum += weights[num];
        }
        double avg = sum / picked.size();
        return Math.min(99.9, Math.max(0, avg / maxWeight * 100));
    }

    private double roundOne(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
