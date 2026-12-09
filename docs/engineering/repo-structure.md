# Cấu trúc repository

| Trạng thái | Cập nhật | Liên quan |
|---|---|---|
| Chấp nhận | 2026-12-04 | [ADR-0001](../adr/0001-modular-monolith.md), [ADR-0006](../adr/0006-monorepo-and-tooling.md), [coding-conventions.md](coding-conventions.md) |

Ba nguyên tắc:
1. **Một repo, ranh giới rõ:** `backend/`, `frontend/`, `infra/`, `docs/` độc lập về build. CI chỉ chạy phần nào có thay đổi.
2. **Chia theo nghiệp vụ trước, theo kỹ thuật sau:** mở `backend/.../ordering/` là thấy toàn bộ đơn hàng. Không có thư mục `controllers/` hay `services/` chung cho cả app.
3. **Mọi module có cùng hình dạng:** học cấu trúc một module là đọc được tất cả. Module mới thì copy từ mẫu (mục 3).

---

## 1. Tổng thể

```
fashion-shop/
├── backend/                        Spring Boot modular monolith (Maven)
├── frontend/                       Next.js: storefront + /admin
├── contracts/
│   └── openapi.json                Hợp đồng API, sinh từ backend, commit vào repo (ADR-0006)
├── infra/
│   ├── compose/                    docker-compose.yml (local), compose.staging.yml
│   ├── nginx/                      nginx.conf, conf.d/api.conf, snippets/ (ssl, security-headers, proxy)
│   ├── observability/              Cấu hình Prometheus, Grafana (dashboard JSON), Loki, Tempo
│   ├── k6/                         Kịch bản load test (checkout.js, drop.js)
│   └── seed/                       Ảnh demo + CREDITS.md
├── ai/                             (bản 2) service Python, hiện chỉ có README
├── docs/
│   ├── research/  product/  architecture/  adr/
│   ├── engineering/                Repo structure, coding conventions, runbook
│   └── blog/                       Bài viết portfolio (xem mục 13 tài liệu kiến trúc)
├── scripts/                        Script tiện ích (gen-api-client, reset-db…), chạy qua Taskfile
├── .github/
│   ├── workflows/                  backend.yml, frontend.yml, contracts.yml, pr-title.yml, secrets.yml (deploy.yml ở M5)
│   ├── ISSUE_TEMPLATE/             story.yml, bug.yml
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── dependabot.yml
├── .editorconfig                   Thụt lề, xuống dòng, encoding: thống nhất cho mọi editor
├── .gitattributes                  Ép LF, đánh dấu file sinh tự động
├── .gitignore
├── lefthook.yml                    Git hook: format, lint, commit-msg (chạy được trên Windows/macOS/Linux)
├── Taskfile.yml                    Lệnh chung: `task dev`, `task test`, `task check`…
├── README.md                       Giới thiệu, demo, cách chạy trong 5 phút
└── CONTRIBUTING.md                 Quy trình làm một story (tóm tắt coding-conventions)
```

**Vì sao có `contracts/` ở gốc?** Đây là điểm nối duy nhất giữa BE và FE. Để ở gốc, mỗi PR đổi API sẽ hiện rõ sự thay đổi của hợp đồng trong diff.

---

## 2. Backend

```
backend/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/
├── config/
│   ├── checkstyle/checkstyle.xml
│   └── spotbugs/exclude.xml
└── src/
    ├── main/
    │   ├── java/com/fashionshop/
    │   │   ├── FashionShopApplication.java
    │   │   ├── catalog/            ┐
    │   │   ├── inventory/          │
    │   │   ├── search/             │
    │   │   ├── identity/           │
    │   │   ├── cart/               │
    │   │   ├── pricing/            │  mỗi thư mục là một module (bounded context)
    │   │   ├── ordering/           │  cùng một hình dạng, xem mục 3
    │   │   ├── payment/            │
    │   │   ├── loyalty/            │
    │   │   ├── drop/               │
    │   │   ├── notification/       │
    │   │   ├── content/            │
    │   │   ├── analytics/          │
    │   │   ├── audit/              │
    │   │   ├── geo/                ┘
    │   │   └── shared/             Shared kernel + hạ tầng dùng chung (mục 2.1)
    │   └── resources/
    │       ├── application.yml
    │       ├── application-local.yml
    │       ├── application-test.yml
    │       ├── db/migration/       Flyway: V202612041030__catalog_create_products.sql
    │       ├── db/seed/            R__seed_*.sql, chỉ nạp ở profile local/staging
    │       ├── messages/           messages_vi.properties (thông điệp lỗi cho người dùng)
    │       └── templates/email/    Template email (Thymeleaf)
    └── test/
        ├── java/com/fashionshop/
        │   ├── ModularityTest.java             ApplicationModules.verify() + sinh sơ đồ module
        │   ├── ArchitectureTest.java           Luật ArchUnit (coding-conventions mục 2.10)
        │   ├── IntegrationTest.java            @IntegrationTest: một context, một container chung
        │   ├── TestcontainersConfiguration.java
        │   └── <module>/...                    Test đặt cùng package với code được test;
        │                                       fixture của module ở <module>/domain/ (CatalogFixtures)
        └── resources/
```

