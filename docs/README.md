# Tài liệu Fashion-shop

Đọc theo thứ tự:

1. **Nghiên cứu**: [research/01-adidas-research.md](research/01-adidas-research.md): học gì từ adidas.com.vn
2. **Sản phẩm**:
   - [product/prd.md](product/prd.md): làm gì, cho ai, đo thành công thế nào, các mốc M0–M9
   - [product/srs.md](product/srs.md): hệ thống phải làm chính xác gì (câu EARS có ID, biên, lỗi, test kiểm chứng); viết theo từng mốc, trước khi code
  - [product/srs-learning.md](product/srs-learning.md): mỗi ID của SRS học được gì (bài và mục cần đọc, câu hỏi "vì sao", bẫy, test)
   - [product/learning-map.md](product/learning-map.md): mỗi mốc M0 → M9 luyện bài nào, và mỗi bài G0.01 → G10.05 đã hay sẽ luyện ở đâu
3. **Kiến trúc**: [architecture/architecture.md](architecture/architecture.md): C4, module, ERD, các luồng quan trọng, API
4. **Kỹ thuật**:
   - [engineering/repo-structure.md](engineering/repo-structure.md): cấu trúc repo, mẫu module, đặt file mới ở đâu
   - [engineering/coding-conventions.md](engineering/coding-conventions.md): quy ước Java, API, DB, FE, test, Git; Definition of Done
5. **Quyết định (ADR)**:

| # | Quyết định | Trạng thái |
|---|---|---|
| [0001](adr/0001-modular-monolith.md) | Modular monolith (Spring Modulith) thay vì microservices | Chấp nhận |
| [0002](adr/0002-tech-stack.md) | Java/Spring Boot + PostgreSQL + Redis; Next.js cho frontend | Chấp nhận |
| [0003](adr/0003-product-variant-sku-model.md) | Mô hình Product → Variant (màu) → SKU (size) | Chấp nhận |
| [0004](adr/0004-order-payment-consistency.md) | UPDATE có điều kiện + outbox + idempotency cho đơn, kho, thanh toán | Chấp nhận |
| [0005](adr/0005-flash-sale-waiting-room.md) | Phòng chờ ngày drop bằng Redis | Đề xuất |
| [0006](adr/0006-monorepo-and-tooling.md) | Monorepo, hợp đồng API sinh từ code, bộ công cụ đồng bộ | Chấp nhận |
| [0007](adr/0007-auth-session-and-domains.md) | Cookie HttpOnly cùng origin, FE proxy `/api` về backend | Chấp nhận |
| [0008](adr/0008-gender-as-attribute-category-by-type.md) | Giới tính là thuộc tính sản phẩm, cây danh mục theo loại hàng | Chấp nhận |
| [0009](adr/0009-spring-in-application-layer.md) | Annotation Spring ở tầng application, domain thuần Java | Chấp nhận |
| [0010](adr/0010-pure-domain-separate-persistence-model.md) | Domain thuần Java, class JPA và mapper ở persistence, web chỉ thấy application | Chấp nhận |
| [0011](adr/0011-three-ring-module-layout.md) | Module ba vòng domain / application / infrastructure, port vào là interface use case | Chấp nhận |
| [0012](adr/0012-product-images-through-backend-to-object-storage.md) | Ảnh sản phẩm đi qua backend, lưu ở object storage theo API S3 (R2; S3Mock ở máy local) | Chấp nhận |
| [0013](adr/0013-inventory-asks-catalog-and-updates-stock-atomically.md) | Tồn kho hỏi catalog qua API công khai; đổi tồn bằng một câu UPDATE có điều kiện | Chấp nhận |
| [0014](adr/0014-idempotency-key-claimed-in-the-business-transaction.md) | Idempotency key được ghi nhận trong cùng transaction với việc nghiệp vụ | Chấp nhận |

Mẫu ADR mới: [adr/0000-template.md](adr/0000-template.md).

Trọng tâm dự án: **backend sâu (~70% công sức), frontend gọn (~30%)**.
