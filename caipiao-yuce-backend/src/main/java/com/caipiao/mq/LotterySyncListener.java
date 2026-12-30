package com.caipiao.mq;

import com.caipiao.config.RabbitConfig;
import com.caipiao.service.PredictionWinNotifyService;
import com.caipiao.service.UserNumberWinNotifyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LotterySyncListener {

    private final PredictionWinNotifyService predictionWinNotifyService;
    private final UserNumberWinNotifyService userNumberWinNotifyService;

    @RabbitListener(queues = RabbitConfig.LOTTERY_SYNC_QUEUE)
    public void onLotterySynced(LotterySyncMessage message) {
        if (message == null) {
            return;
        }
        log.info("收到开奖同步通知: type={}, fetched={}, inserted={}, updated={}, success={}, time={}",
                message.getLotteryType(), message.getFetched(), message.getInserted(),
                message.getUpdated(), message.isSuccess(), message.getSyncedAt());
        if (!message.isSuccess()) {
            return;
        }
        try {
            predictionWinNotifyService.checkAndNotify(message.getLotteryType());
        } catch (Exception e) {
            log.warn("开奖后预测中奖核验异常: type={}, error={}", message.getLotteryType(), e.getMessage());
        }
        try {
            userNumberWinNotifyService.checkAndNotify(message.getLotteryType());
        } catch (Exception e) {
            log.warn("开奖后号码簿中奖核验异常: type={}, error={}", message.getLotteryType(), e.getMessage());
        }
    }
}
