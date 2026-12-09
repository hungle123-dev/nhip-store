# Học gì từ từng yêu cầu SRS

| Trạng thái | Phiên bản | Đi kèm |
|---|---|---|
| Đang review | 0.16 | [SRS](srs.md) v0.19 |

Mỗi ID trong SRS là một use case nhỏ, và cũng là một bài thực hành. File này ghi, cho từng ID:

- **Bài:** mục cần đọc trong `D:\LearningSE\Lessons` trước khi làm. Đọc đúng các mục này là đủ cho ID đó.
- **Học được:** kỹ năng làm được sau khi xong, viết bằng động từ.
- **Vì sao?:** câu hỏi "tại sao" mà người phỏng vấn hay hỏi. Bấm vào để xem đáp án, nhưng hãy tự trả lời trước.
- **Bẫy:** lỗi hay mắc khi làm đúng ID này.
- **Kiểm chứng:** test chứng minh, lấy từ cột Kiểm chứng của SRS.

Cách dùng: trước khi code một ID, đọc phần **Bài**. Trước khi mở PR, trả lời các câu **Vì sao?** mà không mở đáp án. Câu nào không trả lời được thì đọc lại mục bài tương ứng.

Số mục lấy theo đề mục của bài tại thời điểm viết. Bài đổi mục thì sửa file này. `task srs:check` báo lỗi nếu một ID còn hiệu lực trong SRS chưa có thẻ ở đây.

---

## 1. Quy ước chung của API (GEN)

### GEN-01 · Lỗi theo Problem Details ✅
- **Bài:** G4.01 §6; G4.03 §8
- **Học được:** trả mọi lỗi theo một khuôn RFC 9457 từ một chỗ duy nhất (`@RestControllerAdvice`), có `code` ổn định cho client.
- **Bẫy:** client rẽ nhánh theo `title` hay `detail`. Hai trường đó là chữ cho người đọc và sẽ đổi; chỉ `code` là hợp đồng.
- **Kiểm chứng:** `GlobalExceptionHandlerTest`

<details><summary>Vì sao cần <code>code</code> khi đã có HTTP status?</summary>

Một status gộp nhiều lỗi khác nhau: 409 có thể là `SLUG_TAKEN`, `VARIANT_CODE_TAKEN` hay `GTIN_TAKEN`. Giao diện cần biết đúng ô nào để tô đỏ, nên cần một mã ổn định riêng.
</details>
<details><summary>Vì sao có <code>traceId</code> trong lỗi?</summary>

Khách chụp màn hình lỗi gửi hỗ trợ. Có `traceId` thì tìm được đúng các dòng log của request đó, không phải đoán theo giờ (G7.01 §7).
</details>

### GEN-02 · Lỗi lạ không lộ nội tạng ✅
- **Bài:** G8.01 §14.1; G7.01 §2
- **Học được:** tách "lỗi cho khách" (500 chung chung) khỏi "lỗi cho dev" (stack trace trong log, nối bằng `traceId`).
- **Bẫy:** trả `e.getMessage()` ra ngoài. Thông điệp của driver JDBC có thể chứa tên bảng, câu SQL, đường dẫn file.
- **Kiểm chứng:** `GlobalExceptionHandlerTest#unexpectedErrorHidesInternals`

<details><summary>Stack trace thì có gì nguy hiểm?</summary>

Nó lộ tên thư viện và phiên bản, cấu trúc package, đôi khi câu SQL. Kẻ tấn công dùng đó để chọn lỗ hổng đã biết (A05, A06).
</details>

### GEN-03 · Đầu vào sai thì liệt kê từng trường ✅
- **Bài:** G8.05 §2.1–2.2; G4.01 §5.3
- **Học được:** kiểm tra đầu vào ở biên bằng Bean Validation và trả mọi trường lỗi trong một lần, cùng một `code` dù lỗi nằm ở body, query, path hay phần multipart.
- **Bẫy:**
  - chỉ trả lỗi đầu tiên, khiến người dùng sửa xong ô này lại gặp lỗi ô khác;
  - Spring báo hai loại exception khác nhau: body sai là `MethodArgumentNotValidException`, còn ràng buộc đặt thẳng trên tham số (`@RequestParam @Size`) là `HandlerMethodValidationException`. Chỉ xử lý loại đầu thì loại sau rơi vào nhánh mặc định và trả `BAD_REQUEST` không có danh sách trường. Lỗi này chỉ lộ ra khi review toàn bộ code; test cũ chỉ kiểm mã 400;
  - lấy tên tham số Java (`alt` trong code có thể khác `?alt=` client gửi). Phải đọc tên từ `@RequestParam`, `@RequestPart`, `@PathVariable`, `@RequestHeader`.
- **Kiểm chứng:** `GlobalExceptionHandlerTest#invalidBodyListsFieldViolations`, `GlobalExceptionHandlerTest#GEN03_invalidRequestParameterListsItLikeABodyField`, `ProductImageAdminControllerTest#IMG05_anAltLongerThan150CharactersIs400`

<details><summary>Đã kiểm ở domain rồi, sao còn kiểm ở request?</summary>

Hai lớp có việc khác nhau. Request kiểm hình dạng (thiếu trường, sai kiểu, quá dài) để trả 400 kèm tên trường. Domain kiểm luật nghiệp vụ và là lớp không bao giờ được bỏ qua, kể cả khi lời gọi không đến từ HTTP.
</details>
<details><summary>400 khác 422 ở đâu?</summary>

400: request không đọc được hoặc sai hình dạng. 422: đọc được, đúng hình dạng, nhưng vi phạm luật nghiệp vụ (GEN-14).
</details>

### GEN-04 · Chưa đăng nhập thì 401 ✅
- **Bài:** G8.03 §3 (mặc định từ chối); G4.01 §5.3 (401 và 403)
- **Học được:** cấu hình "mặc định từ chối" để endpoint mới quên khai báo quyền vẫn bị chặn.
- **Bẫy:** mở `permitAll()` cho cả nhánh rồi chặn từng endpoint; endpoint mới quên chặn sẽ mở toang.
- **Kiểm chứng:** `SecurityConfigTest`, `ProductAdminApiIT#anonymousCallerIs401`

<details><summary>401 khác 403 thế nào?</summary>

401: "tôi không biết bạn là ai", đăng nhập lại có thể giải quyết. 403: "tôi biết bạn là ai, và bạn không được làm việc này", đăng nhập lại cũng vô ích.
</details>

### GEN-05 · Khách gọi API quản trị thì 403 ✅
- **Bài:** G8.01 §4; G8.03 §4, §9
- **Học được:** chặn theo vai trò ở tầng URL và kiểm lại ở controller (phòng thủ nhiều lớp).
- **Bẫy:** chỉ giấu nút trên giao diện. Ai cũng gọi thẳng API được.
- **Kiểm chứng:** `SecurityConfigTest#customerCannotUseTheAdminApi`, `ProductAdminControllerTest#customersCannotEditProducts`

<details><summary>Vì sao Broken Access Control đứng đầu OWASP?</summary>

Vì không công cụ nào tự biết "ai được làm gì": đó là luật nghiệp vụ. Mỗi endpoint mới là một cơ hội quên. Lỗi chỉ lộ ra khi có người thử, nên cần test ma trận quyền (G8.03 §11).
</details>

### GEN-06 · Tiền là số nguyên đồng ✅
- **Bài:** G0.03 §3.1, §3.5; G0.01 §3.5
- **Học được:** dùng value object `Money` thay cho `double`, và biết vì sao VND không có phần lẻ.
- **Bẫy:** `BigDecimal("10.5")` và `BigDecimal("10.50")` không `equals` nhau; `double` cộng sai (`0.1 + 0.2`).
- **Kiểm chứng:** `MoneyTest`

<details><summary>Vì sao không dùng <code>double</code> cho tiền?</summary>

`double` là số nhị phân, không biểu diễn chính xác được nhiều số thập phân, nên cộng dồn sẽ lệch. Tiền cần chính xác tuyệt đối.
</details>
<details><summary>Vì sao trả cả <code>currency</code> khi chỉ có VND?</summary>

Giữ hợp đồng API ổn định nếu sau này bán bằng tiền khác, và để client không phải tự đoán đơn vị. Thêm trường sau này dễ, nhưng đổi kiểu của `amount` thì phá client.
</details>

### GEN-07 · Phân trang không báo lỗi ✅
- **Bài:** G4.01 §8.1–8.3
- **Học được:** chuẩn hóa tham số trang (kẹp vào khoảng hợp lệ) thay vì từ chối; biết offset và cursor khác nhau thế nào.
- **Bẫy:** cho `size` không giới hạn, một request kéo cả bảng (G8.05 §2.4).
- **Kiểm chứng:** `PageResponseTest`

<details><summary>Vì sao kẹp giá trị thay vì trả 400?</summary>

Link phân trang hay bị người dùng sửa tay hoặc lưu lại từ bản cũ. Kẹp giá trị giữ trang vẫn chạy mà không mất gì về an toàn, vì kết quả vẫn trong giới hạn.
</details>
<details><summary>Khi nào offset bắt đầu hỏng?</summary>

Khi dữ liệu thay đổi giữa hai lần đọc trang: thêm một dòng làm một thẻ bị lặp, xóa một dòng làm một thẻ bị sót. Trang càng sâu, `OFFSET` càng chậm. Cursor (keyset) tránh cả hai.
</details>

### GEN-08 · Thời gian lưu UTC ✅
- **Bài:** G4.01 §7.2; G5.01 §11.4; G0.17 §6.4
- **Học được:** lưu `timestamptz`, giữ `Instant` trong domain, chỉ đổi múi giờ ở chỗ hiển thị.
- **Bẫy:** `LocalDateTime` không có múi giờ; server đổi múi giờ là dữ liệu cũ sai lệch mà không ai biết.
- **Kiểm chứng:** `ProductPersistenceAdapterIT#BR62_timesAreStoredAsInstantsWhateverTheSessionTimeZone`, `SchemaConventionsIT#BR62_everyTimestampColumnKeepsItsTimeZone`, `ProductAdminControllerTest#BR62_timesAreWrittenAsIsoInstantsInUtc`

<details><summary>Vì sao domain nhận <code>Instant</code> qua tham số mà không tự gọi <code>Instant.now()</code>?</summary>

Để test điều khiển được thời gian (khung giờ sale, hết hạn) mà không phải `sleep`. ArchUnit chặn việc gọi đồng hồ hệ thống trong code (`noSystemClock`).
</details>
<details><summary>Vì sao test chọn 23:30 UTC và đặt múi giờ phiên là <code>Asia/Ho_Chi_Minh</code>?</summary>

23:30 UTC đã là 06:30 sáng hôm sau ở Việt Nam, nên lệch múi giờ làm sai cả ngày, dễ thấy. Nếu cột là `timestamp` không múi giờ, đọc trong phiên khác múi giờ sẽ ra một thời điểm khác. `timestamptz` lưu thời điểm tuyệt đối, phiên nào đọc cũng ra cùng `Instant`.
</details>
<details><summary>Sao không chỉ test một cột mà quét cả schema?</summary>

Lỗi thật nằm ở migration sau này: ai đó viết `TIMESTAMP` thay vì `TIMESTAMPTZ`. Test quét `information_schema` bắt được mọi bảng mới, kể cả của module chưa tồn tại.
</details>

### GEN-09 · Trả `ETag` ✅
- **Bài:** G4.01 §10; G4.07 §5.6
- **Học được:** đưa phiên bản của aggregate ra HTTP bằng `ETag`, để client cầm theo khi sửa.
- **Bẫy:** sinh ETag bằng hash của body: phải đọc và băm cả tài nguyên mỗi lần, và hai thay đổi trùng nội dung lại cho cùng ETag.
- **Kiểm chứng:** `ProductAdminControllerTest#createAnswers201WithLocationAndETag`

<details><summary>Vì sao dùng header mà không để <code>version</code> trong body?</summary>

`ETag`/`If-Match` là cơ chế chuẩn của HTTP. Proxy, thư viện client và công cụ đều hiểu nó, và nó tách "điều kiện ghi" khỏi dữ liệu ghi.
</details>

### GEN-10 · Thiếu `If-Match` thì 428 ✅
- **Bài:** G4.07 §5.6; G4.01 §5
- **Học được:** buộc client khai báo mình đang sửa phiên bản nào, thay vì mặc định "ghi đè".
- **Bẫy:** coi thiếu `If-Match` là "bỏ qua kiểm tra". Client cũ hoặc lười sẽ âm thầm ghi đè người khác.
- **Kiểm chứng:** `ProductAdminControllerTest#editWithoutIfMatchIs428`

<details><summary>Vì sao 428 mà không phải 400?</summary>

RFC 6585 định nghĩa 428 Precondition Required đúng cho trường hợp này: server yêu cầu request phải có điều kiện. 400 không nói cho client biết phải sửa gì.
</details>

### GEN-11 · `If-Match` cũ thì 412 ✅
- **Bài:** G4.07 §5.2–5.6; G0.15 §10
- **Học được:** cài optimistic locking xuyên từ client tới database.
- **Bẫy:**
  - tự động thử lại khi gặp 412. Thử lại sẽ ghi đè đúng thay đổi mà cơ chế này sinh ra để bảo vệ; phải để người dùng xem lại;
  - kiểm mã trùng (409) trước khi kiểm phiên bản: request vừa cũ vừa trùng mã nhận 409, admin sửa mã rồi gửi lại, và chỉ lúc đó mới biết mình đang sửa dữ liệu cũ. Kiểm phiên bản trước, mọi luật khác sau.
- **Kiểm chứng:** `ProductAdminControllerTest#editOfAnOldVersionIs412`, `ProductPersistenceAdapterIT#concurrentEditsOfTheSameVersionLetOnlyOneWin`, `AddVariantServiceTest#GEN11_anOutdatedVersionWinsOverATakenCode`, `AddSkuServiceTest#GEN11_anOutdatedVersionWinsOverATakenBarcode`

<details><summary>Vì sao 412 mà không phải 409?</summary>

412 nói chính xác điều kiện `If-Match` của request đã sai. 409 là xung đột với trạng thái tài nguyên nói chung (ví dụ trùng slug). Client xử lý 412 bằng cách tải lại rồi sửa lại.
</details>
<details><summary>Vì sao optimistic mà không phải <code>SELECT ... FOR UPDATE</code>?</summary>

Người sửa có thể mở form 10 phút. Không thể giữ khóa database trong lúc người ta suy nghĩ (G4.07 §5.1). Xung đột giữa các admin cũng hiếm, nên kiểm tra lúc ghi là rẻ nhất.
</details>

### GEN-12 · Hai lần sửa cùng lúc, chỉ một thắng ✅
- **Bài:** G4.06 §5.5; G4.07 §5.3; G5.03 §7
- **Học được:** tái hiện lost update bằng test hai luồng trên PostgreSQL thật.
- **Bẫy:** test hai luồng chạy tuần tự mà không biết. Phải có vạch xuất phát chung để hai luồng thật sự chen nhau.
- **Kiểm chứng:** `ProductPersistenceAdapterIT#concurrentEditsOfTheSameVersionLetOnlyOneWin`

