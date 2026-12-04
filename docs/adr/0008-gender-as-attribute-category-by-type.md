# ADR-0008: Giới tính là thuộc tính của sản phẩm, cây danh mục chỉ theo loại hàng

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** US-01, US-02, ADR-0003, M2

## Bối cảnh
- US-01 mô tả menu 3 cấp: Nam / Nữ / Trẻ em → Giày / Quần áo / Phụ kiện → loại (Chạy bộ, Bóng đá…), URL `/nam/giay/chay-bo`.
- Nhiều sản phẩm là **unisex** và phải hiện ở cả menu Nam lẫn Nữ. Nhóm "Giày → Chạy bộ" giống hệt nhau dưới mỗi giới tính.
- Một sản phẩm chỉ có một danh mục (ADR-0003).

## Các lựa chọn đã cân nhắc
1. **Giới tính là cấp 1 của cây danh mục** (`nam/giay/chay-bo`, `nu/giay/chay-bo`…): đúng y hệt menu. Nhưng sản phẩm unisex phải nằm ở 2 nơi (cần quan hệ nhiều-nhiều), cây bị lặp 3 lần, admin phải sửa 3 nhánh giống nhau.
2. **Giới tính là thuộc tính, cây danh mục theo loại hàng** (`giay/chay-bo`): mỗi sản phẩm một danh mục và một giới tính `MEN | WOMEN | KIDS | UNISEX`. Menu là tổ hợp "giới tính × cây".

## Quyết định
Chọn **(2)**:
- `catalog.categories` là cây tối đa 2 cấp: nhóm (Giày, Quần áo, Phụ kiện) → loại (Chạy bộ, Bóng đá…). Mỗi danh mục có `slug` và `path` (`giay/chay-bo`) duy nhất.
- `catalog.products.gender` ∈ `MEN | WOMEN | KIDS | UNISEX`.
- URL storefront `/{gioi-tinh}/{nhom}/{loai}`: đoạn đầu là giới tính (`nam`, `nu`, `tre-em`), phần còn lại là `path` danh mục. `/nam/giay/chay-bo` nghĩa là `gender ∈ {MEN, UNISEX}` **và** danh mục nằm trong cây con `giay/chay-bo`. `/tre-em/...` chỉ lấy `KIDS`.
- API: `GET /api/v1/products?gender=MEN&category=giay/chay-bo`; backend tự gộp `UNISEX` khi lọc `MEN` hoặc `WOMEN`.

## Hệ quả
- (+) Một sản phẩm một danh mục, không cần bảng nối; cây nhỏ, admin dễ quản lý.
- (+) Menu 3 cấp của US-01 vẫn giữ nguyên với người dùng.
- (−) Không có danh mục chỉ dành riêng cho một giới tính (ví dụ "Đồ bơi nữ" có loại khác hẳn Nam). Khi cần, menu ẩn loại không có sản phẩm của giới tính đó (dựa vào số đếm của read model).
- **Khi nào nên xem lại:** khi cần danh mục theo chiến dịch hoặc bộ sưu tập (một sản phẩm thuộc nhiều nhóm): thêm khái niệm "bộ sưu tập" riêng, không sửa cây này.
