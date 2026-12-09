# Coding conventions

| Trạng thái | Cập nhật | Liên quan |
|---|---|---|
| Chấp nhận | 2026-12-09 | [repo-structure.md](repo-structure.md), [ADR-0006](../adr/0006-monorepo-and-tooling.md), [ADR-0011](../adr/0011-three-ring-module-layout.md), bài G1.03, G1.08, G1.09, G1.10 |

## 0. Nguyên tắc

1. **Máy kiểm được thì để máy kiểm.** Luật nào có công cụ thì công cụ chặn (mục 9). Tài liệu này chỉ giải thích *vì sao*, và ghi những luật máy không kiểm được.
2. **Nhất quán hơn sở thích.** Code mới viết theo kiểu của code đang có. Muốn đổi luật thì sửa tài liệu này trong một PR riêng, không đổi lẻ tẻ.
3. **Rõ ràng hơn ngắn gọn.** Code được đọc nhiều hơn viết gấp hàng chục lần.
4. **Linh hoạt có chủ đích:** chừa chỗ mở rộng ở những chỗ PRD đã báo trước sẽ đổi (cổng thanh toán, tìm kiếm, AI). Ở chỗ khác thì YAGNI.

## 1. Chung

| Chủ đề | Luật |
|---|---|
| Ngôn ngữ | **Code, tên, commit, comment trong code: tiếng Anh.** Tài liệu trong `docs/` và chữ hiển thị cho người dùng: tiếng Việt. |
| Encoding, xuống dòng | UTF-8, LF (`.gitattributes` ép buộc, kể cả trên Windows) |
| Thụt lề | Java 4 space; TS/JSON/YAML/CSS/SQL 2 space (`.editorconfig`) |
| Độ dài dòng | Java 120, TS 100 (formatter tự xử lý) |
| Bí mật | Không commit secret. Dùng `.env.local` (đã gitignore) và có `.env.example` liệt kê các biến cần có |
| TODO | `// TODO(US-15): …` phải gắn ID story hoặc issue. TODO không có ID bị lint chặn |

### 1.1. Từ điển nghiệp vụ (ubiquitous language)

Một khái niệm chỉ có **một** tên, dùng giống nhau ở PRD, code, DB, API và UI:

| Tiếng Việt (UI, tài liệu) | Code (Java/TS) | DB (bảng) | API (đường dẫn) |
|---|---|---|---|
| Danh mục | `Category` | `categories` | `/categories` |
| Sản phẩm | `Product` | `products` | `/products` |
| Phối màu | `Variant` | `product_variants` | `/variants` |
| Size / mã tồn kho | `Sku` | `skus` | — |
| Giới tính (của sản phẩm) | `Gender`: `MEN`, `WOMEN`, `KIDS`, `UNISEX` | `products.gender` | `gender` |
| Trạng thái sản phẩm: nháp / đang bán / ngừng bán | `ProductStatus`: `DRAFT`, `ACTIVE`, `ARCHIVED` | `products.status` | `status` |
| Đăng bán / ngừng bán | `publish` / `archive` | — | `/publish`, `/archive` |
| Đường dẫn danh mục | `CategoryPath` (`giay/chay-bo`) | `categories.path` | `category` |
| Nhóm màu (để lọc) | `ColorFamily` | `product_variants.color_family` | `colorFamily` |
| Giá niêm yết / giá sale / giá hiện hành | `listPrice` / `salePrice` / `currentPrice` | `list_price` / `sale_price` | như code |
| Khung giờ sale | `saleStartsAt`, `saleEndsAt` | `sale_starts_at`, `sale_ends_at` | như code |
| Thứ tự size | `sizeOrder` | `skus.size_order` | `sizeOrder` |
| Tồn kho | `StockItem` | `stock_items` | `/availability` |
| Giữ hàng | `Reservation` | `stock_reservations` | — |
| Giỏ hàng | `Cart`, `CartItem` | `carts`, `cart_items` | `/cart` |
| Đơn hàng | `Order`, `OrderLine` | `orders`, `order_lines` | `/orders` |
| Thanh toán | `Payment` | `payments` | `/payments` |
| Mã giảm giá | `Voucher` | `vouchers` | `/vouchers` |
| Điểm thành viên | `LoyaltyAccount`, `PointLedgerEntry` | `loyalty_accounts`, `point_ledger_entries` | `/me/loyalty` |
| Biến động kho | `StockMovement` | `stock_movements` | `/admin/stock/{sku}/adjustments` |
| Đợt mở bán giới hạn | `Drop` | `drops` | `/drops` |
| Phòng chờ | `WaitingRoom` | (Redis) | `/drops/{id}/queue` |
| Tạm tính / Tổng | `subtotal` / `total` | `subtotal` / `total` | `subtotal` / `total` |

