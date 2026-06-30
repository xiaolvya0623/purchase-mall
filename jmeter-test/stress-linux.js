const http = require('http');

const TARGET = process.argv[2] || 'http://192.168.150.102';
const TOTAL = parseInt(process.argv[3] || 500, 10);
const CONC = parseInt(process.argv[4] || 100, 10);
const START = parseInt(process.argv[5] || 8000000, 10);
const GOODS = parseInt(process.argv[6] || 2026, 10);

const queue = [];
for (let i = 0; i < TOTAL; i++) queue.push(i);
const results = [];

const u = new URL(TARGET);
const host = u.hostname;
const port = u.port || 80;

function post(goodsId, userId) {
  return new Promise((resolve) => {
    const body = `goodsId=${goodsId}&userId=${userId}`;
    const start = process.hrtime.bigint();
    const req = http.request({
      host, port, path: '/api/seckill/buy', method: 'POST',
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded',
        'Content-Length': Buffer.byteLength(body),
        'mock-user-id': String(userId)
      }
    }, (res) => {
      let chunks = '';
      res.on('data', d => chunks += d);
      res.on('end', () => {
        const end = process.hrtime.bigint();
        const ms = Number(end - start) / 1e6;
        let code = '?';
        const m = chunks.match(/"code":(\d+)/);
        if (m) code = m[1];
        resolve({ ms, code, status: res.statusCode });
      });
    });
    req.on('error', (e) => {
      const end = process.hrtime.bigint();
      const ms = Number(end - start) / 1e6;
      resolve({ ms, code: String(e.message).slice(0, 40), status: 0 });
    });
    req.write(body);
    req.end();
  });
}

async function worker(wid) {
  while (queue.length > 0) {
    const idx = queue.shift();
    if (idx === undefined) break;
    const res = await post(GOODS, START + idx);
    results.push({ ...res });
  }
}

(async () => {
  const sw = Date.now();
  const workers = [];
  for (let i = 0; i < CONC; i++) workers.push(worker(i));
  await Promise.all(workers);
  const totalMs = Date.now() - sw;

  const ok = results.filter(r => r.status === 200);
  const bad = results.filter(r => r.status !== 200);
  const ms = ok.map(r => r.ms).sort((a, b) => a - b);

  console.log('');
  console.log('==================== STRESS: CentOS7 nginx epoll -> localhost Spring Boot ====================');
  console.log(`Target  : ${TARGET}  total=${TOTAL}  concurrency=${CONC}  goodsId=${GOODS}`);
  console.log(`Took    : ${(totalMs / 1000).toFixed(2)}s  RPS=${(TOTAL / (totalMs / 1000)).toFixed(1)}`);
  console.log(`HTTP 200: ${ok.length}  Non-200: ${bad.length}`);
  if (ms.length > 0) {
    const avg = ms.reduce((a, b) => a + b, 0) / ms.length;
    console.log(`Latency(ms):  min=${ms[0].toFixed(1)}  avg=${avg.toFixed(1)}  p50=${ms[Math.floor(ms.length * 0.50)].toFixed(1)}  p90=${ms[Math.floor(ms.length * 0.90)].toFixed(1)}  p95=${ms[Math.floor(ms.length * 0.95)].toFixed(1)}  p99=${ms[Math.floor(ms.length * 0.99)].toFixed(1)}  max=${ms[ms.length - 1].toFixed(1)}`);
  }
  const buckets = { '<10ms': 0, '10-20': 0, '20-30': 0, '30-50': 0, '50-100': 0, '100-200': 0, '200-500': 0, '500-1000': 0, '>1000': 0 };
  for (const m of ms) {
    if (m < 10) buckets['<10ms']++;
    else if (m < 20) buckets['10-20']++;
    else if (m < 30) buckets['20-30']++;
    else if (m < 50) buckets['30-50']++;
    else if (m < 100) buckets['50-100']++;
    else if (m < 200) buckets['100-200']++;
    else if (m < 500) buckets['200-500']++;
    else if (m < 1000) buckets['500-1000']++;
    else buckets['>1000']++;
  }
  const den = Math.max(ms.length, 1);
  const fmt = (k) => `${k}=${buckets[k]}(${((buckets[k] * 100) / den).toFixed(1)}%)`;
  console.log('Dist    : ' + Object.keys(buckets).map(fmt).join('  '));

  const statusGrp = {};
  for (const r of results) statusGrp[r.status] = (statusGrp[r.status] || 0) + 1;
  console.log('Status  : ' + Object.entries(statusGrp).map(([k, v]) => `HTTP=${k}=${v}`).join('  '));

  const codeGrp = {};
  for (const r of ok) codeGrp[r.code] = (codeGrp[r.code] || 0) + 1;
  console.log('BizCode : ' + Object.entries(codeGrp).sort((a, b) => b[1] - a[1]).map(([k, v]) => `code=${k}=${v}`).join('  '));

  if (bad.length > 0) {
    console.log('Bad (first 5):');
    bad.slice(0, 5).forEach(r => console.log(`  status=${r.status} ms=${r.ms.toFixed(1)} ${r.code}`));
  }
})();
