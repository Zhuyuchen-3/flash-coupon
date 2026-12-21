package com.flashcoupon.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flashcoupon.backend.entity.CouponOrder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CouponOrderMapper extends BaseMapper<CouponOrder> {
}