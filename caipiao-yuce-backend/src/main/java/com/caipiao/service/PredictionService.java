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
import com.caipiao.domain.dto.prediction.PredictionHistoryDetailParamDto;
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
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class PredictionService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern THINK_BLOCK_PATTERN = Pattern.compile("(?is)<think(?:ing)?>.*?</think(?:ing)?>");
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

        String customPrompt = param.getPrompt() == null ? null : param.getPrompt().trim();
        if (customPrompt != null && customPrompt.isEmpty()) {
            customPrompt = null;
        }
        if (customPrompt != null && customPrompt.length() > 2000) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "预测提示词不能超过 2000 字");
        }

        boolean includeLlm = param.getIncludeLlm() == null || param.getIncludeLlm();
        int totalDrawCount = allDesc.size();
        int requestedHistoryCount = param.getLlmHistoryCount() == null ? 200 : param.getLlmHistoryCount();
        if (requestedHistoryCount < 1) {
            requestedHistoryCount = 200;
        }
        int effectiveHistoryCount = Math.min(requestedHistoryCount, totalDrawCount);
        String llmHistoryWarning = null;
        if (includeLlm && effectiveHistoryCount > 200) {
            llmHistoryWarning = "发送给大模型的原始开奖明细为 " + effectiveHistoryCount
                    + " 期，超过建议的 200 期，长上下文可能导致 LLM 分析不准、可信度下降";
        }

        LlmPredictionDto llmResult = null;
        String llmError = null;
        String llmPrompt = null;
        String llmReply = null;
        String llmRequestPrompt = null;
        String llmProvider = null;
        String llmModel = null;
        boolean llmUsed = false;

        if (!includeLlm) {
            llmError = "本次未请求大模型融合";
        } else if (!llmClientRouter.isLlmEnabled()) {
            llmError = "尚未开启大模型融合预测，请前往「大模型接入」开启并配置 API Key";
        } else {
            llmPrompt = customPrompt;
            String systemPrompt = llmPromptBuilder.buildSystemPrompt();
            String userPrompt = llmPromptBuilder.buildUserPrompt(
                    type, targetIssue, allDesc, local, customPrompt, effectiveHistoryCount);
            llmRequestPrompt = buildRequestPrompt(systemPrompt, userPrompt);
            LlmChatResult chatResult = llmClientRouter.chatActive(systemPrompt, userPrompt);
            if (!chatResult.isSuccess()) {
                llmError = "大模型调用失败: " + chatResult.getError();
            } else {
                llmProvider = chatResult.getProvider();
                llmModel = chatResult.getModel();
                llmReply = chatResult.getContent();
                try {
                    llmResult = parseLlmResult(type, chatResult);
                    llmResult.setProvider(llmProvider);
                    llmResult.setModel(llmModel);
                    llmUsed = true;
                } catch (Exception e) {
                    log.warn("解析大模型预测结果失败: {}, provider={}, model={}, stopReason={}, rawContent={}",
                            e.getMessage(), chatResult.getProvider(), chatResult.getModel(),
                            chatResult.getStopReason(), preview(llmReply, 1000));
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
        record.setLlmProvider(llmProvider != null ? llmProvider : (llmResult != null ? llmResult.getProvider() : null));
        record.setLlmModel(llmModel != null ? llmModel : (llmResult != null ? llmResult.getModel() : null));
        if (llmResult != null) {
            record.setLlmConfidence(llmResult.getConfidence());
            record.setLlmReasoning(llmResult.getReasoning());
        }
        record.setLlmPrompt(llmPrompt);
        record.setLlmReply(llmReply);
        record.setLlmRequestPrompt(llmRequestPrompt);
        record.setLlmError(truncate(llmError, 480));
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
                .llmProvider(record.getLlmProvider())
                .llmModel(record.getLlmModel())
                .llmResult(llmResult)
                .llmPrompt(llmPrompt)
                .llmReply(llmReply)
                .llmHistoryWarning(llmHistoryWarning)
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
            list.add(toHistoryDto(record, false));
        }
        return PredictionHistoryResponseDto.builder()
                .total(mpPage.getTotal())
                .page(mpPage.getCurrent())
                .size(mpPage.getSize())
                .pages(mpPage.getPages())
                .list(list)
                .build();
    }

    // 注释：查询单条预测历史详情 (含完整 LLM 提示词与备选组合)
    // 时间：2026/12/30 18:10
    public PredictionRecordResponseDto historyDetail(Long userId, PredictionHistoryDetailParamDto param) {
        PredictionRecord record = predictionRecordMapper.selectOne(new LambdaQueryWrapper<PredictionRecord>()
                .eq(PredictionRecord::getId, param.getId())
                .eq(PredictionRecord::getUserId, userId));
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "预测记录不存在");
        }
        return toHistoryDto(record, true);
    }

    private PredictionRecordResponseDto toHistoryDto(PredictionRecord record, boolean includeRequestPrompt) {
        LotteryType type = LotteryType.fromCode(record.getLotteryType());
        List<PredictionCandidateDto> localCandidates = new ArrayList<>();
        if (record.getLocalCandidatesJson() != null && !record.getLocalCandidatesJson().isBlank()) {
            try {
                localCandidates = objectMapper.readValue(record.getLocalCandidatesJson(), new TypeReference<List<PredictionCandidateDto>>() {});
            } catch (Exception ignored) {
                // 忽略解析异常
            }
        }
        List<NumberCombinationDto> llmAlternatives = new ArrayList<>();
        if (record.getAlternativesJson() != null && !record.getAlternativesJson().isBlank()) {
            try {
                llmAlternatives = objectMapper.readValue(record.getAlternativesJson(), new TypeReference<List<NumberCombinationDto>>() {});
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
                .llmPrompt(record.getLlmPrompt())
                .llmReply(record.getLlmReply())
                .llmRequestPrompt(includeRequestPrompt ? record.getLlmRequestPrompt() : null)
                .llmAlternatives(llmAlternatives)
                .llmError(record.getLlmError())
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
        JsonNode root = findPredictionJson(content);
        if (root == null) {
            String stopHint = (chatResult.getStopReason() != null && !chatResult.getStopReason().isBlank())
                    ? "（stop_reason=" + chatResult.getStopReason() + "）" : "";
            throw new IllegalArgumentException("未找到 JSON 对象" + stopHint + "，回复片段: " + preview(content, 160));
        }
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

    // 注释：读取号码数组，兼容大模型返回单个数字或逗号分隔字符串的情况
    // 时间：2026/12/31 10:00
    private List<Integer> readIntArray(JsonNode node) {
        List<Integer> list = new ArrayList<>();
        if (node == null || node.isNull() || node.isMissingNode()) {
            return list;
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                appendNumber(list, item);
            }
            return list;
        }
        if (node.isNumber()) {
            list.add(node.asInt());
            return list;
        }
        if (node.isTextual()) {
            String text = node.asText("").trim();
            if (text.isEmpty()) {
                return list;
            }
            for (String part : text.split("[,，\\s]+")) {
                String trimmed = part.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try {
                    list.add(Integer.parseInt(trimmed));
                } catch (NumberFormatException ignored) {
                    // 忽略非法片段
                }
            }
        }
        return list;
    }

    // 注释：向号码列表追加单个节点（数字或数字字符串）
    // 时间：2026/12/31 10:00
    private void appendNumber(List<Integer> list, JsonNode item) {
        if (item == null || item.isNull()) {
            return;
        }
        if (item.isNumber()) {
            list.add(item.asInt());
            return;
        }
        try {
            list.add(Integer.parseInt(item.asText().trim()));
        } catch (NumberFormatException ignored) {
            // 忽略非法项
        }
    }

    // 注释：从大模型回复中鲁棒地提取预测 JSON（兼容思考标签、Markdown 代码块、前后说明文字）
    // 时间：2026/12/30 17:30
    private JsonNode findPredictionJson(String content) {
        String stripped = stripThinkingBlocks(content).trim();
        JsonNode node = scanJsonObjects(stripped);
        if (node == null && !stripped.equals(content.trim())) {
            node = scanJsonObjects(content);
        }
        return node;
    }

    // 注释：去掉 <think>...</think> 等思考过程标签
    // 时间：2026/12/30 17:30
    private String stripThinkingBlocks(String content) {
        if (content == null) {
            return "";
        }
        return THINK_BLOCK_PATTERN.matcher(content).replaceAll("");
    }

    // 注释：扫描文本中所有平衡的 JSON 对象，优先返回包含号码字段的对象
    // 时间：2026/12/30 17:30
    private JsonNode scanJsonObjects(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        JsonNode fallback = null;
        int from = 0;
        while (from < text.length()) {
            int start = text.indexOf('{', from);
            if (start < 0) {
                break;
            }
            int end = findBalancedBraceEnd(text, start);
            if (end > start) {
                JsonNode node = tryParseJson(text.substring(start, end + 1));
                if (node != null && node.isObject()) {
                    if (node.has("frontNumbers") && node.has("backNumbers")) {
                        return node;
                    }
                    if (fallback == null) {
                        fallback = node;
                    }
                }
            }
            from = start + 1;
        }
        return fallback;
    }

    // 注释：查找与起始左花括号匹配的右花括号位置（跳过字符串与转义字符）
    // 时间：2026/12/30 17:30
    private int findBalancedBraceEnd(String text, int start) {
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    // 注释：尝试解析 JSON，失败时清理尾随逗号与不可见字符后重试
    // 时间：2026/12/30 17:30
    private JsonNode tryParseJson(String jsonText) {
        try {
            return objectMapper.readTree(jsonText);
        } catch (Exception ignored) {
            // 继续尝试宽松修复
        }
        try {
            String repaired = jsonText
                    .replace("\uFEFF", "")
                    .replace("\u200B", "")
                    .replaceAll(",(\\s*[}\\]])", "$1");
            return objectMapper.readTree(repaired);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String buildRequestPrompt(String systemPrompt, String userPrompt) {
        return "[system]\n" + systemPrompt + "\n\n[user]\n" + userPrompt;
    }

    private String preview(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        String singleLine = value.replaceAll("\\s+", " ").trim();
        return truncate(singleLine, maxLen);
    }

    private String truncate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen) + "...";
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