Thêm khái niệm mới thì **thêm vào bảng này trước**, sau đó mới viết code.

---

## 2. Backend (Java 25 / Spring Boot 4)

### 2.1. Định dạng và kiểm tra tĩnh
- **Spotless + palantir-java-format**: tự định dạng, CI fail nếu chưa format (`./mvnw spotless:apply`).
- **Checkstyle** (`config/checkstyle`, chỉ chạy trên `src/main`): method ≤ 40 dòng, cyclomatic complexity ≤ 10, tối đa 4 tham số, không `import *`. Code test được đặt tên kiểu `BR21_...` nên không áp luật đặt tên method của Checkstyle.
- **Null:** mặc định mọi thứ không null; chỗ được null thì đánh dấu `@Nullable` (JSpecify). **Error Prone + NullAway chưa bật**: hiện `@Nullable` chỉ là tài liệu cho người đọc và IDE, chưa có gì chặn lúc compile.

### 2.2. Đặt tên
| Loại | Mẫu | Ví dụ |
|---|---|---|
| Use case (ghi) | Port `<Động từ><Danh từ>UseCase extends UseCase<Command, View>`, cài đặt `<Động từ><Danh từ>Service.execute(...)` | `PlaceOrderUseCase` / `PlaceOrderService` |
| Use case (đọc) | Gom theo aggregate: `<Aggregate>QueryUseCase` với `get…`, `list…`; cài đặt `<Aggregate>QueryService` | `ProductQueryUseCase.getProduct(id)` |
| DTO của application (`application/dto`) | Chỉ năm hậu tố: `…Command` (vào use case ghi), `…Query` (vào use case đọc), `…View` (ra, kể cả một trang kết quả: `…PageView`), `…Input` (phần lồng trong command, hoặc dữ liệu vào trừu tượng như file tải lên), `…Cursor` (vị trí dừng của trang keyset, dùng ở cả query lẫn view) | `CancelOrderCommand`, `ProductListQuery`, `ProductView`, `LedgerPageView`, `PriceInput`, `ImageFileInput`, `LedgerCursor` |
| API công khai của module | `<Module>Api`, cài đặt là `<Module>Facade` | `InventoryApi` / `InventoryFacade` |
| Event | Danh từ + động từ quá khứ, là `record`. Event công khai ở `events/` của module; event chỉ dùng trong module ở `application/event/` | `OrderPlaced`, `ImageRemoved` |
| Listener là adapter vào | `<Nguồn>EventsListener` trong `infrastructure/listener/`, chỉ gọi port vào (giống controller) | `PaymentEventsListener` |
| Listener nội bộ, không đi qua use case | Tên nói việc nó làm, trong `application/service/`, package-private | `ImageFileCleaner` |
| Job định kỳ | `<Động từ><Danh từ>Job` trong `application/service/` | `ExpireOrdersJob` |
| REST | `<Resource>Controller`, `<Resource>AdminController` | `OrderController`, `ProductAdminController` |
| DTO web | `<Hành động>Request`, `<Resource>Response`; enum của API `Api<Tên>` | `PlaceOrderRequest`, `OrderResponse`, `ApiGender` |
| Port ra cho aggregate / adapter | `<Aggregate>RepositoryPort` / `<Aggregate>PersistenceAdapter` | `OrderRepositoryPort` / `OrderPersistenceAdapter` |
| Port ra chỉ đọc / adapter | `<X>Port` / `<X>Queries` (JdbcClient) | `ProductListPort` / `ProductListQueries` |
| Port ra tới hệ thống ngoài / adapter | `<X>Port` / `<Công nghệ><X>Adapter` | `ImageStoragePort` / `S3ImageStorageAdapter` |
| Lưu trữ | `<X>JpaEntity`, `<X>JpaRepository`, `<X>Mapper` | `OrderJpaEntity`, `OrderJpaRepository`, `OrderMapper` |
| Mã lỗi của module | `<Module>ErrorCode` (enum implements `ErrorCode`) | `CatalogErrorCode` |
| Exception của module | **Một** class `<Module>Exception extends DomainException`. Lỗi ném ở nhiều chỗ có factory method đặt tên theo điều sai; lỗi chỉ ném ở một chỗ thì dựng bằng constructor ngay tại đó (mục 2.6) | `CatalogException.slugTaken(slug)`, `InventoryException.belowReserved(sku, change)` |
| ID có kiểu | `<Entity>Id` (record bọc UUID) | `OrderId`, `SkuId` |
| Boolean | `is/has/can…` | `isPrepaid()`, `canBeCancelled()` |
| Hằng số cấu hình | Không hard-code; dùng `@ConfigurationProperties` | `OrderingProperties.reservationTtl()` |

