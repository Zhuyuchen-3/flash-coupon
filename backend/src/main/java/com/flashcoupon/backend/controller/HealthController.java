package com.flashcoupon.backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final ConnectionFactory rabbitConnectionFactory;

    @GetMapping
    public Map<String, Object> check() {
        Map<String, Object> status = new LinkedHashMap<>();

        // 1. 测试 MySQL
        Integer dbOk = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        status.put("mysql", dbOk != null && dbOk == 1 ? "UP" : "DOWN");

        // 2. 测试 Redis
        redisTemplate.opsForValue().set("health:ping", "pong");
        String redisVal = redisTemplate.opsForValue().get("health:ping");
        status.put("redis", "pong".equals(redisVal) ? "UP" : "DOWN");

        // 3. 测试 RabbitMQ
        try (var conn = rabbitConnectionFactory.createConnection()) {
            status.put("rabbitmq", conn.isOpen() ? "UP" : "DOWN");
        }

        return status;
    }
}