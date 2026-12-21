package com.flashcoupon.backend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("coupon_orders")
public class CouponOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private Long templateId;
    private String couponCode;
    private Integer status;
    private LocalDateTime expireTime;
    private LocalDateTime redeemedAt;
    private LocalDateTime createdAt;
}