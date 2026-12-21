package com.flashcoupon.backend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("coupon_templates")
public class CouponTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private Integer discountCents;
    private Integer minSpendCents;
    private Integer totalStock;
    private Integer availableStock;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer validMinutes;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}