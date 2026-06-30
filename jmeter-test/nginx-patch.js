const { Client } = require('ssh2');
const c = new Client();
c.on('ready', async () => {
  const run = (cmd) => new Promise((res) => c.exec(cmd, (e, s) => { let o = '', err = ''; s.on('data', d => o += d.toString()); s.stderr.on('data', d => err += d.toString()); s.on('close', () => res({ out: o.trim(), err: err.trim() })); }));

  let r = await run(`sed -i 's|burst=50000 nodelay nodelay|burst=50000 nodelay|g' /etc/nginx/nginx.conf`);
  console.log('fix dup nodelay');

  r = await run(`grep -n 'limit_req_zone\\|burst' /etc/nginx/nginx.conf`);
  console.log('after fix:', r.out);

  r = await run(`nginx -t 2>&1`);
  console.log('nginx -t:', r.out || r.err);

  r = await run(`pkill nginx 2>/dev/null || true; sleep 1; nginx; sleep 1; curl -s http://127.0.0.1/api/seckill/stock-status?goodsId=2026`);
  console.log('restart+stock:', r.out);

  c.end();
}).on('error', e => console.error('ERR', e.message))
  .connect({ host: '192.168.150.102', port: 22, username: 'root', password: '123456', readyTimeout: 10000 });
