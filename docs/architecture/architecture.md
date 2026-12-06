# Kiến trúc Fashion-shop

| Trạng thái | Phiên bản | Cập nhật | Dựa trên |
|---|---|---|---|
| Đã duyệt | 0.4 | 2026-12-04 | [PRD 0.4](../product/prd.md) |

> Tài liệu này trả lời câu hỏi **làm thế nào**. Mỗi quyết định lớn có ADR riêng trong [../adr/](../adr/). Tài liệu này chỉ tóm tắt và dẫn link sang đó.
> Trọng tâm: **backend sâu, frontend gọn** (PRD mục 8).

---

## 1. Động lực kiến trúc

Các thuộc tính chất lượng, xếp theo thứ tự ưu tiên. Khi hai thuộc tính xung đột, thuộc tính đứng trên thắng.

| # | Thuộc tính | Vì sao | Yêu cầu liên quan |
|---|---|---|---|
| 1 | **Đúng dữ liệu** (không bán vượt tồn, không trừ tiền 2 lần) | Sai là mất tiền và mất uy tín | NFR-01, NFR-02 |
| 2 | **Dễ thay đổi** (module tách rõ ranh giới, test được) | Một người vừa học vừa làm, yêu cầu còn đổi; sau này còn gắn AI | NFR-09 |
| 3 | **Chịu tải đột biến** (ngày drop) | Phần "đinh" của portfolio | NFR-04 |
| 4 | **Quan sát được** | Không đo được thì không chứng minh được 1 và 3 | NFR-10 |
| 5 | Hiệu năng đọc, SEO | Trải nghiệm mua sắm | NFR-03, NFR-07 |
| 6 | Chi phí thấp | ≤ 10 USD/tháng | PRD mục 8 |

## 2. Công nghệ, tóm tắt

