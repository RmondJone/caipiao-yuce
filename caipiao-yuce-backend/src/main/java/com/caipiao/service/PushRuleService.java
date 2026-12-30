package com.caipiao.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caipiao.common.exception.BusinessException;
import com.caipiao.common.response.ResultCode;
import com.caipiao.domain.dto.push.PushConfigResponseDto;
import com.caipiao.domain.dto.push.PushRuleDto;
import com.caipiao.domain.dto.push.SavePushRuleParamDto;
import com.caipiao.domain.entity.PushRule;
import com.caipiao.lottery.LotteryType;
import com.caipiao.mapper.PushRuleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushRuleService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_RESULT_LENGTH = 500;

    private final PushRuleMapper pushRuleMapper;
    private final PushConfigService pushConfigService;

    public PushConfigResponseDto getConfig() {
        return PushConfigResponseDto.builder()
                .channels(pushConfigService.getChannels())
                .rules(listRules())
                .build();
    }

    public List<PushRuleDto> listRules() {
        List<PushRule> rules = pushRuleMapper.selectList(new LambdaQueryWrapper<PushRule>().orderByAsc(PushRule::getId));
        List<PushRuleDto> result = new ArrayList<>();
        if (rules != null) {
            for (PushRule rule : rules) {
                result.add(toDto(rule));
            }
        }
        return result;
    }

    public List<PushRule> getEnabledRules() {
        List<PushRule> rules = pushRuleMapper.selectList(
                new LambdaQueryWrapper<PushRule>().eq(PushRule::getEnabled, 1).orderByAsc(PushRule::getId));
        return rules == null ? new ArrayList<>() : rules;
    }

    public PushRule getRule(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "规则ID不能为空");
        }
        PushRule rule = pushRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "推送规则不存在或已删除");
        }
        return rule;
    }

    public void saveRule(SavePushRuleParamDto param) {
        String name = param.getName() == null ? "" : param.getName().trim();
        if (name.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "规则名称不能为空");
        }
        if (name.length() > 64) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "规则名称不能超过 64 个字符");
        }
        List<Integer> weekdays = normalizeWeekdays(param.getWeekdays());
        List<String> lotteryTypes = normalizeLotteryTypes(param.getLotteryTypes());
        List<String> channels = normalizeChannels(param.getChannels());
        int candidateCount = param.getCandidateCount() == null
                ? 5 : Math.max(1, Math.min(param.getCandidateCount(), 10));
        int llmHistoryCount = param.getLlmHistoryCount() == null
                ? 200 : Math.max(1, Math.min(param.getLlmHistoryCount(), 5000));

        if (param.getId() == null) {
            PushRule rule = new PushRule();
            rule.setName(name);
            rule.setEnabled(Boolean.FALSE.equals(param.getEnabled()) ? 0 : 1);
            rule.setWeekdays(joinIntegers(weekdays));
            rule.setPushTime(param.getPushTime().trim());
            rule.setLotteryTypes(String.join(",", lotteryTypes));
            rule.setIncludeLlm(Boolean.FALSE.equals(param.getIncludeLlm()) ? 0 : 1);
            rule.setCandidateCount(candidateCount);
            rule.setLlmHistoryCount(llmHistoryCount);
            rule.setChannels(String.join(",", channels));
            pushRuleMapper.insert(rule);
            log.info("新增定时预测推送规则: id={}, name={}, weekdays={}, time={}, channels={}",
                    rule.getId(), name, rule.getWeekdays(), rule.getPushTime(), rule.getChannels());
            return;
        }

        PushRule existing = getRule(param.getId());
        existing.setName(name);
        existing.setEnabled(Boolean.FALSE.equals(param.getEnabled()) ? 0 : 1);
        existing.setWeekdays(joinIntegers(weekdays));
        existing.setPushTime(param.getPushTime().trim());
        existing.setLotteryTypes(String.join(",", lotteryTypes));
        existing.setIncludeLlm(Boolean.FALSE.equals(param.getIncludeLlm()) ? 0 : 1);
        existing.setCandidateCount(candidateCount);
        existing.setLlmHistoryCount(llmHistoryCount);
        existing.setChannels(String.join(",", channels));
        pushRuleMapper.updateById(existing);
        log.info("更新定时预测推送规则: id={}, name={}, enabled={}, weekdays={}, time={}",
                existing.getId(), name, existing.getEnabled(), existing.getWeekdays(), existing.getPushTime());
    }

    public void deleteRule(Long id) {
        getRule(id);
        pushRuleMapper.deleteById(id);
        log.info("删除定时预测推送规则: id={}", id);
    }

    public void recordPushResult(Long ruleId, LocalDateTime pushTime, String resultSummary) {
        if (ruleId == null) {
            return;
        }
        PushRule update = new PushRule();
        update.setId(ruleId);
        update.setLastPushTime(pushTime);
        String summary = resultSummary == null ? "" : resultSummary;
        if (summary.length() > MAX_RESULT_LENGTH) {
            summary = summary.substring(0, MAX_RESULT_LENGTH);
        }
        update.setLastPushResult(summary);
        try {
            pushRuleMapper.updateById(update);
        } catch (Exception e) {
            log.warn("更新规则最近推送结果失败: ruleId={}, error={}", ruleId, e.getMessage());
        }
    }

    public List<Integer> parseWeekdays(String raw) {
        List<Integer> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }
        Set<Integer> unique = new TreeSet<>();
        for (String part : raw.split(",")) {
            try {
                int day = Integer.parseInt(part.trim());
                if (day >= 1 && day <= 7) {
                    unique.add(day);
                }
            } catch (NumberFormatException ignored) {
                // 忽略非法星期
            }
        }
        result.addAll(unique);
        return result;
    }

    public List<LotteryType> parseLotteryTypes(String raw) {
        Set<LotteryType> result = new LinkedHashSet<>();
        if (raw != null && !raw.isBlank()) {
            for (String part : raw.split(",")) {
                String code = part.trim().toUpperCase(Locale.ROOT);
                if (code.isEmpty()) {
                    continue;
                }
                try {
                    result.add(LotteryType.fromCode(code));
                } catch (Exception ignored) {
                    log.warn("忽略非法的规则彩种配置: {}", code);
                }
            }
        }
        return new ArrayList<>(result);
    }

    public List<String> parseChannels(String raw) {
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            String channel = part.trim().toUpperCase(Locale.ROOT);
            if (PushConfigService.CHANNEL_DINGTALK.equals(channel) || PushConfigService.CHANNEL_FEISHU.equals(channel)) {
                unique.add(channel);
            }
        }
        result.addAll(unique);
        return result;
    }

    private PushRuleDto toDto(PushRule rule) {
        List<String> lotteryTypes = new ArrayList<>();
        for (LotteryType type : parseLotteryTypes(rule.getLotteryTypes())) {
            lotteryTypes.add(type.getCode());
        }
        return PushRuleDto.builder()
                .id(rule.getId())
                .name(rule.getName())
                .enabled(rule.getEnabled() != null && rule.getEnabled() == 1)
                .weekdays(parseWeekdays(rule.getWeekdays()))
                .pushTime(rule.getPushTime())
                .lotteryTypes(lotteryTypes)
                .includeLlm(rule.getIncludeLlm() == null || rule.getIncludeLlm() == 1)
                .candidateCount(rule.getCandidateCount() == null ? 5 : rule.getCandidateCount())
                .llmHistoryCount(rule.getLlmHistoryCount() == null ? 200 : rule.getLlmHistoryCount())
                .channels(parseChannels(rule.getChannels()))
                .lastPushTime(rule.getLastPushTime() != null ? rule.getLastPushTime().format(DATE_TIME_FORMATTER) : "")
                .lastPushResult(rule.getLastPushResult() == null ? "" : rule.getLastPushResult())
                .build();
    }

    private List<Integer> normalizeWeekdays(List<Integer> weekdays) {
        if (weekdays == null || weekdays.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请至少选择一天推送");
        }
        Set<Integer> unique = new TreeSet<>();
        for (Integer day : weekdays) {
            if (day == null || day < 1 || day > 7) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "推送星期仅支持 1~7 (1=周一)");
            }
            unique.add(day);
        }
        return new ArrayList<>(unique);
    }

    private List<String> normalizeLotteryTypes(List<String> inputTypes) {
        if (inputTypes == null || inputTypes.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请至少选择一个预测彩种");
        }
        Set<LotteryType> resolved = new LinkedHashSet<>();
        for (String code : inputTypes) {
            resolved.add(LotteryType.fromCode(code));
        }
        List<String> result = new ArrayList<>();
        for (LotteryType type : resolved) {
            result.add(type.getCode());
        }
        return result;
    }

    private List<String> normalizeChannels(List<String> inputChannels) {
        if (inputChannels == null || inputChannels.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请至少选择一个推送渠道");
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String channel : inputChannels) {
            String normalized = channel == null ? "" : channel.trim().toUpperCase(Locale.ROOT);
            if (!PushConfigService.CHANNEL_DINGTALK.equals(normalized)
                    && !PushConfigService.CHANNEL_FEISHU.equals(normalized)) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                        "不支持的推送渠道: " + channel + "，仅支持 DINGTALK / FEISHU");
            }
            unique.add(normalized);
        }
        if (unique.size() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "每条推送规则只能选择一个推送渠道（钉钉或飞书）");
        }
        return new ArrayList<>(unique);
    }

    private String joinIntegers(List<Integer> values) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append(values.get(i));
        }
        return builder.toString();
    }
}
