#!/bin/bash
set -e
if [ "$(id -u)" -ne 0 ]; then echo "需要root"; exit 1; fi

echo "==== 1. 装 nginx ===="
if ! command -v nginx >/dev/null 2>&1; then
  if [ -f /etc/redhat-release ]; then
    yum install -y epel-release 2>/dev/null || true
    yum install -y nginx
  elif grep -qi "ubuntu\|debian" /etc/os-release 2>/dev/null; then
    apt update -y && apt install -y nginx
  fi
fi
nginx -v

echo "==== 2. 内核参数 ===="
sysctl -w net.core.somaxconn=65535 2>/dev/null || true

echo "==== 3. 写 nginx.conf ===="
cat > /etc/nginx/nginx.conf <<'NGXEOF'
user  root;
worker_processes  auto;
worker_rlimit_nofile 65535;

error_log  /var/log/nginx/error.log  warn;
pid        /run/nginx.pid;

events {
    use epoll;
    worker_connections  65535;
    multi_accept on;
}

http {
    include       /etc/nginx/mime.types;
    default_type  application/octet-stream;

    log_format  main  '$remote_addr - $remote_user [$time_local] "$request" '
                      '$status $body_bytes_sent "$http_referer" '
                      '"$http_user_agent" "$http_x_forwarded_for" '
                      'up="$upstream_addr" upst="$upstream_status" '
                      'rt="$request_time" upt="$upstream_response_time"';

    access_log  /var/log/nginx/access.log  main;

    sendfile        on;
    tcp_nopush     on;
    tcp_nodelay    on;
    keepalive_timeout  65;
    types_hash_max_size 2048;
    server_tokens off;

    limit_req_zone  $binary_remote_addr zone=seckill_per_ip:10m  rate=100r/s;
    limit_req_zone  $server_name       zone=seckill_global:64m rate=3000r/s;
    limit_conn_zone $binary_remote_addr zone=seckill_conn_per_ip:10m;

    client_max_body_size    16m;
    client_body_buffer_size 128k;

    proxy_connect_timeout    5s;
    proxy_send_timeout       10s;
    proxy_read_timeout       10s;
    proxy_buffer_size        16k;
    proxy_buffers           8 16k;
    proxy_busy_buffers_size 16k;
    proxy_http_version      1.1;

    upstream xl_shop_goods_cluster {
        server 192.168.150.1:8084 weight=1 max_fails=3 fail_timeout=5s;
        server 192.168.150.1:8085 weight=1 max_fails=3 fail_timeout=5s;
        least_conn;
        keepalive 64;
    }

    upstream xl_gateway {
        server 192.168.150.1:8080 weight=1 max_fails=3 fail_timeout=5s;
        keepalive 32;
    }

    gzip  on;
    gzip_types text/plain text/css application/json application/javascript text/xml application/xml application/xml+rss text/javascript image/svg+xml;
    gzip_min_length  1024;
    gzip_comp_level  6;
    gzip_vary on;

    server {
        listen       80;
        server_name  _;
        root   /usr/share/nginx/html;
        index  index.html;

        location / {
            try_files $uri $uri/ /index.html;
        }

        location ~* \.(?:js|css|png|jpg|jpeg|gif|ico|svg|woff2?|ttf|eot|otf|map)$ {
            expires 7d;
            access_log off;
            add_header Cache-Control "public, immutable";
        }

        location /api/seckill/ {
            limit_req  zone=seckill_per_ip  burst=200 nodelay;
            limit_req  zone=seckill_global   burst=2000 nodelay;
            limit_conn seckill_conn_per_ip 100;
            limit_req_status  503;
            limit_conn_status 503;

            proxy_pass http://xl_shop_goods_cluster;
            proxy_set_header Host              $host;
            proxy_set_header X-Real-IP         $remote_addr;
            proxy_set_header X-Forwarded-For   $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
            proxy_set_header Connection "";
        }

        error_page 503 = @seckill_busy;
        location @seckill_busy {
            default_type application/json;
            return 503 '{"code":9001,"msg":"当前请求太多，请稍后再试","nginx":true}';
        }

        location /api/ {
            proxy_pass http://xl_gateway;
            proxy_set_header Host              $host;
            proxy_set_header X-Real-IP         $remote_addr;
            proxy_set_header X-Forwarded-For   $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
            proxy_set_header Connection "";
        }

        location /admin/ {
            proxy_pass http://xl_gateway;
            proxy_set_header Host              $host;
            proxy_set_header X-Real-IP         $remote_addr;
            proxy_set_header X-Forwarded-For   $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
            proxy_set_header Connection "";
        }

        location = /healthz {
            return 200 'ok';
            add_header Content-Type text/plain;
        }

        location ~ /\.ht {
            deny  all;
        }
    }

    server {
        listen       81;
        server_name  _;
        location /status { stub_status on; access_log off; }
    }
}
NGXEOF

echo "==== 4. 校验 + 启动 ===="
cp -a /etc/nginx/nginx.conf /etc/nginx/nginx.conf.bak 2>/dev/null || true
nginx -t
if command -v systemctl >/dev/null 2>&1; then
    systemctl enable nginx && systemctl restart nginx
else
    pkill nginx 2>/dev/null || true
    nginx
fi

echo "==== 5. 验证 ===="
curl -s -o /dev/null -w "  /healthz => HTTP %{http_code}\n" http://127.0.0.1/healthz
curl -s "http://127.0.0.1/api/seckill/stock-status?goodsId=2026"
echo ""
echo "DONE"
