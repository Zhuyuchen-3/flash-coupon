package com.flashcoupon.backend.controller;

import com.flashcoupon.backend.common.Result;
import com.flashcoupon.backend.entity.CouponOrder;
import com.flashcoupon.backend.service.SeckillService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 抢券、查券与核销 HTTP 接口层
 */
@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;

    /**
     * V1 抢券接口：POST http://localhost:8080/api/seckill/v1/1?userId=1
     * @PathVariable 从 URL 路径的 {templateId} 里取值（这里是 1）
     * @RequestParam 从 URL 问号后面的查询参数 ?userId=1 里取值（这里是 1）
     */
    @PostMapping("/v1/{templateId}")
    public Result<CouponOrder> seckillV1(@PathVariable Long templateId, @RequestParam Long userId) {
        return Result.ok(seckillService.seckillV1(templateId, userId));
    }

    /**
     * 查我的券包：GET http://localhost:8080/api/seckill/my?userId=1
     */
    @GetMapping("/my")
    public Result<List<CouponOrder>> myOrders(@RequestParam Long userId) {
        return Result.ok(seckillService.listMyOrders(userId));
    }

    /**
     * 核销优惠券：POST http://localhost:8080/api/seckill/redeem?couponCode=CPNxxxx
     */
    @PostMapping("/redeem")
    public Result<String> redeem(@RequestParam String couponCode) {
        seckillService.redeem(couponCode);
        return Result.ok("核销成功");
    }

    @PostMapping("/v2/{templateId}")
    public Result<String> seckillV2(@PathVariable Long templateId, @RequestParam Long userId) {
    return Result.ok(seckillService.seckillV2(templateId, userId));
}

}