### 2.1. `shared/`: giữ thật nhỏ
```
shared/
├── domain/        Money, Quantity, TypedId (UUIDv7), DomainException, ErrorCode, Clock helpers
├── application/   UseCase, Page, IdempotencyPort (port ghi nhận Idempotency-Key, ADR-0014)
├── web/           GlobalExceptionHandler (Problem Details), PageResponse, CursorResponse và Cursors (phân trang con trỏ), IdempotencyKeys
├── persistence/   Converter JPA (Money), adapter của port Idempotency-Key. Không có lớp cha "audited":
│                  thời gian do domain giữ (ADR-0011)
├── security/      SecurityConfig, Permissions, Roles; JWT và CurrentUser từ M3
├── observability/ (M7) Cấu hình log MDC, metrics chung
└── config/        Clock bean, @Async, OpenAPI
```
> **Luật:** `shared` không được phụ thuộc vào module nghiệp vụ nào. Chỉ đưa vào `shared` thứ mà **≥ 3 module** cần. "Có thể sau này cần" thì chưa đưa vào.

---

## 3. Mẫu một module (ví dụ `ordering`)

Ba vòng `domain` → `application` → `infrastructure`, theo `D:/LearningSE/JAVA-SPRING-DDD-HEXAGONAL-TEMPLATE.md`. Không còn thư mục `internal/`: Spring Modulith coi **mọi package con** của module là nội bộ, chỉ package gốc và các `@NamedInterface` là công khai.

```
ordering/
├── package-info.java               @ApplicationModule(displayName = "Ordering")
├── OrderingApi.java                API công khai cho module khác gọi đồng bộ (interface)
├── OrderSummary.java               DTO công khai mà OrderingApi trả về (record)
├── events/                         @NamedInterface("events"): event công khai
│   ├── package-info.java
│   ├── OrderPlaced.java
│   └── OrderPaid.java
│
├── domain/                         VÒNG TRONG. Thuần Java: chỉ JDK + JSpecify + shared.domain (ADR-0010)
│   ├── model/                      Aggregate root và entity con của nó, đặt chung để giữ method package-private
│   │   ├── Order.java              Aggregate root, không annotation JPA
│   │   ├── OrderLine.java
│   │   └── OrderStatus.java        enum + bảng chuyển trạng thái hợp lệ
│   ├── valueobject/                Bất biến, so sánh bằng giá trị
│   │   ├── OrderId.java            record OrderId(UUID value)
│   │   └── OrderCode.java          NP-YYMMDD-XXXX
│   └── exception/
│       ├── OrderingErrorCode.java  enum implements shared ErrorCode
│       └── OrderingException.java  một class cho cả module; lỗi dùng nhiều chỗ có factory: notCancellable(code)
│
├── application/                    VÒNG GIỮA. Điều phối use case, ranh giới transaction
│   ├── dto/                        Giá trị thường, không kiểu domain. Chỉ Command, Query, View, Input, Cursor
│   │   ├── PlaceOrderCommand.java
│   │   ├── OrderListQuery.java
│   │   └── OrderView.java          Ảnh chụp chỉ đọc, dựng trong transaction
│   ├── event/                      Event chỉ dùng trong module (event công khai ở events/)
│   ├── port/
│   │   ├── driving/                Cổng VÀO: adapter gọi
│   │   │   ├── PlaceOrderUseCase.java     extends UseCase<PlaceOrderCommand, OrderView>
│   │   │   ├── CancelOrderUseCase.java
│   │   │   └── OrderQueryUseCase.java     đọc gom theo aggregate: get…, list…
│   │   └── driven/                 Cổng RA: application cần, infrastructure cài đặt
│   │       └── OrderRepositoryPort.java   nói bằng kiểu domain
│   └── service/                    Mọi thứ điều phối nghiệp vụ, đều package-private; @Transactional ở đây
│       ├── PlaceOrderService.java  Cài đặt port vào: method execute(command)
│       ├── CancelOrderService.java
│       ├── OrderQueryService.java
│       ├── OrderEditor.java        Helper dùng chung của các use case (như ProductEditor)
│       ├── ExpireOrdersJob.java    @Scheduled, chỉ chạy ở profile worker
│       ├── OrderFileCleaner.java   Listener nội bộ: không đi qua use case (như ImageFileCleaner)
│       └── OrderingFacade.java     Cài đặt OrderingApi
│
└── infrastructure/                 VÒNG NGOÀI. Mỗi adapter một package, mọi class trong đó package-private
    ├── web/                        Adapter vào: REST, chỉ gọi port.driving
    │   ├── OrderController.java
    │   ├── OrderAdminController.java
    │   ├── PlaceOrderRequest.java
    │   ├── OrderResponse.java
    │   └── ApiOrderStatus.java     enum/định dạng của API, có test so với domain
    ├── listener/                   Adapter vào: event của module khác, chỉ gọi port vào
    │   └── PaymentEventsListener.java
    ├── persistence/                Adapter ra: cài đặt port.driven
    │   ├── OrderPersistenceAdapter.java
    │   ├── OrderJpaEntity.java     @Entity chỉ ở đây, private field + getter/setter
    │   ├── OrderJpaRepository.java Spring Data interface
    │   ├── OrderMapper.java        @Component chép OrderJpaEntity ↔ Order, gọi Order.restore(...)
    │   └── OrderListQueries.java   Cài đặt port đọc OrderListPort bằng JdbcClient
    ├── storage/                    Adapter ra tới hệ thống ngoài: <Công nghệ><X>Adapter (S3ImageStorageAdapter)
    └── config/
        └── OrderingProperties.java       @ConfigurationProperties("shop.ordering")
```

