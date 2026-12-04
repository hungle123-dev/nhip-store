# ADR-0005: Drop mẫu giới hạn: phòng chờ bằng Redis, cấp lượt mua có giới hạn

- **Trạng thái:** Đề xuất (chốt ở M8)
- **Ngày:** 2026-12-04
- **Liên quan:** US-27, US-28, NFR-04; PRD phụ lục D

## Bối cảnh
- Ngày drop: ~20.000 người chờ, khoảng 1.000 request/giây lúc đỉnh, chỉ có ~200 đôi.
- Nếu mọi request đều chạy UPDATE ở ADR-0004 thì một dòng `stock_item` thành điểm nóng, connection pool cạn và cả shop chết theo.
- Cần **công bằng** (ai vào trước được phục vụ trước) và **minh bạch** (khách biết vị trí của mình).
- adidas có cờ `isWaitingRoomProduct` cho những sản phẩm như vậy.

## Các lựa chọn đã cân nhắc
1. **Không làm gì, chỉ rate limit:** đơn giản. Nhưng không công bằng (ai retry nhanh thì thắng) và không minh bạch.
2. **Xổ số (raffle):** công bằng, tải thấp. Nhưng mất cảm giác "săn", và luồng hoàn toàn khác.
3. **Hàng đợi trong Redis (sorted set) + cấp "pass" có hạn bằng số hàng còn lại:** công bằng, minh bạch, DB chỉ nhận khoảng số request bằng số hàng còn lại.
4. **Dịch vụ waiting room bên ngoài (Cloudflare, Queue-it):** có sẵn, nhưng tốn phí và không thể hiện được năng lực backend.

## Quyết định (đề xuất)
Chọn **(3)**:
- `ZADD queue:{dropId} NX <ts> <userId>`: mỗi tài khoản chỉ vào hàng 1 lần.
- Một job duy nhất (dùng khóa leader trong Redis) chạy mỗi giây, cấp pass cho N người đầu hàng, với N = `tồn còn lại − số pass đang hiệu lực`. Pass có TTL 10 phút.
- `POST /orders` của sản phẩm drop **bắt buộc** có pass. Pass được kiểm tra và xóa bằng script Lua (nguyên tử). Sau đó vẫn chạy UPDATE có điều kiện (ADR-0004), vì đó là nguồn sự thật cuối cùng.
- Hết hàng thì đặt cờ `soldout:{dropId}`, mọi lần hỏi trạng thái đều trả ngay "hết hàng".
- Kèm theo: rate limit theo IP/tài khoản, giới hạn 1 đôi mỗi tài khoản.

## Hệ quả
- (+) Tải DB tỉ lệ với số hàng, không tỉ lệ với số người truy cập.
- (+) Đo được và demo được bằng k6 + Grafana.
- (−) Redis thành phụ thuộc quan trọng trong ngày drop. Nếu Redis chết thì **đóng** drop (an toàn) chứ không mở thẳng vào DB.
- (−) FE phải hỏi trạng thái liên tục (polling). Có thể nâng lên SSE sau.
- **Khi nào nên xem lại:** khi cần nhiều instance API ở nhiều vùng, hoặc tải vượt ~10.000 request/giây.
