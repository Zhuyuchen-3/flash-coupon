-- 秒杀核心原子脚本：一次性完成“库存校验 + 一人一单校验 + 扣库存 + 记名单”
-- KEYS[1]: 库存 key，例如 "seckill:stock:3"（String 类型，存剩余数量）
-- KEYS[2]: 已领取用户集合 key，例如 "seckill:users:3"（Set 类型，查询 O(1)）
-- ARGV[1]: 当前用户的 userId，例如 "10001"
--
-- 返回值约定（返回给 Java 时统一为 Long 类型）：
--   -1 : 活动未预热（Redis 中找不到库存 key）
--    1 : 库存不足（已抢光）
--    2 : 重复下单（该用户已经领取过）
--    0 : 抢购成功！
-- ============================================================
local stockStr = redis.call('GET',KEYS[1])
if (not stockStr) then
    return -1
end

local stock =tonumber(stockStr)
if (stock<=0) then
    return 1
end 

if (redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1) then
    return 2
end 

redis.call("DECR",KEYS[1])
redis.call("SADD",KEYS[2],ARGV[1])

return 0