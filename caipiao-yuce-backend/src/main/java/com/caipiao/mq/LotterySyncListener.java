package com.caipiao.mq;

import com.caipiao.config.RabbitConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LotterySyncListener {

    @RabbitListener(queues = RabbitConfig.LOTTERY_SYNC_QUEUE)
    public void onLotterySynced(LotterySyncMessage message) {
        if (message == null) {
            return;
        }
        log.info("收到开奖同步通知: type={}, fetched={}, inserted={}, updated={}, success={}, time={}",
                message.getLotteryType(), message.getFetched(), message.getInserted(),
                message.getUpdated(), message.isSuccess(), message.getSyncedAt());
    }
}
