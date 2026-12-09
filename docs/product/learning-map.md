# Bản đồ bài học → mốc của NHỊP

| Trạng thái | Phiên bản | Đi kèm |
|---|---|---|
| Đang review | 0.1 | [PRD](prd.md) §12, [SRS](srs.md) v0.18, [thẻ học](srs-learning.md) v0.15 |

Tài liệu này trả lời hai câu hỏi:

1. **Mỗi mốc M0 → M9 làm gì, luyện những bài nào, ra sản phẩm gì?** (mục 2 và 3)
2. **Mỗi bài trong `D:\LearningSE\Lessons` (G0.01 → G10.05) được luyện ở đâu trong NHỊP?** Đã luyện chưa, ở file hay ID nào; nếu chưa thì sẽ luyện ở mốc nào, bằng tính năng nào. (mục 4)

PRD §12 chỉ ghi nhóm bài cho mỗi mốc ("G5.x", "G8.x"). [srs-learning.md](srs-learning.md) chi tiết tới từng mục, nhưng chỉ cho M2. Bản đồ này nối hai thứ đó lại, và ghi thẳng những bài **chưa có chỗ luyện** (mục 5).

---

## 1. Cách đọc

**Ký hiệu trạng thái**

| Ký hiệu | Nghĩa |
|---|---|
| ✅ | Đã luyện trong code đã merge; có file, ID SRS hoặc PR để xem lại |
| 🟡 | Đã luyện một phần; phần còn lại nằm ở mốc ghi kèm |
| ⬜ | Chưa luyện; mốc và tính năng sẽ luyện được ghi kèm |
| ➖ | Không có chỗ luyện tự nhiên trong NHỊP; mục 5 nói cách bù |

**Ba điều cần nhớ khi đọc bài học**

- **Số mốc trong bài là của TicketHub, không phải của NHỊP.** Bài viết "Áp dụng vào TicketHub (M3)" hay "(M7)" là mốc của project mẫu trong bộ bài. Mốc của NHỊP là mốc ở bảng mục 2 của tài liệu này, theo PRD §12.
- **"Luyện" nghĩa là có code và test thật**, không phải chỉ đọc. Một bài chỉ được đánh ✅ khi có thứ để chỉ ra: class, test, migration, ADR hay workflow.
- **Mục cần đọc trước mỗi slice vẫn lấy từ dòng "Bài" trong thẻ học** ([srs-learning.md](srs-learning.md)). Bản đồ này để nhìn toàn cảnh, không thay thế thẻ học.

---

## 2. Toàn cảnh theo mốc

| Mốc | Trạng thái | Làm gì | Module | Nhóm bài chính | Kiểm chứng (PRD §7) |
|---|---|---|---|---|---|
| **M0** | ✅ | Monorepo, Taskfile, git hook, CI, khung BE + FE chạy được, hạ tầng local | (khung) | G1.01–G1.05, G1.08, G5.05, G6.01 (compose) | NFR-09: CI chạy test và lint mọi PR |
| **M1** | ✅ | PRD, kiến trúc C4, ERD, ADR-0001 → 0007, quy ước code | (tài liệu) | G2.03–G2.04, G3.06, G3.10 | Tài liệu đã duyệt |
| **M2** | 🟡 | Catalog + Inventory: quản trị sản phẩm và kho, menu, chi tiết, danh sách và lọc (US-01, 02, 04, 06, 07, 22, 23) | `catalog`, `inventory`, `search`, `shared` | G0.01–G0.03, G0.15, G0.17, G3.01–G3.09, G4.01–G4.08, G4.10, G4.12, G5.01, G5.03, G8.01, G8.03, G8.05 | SRS M2, `ApiContractIT`, `ArchitectureTest`, `ModularityTest` |
| **M3** | ⬜ | Tài khoản, giỏ, checkout, đơn, thanh toán giả lập, COD, tìm kiếm (US-03, 11, 13, 14, 16, 17, 18, 24, 34, 35, 36, 38, 39) | `identity`, `cart`, `ordering`, `payment`, `pricing`, `geo`, `notification`, `audit` | G4.06–G4.12, G8.02–G8.04, G3.04–G3.05, G9.05 | NFR-11 (đồng ý chính sách) |
| **M4** | ⬜ | Kiểm thử sâu: không bán vượt, thanh toán đúng một lần, E2E | (mọi module) | G5.01–G5.06, G0.15, G4.06–G4.07 | NFR-01, NFR-02 |
| **M5** | ⬜ | Storefront hoàn chỉnh, SEO, accessibility, deploy staging, sao lưu | FE, hạ tầng | G6.01–G6.03, G6.04 (một phần), G0.16 | NFR-07, NFR-08, NFR-12 |
| **M6** | ⬜ | Bảo mật toàn diện + P1: voucher, wishlist, điểm, dashboard admin, VNPay sandbox, đo lường (US-05, 08, 09, 12, 15, 20, 21, 25, 26, 37, 40, 41) | `pricing`, `loyalty`, `cart`, `analytics`, `content`, `payment` | G8.01–G8.06 | NFR-06 |
| **M7** | ⬜ | Quan sát: log JSON, metrics, tracing, health, SLO, runbook | (xuyên suốt) | G7.01–G7.05 | NFR-05, NFR-10 |
| **M8** | ⬜ | Drop giới hạn, phòng chờ, load test; đo virtual thread rồi mới bật (US-27, 28) | `drop` | G9.01–G9.06, G5.04, G0.14 | NFR-03, NFR-04 |
| **M9** | ⬜ | Bản 2: lớp AI (US-30 → US-33) | `search` + mới | ngoài bộ bài (AI Engineer); G10.04 | — |

Những bài không gắn với một mốc mà dùng suốt dự án: G1.06–G1.11, G2.01–G2.02, G2.05, G10.01–G10.05 (mục 3.11).

---

## 3. Chi tiết từng mốc

### 3.1. M0: khung dự án ✅