**Hướng phụ thuộc** (ArchUnit kiểm tra, `ArchitectureTest`):
```
infrastructure.web ─────────► application.port.driving ◄── application.service ──► domain
                                                                   │                ▲
infrastructure.persistence ──► application.port.driven ◄───────────┘                │
        └──────────────────────────────────────────────────────────────────────────┘
```
- `domain` không phụ thuộc gì ngoài JDK, JSpecify và `domain` khác (kể cả `shared.domain`).
- `application` không import `infrastructure`, JPA, Hibernate, Spring Data, Spring Web.
- `infrastructure.web` chỉ thấy `application.dto` và `application.port.driving`: không import `domain`, `service`, `port.driven`, `persistence`.
- `@Entity` chỉ ở `infrastructure.persistence`, tên kết thúc bằng `JpaEntity`.
- Chỉ `infrastructure.persistence` được gọi `restore()` của domain.
- `@Transactional` chỉ ở `application.service`.
- Module khác chỉ thấy `OrderingApi`, `OrderSummary`, `events/`.

Module nhỏ (ví dụ `geo`, `audit`) được bỏ những thư mục không cần, nhưng **không** được tạo thêm kiểu thư mục khác ngoài mẫu.

### 3.1. Lần theo một tính năng

Mẫu này xếp theo **vai trò kỹ thuật**, nên một tính năng nằm rải ở nhiều thư mục. Đó là cái giá đã chấp nhận để trình biên dịch giữ ranh giới (ADR-0011). Muốn đọc một tính năng thì đi theo đúng một đường, ví dụ "đăng bán sản phẩm" (CAT-19):

| Bước | File | Làm gì |
|---|---|---|
| 1. HTTP | `infrastructure/web/ProductStatusAdminController` | Đọc `If-Match`, dựng `PublishProductCommand` |
| 2. Hợp đồng | `application/port/driving/PublishProductUseCase` | Interface controller biết |
| 3. Dữ liệu vào | `application/dto/PublishProductCommand` | ID và version, không có kiểu domain |
| 4. Điều phối | `application/service/PublishProductService` | `@PreAuthorize`, `@Transactional`, gọi `ProductEditor` |
| 5. Các bước chung | `application/service/ProductEditor` | Tải, kiểm version, sửa qua root, lưu, dựng view |
| 6. Luật | `domain/model/Product#publish` | Bảng chuyển trạng thái, gom mọi chỗ còn thiếu |
| 7. Lưu | `infrastructure/persistence/ProductPersistenceAdapter` | Chép sang `*JpaEntity`, dịch lỗi constraint |

Tên file cùng một tính năng dùng chung gốc (`PublishProduct…`), nên tìm theo tên (Ctrl+Shift+N trong IntelliJ, Ctrl+P trong VS Code) thường nhanh hơn duyệt thư mục.

---

## 4. Frontend

