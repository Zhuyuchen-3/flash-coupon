package com.flashcoupon.backend.common;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义接口限流注解：贴在任何 Controller 方法上即可开启按用户/IP 维度的防刷限流
 */

@Target(ElementType.METHOD)// 限制这个注解只能贴在“方法”上
@Retention(RetentionPolicy.RUNTIME) // 保留到运行期，这样拦截器在程序运行时才能通过反射读取它
public @interface RateLimit {
     /**
     * 时间窗口内允许的最大请求次数（默认 5 次）
     */
    int maxRequests() default 5;

    /**
     * 时间窗口长度，单位：秒（默认 10 秒）
     */

    int windowSeconds() default 10;

    
}
