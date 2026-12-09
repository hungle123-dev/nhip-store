# ADR-0014: Idempotency key được ghi nhận trong cùng transaction với việc nghiệp vụ

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-06
- **Liên quan:** INV-07, Q-S4 (SRS v0.13), kiến trúc §6 và §8, ADR-0004, ADR-0013, bài G4.12 §3.3–3.4 và §6, G4.01 §4.2–4.3

## Bối cảnh
- Nhập và điều chỉnh tồn là phép **cộng**. Phản hồi bị mất, client gửi lại, thì hàng bị nhập hai lần (G4.01 §4.2). Q-S4 chốt: `Idempotency-Key` bắt buộc (INV-07).
- Kiến trúc §6 đã định bảng `platform.idempotency_keys` (`scope`, `key`, `request_hash`, `response`, `created_at`), dùng chung cho mọi endpoint cần idempotent. Repo-structure §2.1 ghi một `IdempotencyFilter` ở `shared/web`.
- G4.12 §6.3 nêu ba yêu cầu: chiếm key bằng một câu lệnh nguyên tử; phạm vi key theo người gọi; **lưu kết quả cùng transaction với dữ liệu nghiệp vụ**.

## Các lựa chọn đã cân nhắc
1. **Servlet filter ở `shared/web`** ghi nhận key, cho request đi qua, rồi lưu response HTTP.
   - (+) Dùng chung cho mọi endpoint mà controller không cần biết.
   - (−) Filter chạy **ngoài** transaction của use case. Muốn request song song thấy key thì key phải được commit trước, nên cần trạng thái `IN_PROGRESS`, trả 409 cho request trùng đang chạy, và cách gỡ key bị kẹt khi server sập giữa chừng (G4.12 §6.4).
   - (−) Phải tự quyết khi nào một lỗi 4xx/5xx được lưu lại và phát lại.
2. **Ghi nhận key trong use case, cùng transaction với việc nghiệp vụ** (port `IdempotencyPort` ở `shared.application`).
   - (+) Key và thay đổi tồn commit cùng nhau hoặc rollback cùng nhau. Không có `IN_PROGRESS`, không có key kẹt.
   - (+) Hai request cùng key tới cùng lúc: request sau **chờ** ở khóa chính cho tới khi request đầu xong, rồi đọc kết quả đã commit. Không cần 409.
   - (+) Request bị từ chối (404, 422) thì key cũng rollback, nên gửi lại được. An toàn vì lần từ chối không để lại thay đổi nào.
   - (−) Mỗi use case cần idempotent phải gọi `IdempotencyPort.once(...)` và tự liệt kê các trường đưa vào hash.
   - (−) Phát lại **kết quả của use case** (view), không phải byte HTTP. Controller dựng lại cùng response từ view đó.
3. **Redis `SET NX`.** Nhanh, nhưng key ở Redis còn tồn ở PostgreSQL: không có transaction chung (G4.12 §6.4).

## Quyết định
- Chọn **(2)**.
- Port `shared.application.IdempotencyPort`:
  - `claim` trả kết quả cũ hoặc rỗng;
  - `complete` lưu kết quả;
  - `once` gói hai bước trên.
- Adapter `shared.persistence.IdempotencyPersistenceAdapter` dùng `JdbcClient`:
  1. `INSERT … ON CONFLICT (scope, idempotency_key) DO NOTHING`. Chèn được thì đây là lần đầu.
  2. Không chèn được thì đọc dòng đã có. Hash khác thì 422 `IDEMPOTENCY_KEY_REUSED`; hash khớp thì trả lại kết quả (JSONB).
  3. Làm xong việc thì `UPDATE … SET response` trong cùng transaction.
- `scope` là người đăng nhập. `request_hash` là SHA-256 của tên thao tác và mọi giá trị đầu vào (`IdempotentRequest.of`), nên cùng key dùng cho thao tác khác cũng bị bắt.
- Key phải là UUID. Thiếu header thì 400 `IDEMPOTENCY_KEY_REQUIRED`; sai định dạng thì 400 `VALIDATION_FAILED`.
- Phát lại trả đúng status (201) và body của lần đầu.
- Repo-structure §2.1 và kiến trúc §6 sửa theo: bỏ `IdempotencyFilter`.

## Hệ quả
- (+) INV-07 có test 10 luồng gửi cùng một key trên PostgreSQL thật: tồn tăng một lần, nhật ký một dòng. Bỏ bước `claim` thì test đỏ.
- (+) `POST /orders` (M3) dùng lại được nguyên cơ chế: đặt hàng cũng là một transaction.
- (−) Một request trùng key phải chờ request đầu xong mới được trả lời. Chấp nhận được vì transaction nhập kho ngắn.
- (−) **Chưa xoá key cũ.** Cột `created_at` và index đã có; job xoá key quá ⚙24 giờ làm khi có tiến trình `worker` chạy job nền.
- **Khi nào nên xem lại:**
  - Một thao tác cần idempotent nhưng gọi ra ngoài (cổng thanh toán, ADR-0004), nên không gói được trong một transaction: khi đó cần trạng thái `IN_PROGRESS` như lựa chọn (1).
  - Có nhiều endpoint idempotent đến mức việc gọi `once` trong từng use case thành lặp lại.
