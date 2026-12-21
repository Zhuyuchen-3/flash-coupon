/**
 * FlashCoupon 高并发秒杀压测脚本（基于 Node.js 原生 fetch，无需安装任何第三方包）
 * 用法：node benchmark/load_test.mjs <版本 v1/v2> <活动ID> <总并发请求数>
 * 示例：node benchmark/load_test.mjs v1 2 500
 */

// 1. 从命令行读取参数，如果没传就使用默认值
const version = process.argv[2] || "v1";       // 接口版本：v1 / v2
const templateId = process.argv[3] || "2";     // 要抢购的活动 ID
const totalRequests = Number(process.argv[4] || 500); // 模拟同时涌入的用户数
const baseUserId = 10000;                      // 起始用户 ID（确保每个请求都是不同用户，绕过一人一单）

// 2. 定义统计计数器
let bizSuccess = 0; // 抢券成功数（后端返回 JSON 中 code === 200）
let bizFail = 0;    // 正常业务拦截数（如“已抢光”、“已领取”，code !== 200）
let httpError = 0;  // 系统崩溃/超时/网络异常数（HTTP 状态码不是 200 或直接断连）
const latencies = []; // 记录每一个请求的耗时（单位：毫秒），用于计算 P50/P95/P99

/**
 * 发送单个用户的抢券请求
 */
async function sendOne(userId) {
  const url = `http://localhost:8080/api/seckill/${version}/${templateId}?userId=${userId}`;
  const start = performance.now(); // 高精度计时开始
  try {
    const res = await fetch(url, { method: "POST" });
    const cost = performance.now() - start; // 计算单次耗时
    latencies.push(cost);

    if (!res.ok) {
      // HTTP 层报错（如 500/502/503）
      httpError++;
      return;
    }
    const json = await res.json();
    if (json.code === 200) {
      bizSuccess++; // 抢到了！
    } else {
      bizFail++;    // 被正常拦截（已抢光/重复领取/系统繁忙等）
    }
  } catch (err) {
    // 连接被拒绝、超时、socket 挂断等异常
    httpError++;
  }
}

/**
 * 计算百分位延迟（例如 p = 0.99 表示 P99）
 */
function percentile(sortedArr, p) {
  if (sortedArr.length === 0) return 0;
  const idx = Math.min(sortedArr.length - 1, Math.floor(sortedArr.length * p));
  return sortedArr[idx];
}

/**
 * 主函数：同时发出所有请求并打印报告
 */
async function main() {
  console.log(`\n🚀 开始压测：版本=${version} | 活动ID=${templateId} | 并发用户数=${totalRequests}`);

  // 预先构造 500 个请求 Promise 数组（Promise.all 会让它们在同一瞬间并发发出）
  const tasks = [];
  const allStart = performance.now();
  for (let i = 0; i < totalRequests; i++) {
    tasks.push(sendOne(baseUserId + i));
  }

  // 等待全部请求完成
  await Promise.all(tasks);
  const totalSec = (performance.now() - allStart) / 1000; // 总耗时（秒）

  // 把耗时数组从小到大排序，用来算分位数
  latencies.sort((a, b) => a - b);
  const avg = latencies.reduce((sum, v) => sum + v, 0) / (latencies.length || 1);
  const qps = totalRequests / totalSec;

  // 打印压测成绩单
  console.log("================ 压测结果 ================");
  console.log(`总请求数:      ${totalRequests}`);
  console.log(`总耗时:        ${totalSec.toFixed(3)} s`);
  console.log(`吞吐量 (QPS):  ${qps.toFixed(1)} req/s`);
  console.log(`抢券成功(200): ${bizSuccess}`);
  console.log(`业务拦截:      ${bizFail}`);
  console.log(`网络/HTTP异常: ${httpError}`);
  console.log(`平均延迟:      ${avg.toFixed(1)} ms`);
  console.log(`P50 延迟:      ${percentile(latencies, 0.5).toFixed(1)} ms`);
  console.log(`P95 延迟:      ${percentile(latencies, 0.95).toFixed(1)} ms`);
  console.log(`P99 延迟:      ${percentile(latencies, 0.99).toFixed(1)} ms`);
  console.log("==========================================\n");
}

main();