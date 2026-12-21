/**
 * 活动详情高并发读压测脚本
 * 用法：node benchmark/read_test.mjs <v1/v2> <活动ID> <总请求数>
 */

/**
 * 活动详情高并发读压测脚本
 * 用法：node benchmark/read_test.mjs <v1/v2> <活动ID> <总请求数>
 */
const version = process.argv[2] || "v1";
const id = process.argv[3] || "3";
const total = Number(process.argv[4] || 1000);
const url = `http://localhost:8080/api/templates/${version}/${id}`;
const latencies = [];

async function one() {
  const s = performance.now();
  await fetch(url);
  latencies.push(performance.now() - s);
}

async function main() {
  // 先热身 1 次（让 V2 缓存加载进内存，模拟真实热点活动已被访问过的状态）
  await fetch(url);
  const start = performance.now();
  await Promise.all(Array.from({ length: total }, () => one()));
  const sec = (performance.now() - start) / 1000;
  latencies.sort((a, b) => a - b);
  const p99 = latencies[Math.floor(latencies.length * 0.99)];
  console.log(`[读压测 ${version}] 并发=${total} | 总耗时=${sec.toFixed(3)}s | QPS=${(total / sec).toFixed(1)} req/s | P99=${p99.toFixed(1)}ms`);
}
main();