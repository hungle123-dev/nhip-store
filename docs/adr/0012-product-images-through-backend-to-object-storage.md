# ADR-0012: Ảnh sản phẩm đi qua backend, lưu ở object storage theo API S3

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-05
- **Liên quan:** Q-S2 (SRS v0.4), BR-63, IMG-01 → IMG-10, kiến trúc §2 và §10 (ngân sách), bài G6.04 §5, G9.05 §2, G8.05 §2, G9.01 §7

## Bối cảnh
- BR-63: mỗi phối màu có 3–8 ảnh; mỗi file ≤ 5 MB, chỉ nhận JPEG, PNG, WebP. Backend lưu ảnh gốc; storefront đổi định dạng và kích thước qua tối ưu ảnh của Next.js.
- IMG-02 và IMG-03 đòi kiểm cỡ và **nội dung** file trước khi lưu. Phần mở rộng và `Content-Type` do client tự đặt, nên không tin được.
- Ngân sách ≤ 10 USD/tháng. Kiến trúc §10 đã dự tính Cloudflare R2: miễn phí 10 GB lưu trữ và không tính phí băng thông ra ngoài.
- Ảnh sản phẩm là nội dung công khai: ai mở trang sản phẩm cũng thấy. Khác vé PDF ở bài G6.04 §5.3, ở đây không có gì cần giấu.
- Người tải ảnh lên là ADMIN, ít người và ít lượt: vài chục ảnh mỗi ngày.

## Các lựa chọn đã cân nhắc
1. **Lưu `bytea` trong PostgreSQL.**
   - (+) Một nơi lưu, một giao dịch.
   - (−) Database phình theo ảnh, backup chậm.
   - (−) Mỗi lượt xem ảnh đi qua JVM và database.
   - (−) Không đưa lên CDN được.
2. **Lưu ở ổ đĩa của máy chủ API.**
   - (+) Không cần dịch vụ ngoài.
   - (−) Mất ảnh khi đổi máy hoặc container.
   - (−) Không chạy được hai bản API.
   - (−) Tự lo backup.
3. **Client tải thẳng lên object storage bằng presigned URL.**
   - (+) File không đi qua backend.
   - (−) Backend chỉ biết file **sau khi** nó đã nằm trong bucket. Muốn kiểm cỡ và nội dung (IMG-02, IMG-03) thì phải tải về đọc lại, rồi xóa file bị từ chối.
   - (−) Thêm một luồng hai bước ("xin URL" rồi "xác nhận"), trong khi chỉ vài admin dùng.
4. **Ảnh đi qua backend, backend kiểm rồi ghi vào object storage theo API S3.**
   - (+) Kiểm cỡ ở tầng nhận request, kiểm nội dung bằng magic bytes, rồi mới lưu.
   - (+) Một request làm trọn việc, theo cùng luật `If-Match` như mọi thao tác sửa khác.
   - (−) Băng thông tải lên đi qua API: 5 MB nhân vài chục ảnh mỗi ngày, không đáng kể.