### 2.3. Kiểu dữ liệu và bất biến
- **DTO, command, event, value object: `record`.** Không dùng Lombok: record đã đủ, và Lombok gây vấn đề với JPA và debug.
- Tiền luôn dùng `Money`, **không bao giờ** dùng `long`/`double` trần trong domain. ID luôn dùng ID có kiểu, không dùng `UUID` trần (tránh truyền nhầm `orderId` vào chỗ cần `skuId`).
- `Optional` chỉ dùng làm kiểu trả về. Collection không bao giờ là `null`, rỗng thì trả `List.of()`.
- Field là `final` nếu có thể. Collection trả ra ngoài thì bọc `List.copyOf(...)`.
- Thời gian: `Instant` trong domain, nhận `Clock` qua injection. **Cấm** gọi `Instant.now()` hay `LocalDateTime.now()` trực tiếp (ArchUnit chặn).
- ID dùng **UUIDv7**, sinh ở ứng dụng (sắp theo thời gian nên index B-tree tốt, và có ID trước khi lưu).

### 2.4. Domain, persistence và ranh giới giữa các tầng
- **Domain thuần Java** ([ADR-0010](../adr/0010-pure-domain-separate-persistence-model.md), bài G3.07): chỉ dùng JDK, `shared.domain` và JSpecify. Không `jakarta.persistence`, không Hibernate, không Spring.
- **Lưu trữ là việc của `infrastructure`:** class JPA riêng (`ProductJpaEntity`, `VariantJpaEntity`…) trong `infrastructure/persistence`, mang hình dạng của bảng, field `private` kèm getter/setter (đi qua proxy Hibernate an toàn hơn đọc field trực tiếp) và không có luật nào. `<X>Mapper` (`@Component`, cùng package) chép hai chiều. Adapter, class JPA, Spring Data và mapper nằm chung một package và đều package-private: ngoài adapter không ai thấy chúng. Aggregate đã lưu được dựng lại bằng factory `restore(...)`, và chỉ mapper được gọi nó.
- **Port ra** (`<X>RepositoryPort`) nằm trong `application/port/driven/`; `infrastructure/persistence/<X>PersistenceAdapter` cài đặt nó. **Port vào** (`<X>UseCase`) nằm trong `application/port/driving/`; `application/service` cài đặt, controller chỉ biết interface.
- **REST chỉ nói chuyện với port vào:** request → command (UUID, String, số) trong `application/dto`, view → response. Enum và định dạng của API (`ApiGender`, `ApiFormats`) khai báo riêng ở `infrastructure/web`, có test so với domain.
- Domain không có setter công khai (setter chỉ có ở `*JpaEntity`). Thay đổi trạng thái qua method nghiệp vụ: `order.cancel(reason, clock)`, không có `order.setStatus(...)`.
- Kiểm tra bất biến trong constructor hoặc factory method: `Order.place(...)`. Vi phạm thì ném `DomainException`.
- Quan hệ giữa các aggregate chỉ tham chiếu bằng **ID**, không bằng object. Ví dụ `OrderLine` giữ `SkuId`, không giữ `@ManyToOne Sku`.
- `@OneToMany` giữa các class JPA của một aggregate: `cascade = ALL, orphanRemoval = true`, mặc định `LAZY`. Truy vấn đọc cần nhiều dữ liệu thì dùng `Queries` (JdbcClient), không dùng chuỗi lazy loading.
- **`domain` chia ba:** `model/` (aggregate root, entity con, enum trạng thái), `valueobject/` (ID có kiểu, `Slug`, `VariantPrice`, spec…), `exception/` (`<Module>ErrorCode` và exception). Root và các entity con **luôn chung `model/`**, để method thay đổi của con (`Variant.reprice`, `Sku.create`) giữ package-private: chỉ root gọi được, trình biên dịch chặn đường vượt mặt root (bài G3.09 mục 4.5). Value object thì bất biến nên method của nó `public` cũng không phá được aggregate.
- **`application/service` chứa mọi thứ điều phối nghiệp vụ, không chỉ use case:** `*Service` (cài đặt port vào), `<Module>Facade`, `*Job`, listener nội bộ và helper dùng chung của các use case (ví dụ `ProductEditor`). Tất cả **package-private**: ngoài package không ai gọi thẳng được, controller và module khác chỉ thấy interface. Đó là lý do chúng không tách ra package con (`facade/`, `listener/`…): tách ra thì phải mở `public`.
- **Thời gian của entity** (`createdAt`, `updatedAt`) do domain giữ, lấy từ tham số `Instant now`, không dùng auditing của JPA (ADR-0011). `updatedAt` của root là thứ làm version tăng khi chỉ bảng con đổi (`Product.touch`). Thời gian của entity con (`Variant`, `Sku`, `ProductImage`) hiện chỉ để audit: giữ cho cùng một mẫu, không thêm luật dựa vào chúng khi chưa cần.
- Use case trả **ảnh chụp chỉ đọc bằng giá trị thường** (`ProductView`) dựng trong transaction, không trả aggregate ra controller: không ai sửa được aggregate vòng qua root, và không còn gì lazy phải tải sau khi transaction đóng (`open-in-view: false`).
- Một bảng chỉ có **một cách ghi**: hoặc JPA hoặc JdbcClient (xem lý do ở câu hỏi JPA/JdbcClient; ví dụ `stock_items` chỉ ghi bằng JdbcClient).

