# Hũ Nhà: backend microservices và app di động

Ứng dụng quản lý chi tiêu cho gia đình và cặp đôi: ví chung, giao dịch, ngân sách, báo cáo, tự ghi giao dịch từ thông báo ngân hàng (Android).

*Family and couple expense tracker. Spring Boot microservices (REST, gRPC, Kafka, RabbitMQ) with an Android app in Jetpack Compose and an Expo iOS client.*

> Repo này trình bày **bản kiến trúc microservices**. Bản app phát hành dùng backend **monolith** ở một repo riêng, vì với quy mô hiện tại một khối có chi phí vận hành thấp hơn và giữ được ACID cho số dư ví.

## Ảnh chụp app

| Tổng quan | Sổ thu chi | Ghi khoản chi | Ngân sách | Báo cáo |
|---|---|---|---|---|
| ![Tổng quan](docs/images/tong-quan.png) | ![Sổ thu chi](docs/images/so-thu-chi.png) | ![Ghi khoản chi](docs/images/ghi-khoan-chi.png) | ![Ngân sách](docs/images/ngan-sach.png) | ![Báo cáo](docs/images/bao-cao.png) |

Ảnh chụp từ bản app iOS đang phát triển để phát hành, với tài khoản thử. Thư mục `mobile` ở đây là phần khởi đầu của app đó (đăng nhập, màn hình chính).

## Nên xem gì trước

| Chủ đề | Vị trí |
|---|---|
| Xác thực ở gateway, chống giả mạo header, chặn token đã đăng xuất | `backend/api-gateway` |
| Refresh token dùng một lần, kiểm tra Google ID token | `backend/user-auth-service` |
| Cập nhật số dư có khoá dòng, gRPC server | `backend/wallet-service` |
| Tạo giao dịch, gọi gRPC, bù trừ khi lỗi | `backend/transaction-service` |
| Thư viện dùng chung và proto | `libs/fpm-libs` |
| Đọc thông báo ngân hàng trên máy | `android/app/src/main/java/com/ptd/fpm_client/data/local` |
| Tài liệu thiết kế và các hạn chế đã biết | [`docs/`](docs) |

## Kiến trúc

```
Client (Android / iOS)
        │  HTTPS, JWT
        ▼
  api-gateway :8080  ── JWT, rate limit (Redis), circuit breaker, gắn X-User-Id sau khi xác thực
        │  lb:// qua Eureka
        ├── user-auth-service     đăng ký, đăng nhập, refresh token, gia đình
        ├── wallet-service        ví, danh mục, chia sẻ ví, cập nhật số dư (khoá dòng)
        ├── transaction-service   giao dịch ──gRPC──► wallet-service (kiểm tra quyền, cập nhật số dư)
        ├── reporting-service     ngân sách, dashboard, báo cáo ──gRPC──► transaction-service
        ├── notification-service  FCM, đọc thông báo ngân hàng
        ├── ocr-service           quét hoá đơn (Tesseract)
        └── ai-service            gợi ý chi tiêu (Gemini)

Hạ tầng: config-server (Spring Cloud Config, native), eureka-server,
MySQL 8 (database riêng cho từng service), Redis, Kafka, RabbitMQ.
Sự kiện: user.created (tạo ví mặc định), transaction.created/updated/deleted (báo cáo, thông báo).
```

| Thư mục | Nội dung |
|---|---|
| `backend/` | 9 service Spring Boot 3 (Java 21) + `config-server`, `docker-compose.yml`, `sql/` khởi tạo DB |
| `libs/fpm-libs` | Thư viện dùng chung: domain, security (JWT), gRPC proto, messaging |
| `android` | App Android: Kotlin, Jetpack Compose, MVVM, Room, Retrofit |
| `mobile` | App iOS: Expo (React Native), build trên EAS |

## Chạy toàn bộ hệ thống

Yêu cầu: JDK 21, Maven 3.9+, Docker.

```bash
# 1. Cài thư viện dùng chung
cd libs/fpm-libs && mvn -DskipTests install

# 2. Build và chạy test tất cả service
cd ../../backend && mvn verify

# 3. Tạo .env từ mẫu rồi điền mật khẩu ngẫu nhiên (không commit file này)
cp .env.example .env

# 4. Chạy 15 container
docker compose up -d --build
```

Chỉ `api-gateway` (cổng 8080) mở ra ngoài. MySQL, Redis, Kafka, RabbitMQ, Eureka và từng service chỉ bind `127.0.0.1` để debug trên máy dev. Thiếu biến bắt buộc trong `.env` thì `docker compose` dừng và báo tên biến.

Khi các service đã đăng ký xong với Eureka, chạy `bash scripts/e2e-smoke.sh` để kiểm tra nhanh các luồng chính qua gateway.

API: `http://localhost:8080/api/v1`. Bộ request mẫu ở `backend/postman/`.

## Bảo mật đã áp dụng

- Không có mật khẩu hay JWT secret mặc định trong code, config hay compose: tất cả lấy từ `.env`.
- Gateway xoá `X-User-Id`/`X-User-Email` do client gửi lên, chỉ tự gắn sau khi JWT hợp lệ.
- Refresh token là chuỗi ngẫu nhiên, dùng một lần, DB chỉ lưu hash. Token đã dùng mà bị gửi lại thì mọi phiên của user bị thu hồi.
- Đăng xuất đưa access token vào danh sách chặn trong Redis, gateway kiểm tra ở mỗi request. Không hỏi được Redis thì từ chối (503).
- Đăng nhập Google kiểm tra `aud`, `iss` và `email_verified`, nên không nhận token cấp cho ứng dụng khác. Chưa cấu hình `GOOGLE_CLIENT_IDS` thì tính năng này tắt.
- Đăng nhập sai email hay sai mật khẩu đều trả cùng một lỗi. API tra email chỉ dùng nội bộ, gateway chặn từ ngoài.
- Lời mời gia đình chỉ người được mời (theo tài khoản đang đăng nhập) xem và trả lời được. User không xoá được danh mục hệ thống hay danh mục của người khác.
- CORS chỉ cho origin khai báo trong `CORS_ALLOWED_ORIGINS`.
- Token giả, sai chữ ký trả 401. Actuator chỉ mở `health` và `info`, không mở endpoint sửa route của gateway.
- Tạo giao dịch kiểm tra quyền ghi trên ví qua gRPC (chống IDOR). Xem ví hoặc giao dịch của người khác trả 404.
- Cập nhật số dư dùng khoá dòng (`PESSIMISTIC_WRITE`). Nếu lưu giao dịch lỗi sau khi đã trừ tiền thì hoàn lại số dư (bù trừ). Tiền đi qua gRPC dạng chuỗi thập phân và tính bằng `BigDecimal`, không dùng `double`.
- Kafka chỉ deserialize class thuộc package của dự án. MySQL dùng user ứng dụng riêng, không dùng root.

## CI

- `.github/workflows/backend-microservices.yml`: build thư viện, `mvn verify` toàn bộ service, build Docker image từng service và quét lỗ hổng bằng Trivy, kiểm tra `docker compose config`.
- `.github/workflows/android.yml`: build APK debug.

## Báo lỗ hổng

Không commit file `.env`, keystore, file Firebase hay license. Nếu phát hiện lỗ hổng, vui lòng báo riêng cho chủ repo thay vì mở issue công khai.
