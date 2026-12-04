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
        │   ├── <module>/...                    Test đặt cùng package với code được test
        │   └── support/                        Testcontainers, builder dữ liệu test, fixture
        └── resources/
```

### 2.1. `shared/`: giữ thật nhỏ
```
shared/
├── domain/        Money, Quantity, TypedId (UUIDv7), DomainException, ErrorCode, Clock helpers
├── web/           GlobalExceptionHandler (Problem Details), Pagination, IdempotencyFilter
├── persistence/   BaseAuditedEntity, các converter JPA (Money, typed id)
├── security/      SecurityConfig, JWT, CurrentUser
├── observability/ Cấu hình log MDC, metrics chung
└── config/        Jackson, Clock bean, cấu hình thời gian
```
> **Luật:** `shared` không được phụ thuộc vào module nghiệp vụ nào. Chỉ đưa vào `shared` thứ mà **≥ 3 module** cần. "Có thể sau này cần" thì chưa đưa vào.

---

## 3. Mẫu một module (ví dụ `ordering`)

```
ordering/
├── package-info.java               @ApplicationModule(displayName = "Ordering")
├── OrderingApi.java                API công khai cho module khác gọi đồng bộ (interface)
├── OrderView.java                  DTO công khai mà OrderingApi trả về (record)
├── events/                         @NamedInterface("events"): event công khai
│   ├── package-info.java
│   ├── OrderPlaced.java
│   └── OrderPaid.java
└── internal/                       Mọi thứ dưới đây module khác KHÔNG được import
    ├── domain/                     Thuần nghiệp vụ, không import org.springframework.*
    │   ├── Order.java              Aggregate root (là JPA entity, xem conventions 2.4)
    │   ├── OrderLine.java
    │   ├── OrderStatus.java        enum + bảng chuyển trạng thái hợp lệ
    │   ├── OrderId.java            record OrderId(UUID value)
    │   ├── OrderCode.java          Value object NP-YYMMDD-XXXX
    │   ├── OrderRepository.java    Port: interface, domain định nghĩa
    │   └── OrderNotCancellableException.java
    ├── application/                Use case: điều phối, quản lý transaction
    │   ├── PlaceOrder.java         Mỗi use case một class, method chính là handle(command)
    │   ├── PlaceOrderCommand.java
    │   ├── CancelOrder.java
    │   ├── ExpireOrdersJob.java    @Scheduled, chỉ chạy ở profile worker
    │   ├── OrderingFacade.java     Cài đặt OrderingApi
    │   └── listener/
    │       └── PaymentEventsListener.java
    ├── web/                        Adapter vào: REST
    │   ├── OrderController.java
    │   ├── AdminOrderController.java
    │   ├── PlaceOrderRequest.java
    │   └── OrderResponse.java
    ├── persistence/                Adapter ra: cài đặt repository
    │   ├── JpaOrderRepository.java       Spring Data interface
    │   ├── OrderRepositoryAdapter.java   Cài đặt OrderRepository
    │   └── OrderQueries.java             Truy vấn đọc bằng JdbcClient
    └── config/
        └── OrderingProperties.java       @ConfigurationProperties("shop.ordering")
```

**Hướng phụ thuộc** (ArchUnit kiểm tra):
```
web ──► application ──► domain ◄── persistence
                 │
                 └──► <module khác>.XxxApi / events
```
- `domain` không phụ thuộc gì ngoài `shared.domain` và `jakarta.persistence`.
- `web` không gọi `persistence` trực tiếp.
- Module khác chỉ thấy `OrderingApi`, `OrderView`, `events/`.

Module nhỏ (ví dụ `geo`, `audit`) được bỏ những thư mục không cần, nhưng **không** được tạo thêm kiểu thư mục khác ngoài mẫu.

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
| Luật nghiệp vụ (ví dụ "đơn COD ≤ 5 triệu") | `backend/.../<module>/internal/domain/` |
| Một use case mới | `backend/.../<module>/internal/application/<Verb><Noun>.java` |
| Endpoint mới | `.../<module>/internal/web/`, sau đó chạy `task contracts` để cập nhật `contracts/openapi.json` |
| Query đọc phức tạp hoặc read model | `.../<module>/internal/persistence/<X>Queries.java` (JdbcClient) |
| Đổi schema DB | `backend/src/main/resources/db/migration/V<yyyyMMddHHmm>__<module>_<mô_tả>.sql` |
| Thứ nhiều module cần (≥ 3) | `backend/.../shared/` |
| Trang mới | `frontend/src/app/...` + component trong `features/<x>/components/` |
| Component dùng ở nhiều feature | `frontend/src/components/` |
| Chữ hiển thị cho người dùng | `frontend/messages/vi.json` |
| Quyết định kiến trúc | `docs/adr/NNNN-<slug>.md` |
| Đổi requirement | `docs/product/prd.md` (tăng phiên bản, ghi lịch sử thay đổi) |
