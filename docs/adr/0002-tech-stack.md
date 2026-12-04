# ADR-0002: Chọn công nghệ: Java/Spring Boot + PostgreSQL + Redis, Next.js cho frontend

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** PRD mục 8 (trọng tâm backend), NFR-03, NFR-07; mốc M0

## Bối cảnh
- Bộ bài học `LearningSE` dạy Java 21, Maven, Spring Boot, SQL, Redis, message queue. Kiến thức nào học xong cũng phải dùng được ngay trong dự án.
- Người làm muốn **backend sâu, frontend gọn**: frontend phải đạt SEO và accessibility (NFR-07, NFR-08) nhưng không tốn nhiều công.
- Trang thương mại điện tử cần render sẵn phía server (SSR) để SEO tốt.
- Dữ liệu có tính quan hệ cao (đơn hàng, tồn kho, tiền), cần ACID.

## Các lựa chọn đã cân nhắc
**Backend**
1. **Java + Spring Boot:** khớp bộ bài học, hệ sinh thái mạnh (Security, Modulith, Data, Testcontainers), thị trường tuyển dụng ở VN lớn. Nhược điểm: dài dòng hơn Kotlin, khởi động chậm hơn Go.
2. Kotlin + Spring: gọn hơn, nhưng lệch bộ bài học.
3. Node/NestJS: dùng chung ngôn ngữ với FE, nhưng lệch bộ bài học và yếu hơn ở mảng concurrency mà dự án muốn thể hiện.

**Database:** **PostgreSQL** (ACID, `SKIP LOCKED`, full-text search, `pg_trgm`, `pgvector` cho AI sau này) hay MySQL (thiếu nhiều tính năng vừa kể). MongoDB không hợp với đơn hàng và tồn kho.

**Truy cập dữ liệu:** JPA cho aggregate có ghi (Order, Product); `JdbcClient` cho read model và các câu UPDATE có điều kiện, vì những chỗ này cần kiểm soát chính xác câu SQL. jOOQ (SQL type-safe) chỉ xét khi số câu SQL tay nhiều lên hẳn, vì nó cần thêm bước sinh code từ schema.

**Frontend**
1. **Next.js (App Router) + TypeScript + Tailwind + shadcn/ui:** có SSR/SSG sẵn cho SEO, có bộ component đẹp và accessible sẵn, nên tiết kiệm công.
2. React SPA (Vite): SEO kém, phải tự lo SSR.
3. Thymeleaf render từ backend: một codebase, nhưng UX tương tác (bộ lọc, giỏ hàng) kém và không thể hiện được năng lực FE hiện đại.

## Quyết định
- Backend: **Java 25 (LTS), Spring Boot 4.2, Spring Modulith 2, Spring Security 7, Spring Data JPA (Hibernate 7) + JdbcClient, Flyway, springdoc-openapi 3, Maven (qua wrapper)**.
  - Chọn **Java 25 LTS** thay vì 21: là LTS mới nhất, Spring Boot 4 hỗ trợ đầy đủ, có thêm scoped values, record patterns hoàn thiện, khởi động JVM nhanh hơn (AOT cache). Code trong bộ bài học (viết cho JDK 21) chạy nguyên vẹn trên 25.
  - Chọn **Spring Boot 4.x** thay vì 3.x: dòng 3.x đã hết hỗ trợ miễn phí; Boot 4 dùng sẵn JSpecify cho null-safety, Jackson 3, Jakarta EE 11.
- Dữ liệu: **PostgreSQL 18** (dữ liệu chính; có sẵn hàm `uuidv7()`), **Redis 8** (cache, rate limit, phòng chờ).
- Phiên bản cụ thể được ghim trong `pom.xml`, `package.json`, `infra/compose` và được Dependabot nâng định kỳ. Tài liệu chỉ ghi phiên bản chính (major).
- Frontend: **Next.js 16 (App Router) + React 19 + TypeScript + Tailwind 4 + shadcn/ui + TanStack Query**. Client API **sinh từ OpenAPI**, không viết tay.
- Ranh giới công sức: FE dùng component có sẵn, không tự viết design system. Animation tối thiểu.

## Hệ quả
- (+) Mỗi giai đoạn của bộ bài học có chỗ áp dụng trực tiếp.
- (+) OpenAPI là hợp đồng duy nhất. Backend đổi API thì FE build fail, phát hiện lỗi sớm.
- (−) Phải học thêm Next.js ở mức đủ dùng (Server Components, data fetching).
- (−) Hai ngôn ngữ trong một repo, nên CI có 2 pipeline.
- **Khi nào nên xem lại:** tìm kiếm bằng PostgreSQL không đạt NFR-03 → xét OpenSearch. Cần xử lý event hàng loạt hoặc tách service → xét RabbitMQ/Kafka.
