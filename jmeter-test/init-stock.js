const { Client } = require('ssh2');
const c = new Client();
c.on('ready', async () => {
  const run = (cmd) => new Promise((res) => c.exec(cmd, (e, s) => { let o=''; s.on('data', d=>o+=d.toString()); s.on('close', ()=>res(o.trim())); }));
  let r = await run("curl -s -X POST 'http://127.0.0.1:8084/api/seckill/init-stock?goodsId=2026&stockNum=500'");
  console.log('init-stock:', r);
  r = await run("curl -s 'http://127.0.0.1/api/seckill/stock-status?goodsId=2026'");
  console.log('stock:', r);
  r = await run("curl -s -X POST 'http://127.0.0.1/api/seckill/buy' -d 'goodsId=2026&userId=999999'");
  console.log('buy:', r);
  c.end();
}).on('error', e => console.error('ERR', e.message))
 .connect({host:'192.168.150.102',port:22,username:'root',password:'123456',readyTimeout:10000})
