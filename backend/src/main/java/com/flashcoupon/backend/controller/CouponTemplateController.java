package com.flashcoupon.backend.controller;

import com.flashcoupon.backend.common.Result;
import com.flashcoupon.backend.dto.CreateTemplateRequest;
import com.flashcoupon.backend.entity.CouponTemplate;
import com.flashcoupon.backend.service.CouponTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 优惠券活动管理 HTTP 接口层（Controller 只负责接请求和返结果，不写业务逻辑）
 */
@RestController // = @Controller + @ResponseBody：表示这是接口类，且每个方法的返回值都会自动序列化成 JSON 字符串
@RequestMapping("/api/templates") // 统一接口路径前缀，类里所有接口都挂在 /api/templates 下面
@RequiredArgsConstructor // 自动生成构造器，注入 templateService
public class CouponTemplateController {

    private final CouponTemplateService templateService;

    /**
     * 创建活动接口：POST http://localhost:8080/api/templates
     * @Valid       触发 DTO 类里写的 @NotBlank / @Min 等校验规则，不通过直接抛出异常给全局异常处理器
     * @RequestBody 把前端 HTTP 请求体里的 JSON 字符串，自动反序列化成 CreateTemplateRequest Java 对象
     */
    @PostMapping
    public Result<CouponTemplate> create(@Valid @RequestBody CreateTemplateRequest req) {
        return Result.ok(templateService.create(req));
    }

    /**
     * 查询活动列表接口：GET http://localhost:8080/api/templates
     */
    @GetMapping
    public Result<List<CouponTemplate>> list() {
        return Result.ok(templateService.listAll());
    }

    @PostMapping("/{id}/warmup")
    public Result<String> warmUp(@PathVariable Long id)
    {
        templateService.warmStock(id);
        return Result.ok("活动"+ id + "库存预热成功" );
    }


    @GetMapping("/v1/{id}")
    public Result<CouponTemplate> detailV1(@PathVariable Long id) 
    {
    return Result.ok(templateService.getDetailV1(id));
    }
    
    @GetMapping("/v2/{id}")
    public Result<CouponTemplate> detailV2(@PathVariable Long id)
    {
    return Result.ok(templateService.getDetailV2(id));
    }
}