### 2.5. Tầng application và transaction
- `@Transactional` **chỉ đặt ở `application/service`** (use case, job). Không đặt ở controller hay repository. Vì sao tầng application được dùng annotation Spring: [ADR-0009](../adr/0009-spring-in-application-layer.md).
- Bean có proxy (`@Transactional`, `@PreAuthorize`) không khai báo `final`, và không tự gọi method `@Transactional` của chính nó (proxy bị bỏ qua).
- Use case chỉ đọc thì dùng `@Transactional(readOnly = true)`.
- **Không gọi ra ngoài** (cổng thanh toán, email, LLM) **bên trong transaction DB.** Ghi DB và phát event trước; việc gọi ra ngoài làm trong listener sau commit, hoặc trong một bước riêng không có transaction (ví dụ khởi tạo thanh toán, tài liệu kiến trúc 7.1). Gọi ra ngoài luôn có **timeout** và **retry có giới hạn kèm backoff** (Resilience4j); chỉ retry thao tác idempotent.
- Listener của event phải **idempotent**, và có test chạy cùng một event 2 lần.

### 2.6. Lỗi
- **Hai loại lỗi** (bài G1.08 mục 6.1): input hợp lệ về định dạng nhưng phạm luật nghiệp vụ thì ném `DomainException` (ra 4xx); điều đáng lẽ không thể xảy ra, vì tầng web đã kiểm, thì ném `IllegalArgumentException` (ra 500, là bug).
- **Mỗi module một exception:** `<Module>Exception extends DomainException`, mang một `<Module>ErrorCode`. Lỗi ném ở nhiều chỗ có factory method (`CatalogException.slugTaken(slug)`), để câu thông báo và tham số giống nhau ở mọi nơi. Mã HTTP do `ErrorCode.category()` quyết định, không do class, nên tách thêm class không cho thêm thông tin. Lỗi dùng chung nhiều module ở `shared.domain` (`StaleVersionException`, `IdempotencyKeyReusedException`).
- Test kiểm **mã lỗi** (`CatalogErrorCode.SLUG_TAKEN`), không chỉ kiểm class exception.
- `detail` là câu tiếng Việt cho người dùng, hiện viết ngay ở factory method của exception. Chuyển sang file message theo mã lỗi (i18n) là việc để sau, khi có ngôn ngữ thứ hai.
- **Một** `GlobalExceptionHandler` duy nhất chuyển exception thành Problem Details (mục 3.4). Controller không tự `try/catch` để trả lỗi.
- Không nuốt exception. Bắt exception thì phải xử lý thật, hoặc bọc lại kèm ngữ cảnh rồi ném tiếp.
- Lỗi không lường trước trả 500, mang `traceId`, **không** trả stack trace ra ngoài.

### 2.7. Validation
- Ở biên (web): Bean Validation (`@NotBlank`, `@Size`, `@Positive`) trên `Request` record. Kiểm tra định dạng tại đây.
- Ở domain: kiểm tra luật nghiệp vụ (BR-xx). Không lặp lại luật định dạng.

