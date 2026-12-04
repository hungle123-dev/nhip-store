# NHỊP: cửa hàng đồ thể thao

Dự án portfolio: một website thương mại điện tử đầy đủ, **backend là trọng tâm**. Kiến trúc modular monolith
(Spring Modulith), chống bán vượt tồn kho, outbox event, idempotency, webhook thanh toán an toàn, waiting room
cho đợt mở bán giới hạn. Frontend Next.js cho storefront và trang quản trị.

> Thương hiệu NHỊP là hư cấu. Dự án lấy cảm hứng về trải nghiệm mua sắm từ các website thể thao lớn,
> không dùng tên, logo, hình ảnh hay nội dung của bất kỳ thương hiệu thật nào.

| Phần     | Công nghệ                                                                                   |
| -------- | ------------------------------------------------------------------------------------------- |
| Backend  | Java 25, Spring Boot 4.2, Spring Modulith 2.2, JPA + JdbcClient, Flyway, PostgreSQL 18, Redis 8 |
| Frontend | Next.js 16, React 19, Tailwind 4, client TypeScript sinh từ OpenAPI                          |
| Chất lượng | Testcontainers, ArchUnit, Modulith verify, Spotless, Checkstyle, ESLint, Prettier, Vitest   |
| Hạ tầng  | Docker Compose, Nginx, GitHub Actions                                                       |

## Chạy trong 5 phút

Cần: JDK 25+, Node 22 + pnpm 10, Docker, [Task](https://taskfile.dev) và [lefthook](https://lefthook.dev).

```bash
winget install Task.Task evilmartians.lefthook   # macOS: brew install go-task lefthook
task setup        # cài thư viện frontend + git hook
task dev          # PostgreSQL + Redis, API ở :8080, storefront ở http://localhost:3000
```

Trang chủ hiện "Đã kết nối fashion-shop (v1)" nghĩa là cả chuỗi storefront → proxy `/api` → API → cơ sở dữ liệu
đã chạy. Tài liệu API: `http://localhost:8080/v3/api-docs`.

Không cài Task? Chạy tay:

```bash
docker compose -f infra/compose/docker-compose.yml up -d --wait
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local   # Windows: mvnw.cmd
cd frontend && pnpm install && pnpm dev
```

PostgreSQL của dự án dùng cổng **15432** để không đụng PostgreSQL cài sẵn trên máy. Nếu cổng 8080 đã bị chiếm,
chạy API với `PORT=8090` và frontend với `API_ORIGIN=http://localhost:8090`. Các biến môi trường có trong
[.env.example](.env.example).

## Lệnh thường dùng

| Lệnh             | Việc                                                                 |
| ---------------- | -------------------------------------------------------------------- |
| `task check`     | Mọi thứ CI kiểm, chạy ở máy (Definition of Done)                     |
| `task test`      | Test backend (cần Docker) và frontend                                 |
| `task format`    | Format Java và TypeScript                                            |
| `task contracts` | Sinh lại `contracts/openapi.json` từ code và client TypeScript từ nó  |
| `task db:reset`  | Xóa dữ liệu local, dựng lại database sạch                            |

## Cấu trúc

```
backend/     Spring Boot, mỗi module nghiệp vụ một package (com.fashionshop.<module>)
frontend/    Next.js storefront + admin
contracts/   openapi.json: hợp đồng API, điểm nối duy nhất giữa BE và FE
infra/       Docker Compose local; Nginx, observability, k6 thêm theo milestone
docs/        PRD, kiến trúc, ADR, quy ước code
```

## Tài liệu

Bắt đầu từ [docs/README.md](docs/README.md): [PRD](docs/product/prd.md) ·
[Kiến trúc](docs/architecture/architecture.md) · [ADR](docs/adr/) ·
[Cấu trúc repo](docs/engineering/repo-structure.md) · [Quy ước code](docs/engineering/coding-conventions.md) ·
[Cách đóng góp](CONTRIBUTING.md)

## Tiến độ

- [x] M0: repo, tooling, CI, khung chạy end-to-end
- [x] M1: tài liệu sản phẩm và kiến trúc
- [ ] M2: catalog, inventory
- [ ] M3: tài khoản, giỏ hàng, checkout, thanh toán giả lập + COD
- [ ] M4–M9: xem [PRD, mục milestone](docs/product/prd.md)