| Việc đã làm | Bài, mục | Ở đâu trong repo |
|---|---|---|
| Monorepo BE + FE + contracts + infra | G1.01 §7, §8 (`.gitignore`, CRLF/LF) | [ADR-0006](../adr/0006-monorepo-and-tooling.md), `.gitattributes` |
| Nhánh theo story, Conventional Commits, squash merge, ruleset chặn push thẳng `main` | G1.02 §6, G1.03 §2, §4 | `scripts/check-commit-msg.sh`, `.github/workflows/pr-title.yml`, `CONTRIBUTING.md` |
| Maven Wrapper, lifecycle `verify` | G1.04 §3–§5 | `backend/mvnw`, `backend/pom.xml` |
| CI cho từng phần, required check | G1.05 §2–§5, §7 | `.github/workflows/backend.yml`, `frontend.yml`, `contracts.yml`, `pr-title.yml`, `secrets.yml` |
| Format và lint do máy làm | G1.08 §7; G5.05 §5, §6 | Spotless (palantir), Checkstyle, `lefthook.yml` (pre-commit) |
| Đo coverage | G5.05 §7, §8 | JaCoCo trong `pom.xml`, artifact `backend-coverage` trên CI |
| Hạ tầng local bằng một lệnh | G6.01 §9 | `infra/compose/docker-compose.yml` (PostgreSQL 18, Redis 8, S3 mock, Mailpit), `task infra:up` |
| Chặn secret ở hook và CI | G8.04 §9, §10 | `gitleaks` trong `lefthook.yml` và `secrets.yml` |
| Cập nhật dependency tự động | G8.05 §9 | `.github/dependabot.yml` |
| Template PR, Definition of Done | G1.10 §4; G5.06 §11 | `.github/PULL_REQUEST_TEMPLATE.md`, [coding-conventions.md](../engineering/coding-conventions.md) mục 10 |

### 3.2. M1: tài liệu ✅

| Việc đã làm | Bài, mục | Ở đâu |
|---|---|---|
| User story, acceptance criteria, NFR có con số, use case UC-01 | G2.03 §5–§8 | [prd.md](prd.md) §5–§7, phụ lục B |
| PRD theo khung chuẩn; SRS câu EARS có ID; ma trận truy vết | G2.04 §3, §5, §6 | [prd.md](prd.md), [srs.md](srs.md) §11 |
| C4 cấp 1–3, ERD, state machine đơn hàng | G3.06 §3, §6, §7 | [architecture.md](../architecture/architecture.md) §3–§7 |
| ADR cho từng quyết định lớn, ghi các phương án đã bỏ | G3.10 §2–§5, §8 | `docs/adr/0001` → `0014` |
| Modular monolith, ranh giới module, tầng phụ thuộc | G3.08 §3, §5, §8 | [ADR-0001](../adr/0001-modular-monolith.md), architecture §5 |

### 3.3. M2: catalog và inventory 🟡