<details><summary>Test xanh có chứng minh được "không bao giờ mất cập nhật" không?</summary>

Không. Test chỉ chứng minh lịch xen kẽ đã chạy là đúng (G5.03 §7.3). Chứng minh thật đến từ lập luận: `UPDATE ... WHERE version = ?` là một bước nguyên tử trong database.
</details>

### GEN-13 · Trùng giá trị duy nhất thì 409 ✅
- **Bài:** G4.07 §6; G4.12 §3.4
- **Học được:** dùng unique constraint làm lớp chặn cuối, và dịch lỗi `23505` thành 409 có `code` rõ ràng.
- **Bẫy:** chỉ kiểm `existsBySlug` rồi lưu (check-then-act). Hai request cùng qua bước kiểm tra trước khi một trong hai kịp lưu.
- **Kiểm chứng:** `ProductPersistenceAdapterIT#racingSlugIsCaughtByTheUniqueConstraint`, `ProductAdminApiIT#secondProductWithTheSameSlugIs409`

<details><summary>Đã có constraint, sao còn gọi <code>existsBySlug</code> trước?</summary>

Để trả lời sớm và rõ trong trường hợp thường gặp, trước khi tạo ID và dựng aggregate. Constraint là lớp quyết định khi có tranh chấp. Cần cả hai.
</details>
<details><summary>Làm sao biết lỗi <code>23505</code> là do slug hay do mã phối màu?</summary>

Đặt tên cho từng constraint (`ux_products_slug`, `ux_product_variants_code`) rồi ánh xạ theo tên. Đây là lý do không để database tự sinh tên constraint.
</details>

### GEN-14 · Vi phạm luật nghiệp vụ thì 422 ✅
- **Bài:** G4.01 §5.2–5.4; G0.01 §11
- **Học được:** xây cây exception của domain (mỗi lỗi một `ErrorCode`, một `ErrorCategory`) để web ánh xạ ra status mà domain không biết HTTP.
- **Bẫy:** ném `IllegalArgumentException` cho mọi thứ, rồi ánh xạ tất cả thành 400.
- **Kiểm chứng:** `ProductAdminControllerTest#businessRuleViolationIs422`

<details><summary>Vì sao domain không ném thẳng <code>ResponseStatusException</code>?</summary>

Domain phải là Java thuần (G3.07 §3). Nó chỉ nói "luật nào bị vi phạm". Việc chọn status là của adapter web; đổi sang gRPC thì chỉ adapter đổi.
</details>

### GEN-15 · Nhật ký kiểm toán ⬜ M6
- **Bài:** G7.01 §5–6; G8.01 §12; G9.05 §3
- **Học được:** ghi ai làm gì, khi nào, trước và sau, trong cùng transaction với thay đổi.
- **Bẫy:** ghi kiểm toán bằng log ứng dụng thường. Log có thể mất, bị xoay vòng, và không truy vấn theo đối tượng được.
- **Kiểm chứng:** viết ở M6 (module `audit`).

<details><summary>Vì sao kiểm toán chỉ được ghi thêm?</summary>

Nhật ký sửa được thì không còn là bằng chứng. Người có quyền sửa giá cũng có thể sửa luôn dấu vết.
</details>

---

## 2. Quản trị sản phẩm (CAT)

### CAT-01 · Tạo sản phẩm ở trạng thái `DRAFT` ✅
- **Bài:** G3.09 §10.2 (factory); G0.03 §6.4; G4.01 §5.2
- **Học được:** dùng factory `Product.draft(...)` để aggregate hợp lệ ngay từ lúc sinh ra; trả 201 kèm `Location`.
- **Bẫy:** constructor public cho phép tạo sản phẩm `ACTIVE` mà chưa có phối màu.
- **Kiểm chứng:** `ProductTest#US22_newProductStartsAsDraftWithoutColourways`, `ProductAdminControllerTest#createAnswers201WithLocationAndETag`

<details><summary>Vì sao ID sinh ở server (UUIDv7) mà không để database tự tăng?</summary>

Domain cần ID ngay lúc tạo, trước khi lưu. UUIDv7 tăng theo thời gian nên index B-tree vẫn chèn gọn ở cuối, khác UUIDv4 ngẫu nhiên (G0.17 §3.4).
</details>
<details><summary>Vì sao sinh ra là <code>DRAFT</code> mà không cho chọn trạng thái?</summary>

Sản phẩm mới chưa thể đủ điều kiện bán (CAT-20). Chỉ cho một trạng thái đầu là cách làm cho trạng thái sai không biểu diễn được.
</details>

### CAT-02 · Giới hạn số lượng mặc định ✅
- **Bài:** G4.03 §9.1; G3.09 §10.3
- **Học được:** đưa chính sách cấu hình vào domain qua một đối tượng chính sách (`CatalogPolicy`), không để domain đọc cấu hình.
- **Kiểm chứng:** `CreateProductServiceTest#createsADraftWithThePolicyLimitWhenNoneIsGiven`

<details><summary>Lưu giá trị mặc định vào sản phẩm, hay để trống và đọc cấu hình mỗi lần?</summary>

Repo lưu vào sản phẩm: lúc tạo, giới hạn chung được chép vào `maxQuantityPerOrder` của sản phẩm, và giới hạn chung cũng là trần cho giá trị admin nhập. Cái giá: đổi cấu hình sau này không tự áp dụng cho sản phẩm cũ. Cái được: mỗi sản phẩm có một con số rõ ràng, đọc là biết, không phụ thuộc cấu hình lúc đọc.
</details>

### CAT-03 · Cấu hình sai thì không khởi động ✅
- **Bài:** G4.03 §9.1
- **Học được:** dùng `@ConfigurationProperties` dạng `record` có `@Min`/`@Max` để app dừng ngay khi cấu hình sai (fail fast).
- **Bẫy:** đọc `@Value` rời rạc, cấu hình sai chỉ lộ ra khi có request chạm tới.
- **Kiểm chứng:** `CatalogPropertiesTest`

<details><summary>Vì sao dừng lúc khởi động tốt hơn chạy rồi báo lỗi?</summary>

Lỗi lúc khởi động làm bản deploy hỏng ngay và không nhận traffic. Lỗi lúc chạy chỉ lộ khi có khách chạm tới, có thể vài ngày sau.
</details>

### CAT-04 · Slug trùng thì 409 ✅
- **Bài:** G4.07 §6; G0.03 §3.2
- **Học được:** chuẩn hóa slug (một giá trị, một cách viết) rồi chặn trùng bằng hai lớp; nhận ra "giữ nguyên slug của chính mình" không phải trùng.
- **Bẫy:** khi cập nhật, kiểm `existsBySlug` mà không loại trừ chính sản phẩm đang sửa, nên sửa mô tả cũng bị báo trùng slug.
- **Kiểm chứng:** `CreateProductServiceTest#aTakenSlugIsRefusedBeforeAnythingIsSaved`, `UpdateProductDetailsServiceTest`

<details><summary>Vì sao kiểm slug trước khi lưu thay vì chỉ trông vào constraint?</summary>

"Không lưu gì" là một phần của yêu cầu. Kiểm sớm thì không dựng aggregate, không sinh ID, và báo lỗi rẻ hơn.
</details>

### CAT-05 · Đã đăng bán thì khóa slug ✅
- **Bài:** G0.03 §6; G3.09 §4.1
- **Học được:** đặt luật phụ thuộc trạng thái vào trong aggregate.
- **Kiểm chứng:** `ProductTest#publishedProductKeepsItsSlugSoSharedLinksStillWork`

<details><summary>Vì sao khóa slug mà không cho đổi kèm redirect 301?</summary>

Redirect cần lưu lịch sử slug và xử lý chuỗi redirect. Khóa là cách đơn giản nhất mà vẫn giữ link đã chia sẻ. Có thể mở rộng sau, không phá gì.
</details>

### CAT-06 · Danh mục phải là loại có thật ✅
- **Bài:** G3.09 §7.2 (tham chiếu aggregate khác bằng ID); G0.17 §3.5
- **Học được:** kiểm tra tham chiếu sang aggregate khác ở tầng application; domain chỉ kiểm điều nó tự biết (danh mục là nhóm hay loại).
- **Bẫy:** để `Product` giữ cả đối tượng `Category`. Sửa danh mục sẽ phải tải mọi sản phẩm.
- **Kiểm chứng:** `CreateProductServiceTest#anUnknownCategoryIsARuleViolation`, `ProductTest#groupCategoryCannotHoldProducts`, `ProductAdminApiIT#categoryMustBeAnExistingType`

<details><summary>Danh mục không tồn tại, vì sao là 422 mà không phải 404?</summary>

404 dành cho tài nguyên trên URL. Ở đây URL (`/products`) có thật; chỉ một giá trị trong body sai luật. Đó là 422.
</details>

### CAT-07 · Thêm phối màu, giữ thứ tự ✅
- **Bài:** G3.09 §4; G4.01 §3
- **Học được:** thêm entity con qua root, và thiết kế URL cho tài nguyên con (`/products/{id}/variants`).
- **Kiểm chứng:** `ProductTest#addVariantKeepsDisplayOrder`, `ProductAdminApiIT#US22_adminBuildsAProductStepByStepWithETags`

<details><summary>Vì sao phối màu không có repository riêng?</summary>

Phối màu nằm trong aggregate `Product`. Mỗi aggregate root chỉ có một repository (G3.09 §10.1). Có repository riêng thì ai cũng lưu phối màu mà không qua luật của sản phẩm.
</details>

### CAT-08 · Mã phối màu duy nhất toàn hệ thống ✅
- **Bài:** G3.09 §4.1 (giới hạn của aggregate); G4.07 §6
- **Học được:** phân biệt luật trong một aggregate (domain tự giữ) với luật xuyên aggregate (cần database).
- **Kiểm chứng:** `AddVariantServiceTest#aCodeUsedByAnyProductIsRefused`, `ProductTest#variantCodeIsUniqueWithinAProduct`

<details><summary>Vì sao <code>Product</code> không tự đảm bảo mã duy nhất toàn hệ thống được?</summary>

Aggregate chỉ thấy dữ liệu của chính nó. Luật "trên mọi sản phẩm" vượt ranh giới aggregate, nên chỉ database (unique constraint) giữ được chắc chắn.
</details>

### CAT-09 · Tên màu không trùng trong sản phẩm ✅
- **Bài:** G0.03 §3.2; G3.09 §4
- **Học được:** so sánh không phân biệt hoa thường một cách nhất quán; nhận ra "đổi thành chính nó" là trường hợp biên.
- **Bẫy:** khi đổi tên, so với mọi phối màu kể cả chính nó, nên đổi "Đen" thành "Đen" lại bị báo trùng.
- **Kiểm chứng:** `ProductTest#colourNameIsUniqueWithinAProductIgnoringCase`, `ProductTest#renamingAColourwayToItsOwnNameIsAllowedButNotToAnothers`

<details><summary>Không phân biệt hoa thường: làm ở Java hay ở database?</summary>

Hiện tại domain kiểm không phân biệt hoa thường, còn database chỉ có `UNIQUE (product_id, color_name)`, phân biệt hoa thường. Database chỉ chặn được hai tên giống hệt nhau, còn "Đen" và "đen" chỉ domain chặn. Lỗ này nhỏ, vì mọi lần sửa đều qua aggregate và optimistic lock. Muốn database chặn luôn thì thay bằng unique index biểu thức trên `(product_id, lower(color_name))` (G4.05 §7.3).
</details>

### CAT-10 · Giá phải hợp lệ (BR-02) ✅
- **Bài:** G0.03 §3.5, §6.2; G0.17 §6.2; G5.01 §5.4
- **Học được:** gom bốn luật giá vào một value object (`VariantPrice`) tự kiểm tra, và nhân đôi luật bằng `CHECK` ở database.
- **Bẫy:** kiểm từng trường riêng lẻ. Luật "giá sale < giá gốc" nói về hai trường cùng lúc.
- **Kiểm chứng:** `VariantPriceTest`, `AddVariantServiceTest#BR02_aSalePriceAboveTheListPriceIsRefusedBeforeLoading`, `ProductPersistenceAdapterIT#BR02_databaseRejectsASalePriceAboveTheListPrice`

<details><summary>Kiểm ở domain rồi, sao còn <code>CHECK</code> ở database?</summary>

Database sống lâu hơn code và có thể bị ghi từ chỗ khác (script sửa dữ liệu, migration sau này). `CHECK` là lưới cuối cùng (G0.17 §6.2).
</details>
<details><summary>Vì sao lỗi giá bị chặn "trước khi tải sản phẩm"?</summary>

Tạo `VariantPrice` từ request đã kiểm xong luật, không cần sản phẩm. Lỗi lộ sớm và rẻ, không tốn lượt đọc database.
</details>

### CAT-11 · Đổi giá là thay toàn bộ ✅
- **Bài:** G4.01 §4 (PUT và PATCH); G0.03 §3.3
- **Học được:** thay nguyên một value object thay vì sửa từng trường; trường bỏ trống nghĩa là "không có".
- **Bẫy:** coi trường bỏ trống là "giữ nguyên", khiến không cách nào gỡ giá sale.
- **Kiểm chứng:** `ProductTest#BR02_changePriceReplacesTheWholePrice`

<details><summary>Vì sao thay toàn bộ an toàn hơn sửa từng phần?</summary>

Bốn trường giá ràng buộc lẫn nhau. Sửa từng phần dễ đi qua một trạng thái trung gian sai luật. Thay nguyên khối thì kiểm một lần trên giá trị cuối cùng.
</details>

### CAT-12 · Giá hiện hành tính lúc trả lời ✅
- **Bài:** G0.03 §3.3; G5.01 §11
- **Học được:** đặt phép tính vào value object (`VariantPrice` biết giá nào đang áp dụng ở thời điểm `t`) và truyền thời điểm vào.
- **Bẫy:** lưu sẵn cột "giá hiện tại". Khung giờ sale bắt đầu thì cột đó sai cho tới khi có job cập nhật.
- **Kiểm chứng:** `VariantPriceTest`

<details><summary>Vì sao tính lúc trả lời mà không lưu sẵn?</summary>

Giá hiện hành phụ thuộc thời gian, không phụ thuộc lần ghi nào. Lưu sẵn tạo ra hai sự thật có thể lệch nhau (G0.17 §5).
</details>
<details><summary>Biên của khung giờ sale: thời điểm bắt đầu có tính là đang sale không?</summary>

Có. Repo dùng khoảng nửa mở `[start, end)`: đúng thời điểm bắt đầu là đang sale, đúng thời điểm kết thúc là hết sale. Khoảng nửa mở cho phép hai đợt sale nối nhau mà không chồng lên nhau ở đúng một giây.
</details>

### CAT-13 · Thêm size, sinh mã SKU ✅
- **Bài:** G0.03 §3.3; G0.01 §10.2
- **Học được:** để value object tự sinh mã con (`VariantCode.skuCode(size)`), và sắp xếp bằng `Comparator` theo `sizeOrder`.
- **Kiểm chứng:** `ProductTest#addSkuBuildsTheCodeAndSortsBySizeOrder`, `AddSkuServiceTest#addsTheSizeWithACodeBuiltFromTheColourway`

