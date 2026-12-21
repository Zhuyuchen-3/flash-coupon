package com.flashcoupon.backend.service;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import com.flashcoupon.backend.entity.CouponTemplate;
import org.springframework.transaction.annotation.Transactional;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.flashcoupon.backend.common.BizException;
import com.flashcoupon.backend.config.RabbitMqConfig;
import com.flashcoupon.backend.dto.SeckillMessage;
import com.flashcoupon.backend.entity.CouponOrder;
import com.flashcoupon.backend.mapper.CouponOrderMapper;
import com.flashcoupon.backend.mapper.CouponTemplateMapper;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

import java.util.List;
import java.util.UUID;
import java.util.Arrays;
@Service 
@RequiredArgsConstructor
public class SeckillService {
    private final CouponOrderMapper orderMapper;
    private final CouponTemplateMapper templateMapper;

    private  final StringRedisTemplate redisTemplate;
    private  final RabbitTemplate rabbitTemplate;

    /**
 * 静态代码块加载 Lua 脚本：
 * 为什么用 static？因为脚本内容不会变，在类加载时读取一次放到内存即可，
 * 千万不要在每次抢券请求里重复读硬盘文件！
 */

    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;
    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("lua/seckill.lua")); // 指向 src/main/resources/lua/seckill.lua
        SECKILL_SCRIPT.setResultType(Long.class); // 必须指定 Long.class（Spring Data Redis 规定 Lua 返回的整数映射为 Java 的 Long）
    }

    public String seckillV2(Long templateId,Long userId)
    {
        String stockKey = "seckill:stock:" + templateId;
        String usersKey = "seckill:users:" + templateId;
        Long result = redisTemplate.execute(SECKILL_SCRIPT, Arrays.asList(stockKey, usersKey), String.valueOf(userId));

         if(result ==null || result ==-1L)
        {

        throw new BizException("活动尚未开始或未预热");

        }
        if(result==1L)
        {

        throw new BizException("手慢了，优惠券已抢光"); 

        }

         if (result == 2L) 
        {

        throw new BizException("您已领取过该优惠券");

        }


          // 4. 返回 0 表示抢券资格到手！立刻在内存里生成订单号和核销码
        String orderNo = "ORD" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        String couponCode = "CPN" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        
        SeckillMessage message = new SeckillMessage(orderNo, userId, templateId, couponCode);
        rabbitTemplate.convertAndSend(
            RabbitMqConfig.SECKILL_EXCHANGE,
            RabbitMqConfig.SECKILL_ROUTING_KEY,
            message.toPayload()
        );
        return orderNo;
    }
   

     @Transactional(rollbackFor = Exception.class)
     public CouponOrder seckillV1(Long templateId, Long userId) 
     {
        LocalDateTime now= LocalDateTime.now();
         // 1. 根据主键 ID 查询优惠券活动是否存在、是否处于上架状态（1-进行中）
        CouponTemplate template = templateMapper.selectById(templateId);
        if(template == null || template.getStatus()!=1)
        {
            throw new BizException("优惠券活动不存在或已下线");
        }

        if(now.isBefore(template.getStartTime())||now.isAfter(template.getEndTime()))
        {
            throw new BizException("不在活动抢购时间内");
        }

        if(template.getAvailableStock()<=0)
        {
            throw new BizException("手慢了，优惠券已抢光");
        }

        Long count =orderMapper.selectCount(new LambdaQueryWrapper<CouponOrder>().eq(CouponOrder::getUserId,userId).eq(CouponOrder::getTemplateId,templateId));

        if(count >0)
        {
            throw new BizException("您已领取过该优惠券");
        }

        template.setAvailableStock(template.getAvailableStock()-1);
        templateMapper.updateById(template);

        CouponOrder order =new CouponOrder();
        order.setOrderNo("ORD" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        order.setUserId(userId);
        order.setTemplateId(templateId);
        order.setCouponCode("CPN" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase());
        order.setStatus(0); //初始状态：0待核销;
        order.setExpireTime(now.plusMinutes(template.getValidMinutes()));
        orderMapper.insert(order);
        return order;
     }

         /**
          * 查询某用户领取的所有优惠券（按领取时间倒序）
          */
        public List<CouponOrder>listMyOrders(Long userId)
        {
            return orderMapper.selectList(new LambdaQueryWrapper<CouponOrder>().eq(CouponOrder::getUserId,userId).orderByDesc(CouponOrder::getCreatedAt));

        }

        /**
     * 核销优惠券
     * 【亮点】使用数据库 CAS 条件更新（Compare-And-Swap 乐观锁思想），彻底防止并发重复核销！
     */
        @Transactional(rollbackFor = Exception.class)
        public void redeem(String couponCode)
        {
            LocalDateTime now= LocalDateTime.now();
        // 等价 SQL：
        // UPDATE coupon_orders SET status = 1, redeemed_at = ?
        // WHERE coupon_code = ? AND status = 0 AND expire_time > ?
        // 返回值 updated 表示“实际被成功修改的行数”
            int updated =orderMapper.update(null,new LambdaUpdateWrapper<CouponOrder>().eq(CouponOrder::getCouponCode,couponCode).eq(CouponOrder::getStatus,0).gt(CouponOrder::getExpireTime,now).set(CouponOrder::getStatus,1).set(CouponOrder::getRedeemedAt,now));
            if (updated == 0 )
            {
                throw new BizException("核销失败：核销码无效、已使用或已过期");
            }

        }


}
