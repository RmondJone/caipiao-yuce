package com.caipiao.scheduler;

import com.caipiao.domain.dto.push.PushExecuteResultDto;
import com.caipiao.domain.entity.PushRule;
import com.caipiao.service.PredictionPushService;
import com.caipiao.service.PushRuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class PredictionPushScheduler {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final String EXECUTED_KEY_PREFIX = "caipiao:predict:push:executed:";

    private final PushRuleService pushRuleService;
    private final PredictionPushService predictionPushService;
    private final StringRedisTemplate redisTemplate;

    private final Map<Long, String> lastExecutedSlotByRule = new ConcurrentHashMap<>();

    @Scheduled(cron = "${caipiao.predict.push.check-cron:0 * * * * ?}")
    public void checkAndRunDailyPush() {
        LocalDateTime now = LocalDateTime.now();
        int weekday = now.getDayOfWeek().getValue();
        String currentTime = now.format(TIME_FORMATTER);

        List<PushRule> enabledRules = pushRuleService.getEnabledRules();
        for (PushRule rule : enabledRules) {
            if (!currentTime.equals(rule.getPushTime())) {
                continue;
            }
            List<Integer> weekdays = pushRuleService.parseWeekdays(rule.getWeekdays());
            if (!weekdays.contains(weekday)) {
                continue;
            }
            String dateText = now.format(DATE_FORMATTER);
            if (!acquireSlot(rule.getId(), dateText + " " + currentTime)) {
                continue;
            }
            try {
                PushExecuteResultDto result = predictionPushService.runRule(rule.getId());
                log.info("定时预测推送规则执行完成: ruleId={}, ruleName={}, success={}, message={}",
                        rule.getId(), rule.getName(), result.getSuccess(), result.getMessage());
            } catch (Exception e) {
                log.warn("定时预测推送规则执行异常: ruleId={}, error={}", rule.getId(), e.getMessage());
                pushRuleService.recordPushResult(rule.getId(), now, "定时推送执行异常: " + e.getMessage());
            }
        }
    }

    private boolean acquireSlot(Long ruleId, String slot) {
        String key = EXECUTED_KEY_PREFIX + ruleId + ":" + slot.replace(" ", "-");
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofHours(26));
            if (Boolean.FALSE.equals(acquired)) {
                return false;
            }
            lastExecutedSlotByRule.put(ruleId, slot);
            return true;
        } catch (Exception e) {
            log.warn("定时预测推送 Redis 去重异常，降级为内存去重: {}", e.getMessage());
            String previous = lastExecutedSlotByRule.put(ruleId, slot);
            return !slot.equals(previous);
        }
    }
}
