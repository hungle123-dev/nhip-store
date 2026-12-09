# CLAUDE.md

NHỊP: shop thời trang và thể thao, làm portfolio. Backend chiếm khoảng 70% công sức, frontend 30%. Tài liệu viết tiếng Việt; code, comment, commit và PR viết tiếng Anh.

Đây là bản tóm tắt để làm việc. Khi file này khác `docs/`, `docs/` đúng. Đọc thêm:
- [docs/README.md](docs/README.md): danh sách tài liệu và ADR
- [docs/engineering/coding-conventions.md](docs/engineering/coding-conventions.md): quy ước code, mục 10 là Definition of Done
- [docs/engineering/repo-structure.md](docs/engineering/repo-structure.md): mẫu module, đặt file mới ở đâu
- [docs/product/srs.md](docs/product/srs.md) và [srs-learning.md](docs/product/srs-learning.md): việc phải làm, kèm thẻ học cho từng ID

Quy ước đặt tên (DTO, port, adapter, exception, listener) ở coding-conventions mục 2.2; một module mẫu ở repo-structure mục 3.

## Cách làm việc với người dùng

- **Làm từng slice nhỏ để người dùng review.** Mỗi slice là một PR, tầm ≤ 400 dòng, gồm vài ID của SRS. Lớn hơn thì tách (slice 2b đã được tách thành 2b-1 → 2b-4).
- **Lên plan trước khi code.** Khi bắt đầu slice mới, trình bày plan và chờ người dùng đồng ý rồi mới sửa file.
- **Đi theo bài học.** Trước mỗi slice, đọc các mục ghi ở dòng **Bài** trong thẻ học của từng ID. Bài học nằm ở `D:\LearningSE\Lessons\gd<N>-…\<NN>-….md`; "G8.03 §11" nghĩa là `gd8-bao-mat/03-authorization.md` mục 11. Khi báo cáo, có mục **"Áp dụng bài học"**, và nói rõ chỗ nào làm khác bài kèm lý do.
- **Câu hỏi mở trong SRS (Q-S…) là việc người dùng chốt.** Không tự quyết; hỏi kèm đề xuất.
- **Commit, push, merge chỉ khi người dùng bảo.**
- **Không có dòng ghi công AI**: không `Co-Authored-By: Claude`, không "Generated with Claude Code", trong commit và PR.
- Trả lời người dùng bằng tiếng Việt.

## Lệnh

| Việc | Lệnh |
|---|---|
| Hạ tầng local (PostgreSQL, Redis) | `task infra:up` |
| Chạy API, profile `local` | `task dev:be` |
| Format | `task format` (Java: `cd backend && ./mvnw spotless:apply`) |
| Một vài test | `cd backend && ./mvnw test -Dtest=ClassA,ClassB -Dsurefire.failIfNoSpecifiedTests=false` |
| Toàn bộ backend, kể cả test tích hợp | `cd backend && ./mvnw -B verify` (cần Docker cho Testcontainers) |
| Kiểm SRS | `sh scripts/srs-check.sh` |
| Mọi thứ CI kiểm | `task check` |
| Đổi API | `task contracts`, commit `contracts/openapi.json` cùng PR |

Shell của Claude có thể không có lệnh `task` trên PATH. Khi đó chạy thẳng các lệnh ở `Taskfile.yml` (`mvnw.cmd` trên Windows), và nói rõ phần nào không chạy được.

## Kiến trúc backend

Java 25, Spring Boot 4, Spring Modulith, Hibernate 7, Flyway, PostgreSQL 18. Mỗi module có ba vòng, phụ thuộc chỉ hướng vào trong (ADR-0009, 0010, 0011):

```
com.fashionshop.<module>/
  domain/{model,valueobject,exception}       Java thuần: chỉ JDK, JSpecify, shared.domain
  application/{dto,port/driving,port/driven,service}
  infrastructure/{web,persistence,config}
```