<details><summary>Vì sao sắp theo <code>sizeOrder</code> mà không theo tên size?</summary>

Sắp theo chữ cho ra `L, M, S, XL`. Thứ tự đúng là thứ tự nghiệp vụ, phải lưu riêng.
</details>

### CAT-14 · Size không trùng trong phối màu ✅
- **Bài:** G3.09 §4; G4.07 §6
- **Học được:** giữ luật duy nhất cục bộ ở domain và bằng constraint `UNIQUE (variant_id, size_label)`.
- **Bẫy:** tin rằng optimistic lock chặn được mọi cuộc đua. Hibernate ghi `INSERT` trước `UPDATE`, nên size thêm đồng thời vấp unique constraint trước khi version được kiểm. Constraint đó phải được dịch sang 409, kể cả `ux_skus_code` mà PostgreSQL báo trước `ux_skus_variant_size`.
- **Kiểm chứng:** `ProductTest#sizeIsUniqueWithinAColourway`, `ProductPersistenceAdapterIT#racingSizeIsCaughtByTheUniqueConstraint`, `ProductPersistenceAdapterIT#everyUniqueValueAnAdminTypesHasATranslation`

<details><summary>Luật này nằm trong aggregate, vậy constraint có thừa không?</summary>

Không thừa. Hai admin cùng thêm size M vào cùng phối màu đều qua kiểm tra trong bộ nhớ, và cả hai đọc sản phẩm trước khi người kia commit nên cũng qua phép so version của adapter. Hibernate chạy `INSERT` size trước `UPDATE` version, nên người thứ hai bị chính unique constraint chặn. Constraint là lưới thật, không phải lưới dự phòng; vì vậy mọi unique constraint admin có thể chạm tới phải có bản dịch sang 409, và một test đọc `pg_constraint` để giữ điều đó.
</details>

### CAT-15 · Đã đăng bán thì không xóa size ✅
- **Bài:** G0.17 §3.5; G3.09 §4
- **Học được:** nhận ra dữ liệu đã được module khác tham chiếu (tồn kho, đơn hàng) thì không được xóa.
- **Bẫy:** xóa SKU rồi `ON DELETE CASCADE` sang tồn kho, làm mất lịch sử.
- **Kiểm chứng:** `ProductTest#draftCanRemoveASize`, `ProductTest#publishedProductKeepsItsSizesBecauseStockAndOrdersPointAtThem`

<details><summary>Không xóa được thì ngừng bán một size thế nào?</summary>

Ngừng nhập hàng; khi tồn về 0 size tự hiện `OUT_OF_STOCK`. Nếu cần ẩn hẳn thì thêm trạng thái cho size, không xóa dòng.
</details>

### CAT-16 · Không tìm thấy thì 404 ✅
- **Bài:** G4.01 §5.3; G0.01 §9
- **Học được:** coi mã sai định dạng trên URL là "không tồn tại" (404) chứ không phải "request sai" (400).
- **Kiểm chứng:** `ProductAdminControllerTest#unknownProductIs404`, `ProductAdminControllerTest#unknownColourwayIs404`, `AddSkuServiceTest#aColourwayCodeThatCannotExistIsNotFound`, `ProductTest#draftCanRemoveASize`

<details><summary>Mã sai định dạng trên URL: vì sao 404 mà không phải 400?</summary>

Với người gọi, URL đó trỏ vào tài nguyên không có. Trả 400 lộ chi tiết định dạng mã nội bộ mà không giúp gì cho client.
</details>

### CAT-17 · Đổi phần nào cũng tăng phiên bản ✅
- **Bài:** G4.07 §12.1; G3.09 §6.2
- **Học được:** coi cả aggregate là một đơn vị khóa. `@Version` của Hibernate chỉ tăng khi chính dòng của entity đổi, nên root phải "chạm" (`touch`, cập nhật `updatedAt`) mỗi khi một phần con đổi.
- **Bẫy:** đặt `@Version` mà quên rằng đổi giá chỉ sửa bảng `product_variants`. Hai admin sửa giá cùng lúc sẽ không bị chặn.
- **Kiểm chứng:** `ProductPersistenceAdapterIT#changingOnlyAPriceStillBumpsTheProductVersion`

<details><summary>Vì sao khóa cả sản phẩm mà không khóa từng phối màu?</summary>

Có luật trải trên nhiều phối màu (tên màu không trùng, điều kiện đăng bán). Muốn giữ chúng khi sửa đồng thời thì phải khóa ở root. Đổi lại, hai admin sửa hai phối màu khác nhau vẫn đụng nhau (G3.09 §6.3).
</details>

### CAT-18 · Xem sản phẩm ở mọi trạng thái ✅
- **Bài:** G3.07 §4.2, §8.3; G9.05 §5.1
- **Học được:** tách use case đọc (`ProductQueryUseCase`) khỏi use case ghi, và trả DTO thay vì aggregate.
- **Kiểm chứng:** `ProductQueryServiceTest`

<details><summary>Vì sao không trả thẳng aggregate <code>Product</code> ra JSON?</summary>

Mọi field đổi tên trong domain sẽ phá client, và aggregate có thể lộ thứ không nên lộ (G3.07 §8.3, G4.01 §7.1).
</details>

### CAT-19 · Đăng bán sản phẩm ✅
- **Bài:** G3.05 §3; G0.03 §6.1, §6.5
- **Học được:** cài vòng đời bằng enum cùng một bảng chuyển trạng thái (`StatusChange`: mỗi hành động một dòng, gồm trạng thái được bắt đầu và trạng thái đích), và biết khi nào cần State pattern đầy đủ.
- **Bẫy:**
  - dùng cờ `boolean published`, `archived`, sinh ra trạng thái ma "vừa published vừa archived";
  - ghi đè `firstPublishedAt` mỗi lần đăng bán. Đã thử phá: bỏ điều kiện `firstPublishedAt == null` thì `CAT19_anArchivedProductComesBackWithItsFirstPublishingTime` đỏ;
  - thêm cột mới mà quên các test dựng trạng thái bằng SQL: `ck_products_first_published_at` bắt chúng ngay.
- **Kiểm chứng:** `ProductPublishRulesTest#CAT19_aCompleteDraftGoesOnSaleAndRecordsWhen`, `ProductPublishRulesTest#CAT19_anArchivedProductComesBackWithItsFirstPublishingTime`, `ProductStatusApiIT#CAT19_aCompleteProductGoesOnSaleWithANewETag`, `ProductStatusApiIT#CAT19_publishingNeedsTheCurrentETag`, `ProductStatusApiIT#CAT19_theDatabaseRefusesAProductOnSaleWithoutAFirstPublishingTime`

<details><summary>Enum + hàm chuyển, hay State pattern với mỗi trạng thái một class?</summary>

Ba trạng thái, ít hành vi khác nhau: enum là đủ và dễ đọc. State pattern đáng giá khi mỗi trạng thái có nhiều hành vi riêng (G3.05 §3.5–3.6).
</details>
<details><summary>Đăng bán lại sản phẩm <code>ARCHIVED</code> có giữ "thời điểm đăng bán lần đầu" không?</summary>

Có, nếu không thì sản phẩm cũ nhảy lên đầu "mới nhất" (BRW-07). Đây là lý do cần lưu riêng thời điểm đăng bán lần đầu.
</details>
<details><summary><code>firstPublishedAt</code> chỉ có nghĩa khi đã đăng bán: sao không dùng sealed theo trạng thái (G0.03 §6.5)?</summary>

Trường này có nghĩa ở 2 trên 3 trạng thái, và đó là trường duy nhất như vậy. Đổi sang sealed sẽ đụng mọi chỗ đang đọc `status`. Enum, cộng một trường có thể null, cộng một ràng buộc ở cả hai nơi (constructor của `Product` và `ck_products_first_published_at`: `DRAFT` đúng khi chưa có thời điểm) là đủ. Khi có trường thứ hai kiểu "chỉ có nghĩa khi X", hãy xem lại.
</details>
<details><summary>Vì sao <code>POST …/publish</code> mà không <code>PATCH</code> trường <code>status</code>?</summary>

Đăng bán không phải gán một giá trị: nó kiểm điều kiện (CAT-20), ghi thời điểm lần đầu, và gửi lại thì lỗi (CAT-22). Một URL có tên hành động nói đúng điều đó. Đây là chỗ cố ý làm khác luật "URL là danh từ" (G4.01 §3).
</details>

### CAT-20 · Điều kiện đăng bán ✅
- **Bài:** G5.01 §9.2; G3.09 §4.1
- **Học được:** kiểm một luật trải trên cả cây aggregate và báo đủ mọi chỗ còn thiếu trong một lần; đưa dữ liệu của lỗi ra client qua `arguments` của Problem Details.
- **Bẫy:**
  - ném lỗi ở chỗ thiếu đầu tiên. Admin sửa xong một phối màu lại bị báo phối màu khác;
  - gom đủ chỗ thiếu trong domain mà `GlobalExceptionHandler` không gửi `arguments` ra ngoài: client chỉ thấy câu thông báo. Trước slice này handler bỏ `arguments`;
  - đặt từng argument thành một trường riêng của Problem Details: argument tên `status` (đã có ở `SKU_NOT_REMOVABLE`) sẽ đè lên `status` chuẩn. Gom chúng vào một trường `arguments`;
  - luật nằm ở javadoc và migration ("mô tả bắt buộc khi đăng bán") nhưng SRS không ghi. Đọc code cũ trước khi viết luật mới.
- **Kiểm chứng:** `ProductPublishRulesTest#CAT20_aProductWithoutDescriptionOrColourwayIsRefusedWithBoth`, `ProductPublishRulesTest#CAT20_everyGapOfEveryColourwayComesInOneError`, `ProductPublishRulesTest#CAT20_aColourwayWithNeitherSizeNorImagesListsBoth`, `ProductPublishRulesTest#CAT20_theImageMinimumComesFromThePolicy`, `PublishProductServiceTest#CAT20_anIncompleteProductIsNotSaved`, `ProductStatusApiIT#CAT20_anIncompleteProductIs422ListingEachGapAndStaysADraft`

<details><summary>Vì sao gom hết chỗ thiếu thay vì báo cái đầu tiên?</summary>

Mỗi lần thử đăng bán là một vòng mất thời gian của admin. Danh sách đủ cho phép sửa một lần.
</details>

### CAT-21 · Ngừng bán sản phẩm ✅
- **Bài:** G3.05 §3; G3.09 §9
- **Học được:** thêm một hành động vào vòng đời chỉ là thêm một dòng vào bảng `StatusChange`; khi nào nên phát domain event và khi nào chưa nên.
- **Bẫy:**
  - ngừng bán mà xóa luôn `firstPublishedAt`: đăng bán lại sẽ thành "mới nhất" (BRW-07);
  - phát event khi chưa có bên nghe: phải đoán dữ liệu và chỗ đặt event (named interface của Modulith) mà không có người dùng thật để kiểm.
- **Kiểm chứng:** `ProductStatusTransitionTest#CAT21_archivingKeepsTheFirstPublishingTime`, `ArchiveProductServiceTest#CAT21_archivesAndSaves`, `ArchiveProductServiceTest#CAT21_anOutdatedVersionArchivesNothing`, `ProductStatusAdminControllerTest#CAT21_passesTheVersionOnAndAnswers200WithTheNewETag`, `ProductStatusApiIT#CAT21_anArchivedProductComesBackWithItsFirstPublishingTime`, `ProductStatusApiIT#CAT21_archivingNeedsTheCurrentETagAndAnAdmin`

<details><summary>Vì sao ngừng bán mà không xóa sản phẩm?</summary>

Đơn hàng cũ còn trỏ tới nó, và có thể bán lại. Xóa mềm bằng trạng thái giữ được lịch sử.
</details>
<details><summary>Thẻ này từng ghi "ghi nhận sự kiện đã ngừng bán". Sao chưa có event?</summary>

G3.09 §9.4: chưa có bên nghe thì chưa thêm event. Bên nghe đầu tiên là read model danh sách (`search`, slice 6). Event đi sang module khác phải nằm trong phần public của catalog, và read model có thể cần một event gộp `ProductStatusChanged` thay vì hai event riêng. Những điều đó chỉ chốt được khi có người dùng thật. `architecture.md` §5 đã ghi `ProductArchived` cạnh `ProductPublished` để slice 6 không quên.
</details>

### CAT-22 · Chuyển trạng thái sai thì 422 ✅
- **Bài:** G3.05 §3.3; G5.01 §5.2, §7
- **Học được:** biến bảng chuyển trạng thái thành test tham số hóa, mỗi ô một test.
- **Bẫy:**
  - chỉ test đường đi đúng. Lỗi trạng thái hay nằm ở các ô bị cấm;
  - kiểm điều kiện CAT-20 trước trạng thái: đăng bán lại một sản phẩm đang bán mà thiếu ảnh sẽ báo "thiếu ảnh" thay vì "đã đang bán".
- **Kiểm chứng:** `ProductStatusTransitionTest#CAT22_onlyTheMovesInTheTableAreAllowed` (đủ 6 ô; đã thử phá: cho ngừng bán từ `DRAFT` thì ô `DRAFT + ARCHIVE` đỏ), `ProductStatusApiIT#CAT22_archivingADraftOrAnArchivedProductIs422`, `ProductStatusTransitionTest#CAT22_publishingAProductOnSaleSaysSoEvenWhenItHasGaps`, `ProductStatusApiIT#CAT22_publishingAProductAlreadyOnSaleIs422`

<details><summary>Đăng bán sản phẩm đã <code>ACTIVE</code>: vì sao báo lỗi mà không lặng lẽ bỏ qua (idempotent)?</summary>

Cả hai đều an toàn. Báo lỗi giúp admin biết thao tác không có tác dụng gì. Nếu client hay gửi lại vì mạng chập chờn thì idempotent sẽ hợp hơn (G4.12 §3.2). SRS đã chọn báo lỗi; hãy nêu lý do trong PR.
</details>

### CAT-24 · Danh sách sản phẩm cho quản trị ✅
- **Bài:** G4.01 §8.1–8.3; G4.04 §10.2–10.3; G4.05 §9
- **Học được:** viết truy vấn danh sách bằng `JdbcClient` (đếm phối màu và size bằng subquery, không N+1); phân trang offset có thứ tự duy nhất; đọc `EXPLAIN ANALYZE` để tìm chỗ chậm.
- **Bẫy:**
  - sắp chỉ theo `updated_at`: hai dòng cùng thời điểm có thể đổi chỗ giữa hai lần đọc, làm trang 2 lặp hoặc sót dòng. Thêm `id` vào `ORDER BY`;
  - để subquery đếm trong `SELECT` của câu có `OFFSET`: PostgreSQL tính chúng cho **mọi dòng bị bỏ qua**. Đo trên 5.000 sản phẩm: trang 201 mất 60–290 ms, `Index Searches: 4824`. Chọn ID của trang trước (CTE `page`) rồi mới đếm thì còn khoảng 5 ms.
