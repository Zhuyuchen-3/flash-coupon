package com.flashcoupon.backend.config;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration


/**
 * L1 本地缓存（Caffeine）配置类
 * 作用：在 JVM 内存中开辟一块受控大小的缓存空间，抗住超高频活动详情查询
 */
public class CacheConfig {
    @Bean
    public Cache<Long,Object> templateLocalCache()
{
        /**
     * 注册活动详情本地缓存 Bean
     * Key: 活动 ID（Long）
     * Value: Object（命中真实数据时存 CouponTemplate；防缓存穿透时存哨兵字符串 "NULL"）
     */
    return Caffeine.newBuilder().maximumSize(1000).expireAfterWrite(Duration.ofSeconds(30)).build();
     // 最多缓存 1000 个热点活动，超出后按 W-TinyLFU（近似最不常用）算法自动淘汰，防止内存溢出 (OOM)

      // 写入 30 秒后自动过期：本地缓存 TTL 不能太长，否则多实例部署时数据更新延迟会过大
}

}
