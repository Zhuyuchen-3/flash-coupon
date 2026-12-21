package com.flashcoupon.backend.mq;

import java.time.LocalDateTime;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.flashcoupon.backend.config.RabbitMqConfig;
import com.flashcoupon.backend.dto.SeckillMessage;
import com.flashcoupon.backend.entity.CouponOrder;
import com.flashcoupon.backend.entity.CouponTemplate;
import com.flashcoupon.backend.mapper.CouponOrderMapper;
import com.flashcoupon.backend.mapper.CouponTemplateMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 秒杀订单异步消费者
 * 职责：监听 RabbitMQ 队列，把 Redis 抢到资格的用户订单平稳、安全、幂等地落库到 MySQL
 */

@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillOrderConsumer {
    private final CouponOrderMapper orderMapper;
    private final CouponTemplateMapper templateMapper;


     /**
     * @RabbitListener：只要 SECKILL_QUEUE 队列里有新消息进来，Spring 就会自动调用这个方法消费它
     * concurrency = "4"：开 4 个消费者线程并发从队列里取消息写库，既能加速落库，又不会把 MySQL 的 10 个连接池打爆！
     */

     @RabbitListener(queues = RabbitMqConfig.SECKILL_QUEUE,concurrency = "4")
     @Transactional(rollbackFor = Exception.class)
     public void handleSeckillOrder(String payload)
     {
        SeckillMessage msg=SeckillMessage.fromPayload(payload);
        CouponTemplate template=templateMapper.selectById(msg.getTemplateId());
        int validMinutes =(template!=null && template.getValidMinutes()!=null)? template.getValidMinutes():30;
        CouponOrder order = new CouponOrder();
        order.setOrderNo(msg.getOrderNo());
        order.setUserId(msg.getUserId());
        order.setTemplateId(msg.getTemplateId());
        order.setCouponCode(msg.getCouponCode());
        order.setStatus(0); // 0-待核销
        order.setExpireTime(LocalDateTime.now().plusMinutes(validMinutes));

        try{
            orderMapper.insert(order);
        }catch(DuplicateKeyException e)
        {

             // 如果 RabbitMQ 重发了同一条消息，触发唯一索引冲突 -> 直接安全忽略，绝不重复扣库存！
            log.warn("检测到重复消费消息，已幂等忽略: userId={}, templateId={}", msg.getUserId(), msg.getTemplateId());
            return;
        }

        int updated=templateMapper.update(null,new LambdaUpdateWrapper<CouponTemplate>().eq(CouponTemplate::getId,msg.getTemplateId()).gt(CouponTemplate::getAvailableStock,0).setSql("available_stock = available_stock - 1"));
        if (updated == 0)
        {
            log.error("MySQL 库存扣减失败（库存不足），触发事务回滚: templateId={}", msg.getTemplateId());
            throw new IllegalStateException("MySQL 库存不足");
        }
       
     }

}