- **Kiểm chứng:** `ProductListQueriesIT#CAT24_pagesNeverRepeatOrSkipRowsEvenWhenTimesTie`, `ProductListQueriesIT#CAT24_eachRowCountsItsColourwaysAndSizes`, `ProductAdminControllerTest#CAT24_listAnswersAPageOfRows`

<details><summary>Vì sao offset mà không phải cursor?</summary>

Bảng quản trị cần "trang 3/12" và nhảy tới trang bất kỳ, việc cursor làm khó (G4.01 §8.3, bảng so sánh). Dữ liệu ít thay đổi trong lúc admin lật trang, nên rủi ro trùng hay sót nhỏ. Danh sách cho khách (BRW, slice 6) mới cân nhắc cursor.
</details>
<details><summary>Vì sao <code>JdbcClient</code> mà không dùng JPA cho danh sách?</summary>

JPA tải aggregate: 24 sản phẩm kéo theo phối màu và size của từng cái, chỉ để đếm. Một câu SQL trả đúng các cột cần (G4.04 §10.3: chỉ `SELECT` cột cần dùng). Danh sách là read model, không cần luật của aggregate.
</details>
<details><summary>Vì sao mỗi dòng có <code>version</code> trong body, còn trang chi tiết thì để ở <code>ETag</code>?</summary>

`ETag` là của một tài nguyên. Một trang có 24 sản phẩm, mỗi cái một phiên bản, nên không có một `ETag` chung. Có `version` trong từng dòng, màn hình biết dòng nào đã đổi mà không phải mở từng sản phẩm.
</details>
<details><summary>Làm sao biết subquery bị tính cho cả dòng bị bỏ qua?</summary>

`EXPLAIN ANALYZE` ghi `Index Searches: 4824` ở nút subquery, trong khi trang chỉ có 24 dòng. Nút `Limit` của PostgreSQL vẫn dựng đủ cột cho từng dòng nó bỏ qua. Không đo thì không thấy: với dữ liệu test vài chục dòng, câu nào cũng nhanh.
</details>

### CAT-28 · Lọc danh sách theo trạng thái ✅
- **Bài:** G4.01 §8.4; G4.04 §10.1
- **Học được:** bind tham số lặp (`?status=A&status=B`) vào enum của API; dựng `WHERE` động mà vẫn tham số hóa toàn bộ.
- **Bẫy:**
  - nối giá trị người dùng vào chuỗi SQL khi dựng `WHERE` động. Chỉ nối các đoạn SQL cố định; giá trị luôn đi qua tham số;
  - nhận `status` dạng chuỗi tự do: gõ sai `SOLD_OUT` thành "lọc ra rỗng" mà không ai biết. Bind vào enum thì là 400 có tên trường.
- **Kiểm chứng:** `ProductListQueriesIT#CAT28_keepsOnlyTheRequestedStatuses`, `ProductAdminControllerTest#CAT28_anUnknownStatusIs400NamingTheField`, `ProductQueryServiceTest`

<details><summary>Vì sao <code>status</code> sai là 400, còn <code>page</code> sai thì được kẹp lại?</summary>

`page` sai vẫn có câu trả lời hợp lý gần nhất (trang 1), nên kẹp lại an toàn (GEN-07). `status` sai không có giá trị "gần nhất": đoán thì trả kết quả sai mà trông như đúng. G4.01 §8.4: lỗi của client phải lộ ra ngay.
</details>

### CAT-29 · Tìm theo tên hoặc slug, không phân biệt dấu ✅
- **Bài:** G4.05 §7.3–7.4, §8 (dòng 3); G4.04 §10.1
- **Học được:** tìm không dấu bằng `unaccent`; escape ký tự đặc biệt của `LIKE`; quyết định có cần index hay chưa bằng số đo.
- **Bẫy:**
  - không escape `%` và `_`: gõ "50%" ra cả "500";
  - gọi `unaccent(x)` một tham số: hàm tìm từ điển qua `search_path`, phiên nào thiếu `public` là lỗi. Hàm `catalog.search_fold` gọi dạng hai tham số, ghi rõ từ điển `public.unaccent`;
  - tạo index trên `unaccent(name)`: bị từ chối vì `unaccent` không `IMMUTABLE` (G4.05 §7.3). `catalog.search_fold` bọc nó và khai báo `IMMUTABLE`, nên sau này index được; đổi lại, nếu sửa luật của `unaccent` thì phải tự build lại index đó;
  - ghép SQL từ nhiều mảnh chuỗi trong Java cho các bộ lọc tùy chọn: đúng nhưng khó đọc. Viết một câu cố định, bộ lọc không dùng thì tự tắt ngay trong SQL (`:anyStatus OR …`, `CAST(:text AS text) IS NULL OR …`).
- **Kiểm chứng:** `ProductListQueriesIT#CAT29_searchIgnoresCaseAndVietnameseAccents`, `ProductListQueriesIT#CAT29_searchAlsoMatchesTheSlug`, `ProductListQueriesIT#CAT29_percentAndUnderscoreInTheSearchArePlainText`, `ProductAdminControllerTest#CAT29_aSearchLongerThan100CharactersIs400`

<details><summary>Tìm theo tên cần index gì? Đã cần chưa?</summary>

`LIKE` có `%` ở đầu không dùng được B-tree (G4.05 §8, dòng 3); cần GIN với `pg_trgm`, hoặc full-text search. Đo trên 5.000 sản phẩm: quét tuần tự cả bảng mất khoảng 4 ms. Shop có vài trăm sản phẩm, nên chưa cần index. Ghi con số lại để biết khi nào phải xem lại.
</details>
<details><summary>Câu SQL cố định với <code>:anyStatus OR …</code> có mẹo gì?</summary>

Hai mẹo. `IN ()` rỗng là lỗi cú pháp, nên khi không lọc trạng thái vẫn gửi một danh sách giả, và `:anyStatus = true` làm vế đó luôn đúng. PostgreSQL không đoán được kiểu của tham số `NULL`, nên phải viết `CAST(:text AS text) IS NULL`. Đổi lại, cả câu đọc được một mạch, và Java chỉ còn truyền giá trị.
</details>
<details><summary>Vì sao đổi dấu trong SQL mà không làm trong Java?</summary>

Hai vế phải đi qua cùng một hàm thì mới gặp nhau. `Normalizer` của Java tách dấu nhưng không đổi `đ` thành `d`, còn `unaccent` thì có. Làm cả hai vế trong database thì không thể lệch nhau.
</details>
<details><summary>Test nào chứng minh escape đúng?</summary>

Có "Giảm 50%" và "Giảm 500", tìm "50%" chỉ được ra cái đầu. Đã thử bỏ escape: test đỏ đúng ở dòng đó. Test xanh mà chưa từng thấy nó đỏ thì chưa chắc nó kiểm được gì.
</details>

### CAT-25 · GTIN duy nhất ✅
- **Bài:** G4.04 §9.3 (NULL và UNIQUE); G4.07 §6
- **Học được:** biết `UNIQUE` của PostgreSQL bỏ qua `NULL`, nên GTIN tùy chọn vẫn dùng được constraint.
- **Kiểm chứng:** `AddSkuServiceTest#aBarcodeAlreadyOnAnotherSizeIsRefused`, `ProductTest#gtinIsUniqueAcrossTheProductsSizes`

<details><summary>Hai SKU cùng không có GTIN, constraint có báo trùng không?</summary>

Không: `NULL` không bằng `NULL`, nên `UNIQUE` cho phép nhiều dòng `NULL` (G4.04 §9.3). Muốn cấm thì cần `NULLS NOT DISTINCT`.
</details>

### CAT-26 · STAFF không được sửa sản phẩm ✅
- **Bài:** G8.01 §4; G8.03 §3, §4, §10.2, §11
- **Học được:** viết ma trận vai trò × thao tác rồi biến nó thành test tham số hóa. Đây là lỗi thật mà slice 2a để lọt.
- **Bẫy:**
  - gộp "nhân viên" và "quản trị" thành một quyền "admin API";
  - kiểm phân quyền trong test web có mock use case: `@PreAuthorize` nằm trên service thật, nên mock không bao giờ chạy luật.
- **Kiểm chứng:** `CatalogAccessMatrixTest#BR54_eachRoleMayCallOnlyItsUseCases`, `ProductAdminApiIT#BR54_staffCannotChangeAProduct`, `ArchitectureTest`

<details><summary>Lỗi này thuộc A01 hay A07?</summary>

A01 Broken Access Control: hệ thống biết đúng người là STAFF (xác thực đúng) nhưng cho làm việc không được phép. A07 là lỗi ở khâu xác định danh tính.
</details>
<details><summary>Vì sao slice 2a lọt lỗi này dù có test phân quyền?</summary>

Hai lý do cộng lại:
- Test chỉ kiểm "khách thì bị chặn", không có ma trận đầy đủ cho mọi vai trò. Ma trận phân quyền chính là đặc tả (G8.03 §11.1): thiếu ô nào là thiếu test đó.
- Test controller mock use case. Luật nằm trên service thật (qua proxy của Spring, G8.03 §10.2), nên trong test đó không có luật nào chạy cả. Vì vậy ma trận chạy trên service thật, chỉ mock port.
</details>
<details><summary>Vì sao code ghi <code>Permissions.CATALOG_WRITE</code> mà không ghi <code>hasRole('ADMIN')</code>?</summary>

Kiểm tra theo quyền, không theo vai trò (G8.03 §4.1). Bảng vai trò → quyền nằm ở một chỗ (`Permissions`). Muốn cho STAFF sửa giá sau này thì chỉ sửa bảng, không phải lục 8 service.
</details>
<details><summary>Thêm use case mới mà quên khai báo quyền thì sao?</summary>

Có hai lưới. ArchUnit đỏ nếu service cài driving port mà không có `@PreAuthorize` (mặc định từ chối, G8.03 §3). Test ma trận đỏ nếu driving port không có dòng trong bảng (G8.03 §11.3). Phải quyết định ai được gọi thì mới merge được.
</details>
<details><summary>Luật URL đã có, sao còn <code>@PreAuthorize</code> trên use case?</summary>

Luật URL chỉ thô: "vào khu admin cần ADMIN hoặc STAFF". Phân biệt đọc/ghi nằm ở use case, vì job, queue hay một adapter khác sau này cũng gọi use case mà không đi qua URL.
</details>

### CAT-27 · STAFF được xem sản phẩm ✅
- **Bài:** G8.03 §4.2; G8.01 §2.2 (quyền tối thiểu)
- **Học được:** cấp quyền đọc và quyền ghi riêng cho từng vai trò.
- **Bẫy:** sửa CAT-26 bằng cách chặn STAFF khỏi cả khu admin. STAFF mất luôn quyền tra mã SKU mà việc nhập kho cần.
- **Kiểm chứng:** `CatalogAccessMatrixTest#BR54_eachRoleMayCallOnlyItsUseCases`, `ProductAdminApiIT#BR54_staffCanReadAProduct`, `ProductAdminApiIT#BR54_staffCanListProducts`. Ma trận có một dòng cho từng method của driving port, nên `listProducts` có dòng riêng.

<details><summary>Quyền tối thiểu nghĩa là gì ở đây?</summary>

STAFF cần tra mã SKU để nhập kho, nên được đọc. STAFF không cần sửa giá, nên không được ghi.
</details>

---

## 3. Ảnh sản phẩm (IMG)

### IMG-01 · Tải ảnh lên ✅
- **Bài:** G6.04 §5.1–5.2; G3.07 §4 (port cho lưu trữ); G3.10
- **Học được:** đặt lưu trữ file sau một driven port, để đổi ổ đĩa local sang object storage không đụng tới application; viết ADR có lựa chọn bị loại và điều kiện xem lại (ADR-0012).
- **Bẫy:**
  - lưu ảnh dạng `bytea` trong PostgreSQL: database phình to, backup chậm, và không đưa được lên CDN;
  - kiểu `MultipartFile` của Spring đi vào use case: application phụ thuộc HTTP. Use case nhận `ImageFileInput` (cỡ và cách mở stream), web bọc `MultipartFile` lại;
  - chọn công cụ thay R2 mà không kiểm còn tải được không: MinIO đã ngừng phát hành image Docker công khai (cuối 2025), `minio/minio` không kéo được nữa. Dùng `adobe/s3mock`, ghim phiên bản.
- **Kiểm chứng:** `ProductImageRulesTest#IMG01_aNewImageGoesLastAndTheProductCountsAsChanged`, `AddImageServiceTest#IMG01_storesTheFileThenSavesTheProductWithTheImageLast`, `ProductImageApiIT#IMG01_imagesGoLastAndTheStorefrontCanLoadTheOriginal`

<details><summary>Lưu file trước hay lưu dòng database trước?</summary>

Đây là bài toán ghi hai nơi (G9.05 §2). Lưu file trước rồi mới lưu dòng: nếu bước sau hỏng thì chỉ còn một file mồ côi, dọn được bằng job. Làm ngược lại thì có dòng trỏ tới file không tồn tại.

Nhưng luật của aggregate (đủ 8 ảnh chưa, `If-Match` còn đúng không) phải kiểm **trước** khi lưu file, nếu không mỗi request bị từ chối lại để lại một file mồ côi. Thứ tự trong `AddImageService`: nhận diện định dạng → kiểm phiên bản và luật → lưu file → lưu dòng. Đã thử đảo hai bước giữa: `AddImageServiceTest#IMG04_aFullColourwayStoresNothing` đỏ.
</details>
<details><summary>Test tích hợp không có R2 thì kiểm "đã lưu" bằng gì?</summary>

Một dịch vụ nói API S3 chạy trong Testcontainers (S3Mock). Test hỏi thẳng bucket "có bao nhiêu file dưới `products/<id>/`", nên chứng minh được cả "request bị từ chối thì không có file nào". Giới hạn: S3Mock không kiểm access key và quyền, nên cấu hình sai của R2 chỉ lộ ra khi thử trên staging.
</details>

### IMG-02 · File quá 5 MB thì 413 ✅
- **Bài:** G8.05 §2.4; G4.01 §5
- **Học được:** chặn kích thước ở biên (`spring.servlet.multipart.max-file-size`), trước khi code đọc file.
- **Bẫy:**
  - đọc cả file vào `byte[]` rồi mới kiểm. Kẻ tấn công gửi file 2 GB là hết RAM;
  - server trả 413 rồi đóng kết nối trong lúc client còn gửi nốt phần file: client nhận "connection aborted" thay vì 413. Tomcat đóng kết nối sau 413 và không đọc tiếp phần còn lại nếu vượt `max-swallow-size`. Đặt `server.tomcat.max-swallow-size: 8MB` (lớn hơn giới hạn request 6 MB một chút) thì client nhận đúng 413. Đã thử bỏ dòng đó: test tích hợp đỏ với lỗi kết nối.
- **Kiểm chứng:** `ProductImageApiIT#IMG02_aFileOver5MbIs413AndNothingIsStored`

<details><summary>Vì sao kiểm kích thước ở cấu hình server mà không ở code?</summary>

Khi request tới code thì file đã được đọc. Giới hạn ở tầng nhận request mới chặn được trước khi tốn tài nguyên.
</details>

