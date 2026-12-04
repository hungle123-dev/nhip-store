# ADR-0006: Monorepo, hợp đồng API sinh từ code, và bộ công cụ giữ code đồng bộ

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** NFR-09; [repo-structure.md](../engineering/repo-structure.md), [coding-conventions.md](../engineering/coding-conventions.md); mốc M0

## Bối cảnh
- Có 2 codebase (Java backend, TypeScript frontend) và thêm `ai/` ở bản 2. Một người làm.
- Hai bên nói chuyện qua REST. Lỗi hay gặp nhất là BE đổi API còn FE không biết.
- Máy phát triển là Windows, CI chạy Linux. Công cụ phải chạy được trên cả hai.
- Muốn đồng bộ (format, đặt tên, ranh giới) mà không phải nhớ luật, tức là luật phải được **máy** kiểm.

## Các lựa chọn đã cân nhắc
**Tổ chức repo**
1. *Polyrepo (backend, frontend tách repo):* tách quyền rõ. Nhưng một tính năng phải mở 2 PR, hợp đồng API lệch nhau giữa 2 repo, người xem portfolio phải mở 2 nơi.
2. ***Monorepo, mỗi thư mục build độc lập, CI lọc theo đường dẫn:*** một PR chứa cả BE, FE và hợp đồng; lịch sử chung.
3. *Monorepo với Nx/Bazel:* mạnh nhưng quá nặng cho 2 ứng dụng.

**Hợp đồng API**
1. *Viết OpenAPI tay trước (design-first):* hợp đồng rõ ràng, nhưng phải giữ YAML tay khớp với code; một người làm thì dễ lệch.
2. ***Code-first:*** springdoc sinh spec từ controller; CI ghi ra `contracts/openapi.json` và **fail nếu file đã commit khác với file vừa sinh**; FE sinh client TypeScript từ file đó; `oasdiff` chặn breaking change.

**Chạy lệnh và git hook trên nhiều hệ điều hành**
- Make (khó dùng trên Windows) / npm scripts ở gốc (lẫn lộn với FE) / ***Taskfile (go-task)***: một binary, YAML, chạy được trên mọi hệ điều hành.
- Husky (cần Node ở gốc) / ***lefthook***: một binary, nhanh, chạy được trên mọi hệ điều hành.

## Quyết định
- **Monorepo** với cấu trúc như [repo-structure.md](../engineering/repo-structure.md). Workflow CI dùng `paths:` để chỉ chạy phần nào có thay đổi.
- **Hợp đồng API code-first**, file `contracts/openapi.json` được commit vào repo. Lệnh `task contracts` sinh lại spec và client FE (`openapi-typescript` + `openapi-fetch`).
- **Taskfile** cung cấp lệnh chung: `task dev`, `task test`, `task check` (format + lint + test toàn repo), `task contracts`, `task db:reset`.
- **lefthook**: pre-commit chạy Spotless, Prettier, ESLint trên file đã đổi + gitleaks; commit-msg chạy `scripts/check-commit-msg.sh` (shell thuần, không cần Node ở gốc; CI dùng chính script này cho tiêu đề PR).
- Bộ công cụ chất lượng theo [coding-conventions.md mục 9](../engineering/coding-conventions.md#9-ai-kiểm-luật-nào).
- Phiên bản toolchain: **Java 25 LTS** (Maven compile với `release 25`; JDK mới hơn trên máy vẫn build được), **Node 22 LTS** (hỗ trợ tới 04/2027; nâng lên 24 LTS ở M5), **pnpm 10**. Ghim trong `.mvn/wrapper`, `.nvmrc`, trường `packageManager`, `engines`.

## Hệ quả
- (+) Một PR thể hiện trọn một tính năng. Lệch API bị phát hiện ở CI chứ không phải lúc chạy thật.
- (+) Người xem portfolio clone một repo, chạy `task dev` là có cả hệ thống.
- (+) Luật được máy kiểm nên không phụ thuộc trí nhớ.
- (−) CI phức tạp hơn một chút (lọc theo đường dẫn, 2 toolchain).
- (−) Code-first nghĩa là thiết kế API nằm trong code. Bù lại: API lớn thì phác Request/Response trong PR trước khi cài đặt.
- (−) Phải cài thêm 2 binary (`task`, `lefthook`). README có hướng dẫn cài bằng `winget`/`brew`.
- **Khi nào nên xem lại:** có thêm ứng dụng client (mobile) hoặc team khác dùng API thì chuyển sang design-first; có ≥ 3 ứng dụng JS thì xét pnpm workspace hoặc Turborepo.
