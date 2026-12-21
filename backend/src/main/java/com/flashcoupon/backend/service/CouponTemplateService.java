package com.flashcoupon.backend.service;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flashcoupon.backend.common.BizException;
import com.flashcoupon.backend.dto.CreateTemplateRequest;
import com.flashcoupon.backend.entity.CouponTemplate;
import com.flashcoupon.backend.mapper.CouponTemplateMapper;
import lombok.RequiredArgsConstructor;
import java.time.Duration;
import java.time.LocalDateTime;
@Service
@RequiredArgsConstructor
public class CouponTemplateService {

      private  final Cache<Long,Object> templateLocalCache;//L1 caffeine 
      private  static final String NULL_MARKER="NULL";// 哨兵常量：用来标记“数据库里确实没有这个 ID”，专门防御缓存穿透
      private static final String DETAIL_KEY_PREFIX = "coupon:detail:";// Redis 详情缓存 Key 前缀（统一常量，杜绝拼写不一致！）

  
      //【V1 朴素版读接口】每次直接查 MySQL（用作压测对比基线）
      public CouponTemplate getDetailV1(Long id)
      {
        CouponTemplate t=templateMapper.selectById(id);
        if(t==null)
        {

          throw new BizException(404, "优惠券活动不存在");      

        }
        return t;
      }


//链路：L1 (Caffeine) -> L2 (Redis Hash) -> L3 (MySQL) + 空值防穿透 + 随机 TTL 防雪崩
      public  CouponTemplate getDetailV2(Long id)
      {


        //L1
        Object localVal=templateLocalCache.getIfPresent(id);//先查L1
        if(localVal !=null)
        {
          if(NULL_MARKER.equals(localVal)){
            throw new BizException(404, "优惠券活动不存在");
          }
          return (CouponTemplate) localVal;
        }



          //L1 未命中，再查 L2：Redis Hash 缓存（毫秒级） 
        String redisKey=DETAIL_KEY_PREFIX + id;
        Map<Object,Object>hash =redisTemplate.opsForHash().entries(redisKey);
        if(!hash.isEmpty())
        {
          if("1".equals(hash.get("_null")))
          {
            templateLocalCache.put(id,NULL_MARKER);//回填L1，下次连redis都不用查
            throw new BizException(404,"优惠卷活动不存在");
          }
          CouponTemplate cached=mapToTemplate(hash);
          templateLocalCache.put(id,cached);
          return cached;

        }

        //L1/L2都没命中则最后回源查L3 MySQL

        CouponTemplate dbTemplate=templateMapper.selectById(id);
        if(dbTemplate==null)
        {
          redisTemplate.opsForHash().put(redisKey,"_null","1");
          redisTemplate.expire(redisKey, Duration.ofSeconds(60));
          templateLocalCache.put(id,NULL_MARKER);
          throw new BizException(404, "优惠券活动不存在");
        }

        //防止缓存雪崩
        long randomSeconds=600+ThreadLocalRandom.current().nextLong(121);
        redisTemplate.opsForHash().putAll(redisKey, templateToMap(dbTemplate));
        redisTemplate.expire(redisKey, Duration.ofSeconds(randomSeconds));
         // 回填 L1 本地缓存
        templateLocalCache.put(id, dbTemplate);
        return dbTemplate;

      }


      private Map<String,String> templateToMap(CouponTemplate t)
      {
          Map<String,String> map = new HashMap<>();
          map.put("id", String.valueOf(t.getId()));
          map.put("title", t.getTitle());
          map.put("discountCents", String.valueOf(t.getDiscountCents()));
          map.put("minSpendCents", String.valueOf(t.getMinSpendCents()));
          map.put("totalStock", String.valueOf(t.getTotalStock()));
          map.put("availableStock", String.valueOf(t.getAvailableStock()));
          map.put("startTime", t.getStartTime().toString());
          map.put("endTime", t.getEndTime().toString());
          map.put("validMinutes", String.valueOf(t.getValidMinutes()));
          map.put("status", String.valueOf(t.getStatus()));
          return map;
      }

      private CouponTemplate mapToTemplate(Map<Object, Object> map) 
      {
          CouponTemplate t = new CouponTemplate();
          t.setId(Long.valueOf((String) map.get("id")));
          t.setTitle((String) map.get("title"));
          t.setDiscountCents(Integer.valueOf((String) map.get("discountCents")));
          t.setMinSpendCents(Integer.valueOf((String) map.get("minSpendCents")));
          t.setTotalStock(Integer.valueOf((String) map.get("totalStock")));
          t.setAvailableStock(Integer.valueOf((String) map.get("availableStock")));
          t.setStartTime(LocalDateTime.parse((String) map.get("startTime")));
          t.setEndTime(LocalDateTime.parse((String) map.get("endTime")));
          t.setValidMinutes(Integer.valueOf((String) map.get("validMinutes")));
          t.setStatus(Integer.valueOf((String) map.get("status")));
          return t;
      }




     
     
     private final CouponTemplateMapper templateMapper;

       public CouponTemplate create(CreateTemplateRequest req)
       {
        if(!req.getEndTime().isAfter(req.getStartTime()))
        {
               throw new BizException("结束时间必须晚于开始时间");
        }
          CouponTemplate t = new CouponTemplate();
        t.setTitle(req.getTitle());
        t.setDiscountCents(req.getDiscountCents());
        t.setMinSpendCents(req.getMinSpendCents());
        t.setTotalStock(req.getTotalStock());
        t.setAvailableStock(req.getTotalStock()); // 初始剩余库存 = 总库存
        t.setStartTime(req.getStartTime());
        t.setEndTime(req.getEndTime());
        t.setValidMinutes(req.getValidMinutes() != null ? req.getValidMinutes() : 15);
        t.setStatus(1); // 1-进行中（简化演示）
        templateMapper.insert(t);
        return t;
       }
       public List<CouponTemplate> listAll() {
        // LambdaQueryWrapper 用方法引用代替手写字符串列名，字段改名时编译期就能报错！
        return templateMapper.selectList(
                new LambdaQueryWrapper<CouponTemplate>().orderByDesc(CouponTemplate::getId)
        );
    }

        private final StringRedisTemplate redisTemplate; 
        public void warmStock(Long templateId)
        {
          CouponTemplate template=templateMapper.selectById(templateId);
          if(template == null ||template.getStatus()!=1)
          {
               throw new BizException("活动不存在或已下线，无法预热");
          }

          String stockKey="seckill:stock:"+templateId;
          String usersKey="seckill:users:"+templateId;
          redisTemplate.opsForValue().set(
            stockKey,String.valueOf(template.getAvailableStock()),Duration.ofHours(24)
          );

           redisTemplate.delete(usersKey);
        }  
}


