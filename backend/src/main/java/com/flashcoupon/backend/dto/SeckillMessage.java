package com.flashcoupon.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 放入 RabbitMQ 队列中的秒杀下单消息载体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor


public class SeckillMessage {
    private String orderNo;
    private Long userId;
    private Long templateId;
    private String couponCode; 
    

    public String toPayload()
    {
        return orderNo + "|" + userId + "|" + templateId + "|" + couponCode;
    }
    public static  SeckillMessage fromPayload(String payload)
    {
        String[] parts=payload.split("\\|");
        return new SeckillMessage(
            parts[0],
            Long.valueOf(parts[1]),
            Long.valueOf(parts[2]),
            parts[3]
        );
    }
}
