package com.caipiao.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caipiao.config.dynamic.DynamicConfigService;
import com.caipiao.domain.entity.PredictionRecord;
import com.caipiao.mapper.PredictionRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataRetentionScheduler {

    private static final String KEY_RETENTION_DAYS = "PREDICTION_RETENTION_DAYS";
    private static final int DEFAULT_RETENTION_DAYS = 90;
    private static final int DELETE_BATCH_SIZE = 500;
    private static final int MAX_DELETE_BATCHES = 100;

    private final PredictionRecordMapper predictionRecordMapper;
    private final DynamicConfigService configService;

    // 注释：每日清理超过保留期的预测历史，防止预测记录表与磁盘占用无限增长
    // 时间：2026/12/31 00:10
    @Scheduled(cron = "${caipiao.data.retention.cron:0 30 3 * * ?}")
    public void cleanupPredictionHistory() {
        int retentionDays = resolveRetentionDays();
        if (retentionDays <= 0) {
            return;
        }
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        int totalDeleted = 0;
        for (int i = 0; i < MAX_DELETE_BATCHES; i++) {
            int deleted = predictionRecordMapper.delete(new LambdaQueryWrapper<PredictionRecord>()
                    .lt(PredictionRecord::getCreateTime, cutoff)
                    .last("LIMIT " + DELETE_BATCH_SIZE));
            totalDeleted += deleted;
            if (deleted < DELETE_BATCH_SIZE) {
                break;
            }
        }
        if (totalDeleted > 0) {
            log.info("预测历史清理完成: retentionDays={}, cutoff={}, deleted={}",
                    retentionDays, cutoff, totalDeleted);
        }
    }

    private int resolveRetentionDays() {
        String raw = configService.getConfig(KEY_RETENTION_DAYS, String.valueOf(DEFAULT_RETENTION_DAYS));
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception e) {
            return DEFAULT_RETENTION_DAYS;
        }
    }
}
