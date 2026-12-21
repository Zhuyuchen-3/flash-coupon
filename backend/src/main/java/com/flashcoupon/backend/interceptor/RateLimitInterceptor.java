package com.flashcoupon.backend.interceptor;

import java.util.Collections;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.handler.HandlerMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.flashcoupon.backend.common.BizException;
import com.flashcoupon.backend.common.RateLimit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * 接口防刷限流拦截器
 * 执行时机：HTTP 请求进入 Controller 方法之前（preHandle）
 */

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor{
    private final StringRedisTemplate redisTemplate;

    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT;
    static{
        RATE_LIMIT_SCRIPT = new DefaultRedisScript<>();
        RATE_LIMIT_SCRIPT.setLocation(new ClassPathResource("lua/rate_limit.lua"));
        RATE_LIMIT_SCRIPT.setResultType(Long.class);
    }

       /**
     * preHandle 返回 true 表示放行进入 Controller；抛异常或返回 false 表示直接拦截
     */

       @Override
       public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler)
       {
        if(!(handler instanceof HandlerMethod handlerMethod))
        {
            return true;
        }
        RateLimit rateLimit=handlerMethod.getMethodAnnotation(RateLimit.class);
        if(rateLimit==null)
        {
            return true;
        }
        String userId=request.getParameter("userId");
        String identity = (userId != null && !userId.isBlank())
                ? "user:" + userId
                : "ip:" + request.getRemoteAddr();

        String key="ratelimit:"+request.getRequestURI() + ":" + identity;

        Long allowed = redisTemplate.execute(
                RATE_LIMIT_SCRIPT,
                Collections.singletonList(key),
                String.valueOf(rateLimit.maxRequests()),
                String.valueOf(rateLimit.windowSeconds())
        );
        if (allowed == null || allowed == 0L) 
        {
            throw new BizException(429, "请求过于频繁，请稍后再试");
        }

        return true;
    }

       }

    

