# ADR-0004: Nhất quán đơn hàng, tồn kho, thanh toán: UPDATE có điều kiện + outbox + idempotency

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** NFR-01, NFR-02, US-14, US-16, UC-01

## Bối cảnh
- Không được bán vượt tồn (NFR-01), kể cả khi 200 người cùng mua chiếc cuối cùng.
- Không được trừ tiền 2 lần (NFR-02). Thực tế: khách bấm 2 lần, mạng chập chờn khiến FE gửi lại request, cổng thanh toán gửi webhook nhiều lần hoặc không gửi.
- Các module giao tiếp bằng event (ADR-0001). Nếu publish event **sau** commit mà ứng dụng chết đúng lúc đó thì event bị mất.

## Các lựa chọn đã cân nhắc
**Chống bán vượt**
1. *Khóa bi quan* (`SELECT … FOR UPDATE` rồi kiểm tra rồi UPDATE): đúng, nhưng giữ khóa lâu hơn và tốn 2 lượt gọi DB.
2. *Khóa lạc quan* (`@Version` + thử lại): đúng, nhưng khi tranh chấp cao thì phần lớn request bị retry, hiệu năng tệ đúng vào lúc cần nhất (ngày drop).
3. ***UPDATE có điều kiện*** `UPDATE stock_item SET reserved = reserved + :q WHERE sku_id = :id AND on_hand - reserved >= :q`: nguyên tử, 1 lượt gọi DB, không cần retry. Kết quả 0 dòng nghĩa là hết hàng.
4. *Đếm trong Redis (DECR) làm nguồn sự thật*: rất nhanh, nhưng phải giữ 2 nguồn sự thật khớp nhau và có rủi ro mất dữ liệu khi Redis chết.

**Phát event tin cậy:** (a) publish sau commit (có thể mất); (b) **transactional outbox** (ghi event vào bảng cùng transaction, publish sau); (c) 2PC/XA (nặng, không cần).

**Chống trùng:** idempotency key do client tạo (UUID) cho `POST /orders`; bảng `webhook_inbox` có unique (`provider`, `event_id`) cho webhook.

## Quyết định
- Chống bán vượt: **(3)**. Đơn nhiều SKU thì UPDATE theo thứ tự `sku_id` tăng dần (tránh deadlock), làm tất cả trong 1 transaction cùng với việc tạo đơn (thiếu 1 SKU là rollback toàn bộ). Sẽ viết benchmark so sánh (1)(2)(3) làm nội dung portfolio.
- Giữ hàng: bảng `stock_reservation` có `expires_at`, TTL 15 phút. Job dùng `FOR UPDATE SKIP LOCKED` để trả hàng khi hết hạn.
- Event: **Spring Modulith Event Publication Registry** (outbox có sẵn): event ghi vào DB trong cùng transaction, listener chạy sau commit, event chưa xử lý xong được tiến trình `worker` gửi lại định kỳ (và khi khởi động). Listener phải **idempotent**.
- Luồng chính (giữ hàng, chuyển `PAID`, trả hàng khi hết hạn) **không đi qua event giữa các module**: `ordering` gọi trực tiếp API của `inventory`, `pricing`, `loyalty` trong cùng transaction (tài liệu kiến trúc, mục 5). Event chỉ dùng để báo cho các module "nghe" (email, tìm kiếm, thống kê) và để `payment` báo kết quả cho `ordering`.
- Idempotency: `orders.idempotency_key` UNIQUE. Request trùng key thì trả lại đúng response cũ. Webhook lưu vào `webhook_inbox` với `ON CONFLICT DO NOTHING`.
- Job đối soát với cổng thanh toán mỗi 5 phút.

## Hệ quả
- (+) Đúng dữ liệu mà không cần khóa ở tầng ứng dụng hay khóa phân tán.
- (+) Event không bị mất. Khi tách service chỉ cần thay chỗ publish (ra Kafka/RabbitMQ).
- (−) Delivery là at-least-once, nên mọi listener phải idempotent (có test riêng cho từng listener).
- (−) Hàng nóng (1 SKU) vẫn bị tuần tự hóa ở một dòng trong DB. Với drop rất lớn, việc này được ADR-0005 giải quyết bằng cách lọc lượng truy cập trước khi tới DB.
- **Khi nào nên xem lại:** khi có nhiều kho (tồn kho theo kho, cần chọn kho) hoặc khi tách `inventory` thành service riêng (lúc đó cần saga).
