package com.caipiao.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.caipiao.brain.llm.LlmChatResult;
import com.caipiao.brain.llm.LlmClientRouter;
import com.caipiao.brain.prediction.LlmPromptBuilder;
import com.caipiao.brain.prediction.LocalPredictionEngine;
import com.caipiao.brain.prediction.LocalPredictionResult;
import com.caipiao.common.exception.BusinessException;
import com.caipiao.common.response.ResultCode;
import com.caipiao.domain.dto.prediction.LlmPredictionDto;
import com.caipiao.domain.dto.prediction.NumberCombinationDto;
import com.caipiao.domain.dto.prediction.PredictGenerateParamDto;
import com.caipiao.domain.dto.prediction.PredictGenerateResponseDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
import com.caipiao.domain.dto.prediction.PredictionHistoryClearParamDto;
import com.caipiao.domain.dto.prediction.PredictionHistoryParamDto;
import com.caipiao.domain.dto.prediction.PredictionHistoryResponseDto;
import com.caipiao.domain.dto.prediction.PredictionRecordResponseDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.domain.entity.PredictionRecord;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import com.caipiao.lottery.PrizeJudgeResult;
import com.caipiao.mapper.PredictionRecordMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PredictionService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String DISCLAIMER = "彩票开奖属于独立随机事件，以上预测仅基于历史统计与模型分析，仅供研究与娱乐参考，不构成任何投注建议，请理性购彩。";

    private final LotteryDrawService lotteryDrawService;
    private final LotteryRuleService lotteryRuleService;
    private final LocalPredictionEngine localPredictionEngine;
    private final LlmPromptBuilder llmPromptBuilder;
    private final LlmClientRouter llmClientRouter;
    private final PredictionRecordMapper predictionRecordMapper;
    private final ObjectMapper objectMapper;

    public PredictGenerateResponseDto generate(Long userId, PredictGenerateParamDto param) {
        LotteryType type = LotteryType.fromCode(param.getLotteryType());
        List<LotteryDraw> allAsc = lotteryDrawService.getAllAsc(type);
        if (allAsc.isEmpty()) {
            throw new BusinessException(ResultCode.LOTTERY_DRAW_NOT_FOUND.getCode(),
                    "暂无" + type.getDisplayName() + "开奖数据，请先在「开奖数据」中同步历史开奖");
        }
        List<LotteryDraw> allDesc = new ArrayList<>(allAsc);
        Collections.reverse(allDesc);

        String latestIssue = allDesc.get(0).getIssue();
        String targetIssue = (param.getTargetIssue() != null && !param.getTargetIssue().isBlank())
                ? param.getTargetIssue().trim()
                : computeNextIssue(type, latestIssue);
        int candidateCount = param.getCandidateCount() == null ? 5 : Math.max(1, Math.min(param.getCandidateCount(), 10));

        LocalPredictionResult local = localPredictionEngine.generate(type, allDesc, candidateCount, targetIssue);

        boolean includeLlm = param.getIncludeLlm() == null || param.getIncludeLlm();
        LlmPredictionDto llmResult = null;
        String llmError = null;
        boolean llmUsed = false;

        if (!includeLlm) {
            llmError = "本次未请求大模型融合";
        } else if (!llmClientRouter.isLlmEnabled()) {
            llmError = "尚未开启大模型融合预测，请前往「大模型接入」开启并配置 API Key";
        } else {
            String systemPrompt = llmPromptBuilder.buildSystemPrompt();
            String userPrompt = llmPromptBuilder.buildUserPrompt(type, targetIssue, allDesc, local);
            LlmChatResult chatResult = llmClientRouter.chatActive(systemPrompt, userPrompt);
            if (!chatResult.isSuccess()) {
                llmError = "大模型调用失败: " + chatResult.getError();
            } else {
                try {
                    llmResult = parseLlmResult(type, chatResult);
                    llmResult.setProvider(chatResult.getProvider());
                    llmResult.setModel(chatResult.getModel());
                    llmUsed = true;
                } catch (Exception e) {
                    log.warn("解析大模型预测结果失败: {}", e.getMessage());
                    llmError = "大模型返回内容解析失败: " + e.getMessage();
                }
            }
        }

        List<Integer> recommendedFront;
        List<Integer> recommendedBack;
        if (llmResult != null) {
            recommendedFront = llmResult.getFrontNumbers();
            recommendedBack = llmResult.getBackNumbers();
        } else {
            PredictionCandidateDto first = local.getCandidates().get(0);
            recommendedFront = first.getFrontNumbers();
            recommendedBack = first.getBackNumbers();
        }

        PredictionRecord record = new PredictionRecord();
        record.setUserId(userId);
        record.setLotteryType(type.getCode());
        record.setTargetIssue(targetIssue);
        record.setFrontNumbers(lotteryRuleService.toCsv(recommendedFront));
        record.setBackNumbers(lotteryRuleService.toCsv(recommendedBack));
        record.setAlternativesJson(writeJson(llmResult != null ? llmResult.getAlternatives() : new ArrayList<>()));
        record.setLocalCandidatesJson(writeJson(local.getCandidates()));
        record.setLlmUsed(llmUsed ? 1 : 0);
        if (llmResult != null) {
            record.setLlmProvider(llmResult.getProvider());
            record.setLlmModel(llmResult.getModel());
            record.setLlmConfidence(llmResult.getConfidence());
            record.setLlmReasoning(llmResult.getReasoning());
        }
        record.setCreateTime(LocalDateTime.now());
        predictionRecordMapper.insert(record);

        return PredictGenerateResponseDto.builder()
                .predictionId(record.getId())
                .lotteryType(type.getCode())
                .lotteryTypeName(type.getDisplayName())
                .targetIssue(targetIssue)
                .localEngineDesc(local.getEngineDesc())
                .sampleCount(local.getSampleCount())
                .recommendedFrontNumbers(recommendedFront)
                .recommendedBackNumbers(recommendedBack)
                .localCandidates(local.getCandidates())
                .frontStats(local.getFrontStats())
                .backStats(local.getBackStats())
                .llmUsed(llmUsed)
                .llmProvider(llmResult != null ? llmResult.getProvider() : null)
                .llmModel(llmResult != null ? llmResult.getModel() : null)
                .llmResult(llmResult)
                .llmError(llmError)
                .disclaimer(DISCLAIMER)
                .createTime(record.getCreateTime().format(DATE_TIME_FORMATTER))
                .build();
    }

    public PredictionHistoryResponseDto history(Long userId, PredictionHistoryParamDto param) {
        int pageNo = param.getPage() == null ? 1 : Math.max(1, param.getPage());
        int pageSize = param.getSize() == null ? 10 : Math.max(1, Math.min(param.getSize(), 50));
        LambdaQueryWrapper<PredictionRecord> wrapper = new LambdaQueryWrapper<PredictionRecord>()
                .eq(PredictionRecord::getUserId, userId)
                .orderByDesc(PredictionRecord::getId);
        if (param.getLotteryType() != null && !param.getLotteryType().isBlank()) {
            LotteryType type = LotteryType.fromCode(param.getLotteryType());
            wrapper.eq(PredictionRecord::getLotteryType, type.getCode());
        }
        Page<PredictionRecord> mpPage = predictionRecordMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<PredictionRecordResponseDto> list = new ArrayList<>();
        for (PredictionRecord record : mpPage.getRecords()) {
            list.add(toHistoryDto(record));
        }
        return PredictionHistoryResponseDto.builder()
                .total(mpPage.getTotal())
                .page(mpPage.getCurrent())
                .size(mpPage.getSize())
                .pages(mpPage.getPages())
                .list(list)
                .build();
    }

    private PredictionRecordResponseDto toHistoryDto(PredictionRecord record) {
        LotteryType type = LotteryType.fromCode(record.getLotteryType());
        List<PredictionCandidateDto> localCandidates = new ArrayList<>();
        if (record.getLocalCandidatesJson() != null && !record.getLocalCandidatesJson().isBlank()) {
            try {
                localCandidates = objectMapper.readValue(record.getLocalCandidatesJson(), new TypeReference<List<PredictionCandidateDto>>() {});
            } catch (Exception ignored) {
                // 忽略解析异常
            }
        }
        List<Integer> frontNumbers = lotteryRuleService.fromCsv(record.getFrontNumbers());
        List<Integer> backNumbers = lotteryRuleService.fromCsv(record.getBackNumbers());
        LotteryDraw draw = (record.getTargetIssue() != null && !record.getTargetIssue().isBlank())
                ? lotteryDrawService.getByIssue(type, record.getTargetIssue())
                : null;

        PredictionRecordResponseDto.PredictionRecordResponseDtoBuilder builder = PredictionRecordResponseDto.builder()
                .id(record.getId())
                .lotteryType(record.getLotteryType())
                .lotteryTypeName(type.getDisplayName())
                .targetIssue(record.getTargetIssue())
                .frontNumbers(frontNumbers)
                .backNumbers(backNumbers)
                .llmUsed(record.getLlmUsed() != null && record.getLlmUsed() == 1)
                .llmProvider(record.getLlmProvider())
                .llmModel(record.getLlmModel())
                .llmConfidence(record.getLlmConfidence())
                .llmReasoning(record.getLlmReasoning())
                .localCandidates(localCandidates)
                .createTime(record.getCreateTime() != null ? record.getCreateTime().format(DATE_TIME_FORMATTER) : null);

        if (draw == null) {
            fillCandidateDrawnState(localCandidates, false, null, null, type);
            builder.drawn(false).won(false);
            return builder.build();
        }

        List<Integer> drawFront = lotteryRuleService.fromCsv(draw.getFrontNumbers());
        List<Integer> drawBack = lotteryRuleService.fromCsv(draw.getBackNumbers());
        PrizeJudgeResult judge = lotteryRuleService.judge(type, frontNumbers, backNumbers, drawFront, drawBack);
        fillCandidateDrawnState(localCandidates, true, drawFront, drawBack, type);
        builder.drawn(true)
                .won(judge.isWon())
                .prizeLevel(judge.getPrizeLevel())
                .prizeRule(judge.getPrizeRule())
                .drawDate(draw.getDrawDate() != null ? draw.getDrawDate().toString() : null)
                .drawFrontNumbers(drawFront)
                .drawBackNumbers(drawBack)
                .matchedFrontNumbers(intersection(frontNumbers, drawFront))
                .matchedBackNumbers(intersection(backNumbers, drawBack))
                .matchedFrontCount(judge.getMatchedFront())
                .matchedBackCount(judge.getMatchedBack());
        return builder.build();
    }

    public void clearHistory(Long userId, PredictionHistoryClearParamDto param) {
        LambdaQueryWrapper<PredictionRecord> wrapper = new LambdaQueryWrapper<PredictionRecord>()
                .eq(PredictionRecord::getUserId, userId);
        if (param != null && param.getLotteryType() != null && !param.getLotteryType().isBlank()) {
            LotteryType type = LotteryType.fromCode(param.getLotteryType());
            wrapper.eq(PredictionRecord::getLotteryType, type.getCode());
        }
        predictionRecordMapper.delete(wrapper);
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

    // 注释：为本地候选号码填充开奖匹配与中奖状态
    // 时间：2026/12/30 20:00
    // 作者：郭翰林
    private void fillCandidateDrawnState(
            List<PredictionCandidateDto> candidates,
            boolean drawn,
            List<Integer> drawFront,
            List<Integer> drawBack,
            LotteryType type
    ) {
        if (candidates == null || candidates.isEmpty()) {
            return;
        }
        for (PredictionCandidateDto candidate : candidates) {
            List<Integer> candidateFront = candidate.getFrontNumbers() == null
                    ? new ArrayList<>() : candidate.getFrontNumbers();
            List<Integer> candidateBack = candidate.getBackNumbers() == null
                    ? new ArrayList<>() : candidate.getBackNumbers();
            candidate.setDrawn(drawn);
            if (!drawn || drawFront == null || drawBack == null) {
                candidate.setWon(false);
                candidate.setMatchedFrontCount(0);
                candidate.setMatchedBackCount(0);
                candidate.setMatchedFrontNumbers(new ArrayList<>());
                candidate.setMatchedBackNumbers(new ArrayList<>());
                continue;
            }
            PrizeJudgeResult judge = lotteryRuleService.judge(type, candidateFront, candidateBack, drawFront, drawBack);
            candidate.setWon(judge.isWon());
            candidate.setPrizeLevel(judge.getPrizeLevel());
            candidate.setPrizeRule(judge.getPrizeRule());
            candidate.setMatchedFrontCount(judge.getMatchedFront());
            candidate.setMatchedBackCount(judge.getMatchedBack());
            candidate.setMatchedFrontNumbers(intersection(candidateFront, drawFront));
            candidate.setMatchedBackNumbers(intersection(candidateBack, drawBack));
        }
    }

    private LlmPredictionDto parseLlmResult(LotteryType type, LlmChatResult chatResult) throws Exception {
        String content = chatResult.getContent();
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("大模型返回内容为空");
        }
        String cleaned = content.trim();
        if (cleaned.startsWith("```")) {
            int firstLineEnd = cleaned.indexOf('\n');
            if (firstLineEnd > 0) {
                cleaned = cleaned.substring(firstLineEnd + 1);
            }
            int fenceEnd = cleaned.lastIndexOf("```");
            if (fenceEnd >= 0) {
                cleaned = cleaned.substring(0, fenceEnd);
            }
        }
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("未找到 JSON 对象");
        }
        JsonNode root = objectMapper.readTree(cleaned.substring(start, end + 1));
        List<Integer> front = lotteryRuleService.validateAndNormalizeFront(type, readIntArray(root.path("frontNumbers")));
        List<Integer> back = lotteryRuleService.validateAndNormalizeBack(type, readIntArray(root.path("backNumbers")));

        List<NumberCombinationDto> alternatives = new ArrayList<>();
        JsonNode altNode = root.path("alternatives");
        if (altNode.isArray()) {
            for (JsonNode alt : altNode) {
                try {
                    List<Integer> altFront = lotteryRuleService.validateAndNormalizeFront(type, readIntArray(alt.path("frontNumbers")));
                    List<Integer> altBack = lotteryRuleService.validateAndNormalizeBack(type, readIntArray(alt.path("backNumbers")));
                    alternatives.add(NumberCombinationDto.builder().frontNumbers(altFront).backNumbers(altBack).build());
                } catch (Exception ignored) {
                    // 跳过不合法的备选
                }
            }
        }

        int confidence = root.path("confidence").asInt(60);
        confidence = Math.max(0, Math.min(100, confidence));
        String reasoning = root.path("reasoning").asText("");
        return LlmPredictionDto.builder()
                .frontNumbers(front)
                .backNumbers(back)
                .confidence(confidence)
                .reasoning(reasoning)
                .alternatives(alternatives)
                .build();
    }

    private List<Integer> readIntArray(JsonNode node) {
        List<Integer> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                if (item.isNumber()) {
                    list.add(item.asInt());
                } else {
                    try {
                        list.add(Integer.parseInt(item.asText().trim()));
                    } catch (NumberFormatException ignored) {
                        // 忽略非法项
                    }
                }
            }
        }
        return list;
    }

    private String computeNextIssue(LotteryType type, String latestIssue) {
        if (latestIssue == null || latestIssue.length() != 7) {
            return "";
        }
        try {
            int year = Integer.parseInt(latestIssue.substring(0, 4));
            int seq = Integer.parseInt(latestIssue.substring(4));
            int maxSeq = type == LotteryType.SSQ ? 155 : 160;
            if (seq >= maxSeq) {
                return (year + 1) + "001";
            }
            return year + String.format("%03d", seq + 1);
        } catch (Exception e) {
            return "";
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }
}
