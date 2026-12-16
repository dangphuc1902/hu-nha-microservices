# gRPC giữa các service

Client gọi hệ thống bằng REST qua gateway. Giữa các service, những lời gọi cần trả lời ngay dùng gRPC. Toàn bộ file `.proto` nằm ở `libs/fpm-libs/fpm-proto/src/main/protocol`, sinh ra package `com.fpm2025.grpc.protocol`.

## Đang dùng

| Service gRPC | Nơi cài đặt | Bên gọi | Mục đích |
|---|---|---|---|
| `WalletGrpcService` | `wallet-service` | `transaction-service` | `ValidateWalletAccess` kiểm tra quyền ghi trên ví, `UpdateBalance` cộng hoặc trừ số dư có khoá dòng |
| `TransactionGrpcService` | `transaction-service` | `reporting-service` | Lấy giao dịch theo khoảng ngày và tổng chi để làm báo cáo |
| `UserGrpcService` | `user-auth-service` | `wallet-service` | Kiểm tra user có thuộc gia đình không trước khi cho xem ví chung |

`sharing.proto` và `category.proto` mới là bản thiết kế, chưa có service nào cài đặt. Gateway tự kiểm tra JWT và danh sách chặn trong Redis, không gọi gRPC.

## Tiền

`Money.amount` là chuỗi thập phân (ví dụ `"150000.50"`), không phải `double`, vì `double` không biểu diễn chính xác được phần lẻ. `ProtoMoney` trong `fpm-proto` đổi qua lại với `BigDecimal` và từ chối chuỗi rỗng hoặc không phải số.

## Lỗi của `UpdateBalance`

| Mã gRPC | Khi nào | `transaction-service` trả cho client |
|---|---|---|
| `NOT_FOUND` | Không có ví | 404 |
| `FAILED_PRECONDITION` | Số dư không đủ | 422 |
| `INVALID_ARGUMENT` | Số tiền âm, sai định dạng, hoặc phép toán lạ | 503 |
| Mã khác | Lỗi hệ thống, mất kết nối | 503 |

Số dư đổi không được thì giao dịch không được lưu. Ngược lại, số dư đã đổi mà lưu giao dịch lỗi thì `transaction-service` gọi lại `UpdateBalance` để bù. Nếu chính lời gọi bù cũng lỗi thì số dư bị lệch và phải sửa tay theo log; cách triệt để là outbox hoặc saga, xem mục 9.2 của [phần 2](kien-truc-2-giao-tiep-va-du-lieu.md).