### IMG-03 · Chỉ nhận JPEG, PNG, WebP ✅
- **Bài:** G8.05 §2.2; G8.01 §6.5
- **Học được:** nhận diện loại file bằng magic bytes theo allowlist (`ImageType.detect`, 12 byte đầu); lưu file với `Content-Type` lấy từ loại đã nhận diện.
- **Bẫy:**
  - tin phần mở rộng `.jpg` hoặc header `Content-Type`. Cả hai do client tự đặt;
  - WebP chỉ kiểm `RIFF` ở đầu: file âm thanh WAV cũng bắt đầu bằng `RIFF`. Phải kiểm thêm `WEBP` ở byte 8.
- **Kiểm chứng:** `ImageTypeTest`, `AddImageServiceTest#IMG03_aFileThatIsNotAnImageIsRefusedBeforeAnythingIsStored`, `ProductImageAdminControllerTest#IMG03_contentThatIsNotAnImageIs415WithItsCode`, `ProductImageApiIT#IMG03_aPageDisguisedAsAPngIs415AndNothingIsStored`

<details><summary>Vì sao allowlist mà không blocklist?</summary>

Blocklist phải liệt kê mọi loại nguy hiểm và luôn thiếu một loại mới. Allowlist chỉ cần liệt kê thứ mình cần.
</details>
<details><summary>Kẻ tấn công làm được gì nếu server tin <code>Content-Type</code>?</summary>

Tải lên một file HTML/SVG có script với nhãn `image/png`. Nếu file được phục vụ lại cùng domain, đó là stored XSS.
</details>

### IMG-04 · Tối đa 8 ảnh ✅
- **Bài:** G8.05 §2.4; G3.09 §4
- **Học được:** đặt giới hạn số lượng trong aggregate, vừa là luật nghiệp vụ vừa là giới hạn tài nguyên; đưa giá trị ⚙ vào `CatalogPolicy` và chặn cấu hình vô lý lúc khởi động.
- **Bẫy:** cho phép cấu hình trần dưới 3: không phối màu nào đủ ảnh để đăng bán (CAT-20). `CatalogProperties` đặt `@Min(3)`.
- **Kiểm chứng:** `ProductImageRulesTest#IMG04_aColourwayTakesAtMostEightImages`, `AddImageServiceTest#IMG04_aFullColourwayStoresNothing`, `CatalogPropertiesTest#IMG04_anImageCapBelowThePublishingMinimumStopsStartup`

<details><summary>Hai request tải ảnh thứ 8 cùng lúc thì sao?</summary>

Cả hai cùng thấy 7 ảnh. Optimistic lock trên phiên bản sản phẩm (IMG-10) chặn request thứ hai bằng 412.
</details>

### IMG-05 · Alt text ✅
- **Bài:** G3.09 §10.2
- **Học được:** đặt giá trị mặc định có nghĩa trong domain thay vì để trống.
- **Bẫy:** ghép "tên – màu" mà quên giới hạn: tên sản phẩm dài thì alt mặc định vượt 150 ký tự và database từ chối. Domain cắt xuống 150.
- **Kiểm chứng:** `ProductImageRulesTest#IMG05_withoutAltTheImageIsDescribedAsProductAndColour`, `ProductImageRulesTest#IMG05_aDefaultAltNeverExceeds150Characters`, `ProductImageAdminControllerTest#IMG05_anAltLongerThan150CharactersIs400`

<details><summary>Vì sao bắt buộc có alt?</summary>

Trình đọc màn hình dùng alt để đọc cho người khiếm thị (NFR-08). Alt cũng giúp tìm kiếm ảnh. Alt mặc định "tên – màu" tốt hơn alt rỗng.
</details>

### IMG-06 · Đổi thứ tự ảnh ✅
- **Bài:** G4.01 §3, §4; G5.01 §5.4
- **Học được:**
  - thiết kế thao tác "đặt lại cả thứ tự" idempotent: `PUT …/images/order` nhận cả danh sách ID;
  - kiểm danh sách đầu vào là một hoán vị, và báo riêng ID thiếu, ID lạ, ID trùng để admin biết sửa gì;
  - gửi lại đúng thứ tự hiện tại không phải là một thay đổi: sản phẩm không đổi `updatedAt`, Hibernate không thấy gì bẩn, ETag giữ nguyên.
- **Bẫy:**
  - API "chuyển ảnh X lên một bậc". Gửi lại là chuyển thêm một bậc nữa;
  - chỉ so số phần tử: `[C, A, C]` có đủ 3 phần tử nhưng thiếu B. Test trùng ID kiểm cả mục `duplicates` trong lỗi, nếu không nó vẫn xanh nhờ mục `missing`;
  - ràng buộc duy nhất (variant, vị trí) kiểm ngay từng dòng: đổi chỗ hai ảnh là hai câu `UPDATE`, và giữa chừng hai dòng trùng vị trí. Bảng đặt ràng buộc `DEFERRABLE INITIALLY DEFERRED` từ 2b-3b; `ProductImageApiIT#IMG06_aNewOrderIsSavedAndTheRolesFollowIt` chạy qua database thật nên sẽ đỏ nếu ai bỏ dòng đó.
- **Làm khác bài:** G4.01 §3.1 khuyên lồng tối đa một cấp. URL ở đây lồng `products/{id}/variants/{code}/images`, vì mã phối màu chỉ duy nhất trong một sản phẩm, và giữ giống endpoint `skus` đã có.
- **Kiểm chứng:** `ProductImageRulesTest#IMG06_theImagesTakeTheOrderGivenAndTheProductCountsAsChanged`, `ProductImageRulesTest#IMG06_aListMissingOneImageIsRefusedAndTheOrderStays`, `ProductImageRulesTest#IMG06_aListWithAnImageOfAnotherColourwayIsRefused`, `ProductImageRulesTest#IMG06_anImageNamedTwiceIsRefusedEvenWhenTheCountIsRight`, `ProductImageRulesTest#IMG06_theCurrentOrderAgainIsNotAChange`, `ProductImageAdminControllerTest#IMG06_anOrderThatIsNotAPermutationIs422WithItsCode`, `ProductImageApiIT#IMG06_aNewOrderIsSavedAndTheRolesFollowIt`, `ProductImageApiIT#IMG06_theCurrentOrderAgainKeepsTheETag`, `ProductImageApiIT#IMG06_anOrderMissingAnImageIs422AndTheETagStays`

<details><summary>Vì sao gửi cả danh sách ID mà không gửi "ảnh X sang vị trí 3"?</summary>

Danh sách đầy đủ là idempotent: gửi hai lần ra cùng kết quả. Lệnh dịch chuyển phụ thuộc trạng thái trước, gửi lại là sai.
</details>
<details><summary>Kiểm "đúng là một hoán vị" thế nào cho gọn?</summary>

Cùng số phần tử, không trùng, và tập ID bằng tập ID hiện có. Ba trường hợp biên cần test: thiếu, thừa, trùng.
</details>

### IMG-07 · Ảnh chính và ảnh rê chuột ✅
- **Bài:** G0.17 §5 (mỗi sự thật một chỗ)
- **Học được:** suy vai trò của ảnh từ vị trí thay vì lưu thêm cờ. `ImageRole.at(position)` ra `MAIN`, `HOVER`, `GALLERY`; API trả `role` cho từng ảnh để client không phải tự nhớ quy ước "ảnh đầu là ảnh chính". Trường này chỉ để đọc: muốn đổi ảnh chính thì đổi thứ tự (IMG-06).
- **Bẫy:** cho client gửi `role` khi sửa. Khi đó có hai cách nói cùng một điều, và chúng có thể mâu thuẫn.
- **Kiểm chứng:** `ImageRoleTest#IMG07_theFirstImageIsMainTheSecondHoverAndTheRestGallery`, `ReorderImagesServiceTest#IMG07_theImageMovedFirstBecomesTheMainOneAndTheOldMainTheHover`, `ProductImageApiIT#IMG06_aNewOrderIsSavedAndTheRolesFollowIt`

<details><summary>Vì sao không lưu cờ <code>is_primary</code>?</summary>

Cờ và thứ tự có thể lệch nhau (hai ảnh cùng là chính, hoặc không ảnh nào). Suy từ vị trí thì không thể lệch.
</details>

### IMG-08 · Không xóa ảnh xuống dưới 3 khi đang bán ✅
- **Bài:** G3.09 §4.1; G0.03 §6; G9.05 §2–3
- **Học được:**
  - giữ bất biến của trạng thái `ACTIVE` sau mọi thao tác, không chỉ lúc đăng bán. Ngưỡng ⚙3 là một giá trị cấu hình (`min-images-per-variant`) mà CAT-20 sẽ dùng lại, nên hai luật không thể lệch nhau;
  - xóa file ngoài transaction: service phát event `ImageRemoved`, Spring Modulith ghi event vào `event_publication` **cùng transaction** với việc xóa dòng (outbox, ADR-0004), và `ImageFileCleaner` xóa file sau commit trên thread riêng. Rollback thì không có event, nên không xóa nhầm file của ảnh vẫn còn.
- **Bẫy:**
  - chỉ kiểm điều kiện lúc đăng bán, rồi cho xóa ảnh tùy ý sau đó;
  - xóa file trên S3 ngay trong use case: nếu commit hỏng sau đó (412 lúc flush, mất kết nối), dòng vẫn còn mà file đã mất, khách thấy ảnh vỡ;
  - "xóa sau commit, lỗi thì ghi log": process chết giữa commit và lệnh xóa thì file mồ côi mãi (kịch bản D, E của G9.05 §2). Outbox giữ event chưa xong để worker gửi lại;
  - quên `@EnableAsync`: `@ApplicationModuleListener` vẫn chạy sau commit nhưng trên thread của request, nên admin phải chờ cả lệnh xóa trên S3. Repo chưa bật async trước slice này;
  - listener không idempotent. Event có thể đến hai lần; S3 trả 204 cho key không còn, nên xóa lại vô hại (`S3ImageStorageAdapterIT` kiểm trên S3 thật).
- **Làm khác bài:** G9.05 §3 tự viết bảng outbox và một job đọc nó. Ở đây dùng Event Publication Registry có sẵn của Spring Modulith, như ADR-0004 đã chọn.
- **Kiểm chứng:** `ProductImageRulesTest#IMG08_aColourwayOfAProductOnSaleKeepsAtLeastThreeImages`, `ProductImageRulesTest#IMG08_aProductOnSaleMayGoDownToThreeImages`, `ProductImageRulesTest#IMG08_aDraftMayRemoveItsLastImage`, `ProductImageRulesTest#IMG08_anImageThatIsNotInTheColourwayIsNotFound`, `ProductImageRulesTest#IMG07_removingTheMainImageMakesTheHoverImageTheMainOne`, `RemoveImageServiceTest#IMG08_removesTheImageAndAnnouncesItsFileWithoutDeletingIt`, `RemoveImageServiceTest#IMG08_aRefusedRemovalAnnouncesNothing`, `ImageFileCleanerTest#IMG08_deletesTheFileEveryTimeTheEventArrives`, `S3ImageStorageAdapterIT#IMG08_aDeletedFileIsGoneAndDeletingItAgainSucceeds`, `ProductImageApiIT#IMG08_aRemovedImageLeavesTheListAndThenTheBucket`, `ProductImageApiIT#IMG08_aColourwayOfAProductOnSaleKeepsItsThreeImagesAndFiles`, `CatalogPropertiesTest#IMG08_theMinimumToKeepComesFromConfiguration`

<details><summary>Vì sao luật này cùng gốc với CAT-20?</summary>

CAT-20 kiểm lúc bước vào `ACTIVE`; IMG-08 giữ điều đó trong suốt thời gian ở `ACTIVE`. Một bất biến phải đúng ở mọi thời điểm, không chỉ ở cửa vào.
</details>

### IMG-09 · Trả URL ảnh gốc ✅
- **Bài:** G6.04 §5.3; G9.01 §7
- **Học được:** tách "lưu ảnh" khỏi "phục vụ ảnh": backend trả URL, CDN hoặc storefront lo đổi định dạng và kích thước. Key không bao giờ đổi nội dung (mỗi lần tải là một ID mới), nên ghi `Cache-Control: public, max-age=31536000, immutable`.
- **Làm khác bài:** G6.04 §5.3 dùng bucket riêng tư và presigned URL cho vé PDF. Ảnh sản phẩm là nội dung công khai, và URL ký có hạn thì CDN không cache được, nên bucket cho đọc công khai (ADR-0012).
- **Kiểm chứng:** `ProductImageApiIT#IMG01_imagesGoLastAndTheStorefrontCanLoadTheOriginal` (tải URL về được, đúng nội dung, đúng `Content-Type` và `Cache-Control`)

<details><summary>Vì sao không để backend tạo sẵn ảnh nhiều kích thước?</summary>

Mỗi thiết kế giao diện mới cần một kích thước mới. Đổi kích thước lúc phục vụ (có cache) linh hoạt hơn và không phải xử lý lại toàn bộ ảnh cũ.
</details>

### IMG-10 · Ảnh cũng theo phiên bản sản phẩm ✅
- **Bài:** G4.07 §5.6; G3.09 §6.2
- **Học được:** áp lại cơ chế ETag/If-Match cho tài nguyên con.
- **Bẫy:** kiểm phiên bản sau khi đã lưu file: request cũ bị 412 nhưng file vẫn nằm trong bucket. Kiểm trước, lưu sau.
- **Kiểm chứng:** thêm ảnh: `AddImageServiceTest#IMG10_anOutdatedVersionStoresNothing`, `ProductImageAdminControllerTest#IMG10_withoutIfMatchIs428`, `ProductImageApiIT#IMG10_anUploadAgainstAnOutdatedETagIs412AndNothingIsStored`. Đổi thứ tự: `ReorderImagesServiceTest#IMG10_anOutdatedVersionChangesNothing`, `ProductImageAdminControllerTest#IMG10_aReorderWithoutIfMatchIs428`, `ProductImageApiIT#IMG10_aReorderAgainstAnOutdatedETagIs412`. Xóa: `RemoveImageServiceTest#IMG10_anOutdatedVersionChangesNothing`, `ProductImageAdminControllerTest#IMG10_aRemovalWithoutIfMatchIs428`, `ProductImageApiIT#IMG10_aRemovalAgainstAnOutdatedETagIs412AndKeepsTheFile`.

<details><summary>Ảnh là file, sao phải tăng phiên bản sản phẩm?</summary>

Danh sách ảnh là một phần của aggregate (luật 3–8 ảnh, thứ tự). Đổi nó mà không tăng phiên bản thì hai admin sửa đồng thời sẽ ghi đè nhau.
</details>

---

## 4. Tồn kho (INV)

### INV-01 · Nhập hàng ✅
- **Bài:** G4.07 §4; G4.06 §5.5
- **Học được:** cộng tồn bằng một câu `UPDATE ... SET on_hand = on_hand + ?`, không đọc rồi ghi.
- **Bẫy:** đọc tồn vào Java, cộng, rồi ghi lại. Hai lần nhập cùng lúc làm mất một lần.
- **Kiểm chứng:** `StockChangeTest#INV01_aReceiptAddsStock`, `StockApiIT#INV01_INV02_staffReceivesThenAdjustsAndEachAnswerCarriesTheNewStock`