### 2.8. Logging
- SLF4J, log dạng JSON (Logback encoder) ở staging/prod, dạng chữ thường ở local.
- Log **sự kiện**, không log dòng chảy code: `log.info("Order placed", kv("orderCode", code), kv("total", total))`.
- **Không log thông tin cá nhân** (email, SĐT, địa chỉ, token). Cần thì che bớt (`h***@gmail.com`).
- Mức log: `ERROR` khi cần người xử lý; `WARN` khi bất thường nhưng đã tự xử lý (webhook trùng, giữ hàng thất bại); `INFO` cho sự kiện nghiệp vụ; `DEBUG` cho chẩn đoán (tắt ở prod).

### 2.9. Cấu hình
- Mỗi module có một `@ConfigurationProperties` record, prefix `shop.<module>`. Có `@Validated` để ứng dụng không khởi động khi cấu hình sai.
- Giá trị ⚙ trong PRD phụ lục E: mặc định đặt trong `application.yml`; loại admin được sửa thì đọc từ bảng `settings` (có cache).

### 2.10. Luật kiến trúc (CI chặn)
- `ApplicationModules.verify()`: không vòng phụ thuộc, không import package con (nội bộ) của module khác.
- ArchUnit:
  - `..domain..` chỉ phụ thuộc JDK, JSpecify và `..domain..` (ADR-0010)
  - `..application..` không phụ thuộc `..infrastructure..`, `shared.web`, `shared.persistence`, JPA, Hibernate, Spring Data, Spring Web
  - `..infrastructure.web..` không phụ thuộc `..domain..`, `..application.service..`, `..application.port.driven..`, `..infrastructure.persistence..`
  - `@RestController` của module chỉ nằm trong `..infrastructure.web..`
  - Class `@Entity` chỉ nằm trong `..infrastructure.persistence..`, tên `*JpaEntity`; `restore(...)` của domain chỉ được gọi từ `..infrastructure.persistence..`
  - `@Transactional` chỉ ở `..application.service..`
  - Không gọi `Instant.now()` / `LocalDateTime.now()` ngoài `shared.config`
  - Không dùng `@Autowired` trên field: chỉ dùng constructor injection
  - Không dùng `System.out` / `printStackTrace`
  - Mỗi use case (cài đặt port vào) có `@PreAuthorize`
  - **Đặt tên (mục 2.2):** port vào `*UseCase`, cài đặt là `*Service`; port ra `*Port`, cài đặt là `*Adapter` hoặc `*Queries`; `<Module>Api` cài đặt là `*Facade`; DTO cấp cao nhất trong `application.dto` chỉ mang hậu tố `Command`, `Query`, `View`, `Input`, `Cursor`; mỗi module đúng một exception, tên `<Module>Exception`

---

## 3. API (REST)

| Chủ đề | Luật | Ví dụ |
|---|---|---|
| Đường dẫn | `/api/v1/<resource>` danh từ số nhiều, kebab-case; hành động không phải CRUD thì là sub-resource động từ | `/api/v1/orders/{code}/cancel` |
| Admin | Prefix `/api/v1/admin/...` | `/api/v1/admin/products` |
| JSON | Thuộc tính camelCase; không trả `null` (bỏ field đó đi) | `"salePrice": 2030000` |
| Tiền | Số nguyên VND kèm tiền tệ | `{"amount": 2900000, "currency": "VND"}` |
| Thời gian | ISO-8601 UTC | `"2026-12-04T05:18:13Z"` |
| ID ra ngoài | Dùng mã đọc được nếu có (`code`, `slug`), không lộ UUID khi không cần | `/orders/NP-241204-8K2Q` |
| Lọc | Query param; nhiều giá trị thì cách nhau dấu phẩy | `?size=41,42&color=white&priceMax=2000000` |
| Sắp xếp | `sort=<field>,<asc|desc>` | `sort=price,asc` |
| Phân trang | Trang danh sách: `page`, `size` (tối đa 48). Danh sách dài: `cursor`, `limit` | — |
| Response danh sách | `{ "items": [...], "page": {...} }` hoặc `{ "items": [...], "nextCursor": "..." }` | — |
| Idempotency | Header `Idempotency-Key` (UUID) bắt buộc cho `POST /orders`, `POST /orders/{code}/payments`, `POST /admin/stock/{skuCode}/movements`; thiếu → 400 `IDEMPOTENCY_KEY_REQUIRED`; dùng lại key với nội dung khác → 422 `IDEMPOTENCY_KEY_REUSED` (ADR-0014) | — |
| Concurrency | Admin sửa thì gửi `If-Match: "<version>"`, sai version trả 412 | — |
| Mã trạng thái | 200/201/204; 400 (validation); 401; 403; 404; 409 (xung đột nghiệp vụ: hết hàng); 412; 422 (vi phạm luật nghiệp vụ); 429; 500 | — |

