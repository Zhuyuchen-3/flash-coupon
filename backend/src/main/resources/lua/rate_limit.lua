-- ============================================================
-- Redis 原子计数限流脚本（固定时间窗口）
-- KEYS[1]: 限流 key，例如 "ratelimit:/api/seckill/v2/3:user:888"
-- ARGV[1]: 时间窗口内允许的最大请求数，例如 "3"
-- ARGV[2]: 时间窗口秒数，例如 "10"
-- 返回值：1 = 放行；0 = 触发限流（拒绝请求）
-- ============================================================

local current=redis.call('INCR',KEYS[1])
if(current == 1 ) then
    redis.call('EXPIRE',KEYS[1],tonumber(ARGV[2]))
end

if(current>tonumber(ARGV[1])) then
    return 0
end
return 1  --放行