<details><summary>Vì sao <code>on_hand = on_hand + 5</code> trong SQL an toàn mà <code>setOnHand(get + 5)</code> thì không?</summary>

Câu SQL đọc và ghi trong một bước, dưới khóa dòng; lần ghi thứ hai chờ lần đầu commit rồi cộng trên giá trị mới (G4.07 §4.3). Bản Java đọc ở hai thời điểm khác nhau (G0.15 §4).
</details>

### INV-02 · Điều chỉnh tồn ✅
- **Bài:** G0.15 §4; G4.07 §4
- **Học được:** dùng chung một cơ chế cập nhật có điều kiện cho số dương và số âm.
- **Kiểm chứng:** `StockChangeTest#INV02_anAdjustmentMayAddOrTakeAway`, `StockChangeTest#INV02_aChangeOfZeroIsRefused`, `StockApiIT#INV01_INV02_staffReceivesThenAdjustsAndEachAnswerCarriesTheNewStock`

<details><summary>Vì sao gửi "số thay đổi" (+3, −2) mà không gửi "tồn mới" (= 15)?</summary>

"Tồn mới" ghi đè: hai người cùng điều chỉnh thì một người mất. "Số thay đổi" cộng dồn được và để lại nhật ký có nghĩa.
</details>

### INV-03 · Lý do điều chỉnh ✅
- **Bài:** G0.01 §5; G0.03 §6.2
- **Học được:** mô hình lý do bằng enum, và luật "ghi chú bắt buộc khi `OTHER`" trong một value object.
- **Bẫy:** để `RECEIPT` nhận số âm: "nhập hàng −5" làm báo cáo nhập kho sai. `StockChange` chặn luôn.
- **Kiểm chứng:** `StockChangeTest#INV03_aReceiptNeverTakesStockAway`, `StockChangeTest#INV03_otherNeedsANote`, `StockAdminControllerTest#INV03_anUnknownReasonOrALongNoteIs400`, `StockApiIT#INV03_otherWithoutANoteIs422`

<details><summary>Vì sao enum mà không cho gõ tự do?</summary>

Báo cáo cần đếm theo lý do (bao nhiêu hàng hư hỏng tháng này). Chữ tự do thì "hỏng", "hư", "damaged" thành ba nhóm.
</details>

### INV-04 · Không giảm dưới số đang giữ ✅
- **Bài:** G4.07 §4.4; G4.06 §7.1
- **Học được:** viết điều kiện vào `WHERE` (`on_hand + ? >= reserved`) và kiểm số dòng bị ảnh hưởng để biết thành công hay bị từ chối.
- **Bẫy:** không kiểm số dòng. `UPDATE` không khớp dòng nào vẫn chạy "thành công".
- **Kiểm chứng:** `RecordStockMovementServiceTest#INV04_aRefusedUpdateBecomesStockBelowReserved`, `StockApiIT#INV04_goingBelowZeroIs422AndChangesNothing`, `StockApiIT#INV04_goingBelowWhatIsReservedIs422`, `StockApiIT#INV04_aFirstChangeThatGoesNegativeLeavesNoRow`

<details><summary>Số dòng bằng 0 có thể vì hai lý do. Phân biệt thế nào?</summary>

SKU không tồn tại, hoặc điều kiện tồn bị vi phạm. Đọc lại dòng đó (hoặc kiểm SKU trước) để trả 404 hay 422 cho đúng.
</details>

### INV-05 · Nhật ký tồn kho chỉ ghi thêm ✅
- **Bài:** G4.06 §2, §3; G7.01 §5
- **Học được:** ghi nhật ký trong cùng transaction với thay đổi tồn, để không bao giờ có một bên mà thiếu bên kia.
- **Bẫy:** ghi nhật ký sau commit. Crash ở giữa là tồn đổi mà không có dấu vết.
- **Kiểm chứng:** `RecordStockMovementServiceTest#INV05_writesWhoWhatWhyAndWhenAndAnswersTheNewStock`, `StockApiIT#INV05_eachChangeLeavesOneLedgerLineWithEveryField`, `StockApiIT#INV05_theLedgerCannotBeChangedOrDeleted` (trigger chặn `UPDATE`, `DELETE`, `TRUNCATE`)

<details><summary>Có nhật ký rồi, sao còn lưu cột <code>on_hand</code>?</summary>

Cộng toàn bộ nhật ký mỗi lần đọc thì chậm dần. Cột `on_hand` là bản tổng hợp; nhật ký là bằng chứng và dùng để đối soát. Đây là phi chuẩn hóa có chủ đích (G0.17 §5.8).
</details>
<details><summary>Chặn sửa, xóa nhật ký ở đâu?</summary>

Ở code (không có use case sửa) và ở database (quyền chỉ `INSERT` cho user của app, hoặc trigger chặn). Chỉ chặn ở code thì script tay vẫn sửa được.
</details>

### INV-06 · Điều chỉnh đồng thời không mất ✅
- **Bài:** G0.15 §2, §4; G5.03 §7; G4.06 §5.5
- **Học được:** viết test nhiều luồng với `CountDownLatch` trên PostgreSQL thật, và kiểm tổng cuối cùng.
- **Bẫy:** test bằng H2 hoặc mock. Khóa dòng là hành vi của database thật.
- **Kiểm chứng:** `StockApiIT#INV06_fiftyChangesAtOnceAreAllKept`. Đã thử phá: đổi adapter sang đọc `on_hand` rồi ghi tổng mới thì test đỏ, 121 thay vì 125 (mất 4 trên 50 thay đổi).

<details><summary>Sản phẩm dùng optimistic lock, sao tồn kho lại không?</summary>

Tồn kho bị ghi rất thường xuyên và cùng lúc (nhập kho, đặt hàng). Optimistic lock sẽ làm phần lớn request bị 412 rồi phải thử lại. Cập nhật có điều kiện cho mọi request cùng thành công mà không mất gì.
</details>
<details><summary>Test 50 luồng chạy xanh có đủ không?</summary>

Chưa phải chứng minh (G5.03 §7.3). Nhưng nếu bỏ điều kiện nguyên tử đi mà test vẫn xanh thì test vô dụng: hãy thử phá code để chắc test bắt được lỗi.
</details>
<details><summary>SKU chưa từng nhập kho thì <code>UPDATE</code> không có dòng nào để khóa. Làm sao?</summary>

Trước câu `UPDATE`, chạy `INSERT ... VALUES (sku, 0, 0) ON CONFLICT DO NOTHING`. Hai lần nhập đầu tiên cùng lúc: một bên insert, bên kia không làm gì, rồi cả hai cùng `UPDATE` trên một dòng có khóa. Nếu thay đổi bị từ chối, transaction rollback luôn dòng 0 vừa tạo (`StockApiIT#INV04_aFirstChangeThatGoesNegativeLeavesNoRow`).
</details>

### INV-07 · Idempotency key ✅
- **Bài:** G4.12 §1–3, §6; G4.01 §4.2–4.3
- **Học được:** bảng `platform.idempotency_keys` lưu key, phạm vi (người gọi), hash nội dung và kết quả. Chiếm key bằng `INSERT … ON CONFLICT DO NOTHING` **trong cùng transaction** với việc đổi tồn (ADR-0014); gửi lại thì trả kết quả cũ.
- **Bẫy:**
  - Chỉ lưu key mà không lưu hash nội dung, nên client dùng lại key cho request khác vẫn được "trả lại kết quả cũ" sai.
  - Hash thiếu một trường (ví dụ ghi chú) thì hai request khác nhau bị coi là một. Ghép các trường bằng một ký tự phân cách không xuất hiện trong dữ liệu, và phân biệt "không có" với chữ `"null"`.
  - Ghi nhận key ngoài transaction (filter) thì phải thêm trạng thái `IN_PROGRESS`, trả 409 và gỡ key kẹt khi server sập.
- **Kiểm chứng:** `StockApiIT#INV07_tenRetriesAtOnceAddOnce` (10 luồng cùng key: tồn tăng một lần, nhật ký một dòng), `StockApiIT#INV07_theSameKeyTwiceAddsOnceAndAnswersTheSame`, `StockApiIT#INV07_theSameKeyWithAnotherChangeIs422`, `StockApiIT#INV07_aRefusedChangeDoesNotUseUpItsKey`, `RecordStockMovementServiceTest#INV07_theSameKeyWithAnyOtherFieldIsAnotherRequest`. Thử phá: bỏ so hash thì test 422 đỏ; bỏ bước `claim` thì ba test INV-07 đỏ, kể cả test 10 luồng.

<details><summary>Vì sao nhập kho cần idempotency key mà sửa sản phẩm thì không?</summary>

Sửa sản phẩm đã có `If-Match`: gửi lại lần hai bị 412 vì phiên bản đã đổi. Nhập kho là phép cộng; gửi lại vì mạng đứt là cộng hai lần.
</details>
<details><summary>Hai request cùng key tới cùng lúc thì sao?</summary>

Cả hai chưa thấy key. Request đầu chèn được dòng key; request sau chèn cùng khóa chính nên **chờ** request đầu commit, rồi `ON CONFLICT DO NOTHING` không chèn gì và đọc ra kết quả đã lưu. Vì key nằm trong cùng transaction, không cần trạng thái `IN_PROGRESS` hay trả 409 như bài G4.12 §6.4.
</details>
<details><summary>Lần đầu bị 422 thì gửi lại cùng key có bị trả lại 422 mãi không?</summary>

Không. Lần bị từ chối rollback cả dòng key, nên lần gửi lại chạy lại từ đầu. An toàn vì lần bị từ chối chưa đổi gì (G4.12 §6.4, cách thứ hai).
</details>

### INV-08 · SKU phải có trong catalog ✅
- **Bài:** G3.08 §3.2, §3.4; G3.09 §11.4
- **Học được:** để module `inventory` hỏi `catalog` qua API công khai của module, không đọc bảng của nó.
- **Bẫy:** `JOIN` thẳng sang bảng `skus` của catalog. Chạy được hôm nay, nhưng hai module đã dính chặt vào nhau.
- **Kiểm chứng:** `RecordStockMovementServiceTest#INV08_anUnknownSizeIs404AndNothingIsWritten`, `StockApiIT#INV08_aSizeTheCatalogDoesNotKnowIs404`, `ModularityTest`

<details><summary>Vì sao không dùng khóa ngoại từ <code>stock</code> sang <code>skus</code>?</summary>

Khóa ngoại là cách đơn giản nhất, nhưng buộc hai module chung một database mãi mãi. SRS để câu hỏi này cho Q-S3; hãy cân nhắc và ghi lý do vào ADR. Đã chốt ở ADR-0013: hỏi qua `catalog.CatalogApi`.
</details>
<details><summary>Kiểm SKU trước hay kiểm số thay đổi trước?</summary>

SKU trước. SKU nằm trên URL: tài nguyên không có thì trả 404, dù body sai gì. Kiểm body trước thì một mã SKU gõ sai lại nhận về "số thay đổi phải khác 0", làm người dùng sửa nhầm chỗ.
</details>

### INV-09 · Xem tồn và nhật ký ✅
- **Bài:** G4.01 §8; G4.05 §5.4
- **Học được:** phân trang nhật ký "mới nhất trước" bằng con trỏ trên `(occurred_at, id)` và index `(sku_id, occurred_at DESC, id DESC)` cùng thứ tự với câu truy vấn. Lấy dư một dòng để biết còn trang sau, không cần đếm cả nhật ký.
- **Bẫy:**
  - Dùng `page`/`size`: có người nhập kho trong lúc đang xem trang 1 thì trang 2 lặp lại một dòng đã thấy.
  - Viết con trỏ bằng `<=` thay vì `<`: dòng cuối trang trước bị lặp ở đầu trang sau.
  - Thử `EXPLAIN` bằng `gen_random_uuid()` hay `now()`: hàm volatile không dùng làm điều kiện tìm trong index được, nên kế hoạch có thêm bước `Sort` và trông như index vô dụng. Câu thật dùng tham số, phải thử bằng hằng số.
- **Kiểm chứng:** `StockApiIT#INV09_pagesGoNewestFirstAndNeverRepeatALineWhileNewOnesArrive` (chèn dòng mới giữa hai trang, không lặp), `StockQueryPlansIT#INV09_aLedgerPageIsReadThroughItsIndex` (kế hoạch dùng index, không có `Sort`), `StockApiIT#INV09_aSizeNeverReceivedShowsZeroAndAnUnknownCodeIs404`, `StockQueryControllerTest#INV09_aCursorWeDidNotHandOutIs400`. Thử phá: đổi `<` thành `<=` thì test lật trang đỏ.

<details><summary>Vì sao "có thể bán" là số tính ra mà không phải cột riêng?</summary>

`available = on_hand − reserved`. Lưu riêng thì có ba con số phải luôn khớp nhau, và sớm muộn sẽ lệch.
</details>

### INV-10 · Danh sách sắp hết hàng ✅
- **Bài:** G4.05 §7.3; G4.04 §6
- **Học được:** lọc và sắp theo `on_hand - reserved` bằng index biểu thức `ix_stock_items_available ((on_hand - reserved), sku_id)`; nhãn sản phẩm lấy từ catalog **một lần cho cả trang** (`CatalogApi.describe`), không một lần mỗi dòng.
- **Bẫy:**
  - Viết lệch biểu thức (`reserved - on_hand >= -5`): kết quả vẫn đúng, nên test chức năng không bắt được. Kế hoạch vẫn ghi `Index Scan using ix_stock_items_available` vì `ORDER BY` khớp index, nhưng điều kiện thành `Filter` và đọc hết index. Phải kiểm `Index Cond`, không chỉ tên index.
  - Test `EXPLAIN` trên một câu SQL chép tay: adapter đổi mà test không đổi theo. Test phải `EXPLAIN` đúng chuỗi SQL của adapter.
  - Gọi catalog trong vòng lặp từng dòng: 24 dòng thành 24 lời gọi (N+1).
- **Kiểm chứng:** `StockApiIT#INV10_listsSizesAtOrBelowTheThresholdFewestFirst` (biên 5 và 6, có `reserved`, size chưa nhập không hiện), `StockQueryPlansIT#INV10_theLowStockListIsReadThroughItsExpressionIndex`, `StockQueryServiceTest#INV10_theCatalogNamesAWholePageInOneCall`, `StockQueryServiceTest#INV10_asksForSizesAtOrBelowTheConfiguredThreshold`. Thử phá: viết lệch biểu thức thì test kế hoạch đỏ (kế hoạch ra `Filter` thay vì `Index Cond`).

<details><summary><code>WHERE on_hand - reserved <= 5</code> có dùng được index trên <code>on_hand</code> không?</summary>

Không, vì điều kiện nằm trên biểu thức chứ không trên cột. Cần index biểu thức trên `(on_hand - reserved)` (G4.05 §7.3), hoặc chấp nhận quét nếu bảng nhỏ.
</details>

