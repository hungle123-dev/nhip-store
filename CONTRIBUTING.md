# Cách làm một story

Bản tóm tắt của [quy ước code](docs/engineering/coding-conventions.md). Khi hai chỗ khác nhau, quy ước code đúng.

1. **Chọn story** trong [PRD](docs/product/prd.md) (US-xx) và đọc các luật BR-xx liên quan.
2. **Tạo nhánh** từ `main`: `<type>/<ID>-<mô-tả>`, ví dụ `feat/US-11-cart-merge`. Nhánh sống tối đa 3 ngày.
3. **Viết test trước cho luật nghiệp vụ**, đặt tên theo ID: `BR21_codSkipsPendingPayment`.
4. **Code** trong đúng module, theo ba vòng `com.fashionshop.<module>.{domain,application,infrastructure}`
   (ADR-0011, mẫu ở `docs/engineering/repo-structure.md` mục 3).
   Gọi module khác qua `<Module>Api` hoặc nghe event của nó, không import package con của module khác.
5. **Đổi API?** Chạy `task contracts`, commit `contracts/openapi.json` và client sinh ra cùng PR.
   Đổi tên hay xóa field là breaking change: cần nhãn `breaking-api` và sửa frontend trong cùng PR.
6. **Đổi database?** Thêm file Flyway mới `V<yyyyMMddHHmm>__<mô_tả>.sql`. Không sửa migration đã chạy.
7. **Kiểm tra**: `task check` phải xanh.
8. **Commit** theo Conventional Commits, scope là tên module: `feat(ordering): add COD order flow`.
   Hook `commit-msg` kiểm tra định dạng.
9. **Mở PR**, điền template, tự đọc lại diff. Squash merge; tiêu đề PR thành commit trên `main`.

## Công cụ kiểm luật

| Luật                                   | Công cụ                                 | Chạy ở                 |
| -------------------------------------- | --------------------------------------- | ---------------------- |
| Ranh giới module, không vòng phụ thuộc  | Spring Modulith `verify`                | `ModularityTest`, CI   |
| Lớp domain sạch, transaction ở use case | ArchUnit                                | `ArchitectureTest`, CI |
| Format                                 | Spotless (palantir) / Prettier          | pre-commit, CI         |
| Độ phức tạp, đặt tên                   | Checkstyle / ESLint                     | build, CI              |
| Hợp đồng API cập nhật                  | `ApiContractIT` + oasdiff               | build, CI              |
| Định dạng commit                       | `scripts/check-commit-msg.sh`           | commit-msg, tiêu đề PR |
| Secret                                 | gitleaks                                | pre-commit (nếu có), CI |
