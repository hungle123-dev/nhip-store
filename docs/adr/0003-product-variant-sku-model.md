# ADR-0003: Mô hình sản phẩm 3 tầng: Product → Variant (phối màu) → SKU (size)

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** US-02, US-04, US-07, US-22, US-23

## Bối cảnh
- Khảo sát adidas (tài liệu nghiên cứu, mục 4): `base_model_number` (BSZ08) → article theo màu (B75806, có URL, ảnh, giá riêng) → SKU theo size (B75806_530, có GTIN, tồn kho riêng).
- Khách lọc theo **size còn hàng** và theo **màu**. Thẻ sản phẩm ở trang danh sách hiển thị theo **phối màu** ("3 colours").
- Giá có thể khác nhau giữa các phối màu (màu cũ được sale, màu mới thì không).
- Quần áo dùng size chữ (S/M/L), quần dùng số (28/30), giày dùng 39–45, nên size cần có thứ tự sắp xếp.

## Các lựa chọn đã cân nhắc
1. **2 tầng Product → SKU, màu và size đều là thuộc tính của SKU:** đơn giản. Nhưng ảnh và giá theo màu bị lặp ở mọi size, URL theo màu khó làm, thẻ ở trang danh sách phải gom nhóm khi đọc.
2. **Mô hình EAV tổng quát (option/option value tùy ý, như Shopify):** linh hoạt. Nhưng truy vấn lọc phức tạp, kiểu dữ liệu yếu, và linh hoạt kiểu đó là thừa với shop thời trang.
3. **3 tầng Product → Variant (màu) → SKU (size):** khớp domain và khớp cách khách mua.

## Quyết định
Chọn **(3)**:
- `product`: thông tin chung (tên, mô tả, danh mục, giới tính, môn thể thao, chất liệu, `max_qty_per_order`).
- `product_variant`: phối màu, gồm `code` (URL `/p/{slug}/{code}`), `color_name`, `color_family` (để lọc), ảnh, `list_price`, `sale_price`.
- `sku`: size, gồm `code`, `size_label`, `size_order`, `gtin`. **Tồn kho gắn với SKU** (trong module `inventory`, liên kết bằng `sku_id`, không có foreign key chéo module).
- Đánh giá (review) gắn với `product` (dùng chung cho mọi màu, giống adidas).

## Hệ quả
- (+) URL, ảnh, giá theo phối màu rất tự nhiên. Read model ở trang danh sách có mỗi dòng là một variant.
- (+) Tồn kho theo SKU khớp với thực tế ở kho.
- (−) Thêm một bảng và một lần JOIN. Màn hình admin nhập sản phẩm phức tạp hơn (cần màn hình kiểu ma trận màu × size).
- **Khi nào nên xem lại:** khi bán thêm loại hàng có trục biến thể khác (ví dụ dung tích, chất liệu) → xét thêm bảng thuộc tính cho variant.
