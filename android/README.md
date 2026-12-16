# App Android

Kotlin, Jetpack Compose, MVVM. minSdk 24, targetSdk 35.

| Package | Nội dung |
|---|---|
| `data/local` | Room (cache ví, giao dịch, ngân sách), DataStore (token, cài đặt), dịch vụ đọc thông báo ngân hàng |
| `data/remote` | Retrofit service và model của API |
| `data/repository` | Repository nối dữ liệu local và remote cho ViewModel |
| `di` | Khởi tạo Retrofit, gắn và làm mới JWT |
| `ui` | Màn hình Compose và ViewModel, chia theo tính năng |

## Đọc thông báo ngân hàng

`BankNotificationListenerService` nhận thông báo biến động số dư, `BankNotificationParser` bóc tách ngay trên máy và chỉ gửi các trường đã bóc. Người dùng phải đồng ý ở màn hình giải thích quyền trước (`PrivacyConsent`). Nếu mất mạng, giao dịch nằm trong Room và `BankTxSyncWorker` (WorkManager) gửi lại sau.

Tính năng chưa hoàn thiện được ẩn bằng `FeatureFlags.kt`.

## Build

```bash
./gradlew assembleDebug -PFPM_DEBUG_BASE_URL=http://<IP-LAN>:8080/api/v1/
```

App build được khi không có `google-services.json`, chỉ không nhận push.
