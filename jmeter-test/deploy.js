const fs = require('fs');
const path = require('path');
const { Client } = require('ssh2');

const JAR_LOCAL = path.resolve('d:/IDEALcode/purchase-mall/xl-shop-goods/target/xl-shop-goods-0.0.1-SNAPSHOT.jar');
const JAR_REMOTE = '/opt/app/xl-shop-goods.jar';
const HOST = '192.168.150.102';
const SSH_USER = 'root';
const SSH_PASS = '123456';

function ssh(c, cmd) {
  return new Promise((resolve, reject) => {
    c.exec(cmd, (err, stream) => {
      if (err) return reject(err);
      let out = '', errout = '';
      stream.on('data', d => out += d.toString());
      stream.stderr.on('data', d => errout += d.toString());
      stream.on('close', () => resolve({ out, err: errout }));
    });
  });
}

function sftpPut(c, local, remote) {
  return new Promise((resolve, reject) => {
    c.sftp((err, sftp) => {
      if (err) return reject(err);
      const stat = fs.statSync(local);
      console.log('SFTP upload ' + (stat.size/1024/1024).toFixed(1) + 'MB -> ' + remote);
      const ws = sftp.createWriteStream(remote);
      const rs = fs.createReadStream(local);
      const start = Date.now();
      ws.on('close', () => {
        console.log('SFTP done in ' + ((Date.now()-start)/1000).toFixed(1) + 's');
        sftp.end();
        resolve();
      });
      ws.on('error', reject);
      rs.on('error', reject);
      rs.pipe(ws);
    });
  });
}

(async () => {
  const c = new Client();
  await new Promise((res, rej) => {
    c.on('ready', res);
    c.on('error', rej);
    c.connect({ host: HOST, port: 22, username: SSH_USER, password: SSH_PASS, readyTimeout: 10000 });
  });
  console.log('=== Connected ===');

  await sftpPut(c, JAR_LOCAL, JAR_REMOTE);

  console.log('=== Killing old instances ===');
  await ssh(c, 'pkill -f "xl-shop-goods.jar" 2>/dev/null || true');
  await new Promise(r => setTimeout(r, 2000));

  console.log('=== Starting new instances ===');
  await ssh(c, 'nohup java -jar ' + JAR_REMOTE + ' --server.port=8084 > /opt/app/8084.log 2>&1 &');
  await ssh(c, 'nohup java -jar ' + JAR_REMOTE + ' --server.port=8085 > /opt/app/8085.log 2>&1 &');

  console.log('Waiting 40s for startup...');
  await new Promise(r => setTimeout(r, 40000));

  let r = await ssh(c, 'netstat -tlnp 2>/dev/null | grep -E "8084|8085" || ss -tlnp | grep -E "8084|8085"');
  console.log('ports:', r.out.trim());

  r = await ssh(c, 'tail -3 /opt/app/8084.log');
  console.log('8084 log tail:', r.out.trim());
  r = await ssh(c, 'tail -3 /opt/app/8085.log');
  console.log('8085 log tail:', r.out.trim());

  r = await ssh(c, 'curl -s -X POST "http://127.0.0.1:8084/api/seckill/init-stock?goodsId=2026&stockNum=500"');
  console.log('init-stock:', r.out.trim());

  r = await ssh(c, 'curl -s "http://127.0.0.1/api/seckill/stock-status?goodsId=2026"');
  console.log('stock-status:', r.out.trim());

  r = await ssh(c, 'curl -s -X POST "http://127.0.0.1/api/seckill/buy" -d "goodsId=2026&userId=999999"');
  console.log('smoke-buy:', r.out.trim());

  c.end();
  console.log('=== DONE ===');
})().catch(e => { console.error('FAIL:', e); process.exit(1); });