### 3.4. Lỗi: RFC 9457 Problem Details
```json
{
  "type": "https://nhip.example/problems/out-of-stock",
  "title": "Sản phẩm đã hết hàng",
  "status": 409,
  "code": "OUT_OF_STOCK",
  "detail": "Size 42 của Runner 1024 trắng vừa hết.",
  "traceId": "4bf92f3577b34da6a3ce929d0e0e4736",
  "errors": [{ "field": "lines[0].quantity", "message": "Tối đa 2" }]
}
```
FE dựa vào **`code`** để xử lý, không dựa vào `title` hay `detail` (2 field này để hiển thị).

### 3.5. Thay đổi API
- Thêm field hoặc endpoint: cứ làm. **Xóa hay đổi tên field, đổi kiểu dữ liệu: là breaking change.** CI chạy `oasdiff` trên `contracts/openapi.json` và chặn breaking change, trừ khi PR có nhãn `breaking-api` và FE được sửa cùng PR.

---

## 4. Database (PostgreSQL)

| Chủ đề | Luật |
|---|---|
| Schema | Mỗi module một schema: `catalog`, `inventory`, `ordering`… Module chỉ đọc/ghi schema của mình. Bảng hạ tầng dùng chung (event publication của Spring Modulith, ShedLock, idempotency key, `settings`) nằm ở schema `platform` |
| Tên | snake_case. Bảng **số nhiều** (`orders`, `order_lines`), giúp tránh đụng từ khóa SQL như `order`, `user` |
| Khóa chính | `id uuid` (UUIDv7 sinh ở app) |
| Cột chuẩn | `created_at timestamptz not null`, `updated_at timestamptz not null`, `version bigint` (với bảng sửa được) |
| Khóa ngoại | `<entity>_id`; FK chỉ dùng **trong cùng schema**. Liên kết chéo module chỉ lưu ID, không có FK (ADR-0001) |
| Ràng buộc và index | `pk_<table>`, `fk_<table>_<col>`, `ux_<table>_<cols>` (unique), `ix_<table>_<cols>`, `ck_<table>_<rule>` |
| Enum | Lưu `text` + `CHECK (status IN (...))`, không dùng enum của PostgreSQL (khó thêm hoặc bớt giá trị) |
| Tiền | `bigint`, tên cột mô tả rõ (`list_price`, `total`); kèm `CHECK (>= 0)` |
| Boolean | `is_` / `has_`: `is_prepaid` |
| JSON | `jsonb` chỉ cho snapshot hoặc dữ liệu không truy vấn theo (địa chỉ giao trong đơn, payload webhook) |

**Migration (Flyway):**
- Tên file: `V<yyyyMMddHHmm>__<module>_<mô_tả>.sql`. Dùng timestamp thay số tăng dần để 2 nhánh không đụng số phiên bản.
- **Đã merge vào `main` thì không sửa**; sai thì viết migration mới.
- Thay đổi phá vỡ thì đi theo expand → migrate → contract qua ≥ 2 lần release (tài liệu kiến trúc mục 10).
- Mọi câu truy vấn mới có `WHERE`/`ORDER BY` trên bảng lớn phải có index tương ứng hoặc giải thích trong PR (đính kèm `EXPLAIN`).
- SQL viết từ khóa chữ hoa (`SELECT`, `WHERE`), tên chữ thường.

---

## 5. Frontend (TypeScript / Next.js)

### 5.1. Công cụ
- TypeScript `strict: true`, `noUncheckedIndexedAccess: true`. **Cấm `any`** (lint); thật sự không biết kiểu thì dùng `unknown` rồi thu hẹp.
- ESLint (flat config: `next`, `typescript-eslint`, `import`, `jsx-a11y`) + Prettier.

### 5.2. Đặt tên
| Loại | Mẫu | Ví dụ |
|---|---|---|
| File | kebab-case | `product-card.tsx`, `use-cart.ts` |
| Component | PascalCase, named export | `export function ProductCard()` |
| Hook | `use<Something>` | `useProductFilters` |
| Kiểu dữ liệu | PascalCase, không có tiền tố `I` | `ProductCardProps` |
| Hằng số | UPPER_SNAKE_CASE | `MAX_QTY_PER_LINE` |

