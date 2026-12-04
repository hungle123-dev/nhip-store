# ADR-0009: Tầng `application` dùng annotation Spring; `domain` vẫn là Java thuần

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** ADR-0001, ADR-0004, coding-conventions 2.4–2.6, bài G4.03 (mục 7.2, 8.3, 14.1), G4.06 (mục 11.2)

## Bối cảnh
- Bài G4.03 mục 7.2 so hai cách lắp use case: (A) đặt `@Service`/`@Transactional` lên use case; (B) giữ `application` là Java thuần, lắp bằng `@Bean` ở tầng hạ tầng, mở transaction bằng `TransactionTemplate`. TicketHub chọn B vì domain/application của nó có từ M0 và dùng chung cho CLI. Bài nhấn mạnh: chọn cách nào cũng được, nhưng phải chọn có chủ đích và ghi vào ADR.
- Dự án này dùng **Spring Modulith** (ADR-0001). Listener của event (`@ApplicationModuleListener`, `@TransactionalEventListener`) và việc phát event qua `ApplicationEventPublisher` đều cần bean Spring, và theo mẫu module chúng nằm ở `application/listener`.
- Dự án chỉ có một "đầu vào" là REST (và job nền), không có CLI dùng lại use case.
- Bài G4.01 mục 6.3 và G4.03 mục 8.3 khuyên `DomainException` là `sealed` để trình biên dịch bắt lỗi quên ánh xạ. Khi không dùng Java module system, các lớp con được phép của một class `sealed` phải nằm **cùng package**, trong khi exception nghiệp vụ nằm rải ở nhiều module.

## Các lựa chọn đã cân nhắc
1. **(A) Annotation Spring trong `application`**: `@Service` + `@Transactional` trên use case, listener là bean. Ít code lắp ráp, đúng cách Spring Modulith được thiết kế để dùng. `application` phụ thuộc framework.
2. **(B) `application` thuần Java** như TicketHub: lắp bằng `@Bean`, transaction bằng decorator `TransactionTemplate`. `application` độc lập framework, nhưng listener của Modulith vẫn phải là bean, nên vẫn cần một lớp adapter cho mỗi listener; số file gần gấp đôi mà không có đầu vào thứ hai nào hưởng lợi.

## Quyết định
Chọn **(A)**, với ranh giới rõ ràng mà CI kiểm được:
- `internal/domain`: **không** import `org.springframework..` (ArchUnit). Chỉ được dùng `jakarta.persistence` vì aggregate là JPA entity (coding-conventions 2.4).
- `internal/application`: được dùng `@Service`/`@Component`, `@Transactional`, `@PreAuthorize`, listener của Modulith. **Một use case = một transaction** (G4.06 mục 11.2); `@Transactional` chỉ ở đây (ArchUnit).
- Use case và bean có proxy **không** khai báo `final`, và không gọi method `@Transactional` của chính nó (bẫy self-invocation, G4.03 mục 4.3).
- `DomainException` **không** `sealed`. Thay vào đó mỗi exception mang một `ErrorCode` (mã + HTTP status), nên `GlobalExceptionHandler` không cần `switch` theo từng lớp, và không có nhánh "quên ánh xạ" để trình biên dịch phải bắt.

## Hệ quả
- (+) Ít code lắp ráp; listener, transaction và phân quyền theo method dùng đúng cơ chế chuẩn của Spring.
- (+) Luật nghiệp vụ vẫn ở domain thuần Java, test bằng JUnit thuần trong vài mili giây.
- (−) Test use case cần Spring hoặc gọi trực tiếp bằng `new` (constructor injection vẫn cho phép điều này); không dùng lại use case ngoài Spring được.
- (−) Mất kiểm tra "đã ánh xạ đủ exception" lúc biên dịch; bù lại bằng `ErrorCode` bắt buộc trong constructor của `DomainException`.
- **Khi nào nên xem lại:** khi có đầu vào thứ hai cần dùng lại use case ngoài Spring (CLI, worker viết bằng framework khác), hoặc khi tách một module ra service riêng.
