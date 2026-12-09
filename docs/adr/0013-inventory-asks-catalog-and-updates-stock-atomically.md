# ADR-0013: Tồn kho hỏi catalog qua API công khai và đổi tồn bằng một câu UPDATE có điều kiện

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-06
- **Liên quan:** Q-S3 (SRS v0.13), US-23, INV-01 → INV-08, NFR-01, ADR-0001, ADR-0011, bài G3.08 §3, G4.07 §4

## Bối cảnh
- `inventory` giữ tồn theo SKU, nhưng SKU do `catalog` tạo và sở hữu. INV-08: nhập kho cho một mã SKU không có trong catalog phải trả 404.
- ADR-0001: mỗi module sở hữu bảng của mình, không có khóa ngoại sang module khác, không JOIN chéo.
- Kiến trúc §5: `catalog` và `inventory` cùng ở tầng nền; chưa có cạnh phụ thuộc nào giữa hai module.
- INV-04 và INV-06: tồn không được xuống dưới số đang giữ, và hai lần đổi cùng lúc không được mất lần nào. Tồn kho bị ghi thường xuyên và đồng thời (nhập kho, từ M3 thêm giữ hàng khi đặt đơn).

## Các lựa chọn đã cân nhắc

**Kiểm SKU có tồn tại (Q-S3)**
1. **`inventory` gọi API công khai của `catalog`** (`catalog.CatalogApi`), đồng bộ, trong cùng transaction.
   - (+) Nhất quán ngay: thêm size xong là nhập kho được liền.
   - (+) Không có vòng: `catalog` không biết gì về `inventory`.
   - (−) Thêm một cạnh `inventory → catalog`.
2. **`inventory` giữ bản sao danh sách SKU, cập nhật qua event của catalog.**
   - (+) Hai module tách hẳn.
   - (−) Nhất quán có độ trễ: vừa thêm size có thể bị 404.
   - (−) Thêm event chỉ để phục vụ việc này, khi chưa có bên nghe nào khác (G3.09 §9.4).
3. **Khóa ngoại từ `inventory.stock_items` sang `catalog.skus`.**
   - (+) Đơn giản nhất.
   - (−) Trái ADR-0001: buộc hai module chung một database mãi mãi.

**Đổi tồn**
1. **Nạp aggregate `StockItem`, sửa trong Java, lưu lại với optimistic lock** (như `Product`).
   - (−) Hai người nhập cùng lúc: một người bị 412 và phải thử lại, dù cả hai đều đúng. Từ M3, đặt hàng cùng lúc sẽ va nhau liên tục.
2. **Một câu `UPDATE ... SET on_hand = on_hand + ? WHERE ... AND on_hand + ? >= reserved`.**
   - (+) Kiểm và ghi trong một bước, dưới khóa dòng: lần thứ hai chờ lần đầu commit rồi cộng trên số mới. Mọi request đều thành công, không mất gì.
   - (−) Luật INV-04 nằm trong SQL, không trong một method của domain.

## Quyết định
- **Q-S3 chọn (1).** `catalog` công bố interface `com.fashionshop.catalog.CatalogApi` ở package gốc (API công khai theo Spring Modulith). `inventory` chỉ biết `SkuId`. Kiến trúc §5 thêm cạnh `inventory → catalog`.
  - *Bổ sung ở slice 3c-2 (INV-10):* `CatalogApi.describe(Collection<SkuId>)` trả mã SKU, tên sản phẩm, màu, size cho cả một trang danh sách trong **một** câu truy vấn, tránh N+1. Size không còn trong catalog (dòng tồn mồ côi) vẫn hiện trong danh sách, không có nhãn.
  - *Bổ sung ở slice 4 (INV-11):* `CatalogApi.sizesOnSale(String variantCode)` trả các size của một phối màu, theo thứ tự size, chỉ khi sản phẩm đang bán (`ACTIVE`). Danh sách rỗng nghĩa là shop không hiện phối màu đó; inventory trả 404 mà không cần biết vì sao. Catalog vẫn không phụ thuộc inventory: frontend gọi tình trạng size riêng, không qua chi tiết sản phẩm.
- **Đổi tồn chọn (2).** Adapter `StockPersistenceAdapter` dùng `JdbcClient`:
  1. `INSERT ... ON CONFLICT DO NOTHING` tạo dòng 0 cho SKU chưa từng nhập kho;
  2. `UPDATE` có điều kiện, `RETURNING` mức tồn mới; không có dòng trả về nghĩa là INV-04 từ chối;
  3. ghi một dòng nhật ký `stock_movements` trong cùng transaction.
- Domain giữ những luật không phụ thuộc tồn hiện tại: `StockChange` (khác 0, nhập hàng chỉ cộng, lý do `OTHER` cần ghi chú). Ràng buộc `CHECK (on_hand >= reserved AND reserved >= 0)` là lưới an toàn dưới câu `UPDATE`.
- Nhật ký chỉ ghi thêm: không có use case sửa hay xóa, và trigger chặn `UPDATE`, `DELETE`, `TRUNCATE` trên bảng.

## Hệ quả
- (+) INV-06 có test 50 luồng trên PostgreSQL thật. Đổi sang đọc rồi ghi thì test đỏ (mất 4 trên 50 thay đổi khi thử).
- (+) `inventory` không đọc bảng của `catalog`; `ModularityTest` giữ ranh giới đó.
- (−) Tồn kho không theo mẫu "nạp aggregate, sửa, lưu" như phần còn lại. Người đọc code cần ADR này để hiểu vì sao.
- (−) **Dòng tồn mồ côi:** CAT-15 cho xóa size khi sản phẩm còn nháp. Nếu size đó đã được nhập kho, dòng tồn và nhật ký vẫn còn, trỏ tới một `SkuId` không còn trong catalog. `catalog` không biết `inventory` nên không chặn được. Chấp nhận ở M2: chỉ xảy ra với sản phẩm nháp, và nhật ký vẫn đúng về mặt lịch sử.
- **Khi nào nên xem lại:**
  - Tách `inventory` ra service riêng: lời gọi `CatalogApi` thành lời gọi mạng, cân nhắc bản sao qua event (lựa chọn 2).
  - Dòng tồn mồ côi xuất hiện thật: thêm event `SkuRemoved` từ catalog, hoặc chặn xóa size đã có tồn qua một API ngược lại mà không tạo vòng.
