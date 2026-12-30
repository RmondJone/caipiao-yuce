package com.caipiao.mq;

import com.caipiao.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LotterySyncNotifier {

    private final RabbitTemplate rabbitTemplate;

    public void notifySynced(LotterySyncMessage message) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.LOTTERY_EXCHANGE, RabbitConfig.LOTTERY_SYNC_ROUTING_KEY, message);
        } catch (Exception e) {
            log.warn("发送开奖同步 MQ 通知失败(不影响同步结果): {}", e.getMessage());
        }
    }
}