Chỉ dùng `export default` ở những file Next.js bắt buộc (`page.tsx`, `layout.tsx`).

### 5.3. Cách làm
- **Mặc định là Server Component.** Chỉ thêm `"use client"` khi cần state, effect hoặc event của trình duyệt, và đặt ở component lá càng nhỏ càng tốt.
- Lấy dữ liệu: Server Component gọi API qua client sinh tự động. Phía client: TanStack Query cho dữ liệu thay đổi (giỏ, đơn).
- **FE không tự tính luật nghiệp vụ.** Tổng tiền, phí ship, điểm lấy từ `POST /checkout/quote`. FE chỉ hiển thị.
- Form: `react-hook-form` + `zod`. Schema của zod chỉ kiểm tra định dạng; luật nghiệp vụ do backend trả lỗi.
- Chữ hiển thị nằm trong `messages/vi.json` (next-intl). Tiền và ngày tháng format bằng `lib/format.ts`.
- Trạng thái bộ lọc nằm trên **URL** (US-02), không nằm trong state cục bộ.
- Accessibility: mọi `img` có `alt`, mọi control có label, dùng được bằng bàn phím (`jsx-a11y` kiểm tra).
- Import tuyệt đối với alias `@/`. Thứ tự import do lint sắp xếp.

---

## 6. Kiểm thử

| Tầng | Công cụ | Viết khi nào | Mục tiêu |
|---|---|---|---|
| Domain (unit) | JUnit (Jupiter 6, đi kèm Spring Boot 4) + AssertJ | Mọi luật BR, mọi chuyển trạng thái | Nhanh (< 10 giây toàn bộ), coverage domain ≥ 70% (NFR-09) |
| Use case (service) | JUnit + Mockito: port ra là mock (`Ports` của từng module), domain và helper là đồ thật | Mọi use case | Kiểm quyết định của use case, không cần Spring hay DB |
| Phân quyền | Test ma trận (`<Module>AccessMatrixTest`): service thật sau proxy `@PreAuthorize`, mỗi use case × mỗi vai trò | Mỗi use case mới thêm một dòng | Deny by default không bị lọt |
| Controller | `@WebMvcTest`, mock port vào | Mỗi endpoint | Kiểm mapping HTTP: status, header, body lỗi. `@PreAuthorize` **không** chạy ở đây |
| Integration | Testcontainers (PostgreSQL), `@IntegrationTest`: một context, một container chung cho cả lần chạy; `*IT` | Mọi adapter persistence, mọi query JdbcClient, luồng HTTP thật (`*ApiIT`) | Dùng DB thật, không dùng H2 |
| Concurrency | Integration test + `ExecutorService` | NFR-01, NFR-02 | 200 luồng, lặp lại nhiều lần |
| Kiến trúc | Modulith verify + ArchUnit | Luôn chạy | — |
| Hợp đồng API | `oasdiff` | Mỗi PR đổi API | — |
| FE unit | Vitest + Testing Library | Hook và component có logic | — |
| E2E | Playwright | 3 luồng chính | Chạy trên staging sau khi deploy |
| Tải | k6 | M8 | NFR-03, NFR-04 |

Quy ước:
- Tên test mô tả hành vi, có ID luật nếu có: `BR21_codOrder_isConfirmedImmediately()`, `cancel_whenPacking_throwsOrderNotCancellable()`.
- Cấu trúc **given / when / then**, ngăn bằng dòng trống.
- Dữ liệu test dùng **fixture** của module (`CatalogFixtures.runningShoes()`, `Ports.details(...)`), không copy/paste tạo object dài dòng. Khi một aggregate cần nhiều biến thể dữ liệu thì chuyển sang builder (`anOrder().withStatus(PAID).build()`); hiện chưa có builder nào.
- **Mock đúng ranh giới:** test service mock **port ra** (đó là ranh giới của use case); không mock domain, value object hay helper của chính module. Test integration không mock gì trong hệ thống, chỉ thay dịch vụ bên ngoài (S3Mock, cổng thanh toán).
- Thời gian trong test dùng `Clock.fixed(...)` hoặc tham số `Instant` truyền thẳng vào domain. Khi cần thời gian trôi trong một test thì thêm `MutableClock` vào test của `shared`. Test không bao giờ `sleep`.
- Mỗi bug sửa xong phải có test tái hiện bug đó.

---

## 7. Git và quy trình

