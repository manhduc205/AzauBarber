# AzauBarber

Chỉ dùng `docker-compose.yml`. Sao chép `.env.example` thành `.env` nếu chưa có, điền hai mật khẩu MySQL và chọn một chế độ.

| COMPOSE_PROFILES | Dịch vụ |
| --- | --- |
| local | MySQL, API, React tại http://localhost:8088 |
| vps | MySQL, API, Nginx và lego cấp HTTPS qua DuckDNS. React chạy trên Vercel |
| https | MySQL, API, React, Caddy cho máy có IP riêng và DOMAIN |

```sh
docker compose up -d --build --wait
```

## VPS NAT và Vercel

1. Tạo tên miễn phí ở [DuckDNS](https://www.duckdns.org/), ví dụ `ten-quan`. Đặt IPv4 là `103.116.52.252`. Cập nhật lại nếu nhà cung cấp đổi IP. Giữ chuyển tiếp TCP 17962 → 80 của VPS. Docker chuyển cổng 80 vào cổng TLS 443 của Nginx. Chỉ truy cập bằng HTTPS.
2. Cài Docker Engine và Compose v2 mới trên VPS. Tài khoản SSH cần chạy được Docker và ghi được vào `/opt/azau`. Tạo `/opt/azau/.env` theo `.env.example`, đặt quyền `chmod 600 /opt/azau/.env`. Thay các giá trị mẫu bên dưới, điền thêm `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD` và `ADMIN_INITIAL_PASSWORD` (12 ký tự trở lên, tối đa 72 byte). Giữ mật khẩu MySQL hiện có khi nâng cấp. Mật khẩu admin đã lưu không bị ghi đè.

```dotenv
COMPOSE_PROFILES=vps
DOMAIN=ten-quan.duckdns.org
DUCKDNS_TOKEN=thay_bang_token_duckdns
ACME_EMAIL=admin@example.com
ALLOWED_ORIGINS=https://ten-quan.vercel.app
```

3. Trong GitHub Actions, đặt secrets `VPS_HOST`, `VPS_PORT` (27962), `VPS_USER`, `VPS_SSH_KEY`. Có thể đặt thêm variable `VPS_HOST_KEY` để xác minh khóa máy chủ. Push lên main hoặc chạy workflow deploy thủ công. Workflow giữ nguyên .env trên VPS.
4. Container cert dùng [DNS-01](https://letsencrypt.org/docs/challenge-types/) qua DuckDNS, tự chấp nhận điều khoản Let's Encrypt và kiểm tra gia hạn mỗi 12 giờ. Giữ volume tls. Kiểm tra từ máy ngoài VPS bằng `curl -fsS https://ten-quan.duckdns.org:17962/api/v1/shop`. Nếu lỗi, kiểm tra IP DuckDNS, cổng NAT và chạy `cd /opt/azau && docker compose logs --tail 60 cert nginx`. Che thông tin bí mật trước khi chia sẻ log.
5. Trên Vercel, đặt `VITE_API_BASE_URL=https://ten-quan.duckdns.org:17962/api/v1` rồi deploy lại frontend. Dùng đúng origin frontend trong ALLOWED_ORIGINS, không có dấu / cuối.

- Để bật Web Push, đặt `FIREBASE_ENABLED=true`, điền cấu hình Firebase và trỏ `FIREBASE_CREDENTIALS` tới file JSON ngoài repo trên máy chạy Docker. Không đưa file này hoặc `.env` lên GitHub.
- Khi nâng cấp cấu hình cũ, xóa `TUNNEL_TOKEN`, `COMPOSE_FILE` và `COMPOSE_PATH_SEPARATOR` trong `.env`. Không xóa volume MySQL.

### Kiểm tra khi triển khai VPS

- Nginx Docker cần cổng TCP 80 trên VPS. Kiểm tra bằng `ss -lntp sport = :80`. Nếu Nginx Ubuntu chỉ phục vụ trang mặc định, có thể dùng `sudo systemctl disable --now nginx` để nhường cổng.
- Nếu API báo `AccessDeniedException: /run/secrets/firebase`, file JSON cần cho phép nhóm của tiến trình Java đọc. Khi triển khai bằng root với Docker thông thường, chạy các lệnh sau sau khi đã tải image API và đặt file tại `/opt/azau/secrets/firebase.json`.

```sh
cd /opt/azau
chmod 700 secrets
gid=$(docker compose run --rm --no-deps --entrypoint id api -g) &&
  chgrp "$gid" secrets/firebase.json &&
  chmod 640 secrets/firebase.json
docker compose run --rm --no-deps --entrypoint test api -r /run/secrets/firebase
```
