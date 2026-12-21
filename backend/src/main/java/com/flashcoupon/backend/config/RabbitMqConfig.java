package com.flashcoupon.backend.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.Binding;

/**
 * RabbitMQ 基础设施配置类
 * 作用：Spring Boot 启动并连上 RabbitMQ 后，自动在 RabbitMQ 服务器里创建好交换机、队列和绑定关系（不用手动去后台点）
 */

@Configuration
public class RabbitMqConfig {
    public static final String SECKILL_EXCHANGE = "flashcoupon.seckill.exchange";
    public static final String SECKILL_QUEUE = "flashcoupon.seckill.queue";
    public static final String SECKILL_ROUTING_KEY = "seckill.order";


    @Bean
    public DirectExchange seckillExchange()
    {
        return new DirectExchange(SECKILL_EXCHANGE,true,false);
    }

    @Bean
    public Queue seckillQueue() {
        return new Queue(SECKILL_QUEUE, true);
    }
  @Bean
    public Binding seckillBinding(Queue seckillQueue, DirectExchange seckillExchange) {
        return BindingBuilder.bind(seckillQueue).to(seckillExchange).with(SECKILL_ROUTING_KEY);
    }

}