```
frontend/
├── package.json, pnpm-lock.yaml
├── next.config.ts, tsconfig.json, eslint.config.mjs, prettier.config.mjs
├── vitest.config.ts, playwright.config.ts
├── public/
├── messages/vi.json                     Toàn bộ chữ hiển thị (next-intl), không viết cứng trong component
├── e2e/                                 Playwright: browse-and-buy.spec.ts…
└── src/
    ├── app/                             Chỉ routing + ghép layout, ít logic
    │   ├── (shop)/                      Route group storefront
    │   │   ├── layout.tsx
    │   │   ├── page.tsx                 Trang chủ
    │   │   ├── [gender]/[[...category]]/page.tsx    /nam/giay/chay-bo
    │   │   ├── p/[slug]/[variant]/page.tsx          Chi tiết sản phẩm
    │   │   ├── cart/page.tsx
    │   │   ├── checkout/page.tsx
    │   │   └── account/...
    │   ├── (admin)/admin/...            Route group admin (layout riêng, bảo vệ bằng proxy.ts + kiểm tra lại ở BE)
    │   ├── sitemap.ts, robots.ts
    │   └── not-found.tsx, error.tsx
    ├── features/                        Chia theo nghiệp vụ, khớp với module backend
    │   ├── catalog/
    │   │   ├── components/              product-card.tsx, filter-drawer.tsx
    │   │   ├── hooks/                   use-product-filters.ts
    │   │   ├── api.ts                   Hàm gọi API của feature (dùng client sinh tự động)
    │   │   └── types.ts                 (chỉ khi cần type ngoài cái đã sinh)
    │   ├── cart/  checkout/  account/  drop/  admin-products/  admin-orders/ …
    ├── components/
    │   ├── ui/                          shadcn/ui (sinh ra, được sửa)
    │   └── layout/                      header.tsx, mega-menu.tsx, footer.tsx
    ├── lib/
    │   ├── api/generated/               Client sinh từ contracts/openapi.json, không sửa tay
    │   ├── api/client.ts                Cấu hình fetch, gắn token, xử lý Problem Details
    │   ├── format.ts                    formatVnd, formatDate
    │   └── utils.ts
    ├── styles/globals.css
    └── proxy.ts                         (Next 16, thay cho middleware.ts) chuyển hướng tới trang đăng nhập cho /account, /admin; gắn header bí mật khi chuyển tiếp /api (ADR-0007). Chỉ là lớp UX: quyền thật luôn được kiểm ở backend
```

**Luật import FE** (ESLint `import/no-restricted-paths`): `app → features → components/lib`. Một `features/x` không import nội bộ của `features/y`. Cần dùng chung thì đưa lên `components/` hoặc `lib/`.

---

## 5. Đặt file mới ở đâu? (bảng tra nhanh)

| Tôi đang viết… | Đặt ở |
|---|---|
| Luật nghiệp vụ (ví dụ "đơn COD ≤ 5 triệu") | `backend/.../<module>/domain/model/` (hoặc `valueobject/`) |
| Một use case mới | `application/port/driving/<Verb><Noun>UseCase.java` + `application/service/<Verb><Noun>Service.java` + command trong `application/dto/` |
| Endpoint mới | `.../<module>/infrastructure/web/`, sau đó chạy `task contracts` để cập nhật `contracts/openapi.json` |
| Query đọc phức tạp hoặc read model | Port `application/port/driven/<X>Port.java` + cài đặt `infrastructure/persistence/<X>Queries.java` (JdbcClient) |
| Một lỗi nghiệp vụ mới | Một giá trị trong `domain/exception/<Module>ErrorCode` + một factory method trong `<Module>Exception` |
| Nghe event của module khác | `infrastructure/listener/<Nguồn>EventsListener.java`, gọi một use case |
| Dọn dẹp sau commit trong cùng module | `application/service/`, package-private, tên nói việc nó làm (`ImageFileCleaner`) |
| Gọi dịch vụ ngoài (S3, cổng thanh toán) | Port `application/port/driven/<X>Port.java` + `infrastructure/<loại>/<Công nghệ><X>Adapter.java` |
| Đổi schema DB | `backend/src/main/resources/db/migration/V<yyyyMMddHHmm>__<module>_<mô_tả>.sql` |
| Thứ nhiều module cần (≥ 3) | `backend/.../shared/` |
| Trang mới | `frontend/src/app/...` + component trong `features/<x>/components/` |
| Component dùng ở nhiều feature | `frontend/src/components/` |
| Chữ hiển thị cho người dùng | `frontend/messages/vi.json` |
| Quyết định kiến trúc | `docs/adr/NNNN-<slug>.md` |
| Đổi requirement | `docs/product/prd.md` (tăng phiên bản, ghi lịch sử thay đổi) |