### INV-11 · Ba mức tình trạng cho khách ✅
- **Bài:** G8.05 §7; G5.01 §5.4, §7
- **Học được:** trả mức (`IN_STOCK`, `LOW_STOCK`, `OUT_OF_STOCK`) thay cho số thật, và test các giá trị biên bằng `@CsvSource`. Endpoint công khai vẫn khai báo `@PreAuthorize(Permissions.PUBLIC)`: mọi use case nói rõ ai được gọi, nên quên khai báo là build đỏ chứ không phải cửa mở.
- **Bẫy:**
  - Test 0 và 100 mà bỏ 3 và 4, đúng chỗ ranh giới hay sai lệch một đơn vị.
  - Tính mức theo `on_hand` thay vì `available`: size có 5 cái nhưng 2 cái đã giữ cho đơn thì khách chỉ mua được 3.
  - Trả 403 hoặc mã lỗi riêng cho phối màu nháp: kẻ dò mã biết được sản phẩm sắp ra. Nháp, đã lưu trữ và không tồn tại đều trả 404 `VARIANT_NOT_FOUND`.
  - Bỏ sót size chưa từng nhập kho: không có dòng tồn, nhưng vẫn phải hiện là `OUT_OF_STOCK`.
  - DTO dùng enum của domain thì tầng web phải import domain. DTO mang tên mức (chuỗi), web đổi sang `ApiStockStatus`.
- **Kiểm chứng:** `StockStatusTest#INV11_theStatusFollowsTheAvailableCount` (biên -2, 0, 1, 3, 4, 50), `AvailabilityQueryServiceTest` (thứ tự size, ngưỡng đọc từ cấu hình, 404 không đọc tồn), `AvailabilityApiIT#INV11_aGuestSeesAStatusPerSizeInSizeOrder`, `AvailabilityApiIT#INV11_unknownDraftAndArchivedColourwaysAre404`, dòng `AvailabilityQueryUseCase#getAvailability` trong `InventoryAccessMatrixTest` (cả bốn vai, kể cả khách chưa đăng nhập, đều được). Thử phá: đổi `<=` thành `<` thì 3 test đỏ; bỏ điều kiện `p.status = 'ACTIVE'` thì test 404 đỏ.

<details><summary>Số tồn thật không phải dữ liệu cá nhân, sao phải giấu?</summary>

Đối thủ theo dõi số tồn theo thời gian là tính được doanh số từng mẫu. Đây là "lộ nhiều hơn cần thiết" (G8.05 §7, OWASP API3).
</details>
<details><summary>Những giá trị nào cần test?</summary>

0, 1, 3, 4: hai phía của mỗi ranh giới. Đổi ngưỡng từ 3 sang 5 thì chỉ các test biên đổi.
</details>

### INV-12 · Tình trạng size luôn mới ✅
- **Bài:** G9.03 §5, §7.6; G4.10 §5
- **Học được:** quyết định chỗ nào phải đọc dữ liệu tức thời (khách sắp bấm mua), chỗ nào chấp nhận trễ (danh sách). Tình trạng size là endpoint riêng, không nằm trong chi tiết sản phẩm, nên chi tiết sản phẩm sau này cache được mà tình trạng size vẫn mới. Đọc hai câu SQL cho cả phối màu (danh sách size, rồi tồn của mọi size một lượt), không phải một câu cho mỗi size.
- **Bẫy:**
  - Cache tình trạng size cùng với chi tiết sản phẩm. Khách thấy "còn hàng", bấm mua thì báo hết.
  - Không ghi `Cache-Control`: trình duyệt hoặc proxy có thể giữ câu trả lời cũ. Spring Security mặc định đã thêm `no-store`, nhưng controller vẫn ghi rõ `CacheControl.noStore()` để ý định không phụ thuộc cấu hình bảo mật; test controller kiểm đúng giá trị `no-store`.
- **Kiểm chứng:** `AvailabilityApiIT#INV12_aReceiptShowsOnTheNextReadAndTheAnswerIsNotStored` (hết hàng → nhập 1 → đọc lại thấy `LOW_STOCK`, header có `no-store`), `AvailabilityApiIT#INV12_theAnswerCarriesNoCount` (mỗi size chỉ có `skuCode`, `size`, `status`), `AvailabilityControllerTest#INV11_answersAStatusPerSizeToAGuest`.

<details><summary>Vì sao danh sách được trễ 10 giây (BRW-11) mà trang chi tiết thì không?</summary>

Trang chi tiết là bước ngay trước khi thêm vào giỏ; sai ở đây làm khách bực. Danh sách chỉ để duyệt, trễ vài giây không gây hại.
</details>

---

## 5. Danh mục và menu (NAV)

### NAV-01 · Cây danh mục 2 cấp ✅
- **Bài:** G4.04 §8.3; G0.17 §4
- **Học được:** đọc cây từ bảng tự tham chiếu và dựng nó trong bộ nhớ: một câu `SELECT` lấy cả bảng, rồi nhóm loại theo `parent_id`. Tìm một nút theo đường dẫn cũng tìm trong cây đã dựng, nên chỉ có một đường code.
- **Bẫy:**
  - Tìm loại chỉ theo slug cuối (`chay-bo`): `quan-ao/chay-bo` sẽ ra "Chạy bộ" của Giày. Phải so cả đường dẫn.
  - Đường dẫn sai định dạng (`GIAY`) mà đưa vào `CategoryPath` sẽ ném lỗi 500. So chuỗi với cây có sẵn thì mọi đường dẫn lạ đều là 404.
- **Kiểm chứng:** `CategoryMenuServiceTest#NAV01_typesHangUnderTheirGroupInDisplayOrder`, `CategoryApiIT#NAV01_theTreeHasEveryGroupWithItsTypesInOrder` (đúng dữ liệu seed), `CategoryControllerTest#NAV01_answersTheTreeToAGuestAndLetsBrowsersKeepItAMinute`, hai dòng `CategoryMenuUseCase` trong `CatalogAccessMatrixTest` (cả bốn vai đều được).

<details><summary>Cây chỉ 2 cấp, có cần CTE đệ quy không?</summary>

Không. Tải cả bảng (vài chục dòng) rồi nhóm theo cha trong Java là đủ. CTE đệ quy dành cho cây sâu không biết trước (G4.04 §8.3).
</details>

### NAV-02 · Ẩn loại rỗng ✅
- **Bài:** G4.04 §5.3 (`EXISTS`); G4.10 §4.1
- **Học được:** dùng `EXISTS` để hỏi "có ít nhất một" mà không đếm hết; xử lý `UNISEX` thuộc hai giới tính. SQL chỉ trả sự thật (giới tính nào có hàng đang bán); luật "unisex hiện ở Nam và Nữ" nằm ở `Gender.menus()` trong domain, test được bằng JUnit thuần.
- **Bẫy:**
  - `JOIN` rồi `COUNT` để kiểm "có hay không", làm nhân dòng và đếm thừa.
  - Quên lọc `ACTIVE`: sản phẩm nháp làm loại hiện trên menu, khách bấm vào thấy trang trống.
  - Nhóm (Giày) không chứa sản phẩm trực tiếp. Giới tính của nhóm là hợp các giới tính của các loại con.
  - Cache menu ở backend thì phải xóa cache mỗi lần đăng bán hay ngừng bán. Ở 5a chỉ cho trình duyệt giữ 60 giây (`Cache-Control: public, max-age=60`): sản phẩm mới đăng có thể trễ tối đa một phút mới làm loại hiện lên.
- **Kiểm chứng:** `GenderTest` (unisex → Nam và Nữ, không có Trẻ em), `CategoryMenuServiceTest#NAV02_eachNodeListsTheMenusThatShowIt`, `CategoryApiIT#NAV02_aTypeIsInTheMenusOfItsProductsOnSale` (nháp và đã ngừng bán không tính), `CategoryApiIT#NAV02_aTypeLeavesTheMenuWhenItsLastProductStopsSelling`. Thử phá: unisex chỉ còn Nam thì 2 test đỏ; bỏ điều kiện `ACTIVE` trong SQL thì 2 test tích hợp đỏ.

<details><summary>Menu đọc rất nhiều mà ít đổi. Có nên cache?</summary>

Có thể cache với TTL ngắn, hoặc xóa cache khi có sản phẩm đăng bán hay ngừng bán. Đây là chỗ cache-aside đáng giá hơn chi tiết sản phẩm.
</details>

### NAV-03 · Hiểu đường dẫn danh mục ⬜ 7
- **Bài:** G4.01 §3.1
- **Học được:** ánh xạ đường dẫn thân thiện tiếng Việt (`nu`, `tre-em`) sang mã nội bộ (`WOMEN`, `KIDS`).
- **Kiểm chứng:** viết ở slice 7.

<details><summary>Vì sao URL dùng <code>nu</code> mà API dùng <code>WOMEN</code>?</summary>

URL là cho người và cho tìm kiếm; mã nội bộ là hợp đồng giữa các hệ thống. Tách hai thứ thì đổi URL không phá API.
</details>

### NAV-04 · Danh mục không có thì 404 ✅
- **Bài:** G4.01 §5.3
- **Học được:** trả 404 thật để trang không bị tìm kiếm lập chỉ mục như trang rỗng. Mã lỗi riêng `CATEGORY_PATH_NOT_FOUND` (404): khác `CATEGORY_NOT_FOUND` (422), là khi danh mục sai nằm trong body của request quản trị, tức request sai chứ URL không sai.
- **Bẫy:** dùng lại `CATEGORY_NOT_FOUND` cho URL, nên trả 422 thay vì 404.
- **Kiểm chứng:** `CategoryMenuServiceTest#NAV04_aPathThatIsNotInTheTreeIs404`, `CategoryControllerTest#NAV04_anUnknownPathIs404`, `CategoryApiIT#NAV04_aPathThatDoesNotExistIs404` (nhóm sai, loại sai, loại đặt dưới nhóm khác).

<details><summary>Vì sao không trả 200 với danh sách rỗng?</summary>

Danh sách rỗng nghĩa là "danh mục có thật, tạm hết hàng". Đường dẫn sai mà trả 200 rỗng thì không phân biệt được hai trường hợp.
</details>

---

## 6. Danh sách, lọc, sắp xếp (BRW)

### BRW-01 · Mỗi phối màu là một thẻ ⬜ 6
- **Bài:** G9.05 §5.1–5.2; G0.17 §5.8
- **Học được:** thiết kế read model theo đúng hình dạng màn hình cần (một dòng một thẻ), khác với mô hình ghi.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Vì sao không truy vấn thẳng từ bảng sản phẩm, phối màu, SKU, tồn kho?</summary>

Mỗi trang danh sách sẽ phải `JOIN` bốn, năm bảng, tính giá hiện hành và tình trạng size cho từng thẻ. Read model tính sẵn những thứ đó một lần khi dữ liệu đổi.
</details>

### BRW-02 · Nội dung một thẻ ⬜ 6
- **Bài:** G4.01 §7; G4.04 §10.2
- **Học được:** đưa đủ dữ liệu cho một thẻ trong một lần đọc, không N+1.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Giá hiện hành phụ thuộc thời gian. Read model lưu giá thì có sai khi khung sale bắt đầu không?</summary>

Có, nếu chỉ lưu một giá. Lưu đủ giá gốc, giá sale và khung giờ, rồi tính lúc đọc (như CAT-12), hoặc phát sự kiện khi khung giờ bắt đầu.
</details>

### BRW-03 · Các bộ lọc ⬜ 6
- **Bài:** G4.04 §3; G4.05 §5, §7.4; G8.01 §6
- **Học được:** dựng câu truy vấn động mà vẫn tham số hóa toàn bộ.
- **Bẫy:** nối chuỗi tham số vào SQL. Đây là SQL injection (A03).
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Lọc nhiều size cùng lúc nên lưu size thế nào?</summary>

Một mảng `text[]` có index GIN và toán tử `&&` (giao nhau), hoặc một bảng con. Đo bằng `EXPLAIN ANALYZE` để chọn (G4.05 §7.4).
</details>

### BRW-04 · Lọc size chỉ lấy size còn hàng ⬜ 6
- **Bài:** G9.03 §7.6; G4.04 §5.3
- **Học được:** đưa tình trạng tồn vào read model và chấp nhận nó trễ vài giây.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Vì sao lọc size mà trả cả sản phẩm hết size đó là trải nghiệm tệ?</summary>

Khách lọc size M vì chỉ mặc vừa M. Thấy sản phẩm, bấm vào rồi mới biết M hết là mất thời gian và mất lòng tin vào bộ lọc.
</details>

### BRW-05 · OR trong nhóm, AND giữa các nhóm ⬜ 6
- **Bài:** G4.04 §3, §5.2
- **Học được:** dựng `WHERE (a IN ...) AND (b IN ...)` và biết vì sao đây là quy ước của mọi trang thương mại điện tử.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Vì sao trong một nhóm là OR?</summary>

Một thẻ chỉ có một màu. Chọn "Đen" và "Trắng" mà dùng AND thì luôn ra rỗng.
</details>

### BRW-06 · Lọc theo giá hiện hành ⬜ 6
- **Bài:** G4.04 §9; G4.05 §5.3
- **Học được:** lọc trên giá có thể đổi theo thời gian; xử lý hai đầu khoảng là tính.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Lọc theo giá hiện hành bằng SQL thế nào?</summary>

Dùng `CASE WHEN now() BETWEEN sale_start AND sale_end THEN sale_price ELSE list_price END`, cẩn thận với `NULL` (G4.04 §9.2). Biểu thức này không dùng được index thường, cân nhắc lưu sẵn và cập nhật theo sự kiện.
</details>

### BRW-07 · Sắp xếp ổn định ⬜ 6
- **Bài:** G4.01 §8.2–8.4; G4.05 §5.4
- **Học được:** thêm khóa phụ (ID) vào `ORDER BY` để thứ tự giữa các trang không nhảy lung tung.
- **Bẫy:** sắp theo giá mà không có khóa phụ. Hai thẻ cùng giá đổi chỗ giữa hai lần đọc, khách thấy một thẻ hai lần.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Vì sao <code>ORDER BY price</code> không đủ?</summary>

SQL không hứa thứ tự giữa các dòng bằng nhau. Mỗi lần chạy có thể khác, nên phân trang offset sẽ trùng hoặc sót.
</details>

### BRW-08 · Facet ⬜ 6
- **Bài:** G4.04 §6, §8; G4.05 §9
- **Học được:** đếm theo từng giá trị lọc bằng `GROUP BY`, mỗi nhóm lọc tính trên kết quả của các nhóm **khác**.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Vì sao facet "size" bỏ qua bộ lọc size đang chọn?</summary>

Nếu tính cả bộ lọc size thì chọn M xong mọi size khác hiện 0, khách không thể thêm L vào lựa chọn. Facet trả lời câu "chọn thêm giá trị này thì được bao nhiêu thẻ".
</details>
<details><summary>Bảy nhóm lọc là bảy truy vấn. Có chấp nhận được không?</summary>

Gộp được bằng CTE hoặc `GROUPING SETS`. Đo thời gian trước khi tối ưu; BRW-12 là thước đo.
</details>

### BRW-09 · Mọi tham số nằm trên URL ⬜ 7
- **Bài:** G4.01 §2.2 (stateless)
- **Học được:** giữ trạng thái lọc trên URL để chia sẻ, đánh dấu, nhấn Back đều chạy.
- **Kiểm chứng:** viết ở slice 7 (E2E).

