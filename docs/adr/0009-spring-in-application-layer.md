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
- `domain`: **không** import `org.springframework..` (ArchUnit). Từ [ADR-0010](0010-pure-domain-separate-persistence-model.md), domain cũng không dùng `jakarta.persistence`: chỉ JDK.
- `application` (cụ thể `application/service`, [ADR-0011](0011-three-ring-module-layout.md)): được dùng `@Service`/`@Component`, `@Transactional`, `@PreAuthorize`, listener của Modulith. **Một use case = một transaction** (G4.06 mục 11.2); `@Transactional` chỉ ở đây (ArchUnit).
- Use case và bean có proxy **không** khai báo `final`, và không gọi method `@Transactional` của chính nó (bẫy self-invocation, G4.03 mục 4.3).
- `DomainException` **không** `sealed`. Thay vào đó mỗi exception mang một `ErrorCode` gồm mã (`SLUG_TAKEN`) và **loại lỗi** `ErrorCategory` (`NOT_FOUND`, `CONFLICT`, `RULE_VIOLATION`, `STALE_VERSION`). Domain **không biết HTTP** (G4.01 mục 12.1, quyết định 5 loại phương án "exception mang `httpStatus()`"). `GlobalExceptionHandler` là chỗ duy nhất đổi loại lỗi thành mã HTTP, bằng một `switch` trên enum `ErrorCategory`: thêm loại mới mà quên ánh xạ thì trình biên dịch báo lỗi, đúng lợi ích mà `sealed` mang lại.

## Hệ quả
- (+) Ít code lắp ráp; listener, transaction và phân quyền theo method dùng đúng cơ chế chuẩn của Spring.
- (+) Luật nghiệp vụ vẫn ở domain thuần Java, test bằng JUnit thuần trong vài mili giây.
- (−) Test use case cần Spring hoặc gọi trực tiếp bằng `new` (constructor injection vẫn cho phép điều này); không dùng lại use case ngoài Spring được.
- (+) Vẫn có kiểm tra "đã ánh xạ đủ" lúc biên dịch, nhưng trên `ErrorCategory` (4 giá trị) thay vì trên từng lớp exception.
- **Khi nào nên xem lại:** khi có đầu vào thứ hai cần dùng lại use case ngoài Spring (CLI, worker viết bằng framework khác), hoặc khi tách một module ra service riêng.
