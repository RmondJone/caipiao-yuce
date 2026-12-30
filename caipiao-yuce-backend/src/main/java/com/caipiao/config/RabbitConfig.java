package com.caipiao.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String LOTTERY_EXCHANGE = "caipiao.lottery.exchange";
    public static final String LOTTERY_SYNC_QUEUE = "caipiao.lottery.sync.queue";
    public static final String LOTTERY_SYNC_ROUTING_KEY = "lottery.sync";

    @Bean
    public DirectExchange lotteryExchange() {
        return new DirectExchange(LOTTERY_EXCHANGE, true, false);
    }

    @Bean
    public Queue lotterySyncQueue() {
        return new Queue(LOTTERY_SYNC_QUEUE, true);
    }

    @Bean
    public Binding lotterySyncBinding(Queue lotterySyncQueue, DirectExchange lotteryExchange) {
        return BindingBuilder.bind(lotterySyncQueue).to(lotteryExchange).with(LOTTERY_SYNC_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
