package com.caipiao.scheduler;

import com.caipiao.domain.dto.push.PushExecuteResultDto;
import com.caipiao.service.PredictionPushService;
import com.caipiao.service.PushConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component
@RequiredArgsConstructor
public class PredictionPushScheduler {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final String EXECUTED_KEY_PREFIX = "caipiao:predict:push:executed:";

    private final PushConfigService pushConfigService;
    private final PredictionPushService predictionPushService;
    private final StringRedisTemplate redisTemplate;

    private final AtomicReference<String> lastExecutedSlot = new AtomicReference<>();

    @Scheduled(cron = "${caipiao.predict.push.check-cron:0 * * * * ?}")
    public void checkAndRunDailyPush() {
        if (!pushConfigService.isEnabled()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        String currentTime = now.format(TIME_FORMATTER);
        if (!currentTime.equals(pushConfigService.getPushTime())) {
            return;
        }
        String slot = now.format(DATE_FORMATTER) + " " + currentTime;
        if (!acquireSlot(slot)) {
            return;
        }
        try {
            PushExecuteResultDto result = predictionPushService.runPush(null);
            log.info("定时预测推送执行完成: slot={}, success={}, message={}", slot, result.getSuccess(), result.getMessage());
        } catch (Exception e) {
            log.warn("定时预测推送执行异常: slot={}, error={}", slot, e.getMessage());
        }
    }

    private boolean acquireSlot(String slot) {
        String key = EXECUTED_KEY_PREFIX + slot.replace(" ", "-");
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofHours(26));
            if (Boolean.FALSE.equals(acquired)) {
                return false;
            }
            lastExecutedSlot.set(slot);
            return true;
        } catch (Exception e) {
            log.warn("定时预测推送 Redis 去重异常，降级为内存去重: {}", e.getMessage());
            String previous = lastExecutedSlot.getAndSet(slot);
            return !slot.equals(previous);
        }
    }
}
