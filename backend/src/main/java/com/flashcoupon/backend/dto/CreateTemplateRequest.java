package com.flashcoupon.backend.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateTemplateRequest {
      @NotBlank(message = "活动标题不能为空")
    private String title;

    @NotNull(message = "立减金额不能为空")
    @Min(value = 1, message = "立减金额必须大于0分")
    private Integer discountCents;

    @NotNull
    @Min(value = 0, message = "满减门槛不能为负数")
    private Integer minSpendCents;

    @NotNull
    @Min(value = 1, message = "总库存至少为1")
    private Integer totalStock;

    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;

    @Min(value = 1, message = "有效期至少1分钟")
    private Integer validMinutes = 15;
}
