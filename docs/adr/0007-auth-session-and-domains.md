# ADR-0007: Phiên đăng nhập bằng cookie cùng domain, FE proxy `/api` về backend

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** US-17, US-36, BR-51, BR-52, NFR-06, NFR-07

## Bối cảnh
- FE chạy trên Vercel, BE chạy trên VPS (tài liệu kiến trúc, mục 4). Nếu để mặc định thì hai bên ở **hai domain khác nhau** (`xxx.vercel.app` và IP/domain của VPS).
- Bản trước định dùng refresh token trong cookie `SameSite=Strict` và access token "đâu đó" ở FE. Khi khác domain:
  - Cookie `SameSite=Strict`/`Lax` **không được gửi** trong request cross-site. Còn `SameSite=None` thì trình duyệt ngày càng chặn cookie bên thứ ba.
  - Server Component của Next.js (SSR trang tài khoản, giỏ hàng) không đọc được token nằm trong bộ nhớ JS của trình duyệt.
  - Lưu token trong `localStorage` thì lộ khi có lỗi XSS.
- Cần SEO (SSR) và cần CSRF an toàn.

## Các lựa chọn đã cân nhắc
1. **Token trong `localStorage`, gửi bằng header `Authorization`:** đơn giản, không có CSRF. Nhưng XSS đọc được token, và SSR không biết người dùng là ai.
2. **Cookie cross-site `SameSite=None`:** phụ thuộc chính sách cookie bên thứ ba của trình duyệt, phải lo CSRF, và CORS phức tạp.
3. **Cùng một "site": FE ở `nhip.<domain>`, BE ở `api.nhip.<domain>`, cookie `SameSite=Lax`:** tốt, nhưng trình duyệt vẫn gọi 2 origin nên vẫn cần CORS cho mọi request.
4. **FE proxy `/api/*` về BE (Next.js rewrites):** trình duyệt chỉ thấy **một origin**. Cookie là first-party, không cần CORS, Server Component chuyển tiếp cookie khi gọi BE.

## Quyết định
Chọn **(4)**, kết hợp tên miền của (3) khi có domain thật:
- Trình duyệt gọi `https://<fe-domain>/api/v1/...`; `proxy.ts` (Next 16) chuyển tiếp sang `https://api.<domain>/api/v1/...`. Server Component gọi thẳng URL của BE (biến môi trường `API_INTERNAL_URL`), **chuyển tiếp cookie** của request cùng header `X-Edge-Secret` và IP của khách.
- **Cả access token và refresh token đều nằm trong cookie `HttpOnly; Secure; SameSite=Lax`.** JavaScript không đọc được token.
  - `at` (access token JWT, 15 phút), `Path=/`. Phải là `/` chứ không phải `/api`, vì request trang (`/account`, `/cart`) cũng cần mang cookie để Server Component chuyển tiếp sang BE.
  - `rt` (refresh token, 7 hoặc 30 ngày, BR-52), `Path=/`, xoay vòng, lưu dạng hash trong DB.
  - **Làm mới token:** Server Component không ghi được cookie, nên `proxy.ts` (chạy trước mọi request) làm việc này: thấy `at` sắp hết hạn hoặc không còn mà vẫn có `rt` thì gọi `/auth/refresh`, rồi gắn cookie mới vào response. Phía client, nếu một request nhận 401 thì gọi refresh một lần rồi thử lại (dùng chung một promise, tránh refresh song song).
- **CSRF:** `SameSite=Lax` đã chặn POST từ site khác. Thêm double-submit token (cookie `csrf` đọc được bằng JS + header `X-CSRF-Token`) cho mọi request không phải GET. Spring Security có sẵn `CookieCsrfTokenRepository`.
- **Webhook thanh toán** đi thẳng vào `api.<domain>` (không qua FE), xác thực bằng chữ ký, không dùng cookie.
- **Môi trường local:** Next dev `localhost:3000` rewrite sang `localhost:8080`, nên cookie hoạt động giống production.
- Cookie do backend đặt **không có thuộc tính `Domain`** (host-only), nên chỉ gắn với domain của FE mà trình duyệt đang thấy, không lộ sang subdomain khác.
- **IP thật của khách:** request đi qua Vercel nên Nginx thấy IP của Vercel. `proxy.ts` của Next gắn header `X-Edge-Secret` (giá trị bí mật, lấy từ biến môi trường) khi chuyển tiếp `/api`. Nginx chỉ tin `X-Forwarded-For` khi header này khớp; không khớp thì dùng IP kết nối. Nhờ vậy kẻ tấn công không giả được IP để lách rate limit.
- Backend vẫn nhận header `Authorization: Bearer` (cho k6, Postman, và client mobile sau này). Cookie chỉ là một cách mang token.

## Hệ quả
- (+) Không có token nào trong JS (giảm hậu quả của XSS), SSR biết người dùng là ai, gần như không phải lo CORS.
- (+) Đổi nhà cung cấp hosting FE hay BE không ảnh hưởng tới auth.
- (−) Mỗi request từ trình duyệt đi qua thêm một chặng Vercel → VPS (vài chục ms). Chấp nhận được; với API cần nhanh nhất (phòng chờ drop) có thể gọi thẳng `api.<domain>` sau.
- (−) Cần một domain riêng (~10 USD/năm) cho môi trường staging/prod để có `api.<domain>` và HTTPS.
- **Khi nào nên xem lại:** có app mobile native (dùng Bearer + PKCE), hoặc cần SSO giữa nhiều ứng dụng (dùng OIDC provider riêng như Keycloak).
