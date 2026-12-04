# ADR-0010: Domain thuần Java, mô hình lưu trữ riêng ở tầng hạ tầng

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** US-22, NFR-09, ADR-0009. Thay thế mục "Aggregate root đồng thời là JPA entity" cũ của coding-conventions 2.4. Tên package bên dưới theo bố cục ba vòng của [ADR-0011](0011-three-ring-module-layout.md)

## Bối cảnh
- Bản đầu của slice 2a cho `Product` vừa là aggregate root vừa là JPA entity (`@Entity` nằm trong `domain`), theo coding-conventions 2.4 lúc đó.
- Bài G3.07 (kiến trúc phân tầng) nói ngược lại:
  - domain chỉ dùng JDK;
  - ánh xạ domain ↔ bảng nằm ở adapter (mục 8.4);
  - bảng "Sai lầm hay gặp" ghi: domain import JPA là sai.
- Bài G3.07 mục 8.3: REST dùng DTO riêng, để đổi domain không làm vỡ API.
- Chính bản đầu đã cho thấy cái giá của việc trộn tầng: controller đọc entity sau khi transaction đã đóng, nên gặp `LazyInitializationException` (500).

## Các lựa chọn đã cân nhắc
1. **(A) Một class cho cả domain và bảng.**
   - Ưu: ít code.
   - Nhược: domain bị bảng "nặn hình" (constructor rỗng cho JPA, field kiểu `UUID`/`String` thay vì value object, lazy loading lọt ra ngoài).
   - Nhược: các tầng phụ thuộc chéo nhau.
2. **(B) Tách hẳn:**
   - domain thuần Java;
   - `infrastructure` có class JPA riêng (`ProductJpaEntity`…) cộng một mapper;
   - repository là port trong `application.port.driven`;
   - REST chỉ thấy command/view và interface use case của application.
   - Nhược: thêm mapper và các record command/view; định dạng và enum của API lặp lại phía web.

## Quyết định
Chọn **(B)**. Mỗi ranh giới đều có luật ArchUnit, nên phá là CI đỏ:
- `domain` (và `shared.domain`) chỉ phụ thuộc `java..`, `org.jspecify..` và `..domain..`.
- Class `@Entity` chỉ nằm trong `infrastructure.persistence`.
- `infrastructure.web` không import `domain` hay `infrastructure.persistence`.
- `application` không import `infrastructure`. Nó gọi lưu trữ qua port trong `application.port.driven`.
- Các factory `restore(...)` dựng lại aggregate từ dữ liệu đã lưu (bỏ qua luật tạo mới) chỉ được gọi từ `infrastructure.persistence`.

Cách giữ khóa lạc quan khi domain không còn `@Version`:
- Domain giữ `version` như một số thường.
- Adapter tải dòng trong cùng transaction và so `version`. Lệch thì ném lỗi khóa lạc quan (412).
- Hibernate vẫn kiểm `WHERE version = ?` lúc ghi, để chặn hai request đua nhau.

Phần lặp lại ở web (regex định dạng, giá trị enum) được `ApiFormatsTest` so với domain, nên không thể lệch nhau âm thầm.

## Hệ quả
- (+) Luật nghiệp vụ không phụ thuộc framework: test bằng JUnit thuần, đổi cách lưu trữ không đụng domain.
- (+) API là hợp đồng riêng: đổi tên trong domain không làm vỡ client.
- (+) Không còn lazy loading lọt ra ngoài transaction: ra khỏi use case chỉ là view chứa giá trị thường.
- (−) Thêm code: mapper (~150 dòng cho catalog), command và view bằng kiểu đơn giản, enum lặp ở web.
- (−) Ghi một aggregate phải đồng bộ danh sách con theo ID (thêm, sửa, xóa) trong mapper.
- **Khi nào nên xem lại:** nếu mapper của nhiều module trở thành nguồn lỗi chính, cân nhắc sinh mapper bằng công cụ (MapStruct). Ranh giới giữa các tầng vẫn giữ nguyên.
