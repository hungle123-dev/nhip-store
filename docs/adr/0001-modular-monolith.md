# ADR-0001: Modular monolith (Spring Modulith) thay vì microservices

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** NFR-01, NFR-02, NFR-09; mốc M0

## Bối cảnh
- Chỉ có 1 người phát triển, vừa làm vừa học. Ngân sách hạ tầng ≤ 10 USD/tháng.
- Nghiệp vụ có khoảng 11 vùng (catalog, inventory, ordering, payment…). Ranh giới giữa chúng còn có thể đổi trong lúc làm.
- Yêu cầu quan trọng nhất là **đúng dữ liệu**: giữ hàng và tạo đơn phải nhất quán (NFR-01, NFR-02).
- Mục tiêu portfolio là cho thấy mình hiểu kiến trúc phân tán, nhưng **không** phải trả giá vận hành phân tán khi chưa cần.
- adidas dùng micro-frontends và nhiều service, nhưng đó là quy mô hàng nghìn kỹ sư.

## Các lựa chọn đã cân nhắc
1. **Monolith phân tầng (controller → service → repository) không chia module:** nhanh lúc đầu. Nhưng không có ranh giới, dễ thành "big ball of mud", và sau này khó tách service.
2. **Microservices ngay từ đầu (mỗi context một service, mỗi service một DB):** "trông xịn". Nhưng giữ hàng + tạo đơn thành bài toán transaction phân tán (phải dùng saga), phải vận hành 6–10 service với ngân sách 10 USD, debug khó. Toàn bộ chi phí phải trả ngay khi chưa có lợi ích nào.
3. **Modular monolith với Spring Modulith:** một artifact, một DB. Module tách theo package; mọi package con là nội bộ (bố cục bên trong: [ADR-0011](0011-three-ring-module-layout.md)). Ranh giới được **kiểm tra tự động** (`ApplicationModules.verify()`). Giao tiếp giữa module bằng event có lưu bền (outbox sẵn có).
4. **Modular monolith với mỗi module là một Maven module:** ranh giới cứng hơn. Nhưng build phức tạp, đổi ranh giới tốn công, chưa cần.

## Quyết định
Chọn **(3)**. Quy tắc cụ thể:
- Mỗi bounded context là một package cấp 1 dưới `com.<org>.fashionshop`. Chỉ package gốc (và `@NamedInterface`) là public; mọi package con là nội bộ, Spring Modulith kiểm tra.
- Mỗi module sở hữu bảng riêng (đặt prefix theo module hoặc dùng schema riêng). Không JOIN chéo module trong code.
- Gọi đồng bộ giữa module chỉ khi cần câu trả lời ngay trong request. Còn lại dùng event (`@ApplicationModuleListener`).
- CI fail nếu `verify()` fail.

## Hệ quả
- (+) Giữ hàng và tạo đơn nằm trong một transaction ACID, đơn giản và chắc chắn.
- (+) Một lần deploy, chi phí thấp, debug dễ.
- (+) Có đường tách service rõ: module nào đã giao tiếp bằng event thì chỉ cần đẩy event ra broker.
- (−) Không scale riêng được từng module, chỉ scale theo profile `api`/`worker`.
- (−) Kỷ luật ranh giới dựa vào công cụ kiểm tra, không phải ranh giới vật lý.
- **Khi nào nên xem lại:** (a) một module cần ngôn ngữ hoặc runtime khác (service AI bằng Python, có thể ngay ở bản 2); (b) một module cần scale khác hẳn phần còn lại, có số đo chứng minh; (c) có nhiều hơn 1 team.
