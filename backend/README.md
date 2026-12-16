# Backend microservices

Java 21, Spring Boot 3, Spring Cloud 2025.0. Kiến trúc và cách chạy toàn hệ thống xem [README gốc](../README.md).

| Module | Cổng | Vai trò |
|---|---|---|
| `api-gateway` | 8080 | Định tuyến, JWT, rate limit, circuit breaker |
| `user-auth-service` | 8081 | Tài khoản, token, gia đình |
| `wallet-service` | 8082 | Ví, danh mục, chia sẻ ví, số dư |
| `transaction-service` | 8083 | Giao dịch |
| `reporting-service` | 8084 | Ngân sách, dashboard, xuất báo cáo |
| `notification-service` | 8085 | Push FCM, bóc tách thông báo ngân hàng |
| `ocr-service` | 8086 | Đọc hoá đơn bằng Tesseract |
| `ai-service` | 8087 | Gợi ý chi tiêu bằng Gemini (tuỳ chọn) |
| `eureka-server` | 8761 | Service discovery |
| `config-server` | 8888 | Cấu hình tập trung |

- `scripts/e2e-smoke.sh`: chạy luồng đăng ký, tạo ví, giao dịch qua gateway và thử các trường hợp truy cập trái phép.
- `postman/`: bộ request mẫu.
- `sql/`: tạo database riêng cho từng service.
