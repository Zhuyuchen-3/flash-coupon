CREATE DATABASE IF NOT EXISTS flash_coupon DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE flash_coupon;

-- user表
CREATE TABLE users(
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE COMMENT '用户名',
    password_hash VARCHAR(128) NOT NULL COMMENT 'BCrypt加密密码',
    role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'USER / ADMIN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE =InnoDB COMMENT ='用户表';

-- 优惠卷活动模板表
CREATE TABLE coupon_templates(
   id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(128) NOT NULL COMMENT '活动标题',
    discount_cents INT NOT NULL COMMENT '立减金额(单位:分)',
    min_spend_cents INT NOT NULL DEFAULT 0 COMMENT '满减门槛(单位:分)',
    total_stock INT NOT NULL COMMENT '总发行库存',
    available_stock INT NOT NULL COMMENT '剩余可用库存',
    start_time DATETIME NOT NULL COMMENT '开抢时间',
    end_time DATETIME NOT NULL COMMENT '结束时间',
    valid_minutes INT NOT NULL DEFAULT 15 COMMENT '领取后有效分钟数(超时自动释放)',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '0-未开始 1-进行中 2-已结束',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status_time (status, start_time, end_time)

)ENGINE=InnoDB COMMENT='优惠券活动模板表';

-- 用户领券订单表
CREATE TABLE coupon_orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL UNIQUE COMMENT '全局唯一订单号',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    template_id BIGINT NOT NULL COMMENT '优惠券模板ID',
    coupon_code VARCHAR(32) NOT NULL UNIQUE COMMENT '核销码',
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0-待核销 1-已核销 2-已过期 3-已取消',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    redeemed_at DATETIME NULL COMMENT '核销时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_template (user_id, template_id),
    INDEX idx_user_created (user_id, created_at DESC),
    INDEX idx_template_status (template_id, status)
) ENGINE=InnoDB COMMENT='用户抢券订单表';