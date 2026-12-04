# ADR-0011: Cấu trúc module ba vòng domain / application / infrastructure

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-04
- **Liên quan:** ADR-0001, ADR-0009, ADR-0010, `D:/LearningSE/JAVA-SPRING-DDD-HEXAGONAL-TEMPLATE.md`, bài G3.07, G3.09. Thay thế phần bố cục thư mục `internal/{domain,application,web,persistence,config}` của ADR-0001 và repo-structure 3

## Bối cảnh
- Slice 2a đã tách tầng đúng (ADR-0010) nhưng bố cục vẫn phẳng: `internal/domain` chứa 30 class lẫn lộn aggregate, value object và exception; `internal/web` lẫn controller, request, response và enum API; `persistence` lẫn entity, Spring Data, mapper và adapter.
- Tên chưa nói vai trò: `ProductRepository` (port hay Spring Data?), `CreateProduct` (class hay command?), hai enum `Gender` khác package.
- Controller phụ thuộc thẳng vào class use case, nên không có "cổng vào" để test controller hay thay cách cài đặt.
- Template hexagonal của bộ bài học chia module thành ba vòng có thư mục con theo vai trò, và có quy ước tên cho từng vai trò.

## Các lựa chọn đã cân nhắc
1. **(A) Giữ `internal/` phẳng theo tầng.** Ít file hơn, nhưng mỗi thư mục lớn dần và tên phải tự giải thích vai trò.
2. **(B) Template nguyên văn:** `infrastructure/{restapi/uidto/response, adapter, persistence/{entity,repository}, mapper, config}`.
   - Đã thử trên catalog: hạ tầng bị chia **theo loại file**, nên adapter, mapper, entity, Spring Data nằm bốn package khác nhau và phải gọi nhau qua `public`. 19 class vốn chỉ adapter cần thấy (entity, repository, mapper, request, response) bị buộc thành `public`.
   - `mapper/` đứng riêng là chia theo loại; mapper của bảng thuộc về adapter lưu trữ, mapper của API (`ProductResponse.from`) thuộc về web.
3. **(C) Ba vòng của template, nhưng hạ tầng chia theo adapter:** `infrastructure/{web, persistence, config}`. Mỗi adapter là một package; mọi thứ bên trong package-private, chỉ lộ ra qua port.

## Quyết định
Chọn **(C)**.
- **Bỏ `internal/`:** Spring Modulith coi mọi package con của module là nội bộ. Package gốc và `@NamedInterface` vẫn là API công khai, `ModularityTest` vẫn chặn module khác import vào trong.
- **`domain/{model,valueobject,exception}`.** Aggregate root và entity con **chung `model/`**, để method thay đổi của con giữ package-private (G3.09 mục 4.5). Value object bất biến, nên method `public` của chúng (`VariantCode.skuCode`) không phá được aggregate. Khi module có từ hai aggregate được ghi trở lên thì chia `model/` theo aggregate (`model/product`, `model/category`), không chia thêm theo loại.
- **`application/{dto, port/driving, port/driven, service}`.**
  - Cổng vào: mỗi use case ghi một `<Verb><Noun>UseCase extends UseCase<Command, View>` (kernel `shared.application.UseCase`), đọc gom theo aggregate trong `<Aggregate>QueryUseCase`.
  - Service cài đặt cổng vào và để package-private, nên controller không gọi thẳng service được, trình biên dịch chặn.
  - Cổng ra tên `<X>RepositoryPort`.
- **`infrastructure/persistence`:** `<X>PersistenceAdapter`, `<X>JpaEntity` (field private + getter/setter: đi qua proxy Hibernate an toàn hơn đọc field), `<X>JpaRepository`, `<X>Mapper` (`@Component`), tất cả package-private.
- **`infrastructure/web`:** controller, request, response, enum và định dạng của API (`Api*`), package-private.
- Luật ArchUnit viết lại theo ba vòng (coding-conventions 2.10).

Những phần của template **không** theo, có lý do:
- Hạ tầng chia theo adapter thay vì theo loại file (lựa chọn C ở trên).
- Không dùng Lombok và MapStruct (coding-conventions 2.3; ADR-0010 ghi điều kiện xem lại MapStruct).
- Giữ `412` cho `If-Match` cũ, không bọc body trong `{data: …}`, giữ mã lỗi hiện có (không thêm tiền tố `CATALOG_`): đã là hợp đồng API của slice 1 và 2a.
- Thời gian (`createdAt`, `updatedAt`) do domain giữ, không dùng auditing của JPA: domain cần chúng cho luật (BR-02 khung giờ sale) và cho test thuần.

## Hệ quả
- (+) Nhìn thư mục là biết vai trò; tên class nói nó thuộc vòng nào.
- (+) Controller test mock interface use case; service test bằng Mockito với port giả, không cần Spring.
- (+) Luật ArchUnit chính xác hơn: REST chỉ thấy `application.dto` và `port.driving`.
- (−) Nhiều package hơn; thêm 8 interface cổng vào cho catalog, mỗi cái chỉ có một cài đặt. Giá trị của chúng: controller phụ thuộc hợp đồng chứ không phụ thuộc class có `@Transactional`, và ArchUnit kiểm được ranh giới đó.
- **Khi nào nên xem lại:** module rất nhỏ (`geo`, `audit`) được bỏ thư mục không cần, nhưng không tạo kiểu thư mục khác ngoài mẫu.