| Chủ đề | Luật |
|---|---|
| Mô hình nhánh | **GitHub Flow**: `main` luôn deploy được; nhánh ngắn ≤ 3 ngày (G1.03) |
| Tên nhánh | `<type>/<ID>-<mô-tả-ngắn>`: `feat/US-11-cart-merge`, `fix/BR-17-voucher-release` |
| Commit | **Conventional Commits**, scope = tên module: `feat(ordering): add COD order flow`, `fix(inventory): release reservation on expiry`. Scope không thuộc module nào: `build`, `ci`, `docs`, `deps`, `fe` |
| Merge | **Squash merge**; tiêu đề PR = commit trên `main` (CI kiểm tra định dạng tiêu đề PR) |
| Kích thước PR | ≤ ~400 dòng thay đổi (không tính file sinh tự động). Lớn hơn thì tách |
| PR template | Story/BR liên quan · Thay đổi gì · Cách test · Ảnh chụp (FE) · Checklist DoD |
| Phiên bản | SemVer, tag `v0.x.y`; CHANGELOG sinh tự động bằng release-please từ commit |
| Tự review | Làm một mình vẫn mở PR, đọc lại diff trước khi merge theo checklist G1.10, có thể dùng `/code-review` |

## 8. Tài liệu
- Quyết định khó đảo ngược thì viết ADR (G3.10). Đổi requirement thì sửa PRD, tăng phiên bản, ghi lịch sử.
- Mỗi module có Javadoc trong `package-info.java`: 3–5 dòng nói module làm gì, sở hữu dữ liệu gì, phát event gì.
- Comment giải thích **vì sao**, không giải thích **cái gì** (bài G1.08 mục 5). Chỗ code lạ vì lý do nghiệp vụ thì ghi ID luật: `// BR-21: COD skips PENDING_PAYMENT`. Dẫn ADR thì được (`ADR-0013`).
- **Không dẫn bài học trong `src/main`** (`lesson G4.07 4`): người đọc code không có bộ bài học, nên chỉ cần giữ câu "vì sao". Bài học nào áp dụng ở đâu thì ghi trong thẻ học của [srs-learning.md](../product/srs-learning.md) và mục "Áp dụng bài học" của PR. Test có thể dẫn bài học khi giải thích một ca biên.
- Sơ đồ module sinh tự động từ Spring Modulith (`Documenter`), không vẽ tay để tránh lệch với code.

## 9. Ai kiểm luật nào

| Luật | Công cụ | Chạy lúc |
|---|---|---|
| Thụt lề, LF, UTF-8 | `.editorconfig`, `.gitattributes` | Editor, git |
| Format Java / TS | Spotless / Prettier | pre-commit (lefthook) + CI |
| Lint Java / TS | Checkstyle (Error Prone, NullAway: chưa bật) / ESLint | CI (+ IDE) |
| Định dạng commit | `scripts/check-commit-msg.sh` | commit-msg hook + CI (tiêu đề PR) |
| Ranh giới module, kiến trúc | Spring Modulith verify, ArchUnit | `mvn test` + CI |
| Breaking change API | oasdiff trên `contracts/openapi.json` | CI |
| `contracts/` khớp code | CI sinh lại spec rồi so sánh với file đã commit | CI |
| Bảo mật dependency | Dependabot, OWASP dependency-check, `pnpm audit` | Hằng tuần + CI |
| Secret lỡ commit | gitleaks | pre-commit + CI |
| Coverage domain ≥ 70% | JaCoCo | CI |
| Mọi thứ còn lại | Tự review theo DoD | PR |

## 10. Definition of Done (một story)
- [ ] Các yêu cầu SRS của story ([srs.md](../product/srs.md)) đã ✅, cột Kiểm chứng trỏ tới test; `task srs:check` xanh
- [ ] Acceptance criteria và các luật BR liên quan có test, tên test chứa ID
- [ ] `task check` xanh ở máy local; CI xanh
- [ ] Đổi API thì `contracts/openapi.json` đã cập nhật và client FE đã sinh lại
- [ ] Đổi schema thì có migration; query mới có index hoặc đã giải thích bằng `EXPLAIN`
- [ ] Có log hoặc metric cho sự kiện nghiệp vụ mới (nếu có)
- [ ] Không còn TODO không gắn ID; không có secret; không log thông tin cá nhân
- [ ] PRD, ADR, tài liệu kiến trúc đã cập nhật nếu hành vi hoặc quyết định thay đổi
- [ ] FE: chạy được trên màn hình 375px, dùng được bằng bàn phím, không lỗi console
