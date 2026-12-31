# traffic-laws-web

Giao diện hỏi mức phạt giao thông, gọi backend ở thư mục cha.

## Chạy

Backend phải đang chạy ở `http://127.0.0.1:8080`. Đổi địa chỉ bằng biến môi trường `BACKEND_ORIGIN`.

Từ thư mục `web`:

```powershell
npm install
npm run dev
```

Mở `http://127.0.0.1:3000` rồi đăng nhập. Không có trang đăng ký; tạo tài khoản từ thư mục gốc của repo, mật khẩu được hỏi khi chạy:

```powershell
java scripts/CreateUser.java ten-dang-nhap
```

## Đăng nhập

- Access token sống 15 phút, chỉ giữ trong bộ nhớ (`src/lib/session.ts`).
- Refresh token sống 30 ngày, nằm trong cookie `HttpOnly`, mỗi lần dùng là đổi cái mới.
- `src/lib/api/client.ts` bắt lỗi 401, gọi refresh rồi gửi lại request. API cần đăng nhập thì gọi qua `api`, riêng API đăng nhập gọi qua `http`.

## Bố trí

| Thư mục               | Chứa                                                     |
| --------------------- | -------------------------------------------------------- |
| `src/app`             | Trang và kiểu chung                                      |
| `src/components/auth` | Đăng nhập và kiểm tra phiên khi mở trang                 |
| `src/components/chat` | Màn hỏi đáp                                              |
| `src/components/ui`   | Thành phần dùng chung, gồm `useConfirm()`                |
| `src/lib/api`         | Gọi backend bằng axios                                   |
| `src/lib`             | Dữ liệu giữ trên trình duyệt: phiên đăng nhập, hội thoại |

Quy ước: không dùng `confirm()` hay `alert()` của trình duyệt. Cần xác nhận thì dùng `useConfirm()`, cần thông báo thì dùng `toast`.