- **Domain không biết Spring, JPA hay HTTP.** Không setter; thay đổi đi qua method nghiệp vụ của root. Thời gian đến từ tham số `Instant`, không gọi `Instant.now()`.
- **Class JPA (`*JpaEntity`), Spring Data và mapper nằm trong `infrastructure/persistence`**, package-private. Chỉ mapper gọi `restore(...)` của domain.
- **Web chỉ thấy `application.dto` và `application.port.driving`.** Không import domain. Enum và định dạng của API khai báo riêng (`ApiGender`…).
- **`@Transactional` và `@PreAuthorize` chỉ ở `application/service`.** Use case trả view chỉ đọc, không trả aggregate.
- **Phân quyền:** use case khai báo `@PreAuthorize(Permissions.X)`, không ghi tên vai trò. Bảng vai trò → quyền ở `shared.security.Permissions`. Thêm use case thì thêm một dòng vào `CatalogAccessMatrixTest`; ArchUnit và test ma trận sẽ đỏ nếu quên.
- Lỗi theo RFC 9457 qua một `GlobalExceptionHandler`: 400 định dạng, 404, 409 trùng giá trị duy nhất, 412/428 `If-Match`, 422 vi phạm luật nghiệp vụ.
- Sửa tài nguyên quản trị dùng optimistic locking: `ETag` = phiên bản, bắt buộc `If-Match`.
- `ArchitectureTest` và `ModularityTest` giữ các luật trên. Đừng nới luật để test xanh.

## Database

- Migration mới: `V<yyyyMMddHHmm>__<module>_<mô_tả>.sql`. Không sửa migration đã chạy.
- Thời gian là `TIMESTAMPTZ`, không đặt `DEFAULT now()`: thời gian đến từ `Clock` của ứng dụng. `SchemaConventionsIT` chặn cột `timestamp` thiếu múi giờ.
- Constraint duy nhất phải có tên (`ux_products_slug`), để dịch lỗi `23505` ra đúng mã 409.

## Test

- Tên test có ID luật khi có: `BR02_…`, `BR54_…`. Theo given / when / then.
- Test domain là JUnit thuần. Test service mock port qua `Ports` (test catalog). Test tích hợp dùng `@IntegrationTest`: một context và một container chung cho cả lần chạy.
- **Test controller (`@WebMvcTest`) mock use case, nên `@PreAuthorize` không chạy trong đó.** Phân quyền phải kiểm trên service thật (test ma trận) hoặc qua HTTP thật (`*ApiIT`).
- Sửa bug thì thêm test tái hiện bug đó. Khi có thể, phá thử code để chắc test đỏ đúng chỗ.

## Quy trình SRS cho mỗi slice

1. Đọc yêu cầu ⬜ của slice và phần **Bài** trong thẻ học; chốt câu hỏi mở; đổi trạng thái sang 🟡.
2. Mỗi ID có ít nhất một test, và cột **Kiểm chứng** ghi tên test.
3. Trước khi mở PR: đổi 🟡 thành ✅, cập nhật thẻ học (test thật, bẫy và câu "vì sao" rút ra khi làm), tăng phiên bản và ghi lịch sử ở cả hai file, rồi chạy `sh scripts/srs-check.sh`.

## Git và PR

- Nhánh: `<type>/<ID>-<mô-tả>`, ví dụ `fix/CAT-26-staff-read-only`. Ruleset chặn push thẳng lên `main`.
- Commit và tiêu đề PR theo Conventional Commits, kiểm bằng `scripts/check-commit-msg.sh`:
  - type: `feat|fix|refactor|perf|test|docs|build|ci|chore|revert|style`
  - scope **chỉ** được là: `catalog|inventory|pricing|loyalty|payment|identity|cart|drop|geo|content|ordering|search|notification|analytics|audit|shared|fe|infra|contracts|build|ci|docs|deps`. Không có `product`: tài liệu SRS của catalog dùng `docs(catalog)`.
  - phần tóm tắt ≤ ~72 ký tự.
- Merge kiểu squash; tiêu đề PR thành commit trên `main`. Thân PR theo `.github/PULL_REQUEST_TEMPLATE.md`, liệt kê các ID SRS. Ô "I read my own diff" là của người dùng.

## Bẫy trên máy này (Windows)

- Python ghi file ở chế độ text sẽ đổi xuống dòng thành CRLF. Dùng `open(..., newline='')`; repo dùng LF.
- PowerShell `Set-Content -Encoding utf8` thêm BOM, làm Spotless báo lỗi. Sửa file bằng tool Edit, không dùng PowerShell.
- Không dùng `git checkout -- <file>` để hoàn tác một thay đổi tạm: lệnh đó cũng xoá các sửa chưa commit khác trong file.