## Quyết định
Chọn **(4)**.
- **Port:** `ImageStoragePort` (driven) ở `catalog.application.port.driven`. Application không biết S3; adapter `S3ImageStorageAdapter` nằm ở `catalog.infrastructure.storage`.
- **Thư viện:** AWS SDK for Java v2 (`s3`). Cùng một client nói chuyện với R2 (production) và S3Mock (máy local, test tích hợp) chỉ bằng cách đổi `endpoint`; dùng kiểu đường dẫn (path-style) cho S3Mock.
- **Thay R2 ở máy local và trong test:** `adobe/s3mock`, ghim phiên bản. Dự định ban đầu là MinIO, nhưng từ cuối 2025 MinIO không còn phát hành image Docker công khai (`minio/minio` không kéo được nữa). S3Mock nhỏ, tạo bucket lúc khởi động, cho đọc không cần đăng nhập giống bucket công khai của R2, và giữ nguyên `Content-Type`, `Cache-Control` của object.
- **Key bất biến:** `products/{productId}/{imageId}.{jpg|png|webp}`. Mỗi lần tải lên là một ID mới, nên một key không bao giờ đổi nội dung. Object được ghi kèm `Cache-Control: public, max-age=31536000, immutable` (bài G9.01 §7.3).
- **Đọc công khai, không ký URL:** bucket cho phép đọc công khai, API trả `{shop.storage.public-base-url}/{key}` (IMG-09). Đây là chỗ làm khác bài G6.04 §5.3 (bucket riêng tư cộng presigned URL): ảnh sản phẩm không có gì cần giấu, và URL cố định thì CDN cùng Next.js mới cache được.
- **Kiểm cỡ ở biên:** `spring.servlet.multipart.max-file-size=5MB`. File lớn hơn bị từ chối với 413 trước khi tới code (IMG-02, bài G8.05 §2.4).
- **Kiểm nội dung trong domain:** `ImageType.detect` đọc 12 byte đầu và so với danh sách cho phép (allowlist) JPEG, PNG, WebP (IMG-03).
- **Thứ tự ghi:**
  1. Kiểm `If-Match` và luật của aggregate (tối đa 8 ảnh).
  2. Ghi file.
  3. Thêm ảnh vào aggregate và lưu dòng database.

  Theo bài G9.05 §2, không có thứ tự nào an toàn tuyệt đối khi ghi hai nơi. Thứ tự này chỉ để lại **file mồ côi** khi bước 3 hỏng: không ai thấy file đó và dọn được. Làm ngược lại thì có dòng trỏ tới file không tồn tại, và khách thấy ảnh vỡ.
- **Ngoại lệ có chủ đích với coding-conventions mục 111** ("không gọi ra ngoài bên trong transaction DB"): bước 2 chạy trong transaction của use case, vì bước 1 phải kiểm trên dữ liệu vừa đọc. Trong lúc ghi file, request giữ một kết nối database. Chấp nhận được vì người tải ảnh chỉ là vài admin, vài chục ảnh mỗi ngày. Để kết nối không bị giữ vô hạn, S3 client có giới hạn thời gian: 2 giây để mở kết nối, 15 giây mỗi lần thử, 30 giây cho cả lời gọi, kèm chính sách retry chuẩn của SDK (`StorageConfig`, `StorageConfigTest`). Nếu khách cũng được tải ảnh lên thì xem lại ngoại lệ này (mục "Khi nào nên xem lại").
- **Không làm ở backend:** đổi định dạng, đổi kích thước, xóa EXIF. Storefront đổi định dạng và kích thước (BR-63). EXIF có thể chứa vị trí chụp, nhưng ảnh do admin tải lên, nên rủi ro thấp.

## Hệ quả
- (+) Database chỉ giữ key và alt; ảnh được phục vụ từ R2 hoặc CDN, không qua JVM.
- (+) Đổi R2 sang S3 hay nhà cung cấp khác chỉ là đổi cấu hình `shop.storage.*`.
- (+) Test tích hợp gọi API S3 qua mạng thật (Testcontainers), nên kiểm được cả việc "không có object nào bị ghi" khi request bị từ chối.
- (−) S3Mock không kiểm access key và không có bucket policy: cấu hình sai khóa hay quyền của R2 chỉ lộ ra khi chạy trên môi trường thật. Cần một lần thử tải ảnh lên R2 khi deploy staging (M5).
- (−) Thêm một dịch vụ cho máy local (S3Mock trong `docker-compose`) và một dependency lớn (AWS SDK).
- (−) File mồ côi khi bước ghi database của lần tải lên hỏng. Cần một job dọn dẹp so key trong bucket với bảng `product_images`.
- **Xóa ảnh** (IMG-08, slice 2b-3c-2) không gọi S3 trong transaction: use case phát event `ImageRemoved`, được lưu vào `event_publication` cùng transaction với việc xóa dòng (outbox, ADR-0004); listener xóa file sau commit và worker gửi lại event nếu lần xóa hỏng. Rollback thì file còn nguyên. Vì vậy xóa ảnh không để lại file mồ côi.
- **Khi nào nên xem lại:**
  - Khách (không chỉ admin) được tải ảnh lên, ví dụ ảnh đánh giá: lưu lượng và rủi ro khác hẳn, nên xem lại presigned upload, xóa EXIF và quét file.
  - Số file mồ côi vượt khoảng 1% số ảnh.
