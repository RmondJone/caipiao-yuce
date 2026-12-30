package com.caipiao.scheduler;

import com.caipiao.domain.dto.lottery.LotterySyncResultItemDto;
import com.caipiao.domain.dto.lottery.LotterySyncResponseDto;
import com.caipiao.service.LotteryDrawService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LotterySyncScheduler {

    private final LotteryDrawService lotteryDrawService;

    @Value("${caipiao.lottery.sync.enabled:true}")
    private boolean syncEnabled;

    @Scheduled(cron = "${caipiao.lottery.sync.cron:0 0/30 * * * ?}")
    public void scheduledSync() {
        if (!syncEnabled) {
            return;
        }
        try {
            LotterySyncResponseDto response = lotteryDrawService.sync(null, 1);
            for (LotterySyncResultItemDto item : response.getResults()) {
                log.info("定时同步开奖数据: type={}, success={}, message={}",
                        item.getLotteryType(), item.getSuccess(), item.getMessage());
            }
        } catch (Exception e) {
            log.warn("定时同步开奖数据异常: {}", e.getMessage());
        }
    }
}