| Lớp | Lựa chọn | ADR |
|---|---|---|
| Kiểu kiến trúc | **Modular monolith** (Spring Modulith), bên trong mỗi module là hexagonal | [0001](../adr/0001-modular-monolith.md) |
| Backend | Java 25, Spring Boot 4, Spring Security 7, Spring Data JPA (phía ghi) + JdbcClient (đọc, câu ghi có điều kiện), Flyway | [0002](../adr/0002-tech-stack.md) |
| Database | PostgreSQL 18 (+ `unaccent`, `pg_trgm`; sau này thêm `pgvector`) | [0002](../adr/0002-tech-stack.md) |
| Cache, phòng chờ, rate limit | Redis 8 | [0002](../adr/0002-tech-stack.md), [0005](../adr/0005-flash-sale-waiting-room.md) |
| Event | Spring Modulith Events (ghi event vào DB cùng transaction, tức outbox) → sau này đẩy ra RabbitMQ/Kafka | [0004](../adr/0004-order-payment-consistency.md) |
| Frontend | Next.js (App Router, TypeScript), Tailwind + shadcn/ui, TanStack Query; client TypeScript sinh từ OpenAPI | [0002](../adr/0002-tech-stack.md) |
| Ảnh | Object storage (S3/R2) + CDN, resize qua URL | — |
| Quan sát | OpenTelemetry → Prometheus + Grafana + Loki + Tempo (local); Grafana Cloud bản miễn phí (staging/prod) | — |
| Xác thực, domain | Cookie HttpOnly cùng origin, FE proxy `/api` | [0007](../adr/0007-auth-session-and-domains.md) |
| Kiểm thử | JUnit 6, AssertJ, Testcontainers, ArchUnit/Modulith verify, k6, Playwright (vài luồng chính) | — |
| CI/CD | GitHub Actions → Docker image → VPS (Docker Compose + Nginx); FE trên Vercel | — |
| Reverse proxy, TLS | **Nginx** (reverse proxy, rate limit lớp ngoài, gzip, header bảo mật) + **Certbot** (chứng chỉ Let's Encrypt, tự gia hạn) | mục 10 |

---

## 3. C4 cấp 1: Ngữ cảnh hệ thống

```mermaid
flowchart LR
    customer([Khách hàng<br/>web/mobile browser])
    admin([Chủ shop / Nhân viên kho])
    shop[[Fashion-shop]]
    pay[(Cổng thanh toán<br/>VNPay sandbox / giả lập)]
    mail[(Dịch vụ email)]
    oauth[(Google OAuth)]
    ship[(Đơn vị vận chuyển<br/>bản 2)]
    llm[(LLM / Embedding API<br/>bản 2)]

    customer -->|tìm, mua, theo dõi đơn| shop
    admin -->|quản lý SP, kho, đơn| shop
    shop -->|tạo giao dịch / nhận webhook| pay
    shop -->|gửi xác nhận đơn| mail
    customer -->|đăng nhập| oauth
    shop -.->|tạo vận đơn| ship
    shop -.->|tìm kiếm ngữ nghĩa, trợ lý| llm
```

## 4. C4 cấp 2: Container

```mermaid
flowchart TB
    subgraph Client
      web[Storefront + Admin<br/>Next.js SSR<br/>Vercel]
    end
    subgraph VPS["VPS (Docker Compose)"]
      nginx[Nginx<br/>TLS, reverse proxy, rate limit]
      certbot[(Certbot<br/>gia hạn chứng chỉ)]
      api[Backend API<br/>Spring Boot modular monolith<br/>REST/JSON, OpenAPI]
      worker[(cùng image, profile=worker<br/>job hết hạn giữ hàng, đối soát)]
      pg[(PostgreSQL<br/>dữ liệu chính + bảng event)]
      redis[(Redis<br/>cache, phòng chờ, rate limit)]
    end
    obs[Grafana Cloud<br/>metrics, log, trace]
    s3[(Object storage + CDN<br/>ảnh sản phẩm)]
    pay[(Cổng thanh toán)]

    web -->|"rewrite /api/* (ADR-0007)"| nginx --> api
    certbot -.->|chứng chỉ| nginx
    api --> pg
    api --> redis
    worker --> pg
    api -->|OTel| obs
    api -->|presigned URL| s3
    web -->|ảnh| s3
    pay -->|webhook| nginx
    api -->|tạo giao dịch| pay
```

- **Một artifact backend** chạy 2 profile: `api` (nhận request) và `worker` (job định kỳ: hết hạn đơn, đối soát thanh toán, gửi lại event chưa xử lý xong). Như vậy scale được riêng mà vẫn chỉ deploy một thứ.
  - Listener của event chạy **trong tiến trình đã phát event** (thường là `api`), sau commit, bất đồng bộ. Event nào lỗi thì vẫn nằm trong bảng event publication, và `worker` gửi lại định kỳ.
  - Job định kỳ có khóa **ShedLock** (trên PostgreSQL), nên chạy nhiều instance `worker` cũng không bị chạy trùng.
- Frontend **không bao giờ** gọi thẳng database hay Redis. Mọi thứ đi qua API, có hợp đồng OpenAPI.

## 5. C4 cấp 3: Các module của backend (bounded context)

| Module | Trách nhiệm | Dữ liệu sở hữu | Phát event | Nghe event |
|---|---|---|---|---|
| `catalog` | Danh mục, sản phẩm, phối màu, SKU, giá, ảnh, thuộc tính | category, product, product_variant, sku, product_image | `ProductPublished`, `ProductArchived`, `PriceChanged` | — |
| `inventory` | Tồn kho theo SKU, **giữ hàng (reservation)**, nhật ký nhập/xuất. API: `reserve`, `commit`, `release`, `restock` | stock_item, stock_reservation, stock_movement | `AvailabilityChanged` (chỉ khi một SKU chuyển còn ↔ hết, hoặc qua ngưỡng "Sắp hết"), `LowStock` | — |
| `search` | Read model cho danh sách, lọc, tìm kiếm, gợi ý khi gõ | product_search_view | — | `ProductPublished`, `ProductArchived`, `PriceChanged`, `AvailabilityChanged` |
| `identity` | Tài khoản, đăng nhập, vai trò, sổ địa chỉ, đồng ý chính sách (NFR-11) | app_user, credential, refresh_token, address, consent | `UserRegistered`, `EmailVerificationRequested`, `PasswordResetRequested` | — |
| `cart` | Giỏ hàng (khách vãng lai + tài khoản), gộp giỏ, wishlist. Gộp giỏ là lời gọi **đồng bộ** `POST /cart/merge` ngay sau khi đăng nhập, để khách thấy giỏ đã gộp ngay | cart, cart_item, wishlist_item | — | — |
| `pricing` | Tính tổng tiền (BR-03), voucher. API: `quote`, `reserveVoucher`, `releaseVoucher` | voucher, voucher_redemption | — | — |
| `loyalty` | Điểm thành viên. API: `balance`, `hold`, `release`, `earn`, `reverse` | loyalty_account, point_ledger | — | — |
| `payment` | Giao dịch với cổng, webhook, đối soát. API: `initiate(orderRef, amount, returnUrl)`. **Không biết gì về đơn hàng** | payment, payment_attempt, webhook_inbox | `PaymentSucceeded`, `PaymentFailed` (mang `orderRef`) | — |
| `ordering` | **Điều phối** checkout và vòng đời đơn (state machine). Gọi đồng bộ `inventory`, `pricing`, `loyalty`, `payment`, `cart`, `drop` | orders, order_line, order_status_history | `OrderPlaced`, `OrderPaid`, `OrderCancelled`, `OrderExpired`, `OrderShipped`, `OrderDelivered` | `PaymentSucceeded`, `PaymentFailed` |
| `drop` | Mở bán giới hạn, phòng chờ, cấp lượt mua. API: `consumePass` | drop_event (+ Redis) | — | — |
| `notification` | Email (BR-64) | notification_log | — | `OrderPaid`, `OrderShipped`… |
| `content` | Banner và dải sản phẩm trang chủ, trang chính sách (US-05, US-41) | page, home_section | — | — |
| `analytics` | Ghi event phễu chuyển đổi, báo cáo cho admin (US-40, BR-60) | analytics_event | — | `OrderPlaced`, `PaymentSucceeded` (+ event từ FE qua API) |
| `audit` | Nhật ký thao tác của STAFF/ADMIN (BR-54) | audit_log | — | event từ mọi module |
| `geo` | Danh mục đơn vị hành chính 2 cấp (Tỉnh/Thành → Phường/Xã), dùng để kiểm tra địa chỉ (Q8) | province, ward | — | — |
| `shared` | Kiểu dùng chung: `Money`, `Sku`, `UserId`, lỗi chuẩn | — | — | — |

**Đồ thị phụ thuộc** (mũi tên = "biết về"; nét liền = gọi API đồng bộ, nét đứt = nghe event):

```mermaid
flowchart TB
    subgraph L3["Tầng nghe (không ai phụ thuộc vào)"]
      search & notification & analytics & audit
    end
    subgraph L2["Tầng điều phối"]
      ordering
    end
    subgraph L1["Tầng nền (không biết gì về tầng trên)"]
      catalog & inventory & pricing & loyalty & payment & identity & cart & drop & geo & content
    end
    ordering --> inventory & pricing & loyalty & payment & cart & drop & geo
    ordering -.->|PaymentSucceeded/Failed| payment
    cart --> catalog & inventory
    inventory -->|CatalogApi, ADR-0013| catalog
    pricing --> catalog
    drop --> inventory
    identity --> geo
    content --> catalog
    search -.-> catalog & inventory
    notification -.-> ordering & identity
    analytics -.-> ordering
    audit -.-> ordering & catalog & inventory
```

**Luật phụ thuộc** (Spring Modulith verify, chạy trên CI):
- Một module chỉ gọi module khác qua **API công khai** (package gốc của module). Không được chạm vào package con (nội bộ) của nó.
- **Không có vòng phụ thuộc, kể cả qua event.** Với Spring Modulith, nghe event của module X nghĩa là phụ thuộc vào X. Vì vậy: module tầng nền **không nghe** event của `ordering`. `ordering` là bên điều phối, tự gọi `inventory.commit()`, `loyalty.earn()`… trong chính transaction của mình (cùng DB nên vẫn nguyên tử).
- Event chỉ chảy **lên trên**: tầng nền phát event, tầng điều phối và tầng nghe nhận. Một module mới thì phải xác định nó thuộc tầng nào trước khi viết.
- Mỗi module **sở hữu bảng của mình**; không JOIN chéo sang bảng của module khác. Cần dữ liệu tổng hợp thì dựng read model (`search`).

**Bên trong một module**: hexagonal (G3.07). Cấu trúc thư mục chuẩn và hướng phụ thuộc giữa ba vòng `domain`, `application`, `infrastructure` ([ADR-0011](../adr/0011-three-ring-module-layout.md)): xem [repo-structure.md mục 3](../engineering/repo-structure.md#3-mẫu-một-module-ví-dụ-ordering).

## 6. Mô hình dữ liệu (ERD rút gọn)

Theo [ADR-0003](../adr/0003-product-variant-sku-model.md): **Product → Variant (phối màu) → SKU (size)**.

```mermaid
erDiagram
    CATEGORY ||--o{ CATEGORY : "cha-con"
    CATEGORY ||--o{ PRODUCT : chứa
    PRODUCT ||--|{ PRODUCT_VARIANT : "có phối màu"
    PRODUCT_VARIANT ||--|{ SKU : "có size"
    PRODUCT_VARIANT ||--o{ PRODUCT_IMAGE : "có ảnh"
    SKU ||--|| STOCK_ITEM : "tồn kho"
    STOCK_ITEM ||--o{ STOCK_RESERVATION : "đang giữ"
    STOCK_ITEM ||--o{ STOCK_MOVEMENT : "nhật ký"
    APP_USER ||--o{ ADDRESS : có
    APP_USER ||--o| CART : có
    CART ||--o{ CART_ITEM : chứa
    APP_USER ||--o{ ORDERS : đặt
    ORDERS ||--|{ ORDER_LINE : gồm
    ORDERS ||--o{ PAYMENT : "thanh toán"
    ORDERS ||--o{ ORDER_STATUS_HISTORY : "lịch sử"
    APP_USER ||--o| LOYALTY_ACCOUNT : có
    LOYALTY_ACCOUNT ||--o{ POINT_LEDGER : "biến động"

    PRODUCT {
      uuid id PK
      string slug UK
      string name
      string gender "MEN|WOMEN|KIDS|UNISEX (ADR-0008)"
      string sport
      string status "DRAFT|ACTIVE|ARCHIVED"
      int max_qty_per_order
    }
    PRODUCT_VARIANT {
      uuid id PK
      string code UK "vd RN1024-WHT"
      string color_name
      string color_family "dùng để lọc"
      bigint list_price "VND, đồng"
      bigint sale_price "nullable, < list_price"
      timestamptz sale_starts_at "nullable (BR-02)"
      timestamptz sale_ends_at "nullable (BR-02)"
    }
    SKU {
      uuid id PK
      string code UK "RN1024-WHT-42"
      string size_label "42 / M / 28"
      int size_order
      string gtin
    }
    STOCK_ITEM {
      uuid sku_id PK
      int on_hand
      int reserved
      bigint version
    }
    STOCK_RESERVATION {
      uuid id PK
      string order_ref "mã đơn, không FK"
      uuid sku_id
      int qty
      timestamptz expires_at
      string status "ACTIVE|COMMITTED|RELEASED"
    }
    ORDERS {
      uuid id PK
      string code UK "NP-241204-8K2Q (BR-61)"
      uuid customer_id "null nếu khách vãng lai"
      string guest_email
      string guest_phone
      boolean prepaid "online=true, COD=false"
      string payment_method "ONLINE|COD"
      string status
      bigint subtotal
      string voucher_code "snapshot"
      bigint voucher_discount
      int points_redeemed
      bigint points_discount
      bigint shipping_fee
      bigint total
      int vat_rate "BR-04"
      timestamptz expires_at "hạn giữ hàng"
      jsonb shipping_address "snapshot"
    }
    ORDER_LINE {
      uuid id PK
      uuid sku_id
      string product_name "snapshot"
      string color_name "snapshot"
      string size_label "snapshot"
      bigint unit_price "snapshot, giá hiện hành lúc đặt"
      bigint list_price "snapshot, để hiện giá gạch"
      int qty
    }
    PAYMENT {
      uuid id PK
      string order_ref "mã đơn; payment không biết bảng orders"
      string provider
      string provider_txn_id UK
      string status
      bigint amount
    }
```

Quy ước:
- Quan hệ **giữa hai module** trong ERD (ví dụ `SKU`–`STOCK_ITEM`, `ORDERS`–`PAYMENT`) chỉ là quan hệ logic: lưu ID hoặc mã, **không có foreign key** (ADR-0001).
- Idempotency key không nằm trong bảng `orders` mà ở bảng hạ tầng `platform.idempotency_keys` (`scope`, `key`, `request_hash`, `response`, `created_at`, xóa sau ⚙24 giờ), dùng chung cho mọi endpoint cần idempotent. Use case ghi nhận key qua port `shared.application.IdempotencyStore`, trong cùng transaction với việc nghiệp vụ (ADR-0014).
- ERD dùng tên **khái niệm** (số ít). Tên bảng thật là **số nhiều, nằm trong schema của module** (`ordering.orders`, `inventory.stock_items`), theo [coding-conventions mục 4](../engineering/coding-conventions.md#4-database-postgresql).
- Tiền lưu `bigint` theo đồng (VND không có số lẻ), trong code bọc bằng value object `Money`. **Không dùng `double`**.
- `ORDER_LINE` và địa chỉ giao hàng là **snapshot**: giá hay tên sản phẩm đổi sau này thì đơn cũ không bị đổi theo.
- `POINT_LEDGER` và `STOCK_MOVEMENT` chỉ được ghi thêm, không sửa (append-only). Số dư = tổng các dòng, tức là luôn kiểm toán được.

## 7. Các luồng quan trọng

### 7.1. Đặt hàng và giữ hàng (NFR-01): [ADR-0004](../adr/0004-order-payment-consistency.md)

```mermaid
sequenceDiagram
    autonumber
    participant FE as Storefront
    participant O as ordering
    participant P as pricing
    participant L as loyalty
    participant I as inventory
    participant DB as PostgreSQL
    participant PAY as payment
    FE->>O: POST /orders (Idempotency-Key)
    O->>DB: đã có đơn với key này? → trả lại đơn cũ (hoặc 422 nếu nội dung request khác)
    Note over O,DB: ── BEGIN TRANSACTION ──
    O->>P: quote(cart, voucher, points) + reserveVoucher()
    O->>L: hold(points)
    O->>I: reserve(lines, ttl=15m)
    I->>DB: UPDATE stock_item SET reserved = reserved + q<br/>WHERE sku_id = ? AND on_hand - reserved >= q
    alt 0 dòng bị cập nhật (hoặc hết lượt voucher, không đủ điểm)
        Note over O,DB: ROLLBACK toàn bộ
        O-->>FE: 409 Problem Details (code = OUT_OF_STOCK…)
    else đủ hàng
        I->>DB: INSERT stock_reservation(expires_at)
        O->>DB: INSERT orders(PENDING_PAYMENT) + event OrderPlaced
        Note over O,DB: ── COMMIT ──
        O-->>FE: 201 {orderCode, status}
    end
    FE->>O: POST /orders/{code}/payments
    O->>PAY: initiate(orderRef, amount, returnUrl)  ← ngoài transaction
    PAY-->>O: paymentUrl
    O-->>FE: 200 {paymentUrl}
```

- Chống bán vượt bằng **một câu UPDATE có điều kiện**. Database tự đảm bảo tính nguyên tử, không cần khóa ở tầng ứng dụng. Nhiều SKU thì xử lý theo thứ tự `sku_id` tăng dần để tránh deadlock.
- Giữ hàng và tạo đơn nằm trong **cùng một transaction** (cùng database, vì là monolith). Đây là một lợi thế lớn so với microservices (ADR-0001).
- Gọi cổng thanh toán là **bước riêng, ngoài transaction** (coding-conventions 2.5). Cổng chậm hay lỗi cũng không giữ khóa DB, và khách thử lại được mà không phải tạo đơn mới (BR-24).
- Job `ExpireOrdersJob` (module `ordering`, profile `worker`) mỗi phút lấy các đơn `PENDING_PAYMENT` quá hạn bằng `FOR UPDATE SKIP LOCKED`. Trong **một** transaction: `order.expire()` + `inventory.release()` + `pricing.releaseVoucher()` + `loyalty.release()`.

### 7.2. Webhook thanh toán idempotent (NFR-02)

```mermaid
sequenceDiagram
    participant GW as Cổng thanh toán
    participant PAY as payment
    participant DB as PostgreSQL
    participant O as ordering
    GW->>PAY: POST /webhooks/payments/{provider} (có chữ ký)
    PAY->>PAY: xác thực chữ ký, sai → 401
    PAY->>DB: INSERT webhook_inbox(provider, event_id)<br/>ON CONFLICT DO NOTHING
    alt đã xử lý rồi
        PAY-->>GW: 200 (không làm gì thêm)
    else lần đầu
        PAY->>DB: cập nhật payment SUCCEEDED + event PaymentSucceeded
        PAY-->>GW: 200
        Note over O: listener của ordering (sau commit, idempotent), 1 transaction:<br/>kiểm tra amount = order.total → order.markPaid() + inventory.commit(orderRef)
    end
```

- **Luôn đối chiếu số tiền**: event `PaymentSucceeded` mang `amount`; `ordering` so với `order.total`. Lệch thì **không** chuyển `PAID`: đơn giữ nguyên trạng thái, bật cờ `needs_review` (hiện trên trang admin) và log `ERROR` có cảnh báo. Phòng trường hợp request bị sửa giữa đường hoặc cổng thanh toán lỗi.
- Không tin trang "return URL" của cổng (trình duyệt quay về sau khi trả tiền): trang đó chỉ hiển thị trạng thái đang có. **Chỉ webhook đã xác thực chữ ký hoặc job đối soát** mới được đổi trạng thái thanh toán.

Thêm **job đối soát** chạy mỗi 5 phút: hỏi cổng trạng thái các payment `PENDING` quá 10 phút, phòng trường hợp webhook bị mất.

### 7.3. State machine của đơn hàng

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: đặt hàng (online)
    [*] --> CONFIRMED: đặt hàng (COD)
    PENDING_PAYMENT --> PAID: PaymentSucceeded
    PENDING_PAYMENT --> EXPIRED: hết 15 phút
    PENDING_PAYMENT --> CANCELLED: khách hủy
    EXPIRED --> PAID: webhook trễ và còn hàng
    EXPIRED --> REFUND_PENDING: webhook trễ và hết hàng
    PAID --> CONFIRMED: tự động
    PAID --> REFUND_PENDING: khách/admin hủy
    CONFIRMED --> PACKING
    CONFIRMED --> CANCELLED: hủy (COD, chưa trả tiền)
    CONFIRMED --> REFUND_PENDING: hủy (đã trả trước)
    PACKING --> CANCELLED: admin hủy (COD)
    PACKING --> REFUND_PENDING: admin hủy (đã trả trước)
    PACKING --> SHIPPED: nhập mã vận đơn
    SHIPPED --> DELIVERED
    SHIPPED --> DELIVERY_FAILED: giao thất bại
    DELIVERY_FAILED --> RETURNED: shop nhận lại hàng → nhập lại kho
    DELIVERED --> RETURN_REQUESTED: ≤ 30 ngày (P2)
    REFUND_PENDING --> REFUNDED: admin xác nhận đã hoàn tiền
    DELIVERED --> [*]
```

Luật tương ứng trong PRD: BR-17, BR-21 → BR-24, BR-30 → BR-32. Nhánh `EXPIRED → PAID` (webhook trễ): `ordering` gọi `inventory.reserveAndCommit()`; giữ nguyên giảm giá voucher (BR-17) và điểm đã trừ; không giữ lại được hàng thì `REFUND_PENDING`. Mỗi đơn có cờ `prepaid` để biết khi hủy thì đi `CANCELLED` (COD) hay `REFUND_PENDING` (đã trả trước).

Chuyển trạng thái chỉ được làm qua method của aggregate `Order` (ví dụ `order.markPaid(...)`), không bao giờ gán `status` trực tiếp. Mọi chuyển trạng thái được ghi vào `order_status_history`. Có unit test cho **mọi** cặp (trạng thái, sự kiện), kể cả các cặp không hợp lệ.

### 7.4. Drop và phòng chờ (NFR-04): [ADR-0005](../adr/0005-flash-sale-waiting-room.md)

```mermaid
sequenceDiagram
    participant FE
    participant D as drop (API)
    participant R as Redis
    participant O as ordering
    FE->>D: POST /drops/{id}/queue
    D->>R: ZADD queue:{id} NX <timestamp> <userId>
    D-->>FE: vị trí (ZRANK)
    loop mỗi 3–5 giây
      FE->>D: GET /drops/{id}/queue/me
      D->>R: ZRANK + kiểm tra pass
      D-->>FE: vị trí / đã được vào (pass) / hết hàng
    end
    Note over D,R: Job cấp lượt: mỗi giây cho N người đầu hàng<br/>một pass (có TTL 10 phút), N = tồn kho còn lại − số pass đang có
    FE->>O: POST /orders (kèm pass)
    O->>D: consumePass(userId, dropId)
    D->>R: kiểm tra và xóa pass (Lua, nguyên tử)
    O->>O: luồng 7.1 như bình thường
    opt luồng 7.1 rollback vì lỗi không phải hết hàng
      O->>D: restorePass(userId, dropId)  ← bù trừ, vì Redis không nằm trong transaction của DB
    end
```

Ý chính: Redis **lọc bớt** 99% lượng truy cập trước khi tới PostgreSQL. Database chỉ nhận khoảng số request bằng số hàng còn lại. Luật đúng dữ liệu cuối cùng vẫn là câu UPDATE ở 7.1.

### 7.5. Read model cho danh sách và tìm kiếm

- `search` dựng bảng `product_search_view`, mỗi dòng là một **phối màu**, gồm: tên, đường dẫn danh mục, giới tính, môn thể thao, nhóm màu, giá hiện tại, `sizes_in_stock text[]`, điểm bán chạy, `tsvector` đã bỏ dấu.
- Lọc size dùng `sizes_in_stock && ARRAY['41','42']` (GIN index). Đếm số lượng theo từng nhóm lọc (facet) bằng truy vấn `GROUP BY` trên cùng tập kết quả.
- Gợi ý khi gõ dùng `pg_trgm` + `unaccent`. Khi PostgreSQL không còn đáp ứng NFR-03 thì chuyển sang OpenSearch (ADR sẽ viết lúc đó; API giữ nguyên).
- Read model được cập nhật bằng event, nên **có độ trễ (eventual consistency)** vài giây. Trang chi tiết luôn đọc tồn kho thật.

## 8. Thiết kế API

- REST, JSON, prefix `/api/v1`. Hợp đồng **sinh từ code** (springdoc) vào `contracts/openapi.json`; CI kiểm tra file khớp với code và chặn breaking change; FE sinh client TypeScript từ đó (ADR-0006). Quy ước chi tiết: [coding-conventions mục 3](../engineering/coding-conventions.md#3-api-rest).
- Lỗi theo **RFC 9457 Problem Details**, có `type` riêng cho từng lỗi nghiệp vụ (`/problems/out-of-stock`, `/problems/voucher-expired`).
- Phân trang trang danh sách bằng `page/size` (cần nhảy tới trang N); lịch sử đơn và admin dùng cursor.
- `Idempotency-Key` bắt buộc cho `POST /orders`, `POST /orders/{code}/payments` và nhập, điều chỉnh tồn (`POST /admin/stock/{skuCode}/movements`, INV-07). Key được lưu kèm **hash nội dung request** và phạm vi (user hoặc phiên khách): cùng key + cùng nội dung → trả lại đúng response cũ; cùng key + nội dung khác → `422 IDEMPOTENCY_KEY_REUSED` (cách Stripe làm).
- Optimistic locking (`version` trong ETag / `If-Match`) cho thao tác sửa ở admin.

| Nhóm | Endpoint chính |
|---|---|
| Catalog | `GET /categories/tree` · `GET /products?category=&size=&color=&priceMin=&priceMax=&sort=&page=` · `GET /products/{slug}` · `GET /variants/{code}` · `GET /search/suggest?q=` |
| Inventory | `GET /variants/{code}/availability` |
| Cart | `GET /cart` · `POST /cart/items` · `PATCH /cart/items/{id}` · `DELETE /cart/items/{id}` · `POST /cart/merge` |
| Checkout | `POST /checkout/quote` · `POST /orders` · `GET /orders/{code}` (chủ đơn) · `POST /orders/lookup` (khách vãng lai: `{code, email}` trong body, **không** để email trên URL) · `POST /orders/{code}/cancel` |
| Payment | `POST /orders/{code}/payments` (bắt đầu thanh toán, trả về `paymentUrl`) · `POST /webhooks/payments/{provider}` |
| Identity | `POST /auth/register` · `POST /auth/login` · `POST /auth/refresh` · `POST /auth/logout` · `GET /auth/oauth2/google` · `POST /auth/password/forgot` · `POST /auth/password/reset` · `POST /auth/email/verify` · `GET /me` · `DELETE /me` · `/me/addresses` · `/me/orders` · `/me/wishlist` · `/me/loyalty` |
| Khác | `GET /geo/provinces` · `GET /geo/provinces/{code}/wards` · `GET /content/home` · `GET /content/pages/{slug}` · `POST /analytics/events` · `GET /health` (actuator, chỉ mạng nội bộ) |
| Drop | `POST /drops/{id}/queue` · `GET /drops/{id}/queue/me` |
| Admin | `/admin/products…` · `/admin/stock/{sku}/adjustments` · `/admin/orders…` · `/admin/vouchers…` · `/admin/reports/sales` |

## 9. Các mối quan tâm xuyên suốt

| Chủ đề | Cách làm |
|---|---|
| **Xác thực** | [ADR-0007](../adr/0007-auth-session-and-domains.md): FE proxy `/api` về BE nên trình duyệt chỉ thấy một origin. Access token (JWT, 15 phút) và refresh token (xoay vòng, lưu hash) đều nằm trong cookie `HttpOnly; Secure; SameSite=Lax`; CSRF dùng double-submit token. Refresh token đã dùng mà bị dùng lại thì thu hồi cả chuỗi. Có đăng nhập Google OAuth2. **Trước M3** (chưa có `identity`): API admin dùng HTTP Basic với một tài khoản lấy từ cấu hình, chỉ bật ở profile `local`; quyền đã viết sẵn bằng `@PreAuthorize`, nên M3 chỉ thay cách xác thực. |
| **Phân quyền** | Vai trò `CUSTOMER`, `STAFF`, `ADMIN`; dùng `@PreAuthorize` ở tầng use case. Kiểm tra quyền sở hữu tài nguyên (đơn của ai) để tránh lỗi IDOR. |
| **Bảo mật khác** | Mật khẩu băm bằng Argon2id qua `DelegatingPasswordEncoder` (sau này đổi thuật toán được mà không bắt người dùng đặt lại mật khẩu); giới hạn tần suất đăng nhập (Redis token bucket); validate đầu vào (Bean Validation); CORS hẹp; header bảo mật; quét dependency (Dependabot + OWASP dependency-check); secret lấy từ biến môi trường, không commit. |
| **Cache** | 3 tầng, đều có cách làm mới rõ ràng:<br/>① **FE (Next.js):** trang danh sách và chi tiết render tĩnh rồi làm mới định kỳ (ISR, `revalidate` ⚙60 giây) + làm mới theo tag khi BE báo `ProductPublished`/`PriceChanged` (gọi endpoint revalidate có bảo vệ bằng secret). Tốt cho LCP (NFR-07).<br/>② **BE:** cache-aside trong Redis cho chi tiết sản phẩm và cây danh mục, TTL 10 phút + xóa theo event.<br/>③ **CDN** cho ảnh.<br/>**Không cache tồn kho** ở bất kỳ tầng nào: tình trạng size được FE lấy riêng phía client (`GET /variants/{code}/availability`). |
| **Nhất quán** | Trong một module: transaction ACID. Giữa các module: event được lưu cùng transaction (outbox) và giao **ít nhất một lần** (at-least-once), nên listener phải idempotent. |
| **Đồng thời** | Giữ hàng: UPDATE có điều kiện. Admin sửa sản phẩm: optimistic lock bằng `@Version`. Job: `SKIP LOCKED`. |
| **Migration** | Flyway, chỉ tiến (forward-only), đổi schema theo kiểu expand/contract để deploy không downtime. |
| **Quan sát** | Log JSON có `traceId`; metrics RED cho từng endpoint + metrics nghiệp vụ (`orders_placed_total`, `reservation_conflicts_total`, `payment_webhook_duplicates_total`); tracing bằng OTel; SLO cho luồng đặt hàng. |
| **Cấu hình** | 12-factor: profile `local`/`test`/`staging`/`prod`; dùng `docker compose` ở máy local. Các giá trị đánh dấu ⚙ trong PRD phụ lục E lưu trong bảng `setting` (admin sửa được) hoặc biến môi trường, không hard-code. |
| **Thời gian** | Lưu `timestamptz` (UTC), hiển thị theo giờ `Asia/Ho_Chi_Minh` (BR-62). Code nghiệp vụ nhận `Clock` qua injection để test được TTL và hết hạn. |
| **Thanh toán** | Interface `PaymentGateway` với 2 bản cài đặt: `FakeGateway` (M3) và `VnPayGateway` (M6). Chọn theo cấu hình (Q2). |
| **Kiểm thử** | Domain: unit test thuần (nhanh, nhiều). Use case + repository: Testcontainers với PostgreSQL và Redis thật. Kiến trúc: `ApplicationModules.verify()`. Concurrency: test nhiều luồng cho NFR-01. Hợp đồng API: kiểm tra OpenAPI. Tải: k6. E2E: Playwright cho 3 luồng (tìm → mua → xem đơn). |

## 10. Triển khai

```
local:   docker compose (postgres, redis, mailpit, grafana stack) + ./mvnw spring-boot:run + pnpm dev
CI:      PR → build, test (Testcontainers), modulith verify, lint FE, build image
CD:      main → push image GHCR → SSH deploy VPS (compose pull && up -d) → smoke test
FE:      Vercel (preview cho mỗi PR)
```
Rollback: giữ image tag của 3 bản gần nhất. Migration luôn tương thích ngược ít nhất một phiên bản.

**Ngân sách tài nguyên (≤ 10 USD/tháng):**
- VPS 4 GB RAM (khoảng 5 USD) chạy: API + worker (JVM, giới hạn heap 512 MB mỗi tiến trình), PostgreSQL, Redis, Nginx.
- **Quan sát đẩy lên Grafana Cloud bản miễn phí** (metrics, log, trace), không tự host trên VPS. Cả bộ Prometheus + Loki + Tempo + Grafana tốn khoảng 1,5 GB RAM, quá nặng cho VPS nhỏ. Ở local vẫn chạy bộ đó bằng compose để học.
- Domain ~10 USD/năm (cần cho ADR-0007). Ảnh dùng Cloudflare R2 (miễn phí 10 GB).
- FE trên Vercel gói Hobby (miễn phí, dùng cho dự án phi thương mại như portfolio).

**Nginx trên VPS:**
- Kết thúc TLS cho `api.<domain>`; chỉ mở cổng 80/443, còn PostgreSQL, Redis, API không lộ ra ngoài (chỉ nằm trong mạng nội bộ của Docker).
- Chứng chỉ Let's Encrypt lấy bằng **Certbot** (container riêng, xác thực HTTP-01 qua `/.well-known/acme-challenge/`). Job gia hạn chạy 2 lần/ngày và `nginx -s reload` sau khi gia hạn. Nginx không tự xin chứng chỉ như Caddy nên **phải cài bước này**, và có cảnh báo khi chứng chỉ còn dưới 14 ngày.
- Lớp chặn ngoài cùng: `limit_req` theo IP (chống spam thô); giới hạn kích thước body (`client_max_body_size 6m`, đủ cho ảnh ≤ 5 MB theo BR-63); timeout. Rate limit theo nghiệp vụ (đăng nhập, phòng chờ) vẫn nằm ở backend + Redis.
- Header bảo mật: HSTS, `X-Content-Type-Options`, `Referrer-Policy`; ẩn phiên bản (`server_tokens off`).
- Chuyển tiếp `X-Forwarded-For`/`X-Forwarded-Proto`/`X-Request-Id`; Spring đặt `server.forward-headers-strategy=native` để biết IP thật của khách (cần cho rate limit và log).
- Cấu hình nằm ở `infra/nginx/`, kiểm tra cú pháp bằng `nginx -t` trong CI trước khi deploy.
- Request đi qua Vercel thì địa chỉ kết nối là IP của Vercel. Nginx **chỉ tin** `X-Forwarded-For` khi request có header bí mật `X-Edge-Secret` do `proxy.ts` của FE gắn vào (ADR-0007); thiếu header thì dùng IP kết nối. Nhờ vậy rate limit theo IP không bị giả mạo.

**Sao lưu và khôi phục (NFR-12):**
- `pg_dump` mỗi ngày lúc 03:00 → R2, giữ 7 bản ngày + 4 bản tuần. Dump được mã hóa trước khi upload.
- **Mỗi tháng thử khôi phục** vào một DB tạm, chạy truy vấn đối soát. Backup chưa từng khôi phục thử thì không tính là có backup.
- Redis chỉ chứa dữ liệu có thể dựng lại (cache, phòng chờ), nên không cần backup.

## 11. Cấu trúc repository (monorepo)

Chi tiết đầy đủ (cây thư mục, mẫu module, bảng "đặt file ở đâu"): [../engineering/repo-structure.md](../engineering/repo-structure.md). Quy ước code: [../engineering/coding-conventions.md](../engineering/coding-conventions.md). Lý do chọn: [ADR-0006](../adr/0006-monorepo-and-tooling.md).

```
fashion-shop/
├── backend/      Spring Boot, package theo module: com.fashionshop.{catalog, inventory, …, shared}
├── frontend/     Next.js: src/app (routing), src/features/<module> (khớp module BE)
├── contracts/    openapi.json, hợp đồng duy nhất giữa BE và FE
├── infra/        compose, nginx, observability, k6, seed
├── ai/           (bản 2)
├── docs/         research, product, architecture, adr, engineering
└── .github/      workflows, template
```

## 12. Chỗ cắm AI (bản 2)

Thiết kế chừa sẵn chỗ để không phải đập lại:
- `search` đã có read model riêng, sau này chỉ cần **thêm** cột `embedding vector` (pgvector) và chế độ tìm lai (hybrid: từ khóa + vector).
- Event `ProductPublished` có thể kích hoạt job sinh embedding cho ảnh và mô tả.
- Trợ lý mua sắm là một module `assistant` gọi LLM với **tool calling** vào các API công khai `catalog`, `inventory`, `ordering`. LLM không bao giờ truy cập database trực tiếp, và chỉ được trả về sản phẩm có thật.
- Phần ML nặng (huấn luyện mô hình gợi ý) tách sang service Python `ai/`. Đây là ứng viên đầu tiên được tách khỏi monolith (ADR-0001, mục "Khi nào xem lại").

## 13. Điểm nhấn backend cho portfolio

Những thứ nên viết blog hoặc README riêng, kèm số liệu đo được:
1. **Không bán vượt dưới tải**: test 200 luồng tranh 1 SKU, kết quả 0 lần bán vượt; so sánh 3 cách (khóa bi quan, khóa lạc quan, UPDATE có điều kiện) với số đo thật.
2. **Thanh toán đúng một lần**: idempotency key + webhook inbox + job đối soát.
3. **Phòng chờ ngày drop**: k6 bắn 1.000 request/giây, dashboard Grafana cho thấy DB không bị quá tải.
4. **Modular monolith có kiểm chứng**: ranh giới module được CI kiểm tra, sơ đồ module sinh tự động.
5. **Quan sát được**: trace một đơn hàng đi xuyên các module.