Đã xong slice 2a → 5a (PR #7 → #26). Còn: **5b-1, 5b-2** (chi tiết sản phẩm), **6** (read model danh sách), **7** (storefront).

**Đã luyện**

| Chủ đề | Bài, mục | Ví dụ trong code | ID SRS |
|---|---|---|---|
| Value object bất biến, trạng thái sai không biểu diễn được | G0.03 §3, §6 | `Money`, `Slug`, `VariantCode`, `CategoryPath`, `StockLevel` (kiểm `0 ≤ reserved ≤ onHand`) | GEN-06, CAT-01, CAT-05, INV-03 |
| Aggregate, root, sửa qua method nghiệp vụ, không setter | G3.09 §3, §4, §10 | `Product` là root của phối màu, size, ảnh | CAT-01 → CAT-21 |
| Domain event | G3.09 §9 | `ImageRemoved` → xóa file sau commit | IMG-08 |
| State machine | G3.05 §3 | `ProductStatus`, `StatusChange` (DRAFT → ACTIVE → ARCHIVED) | CAT-19, CAT-21, CAT-22 |
| Hexagonal ba vòng, port và adapter, ArchUnit giữ luật | G3.07 §4, §9; G3.02 §5 | `domain` / `application` / `infrastructure`; `ArchitectureTest` | GEN-14, [ADR-0009 → 0011](../adr/) |
| Gọi chéo module qua API công khai, không có vòng | G3.08 §3, §5 | `CatalogApi`, `ModularityTest` | INV-08, [ADR-0013](../adr/0013-inventory-asks-catalog-and-updates-stock-atomically.md) |
| Facade cho module khác | G3.04 §4 | `CatalogFacade` cài `CatalogApi` | INV-08 |
| REST: tài nguyên, mã trạng thái, Problem Details, DTO riêng | G4.01 §3, §5–§7 | `GlobalExceptionHandler`, `Api*` enum tách khỏi domain | GEN-01 → GEN-11 |
| Phân trang số trang và con trỏ | G4.01 §8 | `PageResponse`, `CursorResponse`, `Cursors` | GEN-07, INV-09, INV-10 |
| ETag và `If-Match` chống ghi đè | G4.01 §10; G4.07 §5 | `@Version`, 412/428 | GEN-09 → GEN-13 |
| Code-first OpenAPI, kiểm thay đổi phá vỡ, sinh kiểu cho FE | G4.02 §4, §5 | `contracts/openapi.json`, `ApiContractIT`, `oasdiff` trong `contracts.yml` | (mọi API) |
| Spring Boot: proxy `@Transactional`, `@RestControllerAdvice`, cấu hình có kiểu, actuator | G4.03 §4, §8, §9, §11 | `InventoryProperties` (`@Validated`), `CatalogProperties` | GEN-01 |
| SQL: `EXISTS`, JOIN, tránh N+1 | G4.04 §4, §5.3, §10.2 | `CategoryMenuQueries`, `SkuLabelQueries.describe` | NAV-02, INV-10 |
| Index: B-tree nhiều cột, index biểu thức, đọc `EXPLAIN` trong test | G4.05 §5, §7.3, §9 | `ix_stock_items_available`, `StockQueryPlansIT` | CAT-24, INV-09, INV-10 |
| Transaction, UPDATE có điều kiện, khóa theo dòng | G4.06 §7; G4.07 §4 | `StockPersistenceAdapter`, 50 lần đổi tồn cùng lúc | INV-01, INV-04 → INV-06 |
| Migration chỉ tiến, constraint có tên, dữ liệu tham chiếu | G4.08 §4, §9 | `db/migration/V…`, `SchemaConventionsIT` | GEN-08 |
| Cache: chỗ nào không được cache | G4.10 §5 | `Cache-Control: no-store` (tình trạng size), `max-age=60` (menu) | INV-12, NAV-02 |
| Idempotency key trong cùng transaction | G4.12 §3, §6 | `IdempotencyPort`, `platform.idempotency_keys` | INV-07, [ADR-0014](../adr/0014-idempotency-key-claimed-in-the-business-transaction.md) |
| Unit test, AAA, test tham số, `Clock` inject | G5.01 §6, §7, §11 | `StockStatusTest` (`@CsvSource` biên 0/1/3/4) | INV-11, CAT-22 |
| Integration test một context, một container | G5.03 §5, §6, §7 | `@IntegrationTest`, `*ApiIT` | GEN-12, INV-06 |
| Giá trị biên, bảng chuyển trạng thái | G5.06 §6, §7 | `StockStatusTest`, `ProductStatusTransitionTest` | INV-11, CAT-22 |
| Thử phá code (mutation bằng tay) | G5.05 §9 | Ghi trong mỗi thẻ học "Thử phá: …" | INV-06, INV-10, INV-11, NAV-02 |
| Phân quyền: từ chối mặc định, RBAC, ma trận | G8.03 §3, §4, §10, §11 | `Permissions`, `CatalogAccessMatrixTest`, `InventoryAccessMatrixTest` | CAT-26, CAT-27, GEN-04, GEN-05 |
| 404 thay 403 để không lộ sự tồn tại | G8.03 §5.3; G8.01 §4 | Nháp và đã lưu trữ trả 404 | INV-11, PDP-04 (5b-1) |
| Kiểm dữ liệu vào ở biên, kiểm nội dung file | G8.05 §2 | Bean Validation; ảnh kiểm magic bytes | GEN-03, IMG-02 → IMG-04 |
| Không lộ nhiều hơn cần thiết | G8.05 §7 | Khách thấy mức tồn, không thấy số | INV-11 |
| Object storage | G6.04 §5 | `S3ImageStorageAdapter` | IMG-01, IMG-09, [ADR-0012](../adr/0012-product-images-through-backend-to-object-storage.md) |
| Concurrency trên DB thật | G0.15 §3, §12 | 50 luồng đổi tồn cùng lúc | INV-06 |
| Chuẩn hóa, khóa, quan hệ | G0.17 §3–§5 | ERD catalog, inventory | CAT-06, INV-05 |

**Còn lại trong M2**

| Slice | Việc | Bài, mục |
|---|---|---|
| 5b-1 | Chi tiết sản phẩm theo slug, số truy vấn cố định, DTO cho khách | G4.01 §3, §7.1; G4.04 §10.2; G3.07 §8.3; G8.03 §5.3; G8.05 §2.5 |
| 5b-2 | Mở thẳng phối màu, kiểm quan hệ cha con trên URL, ghép tình trạng size | G4.01 §3; G8.03 §5.2; G8.01 §4.1; G9.03 §7.4 |
| 6 | Read model `search`, event `ProductPublished` qua outbox của Spring Modulith, lọc, sắp xếp, facet | G9.05 §3, §5; G3.08 §6; G4.11 §6, §9; G4.04 §6, §7; G4.05 §5–§6; G4.10 §4 (cache-aside Redis cho cây danh mục, theo architecture §9) |
| 7 | Storefront: menu, danh sách, chi tiết (Next.js, SSR) | G4.01 §3.1 (URL `nam`/`nu`/`tre-em`); G5.04 §4 (E2E Playwright cho trang) |

### 3.4. M3: mua hàng ⬜

| Tính năng | Module | Bài, mục | Điểm luyện chính |
|---|---|---|---|
| Đăng ký, đăng nhập email + mật khẩu (US-17), Google OAuth2 | `identity` | G8.02 §3, §5, §7–§9, §11; G8.04 §3 | Argon2id qua `DelegatingPasswordEncoder`; JWT trong cookie `HttpOnly` ([ADR-0007](../adr/0007-auth-session-and-domains.md)); Authorization Code + PKCE |
| Refresh token xoay vòng, dùng lại thì thu hồi cả chuỗi (BR-52) | `identity` | G8.02 §7; G4.12 §2 | Lưu hash, phát hiện token bị dùng lại |
| Chặn đăng nhập sai 5 lần / 15 phút (BR-51) | `identity` | G9.04 §7, §10; G8.05 §3 | Token bucket trên Redis, khóa theo email + IP; thông báo lỗi luôn giống nhau |
| CSRF double-submit | `shared` | G8.01 §4; G8.05 §4 | `CookieCsrfTokenRepository`, header `X-CSRF-Token` |
| Đặt lại mật khẩu (US-36) | `identity`, `notification` | G8.04 §2, §6 | Token một lần, so sánh thời gian hằng định |
| Đồng ý chính sách (NFR-11) | `identity` | G2.03 §7 | Lưu thời điểm và phiên bản chính sách |
| Giỏ khách vãng lai, gộp giỏ khi đăng nhập (US-11, US-34, BR-10, BR-11) | `cart` | G8.03 §5 (giỏ của ai); G8.05 §2.5 | Kiểm lại số lượng ở server; lọc theo chủ ngay trong truy vấn |
| Báo giá hoặc tồn trong giỏ đã đổi (US-35) | `cart` | G9.03 §7 | Nhất quán khi đọc dữ liệu của module khác |
| Địa chỉ 2 cấp (US-13) | `geo` | G4.08 §9 | Dữ liệu tham chiếu nạp bằng migration |
| Tính tiền (BR-03, BR-14, BR-19) | `pricing` | G3.05 §2 (Strategy); G0.03 §3 | Phí ship, giảm giá: đổi cách tính như đổi phụ tùng |
| Đặt hàng: giữ hàng nguyên tử, UPDATE theo thứ tự `sku_id` (US-16) | `ordering`, `inventory` | G4.06 §7; G4.07 §4, §7; G0.15 §7 | [ADR-0004](../adr/0004-order-payment-consistency.md): tránh deadlock bằng thứ tự khóa |
| Trả hàng khi hết hạn giữ (TTL 15 phút) | `inventory` | G4.07 §8 (`SKIP LOCKED`); G5.01 §11 | Job nhiều tiến trình không giẫm lên nhau; test bằng `Clock` |
| Vòng đời đơn (state machine), hủy đơn (US-38), nhân viên chuyển trạng thái (US-24) | `ordering` | G3.05 §3; G3.06 §3; G5.06 §7 | Bảng chuyển trạng thái, test mọi ô |
| `POST /orders` với idempotency key | `ordering` | G4.12 §6 | Dùng lại `IdempotencyPort` của M2 |
| Cổng thanh toán giả lập + VNPay sau này qua một interface | `payment` | G3.04 §2 (Adapter); G3.02 §5 | `PaymentGateway`: `FakeGateway`, `VnPayGateway` (M6) |
| Webhook ký HMAC, `webhook_inbox` chống trùng | `payment` | G8.04 §6; G8.05 §6; G4.02 §8; G4.11 §6 | `ON CONFLICT DO NOTHING`; so chữ ký thời gian hằng định |
| Báo kết quả thanh toán sang `ordering` bằng event | `payment` → `ordering` | G9.05 §3, §7; G4.11 §5, §6; G3.08 §6 | Outbox của Spring Modulith, listener idempotent |
| Gọi cổng thanh toán có timeout và retry | `payment` | G4.12 §7, §8; G9.04 §13, §14 | Retry có backoff, chỉ retry thao tác idempotent |
| Email xác nhận (BR-64) | `notification` | G4.11 §9, §11 | Gửi sau commit qua event; Mailpit ở local |
| Nhật ký kiểm toán thao tác của STAFF/ADMIN (BR-54) | `audit` | G7.01 §6; G9.05 §7 | Nghe event của mọi module; không ghi dữ liệu nhạy cảm |
| Quản lý nhân viên, khóa tài khoản (US-39) | `identity` | G8.03 §4, §11 | Thêm dòng vào ma trận quyền |
| Lịch sử đơn của khách (US-18) | `ordering` | G8.03 §5.4; G4.01 §8 | BOLA: chỉ thấy đơn của mình, người khác gọi thì 404 |
| Tìm kiếm có gợi ý khi gõ (US-03) | `search` | G4.04 §5; G4.05 §7 (GIN, trigram); G0.10 §7 | Chuẩn hóa tiếng Việt bỏ dấu (đã có `search_fold` từ M2) |

### 3.5. M4: kiểm thử sâu ⬜

| Việc | Bài, mục | Đầu ra |
|---|---|---|
| Test plan theo rủi ro cho luồng mua | G5.06 §3, §4 | `docs/engineering/test-plan-m4.md` |
| NFR-01: 200 luồng tranh 1 SKU còn 1 cái, lặp 100 lần | G0.15 §12; G5.03 §7; G4.07 §10 | Test concurrency trên PostgreSQL thật; so sánh 3 cách khóa có số đo (architecture §13 mục 1) |
| NFR-02: gửi trùng request và webhook | G4.12 §4, §5; G5.03 §9 | Integration test cho idempotency key và `webhook_inbox` |
| Bảng quyết định cho tính tiền (voucher, điểm, phí ship) | G5.06 §8 | Test tham số theo bảng |
| TDD cho phần còn thiếu test | G5.02 §2, §6 | Sửa bug theo kiểu TDD: viết test đỏ trước |
| Mutation testing tự động | G5.05 §9, §10 | Bật PIT cho `domain` (hiện đang thử phá bằng tay) |
| Contract test giữa FE và BE | G5.04 §5–§7 | `contracts.yml` đã kiểm thay đổi phá vỡ; cân nhắc Pact nếu cần |
| E2E 3 luồng: tìm → mua → xem đơn | G5.04 §2–§4 | Playwright trong CI; chặn test chập chờn (flaky) |
| Quality gate | G5.05 §11, §12 | Ngưỡng coverage domain ≥ 70% (NFR-09) |

### 3.6. M5: storefront và staging ⬜

| Việc | Bài, mục | Đầu ra |
|---|---|---|
| Dockerfile cho API, image nhỏ, chạy không phải root | G6.01 §5–§7 | `backend/Dockerfile` |
| Pipeline: lint → test → image → scan → deploy; build một lần, promote theo digest | G6.02 §4–§7, §9 | Workflow deploy staging |
| Môi trường dev/staging/prod, 12-factor, cấu hình có kiểu, feature flag | G6.03 §2–§5, §8 | Profile `staging`, `prod`; biến môi trường |
| VPS + Nginx + TLS (Certbot), R2 cho ảnh | G6.04 §4–§8; G0.16 §5, §8 | `infra/nginx/`, `nginx -t` trên CI (architecture §10) |
| Migration tương thích ngược khi deploy | G4.08 §7; G6.06 §7 | Expand–contract |
| Sao lưu và thử khôi phục mỗi tháng (NFR-12) | G4.08 §8; G7.05 §7 | `pg_dump` mã hóa lên R2; runbook khôi phục |
| SEO: SSR, canonical, sitemap, schema.org (NFR-07) | G0.16 §10 | Lighthouse SEO ≥ 90 |
| Truy cập được (NFR-08) | (ngoài bộ bài) | Lighthouse Accessibility ≥ 90 |

### 3.7. M6: bảo mật và tính năng P1 ⬜

| Việc | Bài, mục | Đầu ra |
|---|---|---|
| Threat model cho luồng mua và trang quản trị | G8.06 §3–§8 | `docs/security/threat-model.md`: DFD, STRIDE, bảng rủi ro |
| Rà OWASP Top 10 từng mục | G8.01 §4–§14 | Checklist NFR-06, ghi lại mục nào đã chặn ở đâu |
| Header bảo mật, CORS hẹp | G8.05 §4, §5; G8.01 §14 | Nginx và Spring Security |
| Quét image và dependency, SBOM, ghim phiên bản action | G8.05 §10–§13 | Trivy, SBOM (CycloneDX), action ghim theo SHA |
| Mã hóa dữ liệu nhạy cảm khi lưu, quản lý secret | G8.04 §4, §8, §9 | Bản sao lưu mã hóa; secret qua biến môi trường |
| Voucher chống dò mã (US-15, US-26) | `pricing`; G9.04 §7; G8.05 §3 | Rate limit theo tài khoản; mã khó đoán |
| Điểm thành viên: giữ tạm, trừ, hoàn (US-21, BR-45) | `loyalty`; G4.06 §9; G0.03 §5 | Sổ điểm chỉ ghi thêm (như sổ kho) |
| VNPay sandbox thay cổng giả lập mà luồng mua không đổi | `payment`; G3.04 §2; G4.02 §8 | Cài thêm adapter, không sửa `ordering` |
| Dashboard admin, phễu chuyển đổi (US-25, US-40) | `analytics`; G4.04 §6, §7 (window function) | Báo cáo bằng SQL tổng hợp |
| Wishlist, sổ địa chỉ, trang chính sách, trang chủ (US-12, US-20, US-41, US-05) | `cart`, `identity`, `content` | Luyện lại mẫu module ba vòng |
| Bảng size, sản phẩm tương tự (US-08, US-09) | `catalog`, `search` | — |

### 3.8. M7: quan sát ⬜

| Việc | Bài, mục | Đầu ra |
|---|---|---|
| Log JSON có `traceId`, không ghi dữ liệu nhạy cảm | G7.01 §5–§7 | Hiện `GlobalExceptionHandler` đã đọc `traceId` từ MDC nhưng chưa có gì ghi vào; M7 bật Micrometer Tracing |
| Metrics RED cho endpoint + metrics nghiệp vụ | G7.02 §3–§8 | `orders_placed_total`, `reservation_conflicts_total`, `payment_webhook_duplicates_total` (architecture §9) |
| Trace một đơn hàng xuyên các module | G7.02 §9–§11 | OpenTelemetry → Grafana Cloud (portfolio, architecture §13 mục 5) |
| Liveness, readiness, kiểm tra từ bên ngoài | G7.03 §3–§6 | Actuator health groups; uptime check |
| Cảnh báo theo triệu chứng, không theo nguyên nhân | G7.03 §7–§10 | Ít cảnh báo, mỗi cảnh báo có runbook |
| SLO luồng đặt hàng 99,5% (NFR-05), error budget, burn rate | G7.04 §2–§7 | Dashboard SLO |
| Runbook, postmortem không đổ lỗi, game day | G7.05 §7–§10 | `docs/runbooks/` |

### 3.9. M8: drop và tải lớn ⬜

| Việc | Bài, mục | Đầu ra |
|---|---|---|
| Ước lượng tải ngày drop | G9.06 §2–§4 | PRD phụ lục D, kiểm lại bằng số đo |
| Phòng chờ trên Redis: `ZADD NX`, cấp pass, Lua nguyên tử | G4.10 §7; G9.04 §10; G0.06 §3 | [ADR-0005](../adr/0005-flash-sale-waiting-room.md) |
| Rate limit theo IP và tài khoản, load shedding | G9.04 §3–§11, §17 | Chọn thuật toán có lý do (so sánh §9) |
| Circuit breaker, bulkhead cho cổng thanh toán | G9.04 §15, §16, §18 | Resilience4j hoặc tương đương |
| Stateless, reverse proxy, CDN cho ảnh | G9.01 §4–§7 | Nginx + CDN |
| Read replica và lag: khi nào được đọc bản sao | G9.02 §3–§5; G9.03 §7.4 | Design doc: đọc-thấy-ghi-của-mình cho trang đơn hàng |
| Load test k6: mô hình mở, đọc percentile | G5.04 §8–§13 | NFR-03 (p95 ≤ 300 ms), NFR-04 (1.000 req/s, 5xx < 0,1%) |
| Virtual thread: đo rồi mới bật | G0.14 §8; G4.03 §12 | Số đo k6 khi bật và tắt (PRD §12, M8) |
| Design doc cho drop | G3.10 §6 | Ước lượng, phương án, kế hoạch kiểm chứng, rollback |

### 3.10. M9: lớp AI ⬜

Ngoài bộ bài hiện có (thuộc lộ trình AI Engineer). Những bài vẫn dùng được: G10.04 (dùng AI có kiểm soát, không bịa sản phẩm), G4.09 §7, §9 (vector search trong PostgreSQL với pgvector), G9.05 §5 (read model riêng cho embedding).

### 3.11. Dùng suốt dự án

| Bài | Áp dụng thế nào | Trạng thái |
|---|---|---|
| G1.06 Linux, dòng lệnh | Script `srs-check.sh`, `check-commit-msg.sh`; SSH vào VPS (M5) | 🟡 |
| G1.07 Debugger | Gỡ lỗi test đỏ; debug JVM từ xa trên staging (M5) | 🟡 |
| G1.09 Refactoring | Mỗi slice dọn lại code liền kề khi test đã xanh | 🟡 |
| G1.10 Code review | Mỗi PR có thân theo template; ô "I read my own diff" là của người làm; §9 review khi làm một mình | ✅ |
| G1.11 Đọc codebase lớn | Đọc mã nguồn Spring Modulith, Hibernate khi gặp lỗi lạ | 🟡 |
| G2.01 SDLC, G2.02 Scrum/Kanban | Làm theo slice nhỏ, mỗi slice một PR, plan trước khi code | ✅ |
| G2.05 Ước lượng, chia nhỏ việc | Tách slice khi quá 400 dòng (2b → 2b-1…2b-4, 3c → 3c-1, 3c-2, 5 → 5a, 5b-1, 5b-2) | ✅ |
| G10.01 Viết tài liệu | PRD, SRS, thẻ học, ADR, thân PR | ✅ |
| G10.02 Giao tiếp, đàm phán phạm vi | Câu hỏi mở Q-S… có đề xuất, người duyệt chốt | ✅ |
| G10.03 Trade-off, nợ kỹ thuật | Mỗi ADR có "Các lựa chọn đã cân nhắc"; nợ ghi bằng `TODO(<ID>)` | ✅ |
| G10.04 AI coding tool | Quy trình trong `CLAUDE.md`: plan trước, người duyệt, thử phá code để chắc test đúng | ✅ |
| G10.05 Open source, portfolio | Blog theo architecture §13; đóng góp lại thư viện nếu gặp lỗi | ⬜ (sau M4) |

---

## 4. Bảng đầy đủ theo bài

Cột **Đã luyện** ghi chỗ đã có trong code. Cột **Sẽ luyện** ghi mốc và tính năng. Mục trong ngoặc là mục của bài nên đọc kỹ nhất cho chỗ đó.

### Giai đoạn 0: nền tảng

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G0.01 Java hiện đại | ✅ | `record` cho value object và DTO (§4), `enum` + `switch` (§5), `Optional` ở port (§9) | Mọi mốc |
| G0.02 OOP | ✅ | Đóng gói trong aggregate `Product` (§2); composition thay kế thừa (§6) | M3: Strategy cho phí ship (§7) |
| G0.03 Value object, entity | ✅ | `Money`, `Slug`, `StockLevel`, `VariantPrice` (§3, §6) | M3: `Address`, `OrderLine` |
| G0.04 Big-O | ➖ | Ghi chú độ phức tạp khi chọn cấu trúc (§10, vòng lặp ẩn) | Mục 5 |
| G0.05 Mảng, danh sách | ➖ | — | Mục 5 |
| G0.06 Stack, queue | ⬜ | — | M8: hàng đợi phòng chờ (§3) |
| G0.07 Hash map, set | 🟡 | `Map<SkuId, StockLevel>` gom tồn một lượt (INV-11); `equals`/`hashCode` của `record` (§8) | — |
| G0.08 Cây, BST | ➖ | Cây danh mục 2 cấp (NAV-01) là cây tổng quát, không phải BST | Mục 5 |
| G0.09 Heap | ➖ | — | Mục 5 (giữ hàng hết hạn dùng `SKIP LOCKED` thay heap) |
| G0.10 Trie | ⬜ | — | M3: gợi ý khi gõ (US-03), chuẩn hóa tiếng Việt (§7); làm bằng index DB, trie để so sánh |
| G0.11 Đồ thị | ➖ | Đồ thị phụ thuộc module (architecture §5) chỉ để đọc | Mục 5 |
| G0.12 Sắp xếp, tìm nhị phân | 🟡 | Thứ tự ổn định khi phân trang: thêm `id` để không hòa (§7) | M2 slice 6: sắp xếp danh sách |
| G0.13 Kỹ thuật giải thuật | ➖ | — | Mục 5 |
| G0.14 Hệ điều hành | ⬜ | — | M8: platform thread và virtual thread (§8), đo bằng k6 |
| G0.15 Concurrency | ✅ | 50 luồng đổi tồn cùng lúc (INV-06), optimistic locking (§10) | M4: NFR-01 (§12) |
| G0.16 Mạng | 🟡 | HTTP status, header `Cache-Control` | M5: DNS, TLS, Nginx (§5, §8, §10) |
| G0.17 Lý thuyết CSDL | ✅ | ERD catalog và inventory, constraint có tên (§3–§5) | M3: ERD đơn hàng (§7 ACID) |

### Giai đoạn 1: công cụ

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G1.01 Git cơ bản | ✅ | `.gitattributes` LF (§8) | — |
| G1.02 Git nâng cao | ✅ | Squash merge (§6) | Bisect khi có lỗi hồi quy (§12) |
| G1.03 Nhánh, commit, SemVer | 🟡 | Conventional Commits, `check-commit-msg.sh` (§4) | M5: đánh phiên bản bản phát hành (§5) |
| G1.04 Maven | ✅ | Wrapper, `verify`, plugin Spotless, Checkstyle, JaCoCo, Failsafe (§3–§5) | — |
| G1.05 CI | ✅ | 5 workflow, required check, ruleset (§5) | M6: ghim action theo SHA (§7) |
| G1.06 Linux | 🟡 | Script shell trong `scripts/` (§7) | M5: SSH, quyền file trên VPS (§3, §8) |
| G1.07 Debugger | 🟡 | Debug test | M5: debug JVM từ xa (§7) |
| G1.08 Clean code | ✅ | Đặt tên theo nghiệp vụ, để máy format (§2, §7) | — |
| G1.09 Refactoring | 🟡 | Dọn code liền kề trong slice | — |
| G1.10 Code review | ✅ | Thân PR theo template (§4), tự review (§9) | — |
| G1.11 Đọc codebase | 🟡 | Đọc mã Spring để hiểu `@PreAuthorize` không chạy trong `@WebMvcTest` | — |

### Giai đoạn 2: quy trình

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G2.01 SDLC | ✅ | Lặp và tăng dần theo slice (§5, §6) | — |
| G2.02 Scrum, Kanban | 🟡 | Definition of Done (§6) | Board theo mốc nếu cần |
| G2.03 Yêu cầu | ✅ | User story, NFR có số, UC-01 (§5–§8) | M3: viết SRS M3 |
| G2.04 PRD, SRS | ✅ | PRD, SRS EARS, ma trận truy vết (§3, §5, §6) | Mỗi mốc một SRS |
| G2.05 Ước lượng | ✅ | Chia nhỏ việc ≤ 400 dòng (§7) | — |

### Giai đoạn 3: thiết kế

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G3.01 Nguyên lý | ✅ | DIP qua port (§7), Tell don't ask trong aggregate (§8), YAGNI: chưa cache backend (§9) | — |
| G3.02 DI | ✅ | Constructor injection, `Clock` là tham số (§3, §4, §7) | — |
| G3.03 Pattern khởi tạo | ✅ | Static factory `restore(...)`, `InventoryException.variantNotFound(...)` (§3) | — |
| G3.04 Pattern cấu trúc | 🟡 | Facade `CatalogFacade`; Adapter cho S3 (§2, §4) | M3, M6: adapter cổng thanh toán (§8) |
| G3.05 Pattern hành vi | 🟡 | State cho trạng thái sản phẩm (§3) | M3: State cho đơn hàng, Strategy cho phí ship (§2), Observer qua event (§5) |
| G3.06 UML, C4, ERD | ✅ | C4, ERD, state diagram (§3, §6, §7) | M3: sequence diagram luồng thanh toán (§4) |
| G3.07 Kiến trúc phân tầng | ✅ | Ba vòng, ArchUnit (§4, §9) | — |
| G3.08 Monolith, event | 🟡 | Modular monolith, `ModularityTest` (§3) | M2 slice 6, M3: giao tiếp bất đồng bộ qua event (§5, §6) |
| G3.09 DDD | ✅ | Aggregate, domain event `ImageRemoved`, repository (§4, §9, §10) | M3: bounded context `ordering` điều phối (§11) |
| G3.10 ADR, design doc | ✅ | ADR-0001 → 0014 (§2–§5) | M8: design doc cho drop (§6) |

### Giai đoạn 4: backend

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G4.01 REST | ✅ | Problem Details, ETag, phân trang (§5, §6, §8, §10) | M2 5b: URL chia sẻ được (§3); M3: versioning khi đổi API (§9) |
| G4.02 OpenAPI, webhook | 🟡 | Code-first, `oasdiff`, sinh kiểu FE (§4, §5) | M3: webhook thanh toán (§8) |
| G4.03 Spring Boot | ✅ | Proxy `@Transactional`, xử lý lỗi tập trung, cấu hình có kiểu (§4, §8, §9) | M7: actuator (§11); M8: virtual thread (§12) |
| G4.04 SQL | ✅ | `EXISTS` (§5.3), N+1 (§10.2) | M2 slice 6: GROUP BY cho facet (§6); M6: window function cho báo cáo (§7) |
| G4.05 Index | ✅ | Index biểu thức, test `EXPLAIN` (§7.3, §9) | M2 slice 6: covering index (§6); M3: GIN cho tìm kiếm (§7) |
| G4.06 Transaction | ✅ | Đổi tồn trong một transaction (§7, §9) | M3: tạo đơn + giữ hàng nguyên tử; Serializable và retry nếu cần (§8) |
| G4.07 Locking | ✅ | UPDATE có điều kiện (§4), optimistic `@Version` (§5), unique constraint (§6) | M3: thứ tự khóa chống deadlock (§7), `SKIP LOCKED` (§8) |
| G4.08 Migration | 🟡 | Forward-only, dữ liệu tham chiếu (§4, §9) | M5: expand–contract khi deploy (§7) |
| G4.09 NoSQL | ⬜ | Redis mới chạy trong compose | M3: Redis cho rate limit; M8: phòng chờ (§3, §10) |
| G4.10 Cache, Redis | 🟡 | Chỗ không được cache (§5) | M2 slice 6: cache-aside cây danh mục, TTL + xóa theo event (§4.1, §5); M8: Redis (§7) |
| G4.11 Message queue | ⬜ | Outbox của Spring Modulith cho `ImageRemoved` (§9) | M3: event thanh toán, email; consumer idempotent (§5–§7) |
| G4.12 Idempotency | ✅ | Idempotency key (§6) | M3: `POST /orders`, timeout và retry khi gọi cổng (§7, §8) |

### Giai đoạn 5: kiểm thử

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G5.01 Unit test | ✅ | AAA, `@CsvSource`, test double, `Clock` (§6, §7, §10, §11) | — |
| G5.02 TDD | ⬜ | — | M4: sửa bug theo kiểu TDD (§6) |
| G5.03 Integration test | ✅ | Một context, một container; test đồng thời (§6, §7) | M3: Redis trong Testcontainers (§9) |
| G5.04 E2E, contract, load | ⬜ | Kiểm thay đổi phá vỡ của contract | M4: Playwright (§4); M8: k6 (§8–§13) |
| G5.05 Chất lượng code | 🟡 | Spotless, Checkstyle, JaCoCo, thử phá bằng tay (§5–§9) | M4: PIT (§10), quality gate (§12) |
| G5.06 Test plan | 🟡 | Giá trị biên, chuyển trạng thái, DoD (§6, §7, §11) | M4: test plan theo rủi ro (§3, §4), bảng quyết định (§8) |

### Giai đoạn 6: DevOps

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G6.01 Docker | 🟡 | Compose cho hạ tầng local (§9) | M5: Dockerfile API (§5–§7) |
| G6.02 CI/CD | 🟡 | CI | M5: pipeline tới staging (§4–§9) |
| G6.03 Môi trường, 12-factor | 🟡 | Cấu hình có kiểu, fail fast (§5); secret từ biến môi trường (§6) | M5: profile staging/prod, feature flag (§8) |
| G6.04 Cloud | 🟡 | Object storage (§5) | M5: VPS, network, chi phí (§4, §6, §10) |
| G6.05 Kubernetes, Terraform | ➖ | — | Mục 5 (NHỊP dùng VPS + compose) |
| G6.06 Chiến lược deploy | ⬜ | — | M5: rolling trên compose, expand–contract (§3, §7), rollback (§8) |

### Giai đoạn 7: giám sát

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G7.01 Logging | 🟡 | Mức log, không log dữ liệu nhạy cảm; `traceId` trong Problem Details (§3, §6) | M7: log JSON, correlation ID thật (§5, §7) |
| G7.02 Metrics, tracing | ⬜ | — | M7 |
| G7.03 Health, alerting | 🟡 | Actuator health | M7: readiness, cảnh báo (§3, §7) |
| G7.04 SLO | ⬜ | — | M7: NFR-05 |
| G7.05 Sự cố, postmortem | ⬜ | — | M5: runbook khôi phục; M7: postmortem mẫu |

### Giai đoạn 8: bảo mật

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G8.01 OWASP | 🟡 | A01 (phân quyền, 404), A03 (SQL tham số), A05 (lỗi không lộ stack) (§4, §6, §8) | M6: rà đủ 10 mục, header (§14) |
| G8.02 Xác thực | ⬜ | HTTP Basic tạm, stateless | M3: JWT cookie, refresh token, OAuth2 + PKCE (§5–§9, §11) |
| G8.03 Phân quyền | ✅ | Từ chối mặc định, RBAC, method security, ma trận (§3, §4, §10, §11) | M3: kiểm theo đối tượng (§5) |
| G8.04 Mã hóa, secret | 🟡 | Secret không vào Git (§9, §10) | M3: Argon2id (§3), HMAC (§6); M6: mã hóa khi lưu (§8) |
| G8.05 Bảo mật API | 🟡 | Validate ở biên, không lộ thừa, Dependabot (§2, §7, §9) | M3: rate limit (§3), webhook ký (§6); M6: Trivy, SBOM, header (§5, §10–§13) |
| G8.06 Threat modeling | ⬜ | — | M6 |

### Giai đoạn 9: system design

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G9.01 Scale | ⬜ | API stateless từ đầu (§4) | M8: reverse proxy, CDN (§6, §7) |
| G9.02 Replication, sharding | ⬜ | — | M8: design doc (§5 lag); sharding chỉ phân tích, không làm (mục 5) |
| G9.03 Nhất quán | 🟡 | Đọc tồn tức thời, không qua bản sao (INV-12) (§7) | M3: giỏ thấy giá mới (US-35); M8: read-your-writes (§7.4) |
| G9.04 Rate limit, resilience | ⬜ | — | M3: đăng nhập; M8: phòng chờ, circuit breaker (§7, §10, §15) |
| G9.05 Saga, Outbox, CQRS | 🟡 | Outbox cho xóa ảnh (IMG-08) (§3) | M2 slice 6: CQRS read model (§5); M3: event thanh toán (§7); saga chỉ phân tích (§4) |
| G9.06 Ước lượng | 🟡 | PRD phụ lục D | M8: kiểm lại bằng số đo (§4) |

### Giai đoạn 10: kỹ năng mềm

| Bài | TT | Đã luyện | Sẽ luyện |
|---|---|---|---|
| G10.01 Viết tài liệu | ✅ | PRD, SRS, ADR, PR (§6, §7) | M5, M7: runbook (§8) |
| G10.02 Giao tiếp | ✅ | Câu hỏi mở có đề xuất (§7) | — |
| G10.03 Trade-off | ✅ | ADR, cửa một chiều và hai chiều (§3, §4) | Ghi nợ kỹ thuật có ID (§8) |
| G10.04 AI coding tool | ✅ | Plan trước, thử phá code, đọc diff (§5, §6) | M9 |
| G10.05 Open source, portfolio | ⬜ | — | Sau M4: blog theo architecture §13 (§7, §9) |

---

## 5. Bài không có chỗ luyện tự nhiên, và cách bù

NHỊP là shop thương mại điện tử; bộ bài viết cho TicketHub (bán vé, sơ đồ ghế). Vài bài không có tính năng tương ứng. Không ép tính năng chỉ để có chỗ luyện; thay vào đó:

| Bài | Vì sao không có chỗ | Cách bù đề xuất |
|---|---|---|
| G0.04 Big-O | Phần lớn việc nặng nằm trong SQL | Khi review, ghi độ phức tạp của vòng lặp trên dữ liệu lớn; đọc `EXPLAIN` thay cho Big-O ở tầng DB |
| G0.05, G0.08, G0.11, G0.13 (mảng, BST, đồ thị, kỹ thuật giải thuật) | Không có sơ đồ ghế, không có đường đi | Làm phần luyện tập trong bài; luyện đề riêng cho phỏng vấn |
| G0.09 Heap | Giữ hàng hết hạn dùng DB (`SKIP LOCKED`), không giữ trong bộ nhớ | So sánh trong ADR khi làm M3: heap trong bộ nhớ mất khi restart, DB thì không |
| G6.05 Kubernetes, Terraform | Ngân sách ≤ 10 USD/tháng, chạy VPS + compose (architecture §10) | Viết manifest và Terraform mẫu cho staging trong một nhánh thử, không deploy |
| G9.02 Sharding | Một PostgreSQL đủ cho tải dự kiến (PRD phụ lục D) | Phân tích trong design doc M8: khi nào cần, khóa shard là gì |
| G9.05 Saga | Mọi module chung một DB, `ordering` gọi đồng bộ trong một transaction (ADR-0004) | Viết lại luồng đặt hàng dạng saga trên giấy để so sánh với cách đang dùng |

---

## 6. Chỗ lệch giữa PRD và bản đồ này

Đây là đề xuất, **chưa sửa PRD**. Người duyệt chốt.

| # | Chỗ lệch | Đề xuất |
|---|---|---|
| L1 | PRD §12 không đánh ✅ cho M0, nhưng repo đã có đủ khung (CI, hook, compose) | Đánh M0 ✅ |
| L2 | PRD §12 ghi G8.x ở M6, nhưng Dependabot, gitleaks (M0) và phân quyền (M2) đã làm sớm | Ghi "G8.x (phần còn lại)" ở M6 |
| L3 | G6.04 → G6.06 không có trong PRD §12, dù M5 deploy staging lên VPS | Thêm G6.04, G6.06 vào M5 |
| L4 | G10.x không có trong PRD | Ghi "dùng suốt dự án" như mục 3.11 |
| L5 | US-10 (đánh giá) và US-19 (đổi trả) không thuộc mốc nào | Xếp mốc, hoặc ghi rõ là ngoài bản 1 |
| L6 | Architecture §9 ghi cache-aside Redis cho chi tiết sản phẩm và cây danh mục; slice 5a chọn chỉ dùng `Cache-Control` | Làm cache backend ở M2 slice 6 cùng event `ProductPublished`, hoặc sửa architecture §9 |

---

## 7. Lịch sử thay đổi

| Phiên bản | Thay đổi | Lý do |
|---|---|---|
| 0.1 | Bản đầu: lộ trình M0 → M9 theo PRD §12, bảng 89 bài với chỗ đã luyện và sẽ luyện, bài không có chỗ luyện, chỗ lệch với PRD | PRD chỉ ghi nhóm bài; thẻ học chỉ có M2 |
