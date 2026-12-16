# App iOS (Expo)

React Native + TypeScript, Expo SDK 58, Expo Router. Bản ở đây là phần khởi đầu: đăng nhập và màn hình chính (tổng số dư, thu chi tháng, danh sách ví, giao dịch gần nhất).

```
src/app/_layout.tsx   Stack, chặn màn hình theo trạng thái đăng nhập
src/app/login.tsx     Đăng nhập
src/app/index.tsx     Màn hình chính
src/lib/api.ts        Gọi API, lưu token bằng expo-secure-store, tự refresh khi gặp 401
src/lib/auth.tsx      Context đăng nhập
```

## Chạy thử

```bash
npm ci
echo "API_URL=http://<IP-LAN>:8080" > .env   # không kèm /api/v1, không commit
npx expo start
npm run typecheck
```

Build bằng EAS: chạy `eas init` để gắn project của bạn, đặt biến `API_URL` trên EAS, rồi `eas build --platform ios --profile production`.