<details><summary>Vì sao không giữ bộ lọc trong state của trang?</summary>

Tải lại trang hoặc gửi link cho bạn là mất. URL là state duy nhất trình duyệt và mọi người đều giữ được.
</details>

### BRW-10 · Tham số sai thì bỏ qua ⬜ 6
- **Bài:** G4.01 §9.1; G8.05 §2.2
- **Học được:** thiết kế API "khoan dung khi nhận" cho tham số đọc công khai, mà vẫn allowlist giá trị.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Sao ở đây bỏ qua giá trị sai, còn API quản trị thì báo 400?</summary>

Link danh sách sống rất lâu (bookmark, quảng cáo, tìm kiếm). Một màu bị bỏ khỏi danh sách không được làm hỏng link cũ. API quản trị thì cần báo sai ngay để admin sửa.
</details>

### BRW-11 · Danh sách cập nhật trong 10 giây ⬜ 6
- **Bài:** G9.05 §3, §5.3; G3.08 §6.3–6.4; G3.09 §9
- **Học được:** cập nhật read model bằng domain event qua outbox, chịu được event trùng, và đo độ trễ.
- **Bẫy:** cập nhật read model trong cùng request ghi bằng cách gọi trực tiếp. Module ghi phải biết về màn hình đọc.
- **Kiểm chứng:** viết ở slice 6.

<details><summary>Event "giá đổi" tới hai lần thì sao?</summary>

Consumer phải idempotent: ghi đè giá bằng giá trong event (kèm phiên bản) thay vì cộng trừ. Event cũ hơn phiên bản đang có thì bỏ qua.
</details>
<details><summary>Vì sao cần outbox mà không phát event sau khi commit?</summary>

Crash giữa commit và phát event là mất event mãi mãi: danh sách không bao giờ thấy thay đổi (G9.05 §2). Outbox ghi event trong cùng transaction.
</details>

### BRW-12 · p95 ≤ 300 ms ⬜ M8
- **Bài:** G5.04 §8–13
- **Học được:** viết kịch bản k6 mô hình mở, đặt threshold theo p95 và tìm nút cổ chai.
- **Bẫy:** đo trung bình; dùng mô hình đóng gây "coordinated omission" làm kết quả đẹp giả.
- **Kiểm chứng:** viết ở M8.

<details><summary>Vì sao p95 mà không phải trung bình?</summary>

Trung bình che mất người chờ lâu. p95 nói 95% khách nhận kết quả trong thời gian đó (G5.04 §9).
</details>

---

## 7. Trang chi tiết sản phẩm (PDP)

### PDP-01 · Chi tiết sản phẩm theo slug ⬜ 5
- **Bài:** G4.01 §3, §7; G4.04 §10.2
- **Học được:** tải cả cây sản phẩm cho khách bằng số truy vấn cố định.
- **Bẫy:** lazy loading mỗi phối màu, mỗi danh sách size: 1 + N + N×M truy vấn.
- **Kiểm chứng:** viết ở slice 5.

<details><summary>N+1 xuất hiện ở đâu với 5 phối màu, mỗi cái 8 size?</summary>

1 truy vấn sản phẩm, 5 truy vấn phối màu (nếu lazy), rồi 5 truy vấn size, 5 truy vấn ảnh. Gom bằng fetch join hoặc batch fetch (G4.04 §10.2).
</details>
<details><summary>Fetch join hai collection cùng lúc thì sao?</summary>

Nhân dòng (G4.04 §4.5): 5 phối màu × 8 size × 6 ảnh = 240 dòng. Tách thành vài truy vấn riêng thường tốt hơn.
</details>

### PDP-02 · Dữ liệu một phối màu ⬜ 5
- **Bài:** G4.01 §7.1; G3.07 §8.3
- **Học được:** dựng DTO đọc riêng cho khách, khác DTO quản trị (không có phiên bản, không có GTIN).
- **Kiểm chứng:** viết ở slice 5.

<details><summary>Vì sao không dùng chung response với API quản trị?</summary>

API quản trị có trường nội bộ (phiên bản, GTIN, trạng thái). Dùng chung là lộ dữ liệu, và mỗi thay đổi bên quản trị ảnh hưởng khách.
</details>

### PDP-03 · Mở thẳng một phối màu ⬜ 5
- **Bài:** G4.01 §3
- **Học được:** thiết kế URL chia sẻ được cho từng phối màu.
- **Kiểm chứng:** viết ở slice 5.

<details><summary>Vì sao mỗi phối màu cần URL riêng?</summary>

Khách chia sẻ "áo này màu đỏ", không phải "áo này". Quảng cáo và tìm kiếm cũng trỏ thẳng tới từng màu.
</details>

### PDP-04 · 404 như nhau cho ba trường hợp ⬜ 5
- **Bài:** G8.03 §5.3; G8.01 §4
- **Học được:** dùng 404 để không lộ sự tồn tại của sản phẩm nháp.
- **Bẫy:** trả 403 cho sản phẩm `DRAFT`. Đối thủ dò slug là biết sắp có sản phẩm gì.
- **Kiểm chứng:** viết ở slice 5.

<details><summary>Sản phẩm <code>ARCHIVED</code>: vì sao 404 mà không phải 403 hay 410?</summary>

403 xác nhận tài nguyên có tồn tại. 410 hứa nó mất vĩnh viễn, mà sản phẩm có thể bán lại. 404 không lộ gì và không hứa gì.
</details>

### PDP-05 · Mã phối màu thuộc sản phẩm khác ⬜ 5
- **Bài:** G8.03 §5.2; G8.01 §4.1
- **Học được:** kiểm quan hệ cha con của mọi ID trên URL, không chỉ ID cuối.
- **Bẫy:** tìm phối màu chỉ theo mã, bỏ qua slug. URL sai vẫn ra trang, và các URL trùng nội dung làm hại tìm kiếm.
- **Kiểm chứng:** viết ở slice 5.

<details><summary>Đây là cùng họ lỗi với IDOR. Giống ở đâu?</summary>

IDOR là tin ID trên URL mà không kiểm nó thuộc về ai. Ở đây là tin mã phối màu mà không kiểm nó thuộc sản phẩm nào. Với dữ liệu riêng tư (đơn hàng), lỗi này là lộ dữ liệu.
</details>

### PDP-06 · Tình trạng size trên trang chi tiết ⬜ 5
- **Bài:** G9.03 §7.4; G4.10 §5
- **Học được:** ghép dữ liệu ít đổi (có thể cache) với dữ liệu đổi liên tục (đọc tức thời).
- **Kiểm chứng:** viết ở slice 5.

<details><summary>Vì sao vẫn liệt kê size hết hàng?</summary>

Ẩn đi thì khách tưởng mẫu không có size đó. Hiện và đánh dấu cho khách biết size có, chỉ đang hết.
</details>

### PDP-07 · Trả giới hạn số lượng ⬜ 5
- **Bài:** G8.05 §2.5; G4.01 §7
- **Học được:** đưa luật ra giao diện để chặn sớm, nhưng vẫn kiểm lại ở server.
- **Bẫy:** chỉ chặn ở giao diện. Gọi thẳng API là vượt giới hạn.
- **Kiểm chứng:** viết ở slice 5.

<details><summary>Giao diện đã chặn, sao server vẫn phải kiểm?</summary>

Mọi thứ ở client đều sửa được. Giao diện chặn để trải nghiệm tốt; server kiểm để đúng.
</details>

### PDP-08 · p95 ≤ 200 ms ⬜ M8
- **Bài:** G5.04 §9–13; G4.10 §4.1, §6.1
- **Học được:** đo, tìm nút cổ chai, rồi mới quyết định cache; biết chống stampede khi một sản phẩm hot hết hạn cache.
- **Kiểm chứng:** viết ở M8.

<details><summary>Cache chi tiết sản phẩm thì tình trạng size có bị cũ không?</summary>

Có, nếu cache cả hai. Cache phần mô tả và ảnh, còn tình trạng size đọc riêng mỗi lần (INV-12).
</details>

---

## 8. Ánh xạ ngược: bài học → ID

Học xong một bài, tra ở đây để biết luyện bài đó ở ID nào.

| Bài | ID luyện bài đó |
|---|---|
| G0.03 Value object | GEN-06, CAT-01, CAT-05, CAT-10 → CAT-13, CAT-19, INV-03 |
| G0.15 Concurrency | GEN-11, INV-01, INV-02, INV-06 |
| G0.17 Lý thuyết CSDL | GEN-08, CAT-06, CAT-10, CAT-12, CAT-15, CAT-25, IMG-07, INV-05 |
| G2.04 PRD và SRS | Toàn bộ SRS |
| G3.05 State | CAT-19, CAT-21, CAT-22 |
| G3.07 Hexagonal | GEN-14, CAT-18, IMG-01, PDP-02 |
| G3.08 Modular monolith, event | INV-08, BRW-11 |
| G3.09 DDD | CAT-01 → CAT-21, IMG-04, IMG-08, IMG-10 |
| G4.01 REST | GEN-01, GEN-03 → GEN-11, GEN-14, CAT-07, CAT-16, CAT-24, CAT-28, NAV-03, NAV-04, BRW-07, BRW-09, BRW-10, PDP-01 → PDP-03 |
| G4.03 Spring Boot | GEN-01, CAT-02, CAT-03 |
| G4.04 SQL | CAT-24, CAT-28, CAT-29, NAV-01, NAV-02, BRW-02 → BRW-08, PDP-01 |
| G4.05 Index | CAT-24, CAT-29, INV-09, INV-10, BRW-03, BRW-06 → BRW-08 |
| G4.06 Transaction | GEN-12, INV-01, INV-04 → INV-06 |
| G4.07 Locking | GEN-09 → GEN-13, CAT-04, CAT-08, CAT-14, CAT-17, IMG-10, INV-01, INV-04 |
| G4.10 Cache | NAV-02, INV-12, PDP-06, PDP-08 |
| G4.12 Idempotency | GEN-13, INV-07 |
| G5.01 Unit test | CAT-10, CAT-12, CAT-22, INV-11 |
| G5.03 Integration test | GEN-12, INV-06 |
| G5.04 E2E, load test | BRW-09, BRW-12, PDP-08 |
| G6.04 Cloud (object storage) | IMG-01, IMG-09 |
| G7.01 Logging | GEN-01, GEN-02, GEN-15, INV-05 |
| G8.01 OWASP | GEN-02, GEN-05, CAT-26, IMG-03, BRW-03, PDP-04, PDP-05 |
| G8.03 Phân quyền | GEN-04, GEN-05, CAT-26, CAT-27, PDP-04, PDP-05 |
| G8.05 Bảo mật API | GEN-03, GEN-07, IMG-02 → IMG-04, INV-11, BRW-10, PDP-07 |
| G9.03 Nhất quán | INV-12, BRW-04, PDP-06 |
| G9.05 CQRS, Outbox | GEN-15, BRW-01, BRW-11 |

## 9. Lịch sử thay đổi

| Phiên bản | Thay đổi | Lý do |
|---|---|---|
| 0.16 | CAT-14: sửa câu trả lời "constraint có thừa không" (optimistic lock không chặn được cuộc đua thêm size), thêm bẫy và hai test mới | Bug 500 tìm thấy khi dọn dẹp trước M3 |
| 0.15 | Slice 5a: hoàn tất thẻ NAV-01, NAV-02, NAV-04 (cây đọc một lần, `EXISTS` theo giới tính, luật unisex ở domain, 404 riêng cho URL) | Thẻ phải khớp với code đã viết |
| 0.14 | Slice 4: hoàn tất thẻ INV-11, INV-12 (mức thay cho số, biên 0/1/3/4, nháp trả 404, `no-store`, đọc tồn một lượt) | Thẻ phải khớp với code đã viết |
| 0.13 | Slice 3c-2: hoàn tất thẻ INV-10 (index biểu thức, kiểm `Index Cond` chứ không chỉ tên index, N+1) | Thẻ phải khớp với code đã viết |
| 0.12 | Slice 3c-1: hoàn tất thẻ INV-09 (con trỏ, index cùng thứ tự, bẫy `EXPLAIN` với hàm volatile) | Thẻ phải khớp với code đã viết |
| 0.11 | Slice 3b: hoàn tất thẻ INV-07 (ghi nhận key trong transaction, bẫy hash thiếu trường, thử phá hai chỗ) | Thẻ phải khớp với code đã viết |
| 0.10 | Slice 3a: hoàn tất thẻ INV-01 → INV-06, INV-08 (thử phá INV-06, dòng tồn đầu tiên, thứ tự 404 trước 422) | Thẻ phải khớp với code đã viết |
| 0.9 | Slice 2b-4b: hoàn tất thẻ CAT-21 (event để sang slice 6, lý do theo G3.09 §9.4), CAT-22 đủ 6 ô | Thẻ phải khớp với code đã viết |
| 0.8 | Slice 2b-4a: hoàn tất thẻ CAT-19 (bảng chuyển trạng thái, giữ thời điểm đăng bán lần đầu, ràng buộc DB), CAT-20 (gửi `arguments` ra client, luật mô tả bị thiếu trong SRS); CAT-22 xong nửa đăng bán | Thẻ phải khớp với code đã viết |
| 0.7 | Slice 2b-3c-2: hoàn tất thẻ IMG-08 (outbox để xóa file, bẫy thiếu `@EnableAsync`, listener idempotent) và IMG-10 | Thẻ phải khớp với code đã viết |
| 0.6 | Thẻ GEN-03: bẫy hai loại exception validate của Spring; GEN-11 thêm test thứ tự kiểm tra | Review toàn bộ code |
| 0.5 | Slice 2b-3c-1: hoàn tất thẻ IMG-06, IMG-07 (bẫy: chỉ đếm phần tử thì `[C, A, C]` lọt; gửi lại cùng thứ tự không được tăng phiên bản); IMG-10 thêm phần đổi thứ tự; IMG-08 dời sang 2b-3c-2 | Thẻ phải khớp với code đã viết |
| 0.4 | Slice 2b-3a và 2b-3b: hoàn tất thẻ IMG-01 → IMG-05, IMG-09 (test thật, bẫy rút ra khi làm: MinIO ngừng phát hành image, Tomcat cắt kết nối sau 413, WebP và WAV cùng `RIFF`); IMG-10 làm một nửa; IMG-06 → IMG-08 dời sang 2b-3c | Thẻ phải khớp với code đã viết |
| 0.3 | Slice 2b-2: viết lại thẻ CAT-24 với số đo `EXPLAIN ANALYZE`; thêm thẻ CAT-28, CAT-29 | SRS v0.5 tách hai yêu cầu mới |
| 0.2 | Slice 2b-1: hoàn tất thẻ CAT-26, CAT-27, GEN-08 (test thật, bẫy và câu hỏi rút ra khi làm); ghi slice con 2b-1 → 2b-4 vào tiêu đề thẻ | Thẻ phải khớp với code đã viết |
| 0.1 | Bản đầu: một thẻ cho mỗi ID còn hiệu lực trong SRS v0.3 | Mỗi slice gom nhiều bài học; theo từng ID thì biết đúng bài nào gắn với việc nào |
