# SRS: Fashion-shop (NHỊP), bản 1

| Trạng thái | Phiên bản | Người viết | Người duyệt | Cập nhật |
|---|---|---|---|---|
| Đang review | 0.19 | Dọn dẹp trước M3: CAT-14 trả 409 cả khi hai admin cùng thêm một size | Tiếp theo: slice 5b-1 (chi tiết sản phẩm) |

> **PRD** ([prd.md](prd.md)) nói **làm gì, cho ai, vì sao**, và giữ ưu tiên (P0/P1/P2), mốc (M0–M9), luật nghiệp vụ gốc (BR, phụ lục E).
> **SRS** (tài liệu này) nói hệ thống **phải** làm chính xác những gì: mỗi yêu cầu là một câu, có ID, có biên, có trường hợp lỗi, và có test kiểm chứng.
> **Làm thế nào** thì nằm ở [kiến trúc](../architecture/architecture.md) và [ADR](../adr/). SRS không nhắc tên công nghệ, trừ khi đó là ràng buộc.

---

## 0. Cách đọc và cách dùng

### 0.1. Vì sao có SRS khi đã có PRD

- Bài G2.04 khuyên dự án một người **không** viết SRS riêng, chỉ mượn cách viết câu EARS cho PRD. Lý do: hai tài liệu dễ lệch nhau.
- Ở dự án này, PRD đã ổn định (v0.5) nhưng ghi chú AC còn ngắn. Ví dụ: "có trạng thái nháp / đang bán / ngừng bán" chưa nói được chuyển từ đâu sang đâu, điều kiện gì, lỗi gì. Người code phải tự đoán, đúng tình huống G2.04 mục 1.1 muốn tránh.
- Cách chống lệch:
  1. **Không chép lại BR.** Yêu cầu SRS dẫn nguồn (`BR-02`), chỉ thêm phần PRD chưa nói: biên, lỗi, trạng thái.
  2. **Một nguồn cho mỗi loại thông tin.** Ưu tiên và mốc chỉ ở PRD. Hành vi chính xác chỉ ở SRS.
  3. **Đổi một luật thì sửa PRD và SRS trong cùng một PR** (mục 9).

### 0.2. Từ khóa mức độ (theo RFC 2119)

| Từ khóa | Nghĩa |
|---|---|
| **phải** | Bắt buộc. Không đạt thì story chưa xong. |
| **nên** | Khuyến nghị mạnh. Bỏ qua phải ghi lý do trong PR. |
| **có thể** | Tùy chọn. |

### 0.3. Mẫu câu EARS

| Mẫu | Cấu trúc |
|---|---|
| Luôn đúng | Hệ thống phải … |
| Theo sự kiện | **Khi** …, hệ thống phải … |
| Theo trạng thái | **Trong khi** …, hệ thống phải … |
| Không mong muốn | **Nếu** …, **thì** hệ thống phải … |
| Tùy chọn | **Ở nơi** …, hệ thống phải … |

Quy tắc phức tạp có thêm **ví dụ Given–When–Then** ngay dưới bảng.

### 0.4. ID và trạng thái

- ID theo **vùng chức năng** (không theo module code, vì thiết kế có thể đổi):

| Tiền tố | Vùng | Story chính |
|---|---|---|
| `GEN` | Quy ước chung của API | Mọi story |
| `CAT` | Quản trị sản phẩm | US-22 |
| `IMG` | Ảnh sản phẩm | US-22, BR-63 |
| `INV` | Tồn kho | US-23, BR-25 |
| `NAV` | Danh mục và menu | US-01 |
| `BRW` | Danh sách, lọc, sắp xếp | US-02, US-04 |
| `PDP` | Trang chi tiết sản phẩm | US-06, US-07 |

- ID **không bao giờ dùng lại**. Yêu cầu bỏ đi thì giữ dòng, gạch ngang, ghi lý do.
- Trạng thái: ✅ đã làm và có test · 🟡 đang làm · ⬜ chưa làm.
- Cột **Kiểm chứng** ghi tên class test (và method nếu cần). Lệnh `task srs:check` kiểm tra mọi class được nhắc có thật (mục 9).

### 0.5. Phạm vi của bản 0.1

- **Chi tiết đầy đủ:** mốc **M2** (Catalog + Inventory: US-01, 02, 04, 06, 07, 22, 23).
- **Các mốc sau:** chưa viết. Mỗi mốc được thêm vào SRS **trước khi** bắt đầu code mốc đó (G2.04: AC viết quá sớm sẽ lỗi thời).

---

## 1. Quy ước chung của API (GEN)

Đã làm ở slice 1 (PR #7) và slice 2a (PR #8).

| ID | Yêu cầu | Nguồn | Kiểm chứng | TT |
|---|---|---|---|---|
| GEN-01 | Hệ thống phải trả mọi lỗi theo RFC 9457 (Problem Details), gồm `type`, `title`, `status`, `code` (mã ổn định để client rẽ nhánh) và `traceId`. Lỗi nghiệp vụ có dữ liệu kèm theo thì thêm `arguments` (ví dụ các chỗ còn thiếu ở CAT-20). | Kiến trúc §8 | `GlobalExceptionHandlerTest`, `GlobalExceptionHandlerTest#businessErrorCarriesItsArgumentsApartFromTheStandardFields` | ✅ |
| GEN-02 | **Nếu** xảy ra lỗi không lường trước, **thì** hệ thống phải trả 500 với `code` = `INTERNAL_ERROR` và không đưa stack trace hay thông điệp nội bộ ra ngoài. | NFR-06 | `GlobalExceptionHandlerTest#unexpectedErrorHidesInternals` | ✅ |
| GEN-03 | **Nếu** body, tham số query, path hoặc phần multipart của request sai định dạng hoặc vi phạm ràng buộc, **thì** hệ thống phải trả 400 với `code` = `VALIDATION_FAILED` và liệt kê từng trường vi phạm theo tên client đã gửi. | Conventions §2.7 | `GlobalExceptionHandlerTest#invalidBodyListsFieldViolations`, `GlobalExceptionHandlerTest#GEN03_invalidRequestParameterListsItLikeABodyField`, `ProductImageAdminControllerTest#IMG05_anAltLongerThan150CharactersIs400` | ✅ |
| GEN-04 | **Nếu** request tới `/api/v1/admin/**` không có thông tin đăng nhập hợp lệ, **thì** hệ thống phải trả 401. | BR-54 | `SecurityConfigTest`, `ProductAdminApiIT#anonymousCallerIs401` | ✅ |
| GEN-05 | **Nếu** người đã đăng nhập không có vai trò `STAFF` hoặc `ADMIN` gọi API quản trị, **thì** hệ thống phải trả 403. | BR-54 | `SecurityConfigTest#customerCannotUseTheAdminApi`, `ProductAdminControllerTest#customersCannotEditProducts` | ✅ |
| GEN-06 | Hệ thống phải trả tiền dưới dạng `{amount, currency}` với `amount` là số nguyên đồng và `currency` = `VND`. | BR-01 | `MoneyTest` | ✅ |
| GEN-07 | Hệ thống phải phân trang danh sách bằng `page` (bắt đầu từ 1) và `size` (1–48, mặc định 24). Không báo lỗi khi giá trị sai: `page` < 1 thành 1, `size` > 48 thành 48, `size` < 1 thành mặc định. | Kiến trúc §8 | `PageResponseTest` | ✅ |
| GEN-08 | Hệ thống phải lưu mọi thời điểm theo UTC, trả ra theo ISO-8601 có múi giờ. | BR-62 | `ProductPersistenceAdapterIT#BR62_timesAreStoredAsInstantsWhateverTheSessionTimeZone`, `SchemaConventionsIT#BR62_everyTimestampColumnKeepsItsTimeZone`, `ProductAdminControllerTest#BR62_timesAreWrittenAsIsoInstantsInUtc` | ✅ |
| GEN-09 | Hệ thống phải trả `ETag` (giá trị = phiên bản hiện tại) cho mọi tài nguyên quản trị sửa được. | Kiến trúc §8 | `ProductAdminControllerTest#createAnswers201WithLocationAndETag` | ✅ |
| GEN-10 | **Nếu** request sửa tài nguyên quản trị không có header `If-Match`, **thì** hệ thống phải trả 428 và không thay đổi gì. | Kiến trúc §8 | `ProductAdminControllerTest#editWithoutIfMatchIs428` | ✅ |
| GEN-11 | **Nếu** `If-Match` không khớp phiên bản hiện tại, **thì** hệ thống phải trả 412 và không thay đổi gì. | Kiến trúc §8 | `ProductAdminControllerTest#editOfAnOldVersionIs412`, `ProductPersistenceAdapterIT#concurrentEditsOfTheSameVersionLetOnlyOneWin`, `AddVariantServiceTest#GEN11_anOutdatedVersionWinsOverATakenCode`, `AddSkuServiceTest#GEN11_anOutdatedVersionWinsOverATakenBarcode` | ✅ |
| GEN-12 | **Khi** hai request sửa cùng một tài nguyên với cùng phiên bản tới cùng lúc, hệ thống phải chấp nhận đúng một request và trả 412 cho request còn lại. | Kiến trúc §9 | `ProductPersistenceAdapterIT#concurrentEditsOfTheSameVersionLetOnlyOneWin` | ✅ |
| GEN-13 | **Nếu** giá trị phải duy nhất (slug, mã) đã bị dùng, **thì** hệ thống phải trả 409 với `code` nói rõ giá trị nào, kể cả khi hai request tạo cùng lúc. | — | `ProductPersistenceAdapterIT#racingSlugIsCaughtByTheUniqueConstraint`, `ProductAdminApiIT#secondProductWithTheSameSlugIs409` | ✅ |
| GEN-14 | **Nếu** request đúng định dạng nhưng vi phạm luật nghiệp vụ, **thì** hệ thống phải trả 422 với `code` của luật đó. | — | `ProductAdminControllerTest#businessRuleViolationIs422` | ✅ |
| GEN-15 | Hệ thống phải ghi nhật ký kiểm toán (ai, khi nào, trước/sau) cho mọi thao tác của STAFF/ADMIN lên sản phẩm, giá và tồn kho. | BR-54 | — | ⬜ M6 (module `audit`) |

---

## 2. Quản trị sản phẩm (CAT), US-22

### 2.1. Dữ liệu và ràng buộc

| Trường | Ràng buộc | Lỗi khi vi phạm |
|---|---|---|
| `slug` sản phẩm | 1–120 ký tự, chữ thường không dấu, số, gạch ngang đơn (`^[a-z0-9]+(-[a-z0-9]+)*$`); duy nhất toàn shop | 400; trùng: 409 `SLUG_TAKEN` |
| `name` | 1–200 ký tự, cắt khoảng trắng hai đầu | 400 |
| `description` | 0–5.000 ký tự | 400 |
| `material`, `care` | 0–500 ký tự | 400 |
| `category` | `path` của một danh mục **loại** (cấp 2), ví dụ `giay/chay-bo` | Không có: 422 `CATEGORY_NOT_FOUND`; là nhóm: 422 `CATEGORY_NOT_LEAF` |
| `gender` | `MEN`, `WOMEN`, `KIDS`, `UNISEX` | 400 |
| `sport` | 0–60 ký tự; chuỗi rỗng nghĩa là không có | 400 |
| `maxQuantityPerOrder` | 1 tới giới hạn chung (⚙5); bỏ trống thì lấy giới hạn chung | 422 `QUANTITY_LIMIT_OUT_OF_RANGE` |
| `excludedFromPromotions` | true/false | 400 |
| `code` phối màu | 1–32 ký tự, chữ hoa, số, gạch ngang đơn (`RN1024-WHT`); duy nhất **toàn shop** (nằm trên URL) | 400; trùng: 409 `VARIANT_CODE_TAKEN` |
| `colorName` | 1–100 ký tự; duy nhất trong một sản phẩm, không phân biệt hoa thường | 409 `DUPLICATE_COLOR` |
| `colorFamily` | Danh sách cố định (`BLACK`, `WHITE`, `GREY`, `RED`, …; xem `ColorFamily`) | 400 |
| `listPrice` | Số nguyên đồng > 0 | 400 / 422 `INVALID_PRICE` |
| `salePrice` | Không có, hoặc 0 < `salePrice` < `listPrice` | 422 `INVALID_PRICE` |
| `saleStartsAt`, `saleEndsAt` | Không có, một trong hai, hoặc cả hai với `saleStartsAt` < `saleEndsAt`; chỉ được có khi có `salePrice` | 422 `INVALID_SALE_WINDOW` |
| `size` | 1–8 ký tự, chữ hoa, số, dấu chấm (`42`, `42.5`, `XL`); duy nhất trong một phối màu | 400; trùng: 409 `DUPLICATE_SIZE` |
| `sizeOrder` | Số nguyên ≥ 0, dùng để sắp xếp | 400 |
| `gtin` | Không có, hoặc 8–14 chữ số; duy nhất toàn shop | 400; trùng: 409 `GTIN_TAKEN` |
| Mã SKU | Hệ thống tự sinh: `<code phối màu>-<size>` (`RN1024-WHT-42`) | — |

### 2.2. Vòng đời sản phẩm

```
            publish                 archive
 DRAFT ─────────────────► ACTIVE ─────────────► ARCHIVED
                            ▲                       │
                            └───────────────────────┘
                                    publish
```

| Thao tác | DRAFT | ACTIVE | ARCHIVED |
|---|---|---|---|
| Sửa thông tin, đổi danh mục | ✔ | ✔ | ✔ |
| Đổi `slug` | ✔ | ✘ `SLUG_LOCKED` | ✘ `SLUG_LOCKED` |
| Thêm, sửa phối màu, đổi giá | ✔ | ✔ | ✔ |
| Thêm size | ✔ | ✔ | ✔ |
| Xóa size | ✔ | ✘ `SKU_NOT_REMOVABLE` | ✘ `SKU_NOT_REMOVABLE` |
| Khách nhìn thấy | ✘ | ✔ | ✘ (link cũ trả 404) |

### 2.3. Yêu cầu

| ID | Yêu cầu | Nguồn | Kiểm chứng | TT |
|---|---|---|---|---|
| CAT-01 | **Khi** quản trị viên tạo sản phẩm với dữ liệu hợp lệ, hệ thống phải lưu nó ở trạng thái `DRAFT`, chưa có phối màu, phiên bản 0, và trả 201 kèm `Location` và `ETag`. | US-22 | `ProductTest#US22_newProductStartsAsDraftWithoutColourways`, `ProductAdminControllerTest#createAnswers201WithLocationAndETag` | ✅ |
| CAT-02 | **Nếu** quản trị viên bỏ trống `maxQuantityPerOrder`, **thì** hệ thống phải dùng giới hạn chung đang cấu hình. | BR-10 | `CreateProductServiceTest#createsADraftWithThePolicyLimitWhenNoneIsGiven` | ✅ |
| CAT-03 | **Nếu** giới hạn chung trong cấu hình nằm ngoài 1–10, **thì** hệ thống phải dừng lúc khởi động. | BR-10 | `CatalogPropertiesTest` | ✅ |
| CAT-04 | **Nếu** `slug` đã có sản phẩm khác dùng, **thì** hệ thống phải từ chối tạo hoặc đổi với 409 `SLUG_TAKEN` và không lưu gì. Giữ nguyên slug của chính sản phẩm không tính là trùng. | US-22 | `CreateProductServiceTest#aTakenSlugIsRefusedBeforeAnythingIsSaved`, `UpdateProductDetailsServiceTest` | ✅ |
| CAT-05 | **Trong khi** sản phẩm không ở `DRAFT`, hệ thống phải từ chối đổi `slug` với 422 `SLUG_LOCKED`, để link đã chia sẻ vẫn đúng. | US-07 | `ProductTest#publishedProductKeepsItsSlugSoSharedLinksStillWork` | ✅ |
| CAT-06 | **Nếu** danh mục được chọn không tồn tại hoặc là danh mục nhóm, **thì** hệ thống phải từ chối với 422 `CATEGORY_NOT_FOUND` hoặc `CATEGORY_NOT_LEAF`. | ADR-0008 | `CreateProductServiceTest#anUnknownCategoryIsARuleViolation`, `ProductTest#groupCategoryCannotHoldProducts`, `ProductAdminApiIT#categoryMustBeAnExistingType` | ✅ |
| CAT-07 | **Khi** quản trị viên thêm phối màu, hệ thống phải xếp nó sau các phối màu đã có và trả 201. | US-22 | `ProductTest#addVariantKeepsDisplayOrder`, `ProductAdminApiIT#US22_adminBuildsAProductStepByStepWithETags` | ✅ |
| CAT-08 | **Nếu** mã phối màu đã được dùng ở bất kỳ sản phẩm nào, **thì** hệ thống phải từ chối với 409 `VARIANT_CODE_TAKEN`. | ADR-0003 | `AddVariantServiceTest#aCodeUsedByAnyProductIsRefused`, `ProductTest#variantCodeIsUniqueWithinAProduct` | ✅ |
| CAT-09 | **Nếu** tên màu trùng một phối màu khác của cùng sản phẩm (không phân biệt hoa thường), **thì** hệ thống phải từ chối với 409 `DUPLICATE_COLOR`. Đổi tên một phối màu thành chính tên của nó thì được. | US-07 | `ProductTest#colourNameIsUniqueWithinAProductIgnoringCase`, `ProductTest#renamingAColourwayToItsOwnNameIsAllowedButNotToAnothers` | ✅ |
| CAT-10 | **Nếu** giá vi phạm BR-02 (giá gốc ≤ 0, giá sale ≥ giá gốc, khung giờ sale ngược, có khung giờ mà không có giá sale), **thì** hệ thống phải từ chối với 422 và không đổi giá đang có. | BR-02 | `VariantPriceTest`, `AddVariantServiceTest#BR02_aSalePriceAboveTheListPriceIsRefusedBeforeLoading`, `ProductPersistenceAdapterIT#BR02_databaseRejectsASalePriceAboveTheListPrice` | ✅ |
| CAT-11 | **Khi** quản trị viên đổi giá, hệ thống phải thay **toàn bộ** giá của phối màu (giá gốc, giá sale, khung giờ) bằng giá mới; trường bỏ trống nghĩa là không có. | BR-02 | `ProductTest#BR02_changePriceReplacesTheWholePrice` | ✅ |
| CAT-12 | Hệ thống phải tính giá hiện hành và % giảm theo BR-02 tại thời điểm trả response. | BR-02 | `VariantPriceTest` | ✅ |
| CAT-13 | **Khi** quản trị viên thêm size, hệ thống phải sinh mã SKU `<code>-<size>` và sắp các size theo `sizeOrder`. | ADR-0003 | `ProductTest#addSkuBuildsTheCodeAndSortsBySizeOrder`, `AddSkuServiceTest#addsTheSizeWithACodeBuiltFromTheColourway` | ✅ |
| CAT-14 | **Nếu** size đã có trong phối màu, **thì** hệ thống phải từ chối với 409 `DUPLICATE_SIZE`. | ADR-0003 | `ProductTest#sizeIsUniqueWithinAColourway`, `ProductPersistenceAdapterIT#racingSizeIsCaughtByTheUniqueConstraint` | ✅ |
| CAT-15 | **Trong khi** sản phẩm không ở `DRAFT`, hệ thống phải từ chối xóa size với 422 `SKU_NOT_REMOVABLE`, vì tồn kho và đơn hàng tham chiếu tới nó. | US-22 | `ProductTest#draftCanRemoveASize`, `ProductTest#publishedProductKeepsItsSizesBecauseStockAndOrdersPointAtThem` | ✅ |
| CAT-16 | **Nếu** sản phẩm, phối màu hoặc size trên URL không tồn tại (kể cả mã sai định dạng), **thì** hệ thống phải trả 404 với `PRODUCT_NOT_FOUND`, `VARIANT_NOT_FOUND` hoặc `SKU_NOT_FOUND`. | — | `ProductAdminControllerTest#unknownProductIs404`, `ProductAdminControllerTest#unknownColourwayIs404`, `AddSkuServiceTest#aColourwayCodeThatCannotExistIsNotFound`, `ProductTest#draftCanRemoveASize` | ✅ |
| CAT-17 | **Khi** bất kỳ phần nào của sản phẩm thay đổi (kể cả chỉ giá một phối màu), hệ thống phải tăng phiên bản của sản phẩm. | Kiến trúc §9 | `ProductPersistenceAdapterIT#changingOnlyAPriceStillBumpsTheProductVersion` | ✅ |
| CAT-18 | Quản trị viên phải xem được một sản phẩm ở mọi trạng thái, kèm phiên bản hiện tại. | US-22 | `ProductQueryServiceTest` | ✅ |
| CAT-19 | **Khi** quản trị viên đăng bán một sản phẩm `DRAFT` hoặc `ARCHIVED`, hệ thống phải chuyển nó sang `ACTIVE` nếu đủ điều kiện ở CAT-20. Lần đăng bán đầu tiên ghi lại thời điểm `firstPublishedAt`; đăng bán lại giữ nguyên thời điểm đó. | US-22 | `ProductPublishRulesTest#CAT19_aCompleteDraftGoesOnSaleAndRecordsWhen`, `ProductPublishRulesTest#CAT19_anArchivedProductComesBackWithItsFirstPublishingTime`, `ProductStatusApiIT#CAT19_aCompleteProductGoesOnSaleWithANewETag`, `ProductStatusApiIT#CAT19_publishingNeedsTheCurrentETag` | ✅ |
| CAT-20 | **Nếu** sản phẩm được đăng bán mà chưa có mô tả, chưa có phối màu nào, hoặc có phối màu chưa có size nào, hoặc có phối màu có ít hơn ⚙3 ảnh, **thì** hệ thống phải từ chối với 422 `NOT_PUBLISHABLE` và liệt kê sản phẩm và từng phối màu còn thiếu gì. | BR-63, Q-S1, PDP-01 | `ProductPublishRulesTest`, `ProductStatusApiIT#CAT20_anIncompleteProductIs422ListingEachGapAndStaysADraft` | ✅ |
| CAT-21 | **Khi** quản trị viên ngừng bán một sản phẩm `ACTIVE`, hệ thống phải chuyển nó sang `ARCHIVED`. Thời điểm đăng bán lần đầu giữ nguyên. | US-22 | `ProductStatusTransitionTest#CAT21_archivingKeepsTheFirstPublishingTime`, `ArchiveProductServiceTest`, `ProductStatusApiIT#CAT21_anArchivedProductComesBackWithItsFirstPublishingTime`, `ProductStatusApiIT#CAT21_archivingNeedsTheCurrentETagAndAnAdmin` | ✅ |
| CAT-22 | **Nếu** thao tác đăng bán hoặc ngừng bán không hợp với trạng thái hiện tại (đăng bán sản phẩm đã `ACTIVE`, ngừng bán sản phẩm `DRAFT`), **thì** hệ thống phải trả 422 `INVALID_STATUS_CHANGE` và không đổi gì. | US-22 | `ProductStatusTransitionTest`, `ProductStatusApiIT#CAT22_publishingAProductAlreadyOnSaleIs422`, `ProductStatusApiIT#CAT22_archivingADraftOrAnArchivedProductIs422` | ✅ |
| ~~CAT-23~~ | ~~Báo cho các phần đọc dữ liệu khi trạng thái hoặc giá đổi.~~ **Bỏ ở v0.2:** đây là cách làm (event), không kiểm chứng được từ bên ngoài. Kết quả khách thấy được nằm ở BRW-11. | — | — | — |
| CAT-24 | Quản trị viên phải xem được danh sách sản phẩm ở mọi trạng thái, phân trang theo GEN-07, sắp theo lần sửa gần nhất trước (cùng thời điểm thì theo ID, để thứ tự là duy nhất). Mỗi dòng có ID, slug, tên, trạng thái, danh mục, số phối màu, số size, thời điểm sửa và phiên bản. | US-22 | `ProductListQueriesIT#CAT24_pagesNeverRepeatOrSkipRowsEvenWhenTimesTie`, `ProductListQueriesIT#CAT24_eachRowCountsItsColourwaysAndSizes`, `ProductAdminControllerTest#CAT24_listAnswersAPageOfRows` | ✅ |
| CAT-25 | **Nếu** GTIN đã có ở bất kỳ size nào của bất kỳ sản phẩm nào, **thì** hệ thống phải từ chối với 409 `GTIN_TAKEN`. | ADR-0003 | `AddSkuServiceTest#aBarcodeAlreadyOnAnotherSizeIsRefused`, `ProductTest#gtinIsUniqueAcrossTheProductsSizes` | ✅ |
| CAT-26 | **Nếu** người gọi có vai trò `STAFF`, **thì** hệ thống phải từ chối mọi thao tác thay đổi sản phẩm, phối màu, giá, size, ảnh và trạng thái với 403. Chỉ `ADMIN` được làm các thao tác đó. | US-24, BR-54 | `CatalogAccessMatrixTest#BR54_eachRoleMayCallOnlyItsUseCases`, `ProductAdminApiIT#BR54_staffCannotChangeAProduct`, `ArchitectureTest` (mọi use case phải khai báo quyền) | ✅ |
| CAT-27 | Người có vai trò `STAFF` phải xem được sản phẩm (CAT-18, CAT-24), để tra mã SKU khi nhập kho. | BR-54 | `CatalogAccessMatrixTest#BR54_eachRoleMayCallOnlyItsUseCases`, `ProductAdminApiIT#BR54_staffCanReadAProduct`, `ProductAdminApiIT#BR54_staffCanListProducts` | ✅ |
| CAT-28 | **Khi** quản trị viên lọc danh sách theo `status` (một hoặc nhiều giá trị), hệ thống phải chỉ trả sản phẩm ở các trạng thái đó. **Nếu** có giá trị không phải `DRAFT`, `ACTIVE`, `ARCHIVED`, **thì** trả 400. | US-22 | `ProductListQueriesIT#CAT28_keepsOnlyTheRequestedStatuses`, `ProductAdminControllerTest#CAT28_anUnknownStatusIs400NamingTheField`, `ProductQueryServiceTest` | ✅ |
| CAT-29 | **Khi** quản trị viên tìm với `q` (1–100 ký tự), hệ thống phải chỉ trả sản phẩm có tên hoặc slug chứa `q`, không phân biệt hoa thường và dấu (`giay` khớp "Giày"). `%` và `_` trong `q` là ký tự thường. **Nếu** `q` dài hơn 100 ký tự, **thì** trả 400. | US-22 | `ProductListQueriesIT#CAT29_searchIgnoresCaseAndVietnameseAccents`, `ProductListQueriesIT#CAT29_percentAndUnderscoreInTheSearchArePlainText`, `ProductAdminControllerTest#CAT29_aSearchLongerThan100CharactersIs400` | ✅ |

**Ví dụ (CAT-24, CAT-28, CAT-29):**
- *Given* có "Giày chạy bộ Nhịp Run" (`DRAFT`) và "Áo thun Nhịp" (`ACTIVE`), *when* gọi `?q=giay`, *then* chỉ có "Giày chạy bộ Nhịp Run".
- *Given* như trên, *when* gọi `?status=ACTIVE&status=ARCHIVED`, *then* chỉ có "Áo thun Nhịp".
- *Given* 30 sản phẩm, *when* gọi `?size=24&page=2`, *then* trang có 6 dòng, `totalItems` = 30, `totalPages` = 2, và không dòng nào đã có ở trang 1.

**Ví dụ (CAT-20):**
- *Given* sản phẩm `DRAFT` có phối màu `RN1024-WHT` (2 size, 3 ảnh) và `RN1024-BLK` (0 size, 1 ảnh), *when* đăng bán, *then* 422 `NOT_PUBLISHABLE`, chi tiết liệt kê `RN1024-BLK` thiếu size và thiếu 2 ảnh; trạng thái vẫn `DRAFT`.
- *Given* cả hai phối màu đều có ≥ 1 size và ≥ 3 ảnh, *when* đăng bán, *then* 200, trạng thái `ACTIVE`, phiên bản tăng 1.

---

## 3. Ảnh sản phẩm (IMG), US-22 và BR-63

| ID | Yêu cầu | Nguồn | Kiểm chứng | TT |
|---|---|---|---|---|
| IMG-01 | **Khi** quản trị viên tải ảnh lên cho một phối màu, hệ thống phải lưu file gốc và thêm ảnh vào cuối danh sách ảnh của phối màu đó. | BR-63 | `ProductImageRulesTest#IMG01_aNewImageGoesLastAndTheProductCountsAsChanged`, `AddImageServiceTest#IMG01_storesTheFileThenSavesTheProductWithTheImageLast`, `ProductImageApiIT#IMG01_imagesGoLastAndTheStorefrontCanLoadTheOriginal` | ✅ |
| IMG-02 | **Nếu** file lớn hơn 5 MB, **thì** hệ thống phải từ chối với 413 trước khi lưu. | BR-63 | `ProductImageApiIT#IMG02_aFileOver5MbIs413AndNothingIsStored` | ✅ |
| IMG-03 | **Nếu** nội dung file không phải JPEG, PNG hoặc WebP (kiểm tra bằng nội dung file, không tin phần mở rộng hay `Content-Type`), **thì** hệ thống phải từ chối với 415 `UNSUPPORTED_IMAGE`. | BR-63, NFR-06 | `ImageTypeTest`, `AddImageServiceTest#IMG03_aFileThatIsNotAnImageIsRefusedBeforeAnythingIsStored`, `ProductImageAdminControllerTest#IMG03_contentThatIsNotAnImageIs415WithItsCode`, `ProductImageApiIT#IMG03_aPageDisguisedAsAPngIs415AndNothingIsStored` | ✅ |
| IMG-04 | **Nếu** phối màu đã có ⚙8 ảnh, **thì** hệ thống phải từ chối ảnh mới với 422 `TOO_MANY_IMAGES`. | BR-63 | `ProductImageRulesTest#IMG04_aColourwayTakesAtMostEightImages`, `AddImageServiceTest#IMG04_aFullColourwayStoresNothing`, `CatalogPropertiesTest#IMG04_anImageCapBelowThePublishingMinimumStopsStartup` | ✅ |
| IMG-05 | Mỗi ảnh phải có văn bản thay thế (alt) 1–150 ký tự; bỏ trống thì hệ thống tự đặt `"<tên sản phẩm> – <tên màu>"`. | NFR-08 | `ProductImageRulesTest#IMG05_withoutAltTheImageIsDescribedAsProductAndColour`, `ProductImageRulesTest#IMG05_aDefaultAltNeverExceeds150Characters`, `ProductImageAdminControllerTest#IMG05_anAltLongerThan150CharactersIs400` | ✅ |
| IMG-06 | Quản trị viên phải đổi được thứ tự ảnh của một phối màu bằng cách gửi danh sách ID theo thứ tự mới. **Nếu** danh sách thiếu, thừa hoặc trùng ID, **thì** hệ thống phải từ chối với 422 và giữ thứ tự cũ. | BR-63 | `ProductImageRulesTest#IMG06_theImagesTakeTheOrderGivenAndTheProductCountsAsChanged`, `ProductImageRulesTest#IMG06_aListMissingOneImageIsRefusedAndTheOrderStays`, `ProductImageRulesTest#IMG06_aListWithAnImageOfAnotherColourwayIsRefused`, `ProductImageRulesTest#IMG06_anImageNamedTwiceIsRefusedEvenWhenTheCountIsRight`, `ProductImageRulesTest#IMG06_theCurrentOrderAgainIsNotAChange`, `ProductImageAdminControllerTest#IMG06_anOrderThatIsNotAPermutationIs422WithItsCode`, `ProductImageApiIT#IMG06_aNewOrderIsSavedAndTheRolesFollowIt`, `ProductImageApiIT#IMG06_anOrderMissingAnImageIs422AndTheETagStays` | ✅ |
| IMG-07 | Hệ thống phải coi ảnh thứ nhất là ảnh chính (thẻ sản phẩm, chia sẻ) và ảnh thứ hai là ảnh khi rê chuột. | BR-63, US-04 | `ImageRoleTest#IMG07_theFirstImageIsMainTheSecondHoverAndTheRestGallery`, `ReorderImagesServiceTest#IMG07_theImageMovedFirstBecomesTheMainOneAndTheOldMainTheHover`, `ProductImageApiIT#IMG06_aNewOrderIsSavedAndTheRolesFollowIt` | ✅ |
| IMG-08 | **Nếu** việc xóa ảnh làm một phối màu của sản phẩm `ACTIVE` còn ít hơn ⚙3 ảnh, **thì** hệ thống phải từ chối với 422 `NOT_ENOUGH_IMAGES`. | BR-63, Q-S1 | `ProductImageRulesTest#IMG08_aColourwayOfAProductOnSaleKeepsAtLeastThreeImages`, `ProductImageRulesTest#IMG08_aProductOnSaleMayGoDownToThreeImages`, `ProductImageRulesTest#IMG08_aDraftMayRemoveItsLastImage`, `ProductImageRulesTest#IMG08_anImageThatIsNotInTheColourwayIsNotFound`, `RemoveImageServiceTest#IMG08_removesTheImageAndAnnouncesItsFileWithoutDeletingIt`, `RemoveImageServiceTest#IMG08_aRefusedRemovalAnnouncesNothing`, `ImageFileCleanerTest#IMG08_deletesTheFileEveryTimeTheEventArrives`, `S3ImageStorageAdapterIT#IMG08_aDeletedFileIsGoneAndDeletingItAgainSucceeds`, `ProductImageApiIT#IMG08_aRemovedImageLeavesTheListAndThenTheBucket`, `ProductImageApiIT#IMG08_aColourwayOfAProductOnSaleKeepsItsThreeImagesAndFiles`, `CatalogPropertiesTest#IMG08_theMinimumToKeepComesFromConfiguration` | ✅ |
| IMG-09 | Hệ thống phải trả URL ảnh gốc mà storefront dùng được trực tiếp; việc đổi sang WebP/AVIF và đổi kích thước là việc của storefront. | BR-63 | `ProductImageApiIT#IMG01_imagesGoLastAndTheStorefrontCanLoadTheOriginal` | ✅ |
| IMG-10 | Thêm, xóa, đổi thứ tự ảnh phải tuân theo GEN-09 → GEN-11 (phiên bản của sản phẩm). | Kiến trúc §9 | Thêm ảnh: `AddImageServiceTest#IMG10_anOutdatedVersionStoresNothing`, `ProductImageAdminControllerTest#IMG10_withoutIfMatchIs428`, `ProductImageApiIT#IMG10_anUploadAgainstAnOutdatedETagIs412AndNothingIsStored`. Đổi thứ tự: `ReorderImagesServiceTest#IMG10_anOutdatedVersionChangesNothing`, `ProductImageAdminControllerTest#IMG10_aReorderWithoutIfMatchIs428`, `ProductImageApiIT#IMG10_aReorderAgainstAnOutdatedETagIs412`. Xóa: `RemoveImageServiceTest#IMG10_anOutdatedVersionChangesNothing`, `ProductImageAdminControllerTest#IMG10_aRemovalWithoutIfMatchIs428`, `ProductImageApiIT#IMG10_aRemovalAgainstAnOutdatedETagIs412AndKeepsTheFile` | ✅ |

---

## 4. Tồn kho (INV), US-23 và BR-25

### 4.1. Khái niệm

- **Tồn thực** (`onHand`): số hàng có trong kho.
- **Đang giữ** (`reserved`): số hàng đã giữ cho đơn chưa xong (giữ hàng bắt đầu ở M3, US-16).
- **Có thể bán** (`available`) = `onHand − reserved`.
- Một SKU chưa từng nhập kho được coi là `onHand = 0`.

### 4.2. Yêu cầu

| ID | Yêu cầu | Nguồn | Kiểm chứng | TT |
|---|---|---|---|---|
| INV-01 | **Khi** STAFF hoặc ADMIN nhập hàng cho một SKU với số lượng nguyên dương, hệ thống phải cộng số đó vào tồn thực. | US-23 | `StockChangeTest#INV01_aReceiptAddsStock`, `StockAdminControllerTest#INV01_passesTheChangeAndTheSignedInUserOnAndAnswers201`, `StockApiIT#INV01_INV02_staffReceivesThenAdjustsAndEachAnswerCarriesTheNewStock` | ✅ |
| INV-02 | **Khi** STAFF/ADMIN điều chỉnh tồn một SKU với một số nguyên khác 0 (âm là giảm), hệ thống phải cộng số đó vào tồn thực. | US-23 | `StockChangeTest#INV02_anAdjustmentMayAddOrTakeAway`, `StockChangeTest#INV02_aChangeOfZeroIsRefused`, `StockApiIT#INV01_INV02_staffReceivesThenAdjustsAndEachAnswerCarriesTheNewStock` | ✅ |
| INV-03 | Mỗi lần nhập hoặc điều chỉnh phải có lý do thuộc danh sách `RECEIPT` (nhập hàng), `STOCKTAKE` (kiểm kê), `DAMAGED` (hư hỏng), `RETURNED` (hàng trả về), `OTHER`. Với `OTHER` thì ghi chú 1–500 ký tự là bắt buộc; các lý do khác ghi chú là tùy chọn. | US-23 | `StockChangeTest#INV03_aReceiptNeverTakesStockAway`, `StockChangeTest#INV03_otherNeedsANote`, `StockAdminControllerTest#INV03_anUnknownReasonOrALongNoteIs400`, `StockApiIT#INV03_otherWithoutANoteIs422` | ✅ |
| INV-04 | **Nếu** một lần điều chỉnh làm tồn thực nhỏ hơn số đang giữ (hoặc nhỏ hơn 0), **thì** hệ thống phải từ chối với 422 `STOCK_BELOW_RESERVED` và không đổi gì. | NFR-01 | `RecordStockMovementServiceTest#INV04_aRefusedUpdateBecomesStockBelowReserved`, `StockApiIT#INV04_goingBelowZeroIs422AndChangesNothing`, `StockApiIT#INV04_goingBelowWhatIsReservedIs422`, `StockApiIT#INV04_aFirstChangeThatGoesNegativeLeavesNoRow` | ✅ |
| INV-05 | **Khi** tồn của một SKU thay đổi vì bất kỳ lý do nào, hệ thống phải ghi một dòng nhật ký gồm: SKU, số thay đổi, tồn thực sau thay đổi, lý do, ghi chú, người thực hiện, thời điểm. Nhật ký chỉ được ghi thêm, không sửa, không xóa. | US-23 | `RecordStockMovementServiceTest#INV05_writesWhoWhatWhyAndWhenAndAnswersTheNewStock`, `StockApiIT#INV05_eachChangeLeavesOneLedgerLineWithEveryField`, `StockApiIT#INV05_theLedgerCannotBeChangedOrDeleted` | ✅ |
| INV-06 | **Khi** hai lần điều chỉnh cùng một SKU xảy ra cùng lúc, hệ thống phải áp dụng cả hai, không mất lần nào, và tồn thực cuối cùng bằng tổng các thay đổi. | NFR-01 | `StockApiIT#INV06_fiftyChangesAtOnceAreAllKept` | ✅ |
| INV-07 | Request nhập hoặc điều chỉnh phải mang `Idempotency-Key`; thiếu thì hệ thống trả 400 `IDEMPOTENCY_KEY_REQUIRED`. **Nếu** key đã được dùng với cùng nội dung, **thì** hệ thống phải trả lại kết quả cũ mà không áp dụng lần nữa. Cùng key mà nội dung khác thì trả 422 `IDEMPOTENCY_KEY_REUSED`. | Kiến trúc §8 | `IdempotentRequestTest#INV07_fieldsCannotRunIntoEachOther`, `RecordStockMovementServiceTest#INV07_aRetryGetsTheFirstAnswerAndChangesNothingAgain`, `RecordStockMovementServiceTest#INV07_theSameKeyWithAnyOtherFieldIsAnotherRequest`, `StockAdminControllerTest#INV07_withoutAKeyIs400IdempotencyKeyRequired`, `StockApiIT#INV07_theSameKeyTwiceAddsOnceAndAnswersTheSame`, `StockApiIT#INV07_theSameKeyWithAnotherChangeIs422`, `StockApiIT#INV07_theSameKeyFromAnotherUserIsAnotherRequest`, `StockApiIT#INV07_aRefusedChangeDoesNotUseUpItsKey`, `StockApiIT#INV07_tenRetriesAtOnceAddOnce` | ✅ |
| INV-08 | **Nếu** mã SKU không tồn tại trong catalog, **thì** hệ thống phải từ chối nhập hoặc điều chỉnh với 404 `SKU_NOT_FOUND`. | US-23 | `RecordStockMovementServiceTest#INV08_anUnknownSizeIs404AndNothingIsWritten`, `StockApiIT#INV08_aSizeTheCatalogDoesNotKnowIs404` | ✅ |
| INV-09 | STAFF/ADMIN phải xem được tồn thực, đang giữ, có thể bán của một SKU và nhật ký của nó (mới nhất trước, phân trang). | US-23 | `StockQueryServiceTest#INV09_aSizeNeverReceivedHasNothing`, `StockQueryServiceTest#INV09_aFullPagePointsAfterItsLastLine`, `StockQueryServiceTest#INV09_aLimitOutOfRangeIsClamped`, `StockQueryControllerTest#INV09_theNextCursorLeadsToThePageAfterIt`, `StockQueryControllerTest#INV09_aCursorWeDidNotHandOutIs400`, `StockApiIT#INV09_aSizeNeverReceivedShowsZeroAndAnUnknownCodeIs404`, `StockApiIT#INV09_theLevelReadsWhatTheChangesLeft`, `StockApiIT#INV09_pagesGoNewestFirstAndNeverRepeatALineWhileNewOnesArrive`, `StockQueryPlansIT#INV09_aLedgerPageIsReadThroughItsIndex` | ✅ |
| INV-10 | STAFF/ADMIN phải xem được danh sách SKU có số có thể bán ≤ ⚙5 (ngưỡng cảnh báo), sắp tăng dần theo số có thể bán. | BR-25, US-25 | `StockQueryServiceTest#INV10_asksForSizesAtOrBelowTheConfiguredThreshold`, `StockQueryServiceTest#INV10_theCatalogNamesAWholePageInOneCall`, `StockQueryServiceTest#INV10_aSizeTheCatalogNoLongerHasIsListedWithoutALabel`, `LowStockControllerTest#INV10_answersAPageWithLabelsAndTheThreeNumbers`, `StockApiIT#INV10_listsSizesAtOrBelowTheThresholdFewestFirst`, `StockQueryPlansIT#INV10_theLowStockListIsReadThroughItsExpressionIndex` | ✅ |
| INV-11 | Hệ thống phải cho khách biết tình trạng từng size của một phối màu theo ba mức, **không bao giờ** trả số lượng thật: `IN_STOCK` (có thể bán > ⚙3), `LOW_STOCK` (1 → ⚙3), `OUT_OF_STOCK` (0). | BR-25, US-07 | `StockStatusTest#INV11_theStatusFollowsTheAvailableCount`, `StockStatusTest#INV11_theCustomerThresholdIsAtLeastOne`, `AvailabilityQueryServiceTest#INV11_eachSizeGetsAStatusInTheCatalogsOrder`, `AvailabilityQueryServiceTest#INV11_theThresholdIsTheConfiguredOne`, `AvailabilityQueryServiceTest#INV11_aColourwayWithNoSizeOnSaleIs404`, `AvailabilityControllerTest#INV11_answersAStatusPerSizeToAGuest`, `AvailabilityApiIT#INV11_aGuestSeesAStatusPerSizeInSizeOrder`, `AvailabilityApiIT#INV11_unknownDraftAndArchivedColourwaysAre404`, `InventoryAccessMatrixTest#BR54_eachRoleMayCallOnlyItsUseCases` | ✅ |
| INV-12 | Tình trạng size cho khách phải phản ánh tồn hiện tại ngay khi đọc, không lấy từ bản sao có độ trễ. | Kiến trúc §9 | `AvailabilityApiIT#INV12_aReceiptShowsOnTheNextReadAndTheAnswerIsNotStored`, `AvailabilityApiIT#INV12_theAnswerCarriesNoCount`, `AvailabilityControllerTest#INV11_answersAStatusPerSizeToAGuest` | ✅ |
| ~~INV-13~~ | ~~Báo cho các phần đọc dữ liệu khi một SKU đổi mức tồn.~~ **Bỏ ở v0.2:** cùng lý do với CAT-23; kết quả nằm ở BRW-04 và BRW-11. | — | — | — |

**Ví dụ (INV-04):**
- *Given* SKU `RN1024-WHT-42` có `onHand = 5`, `reserved = 2`, *when* điều chỉnh −4 (`DAMAGED`), *then* 422 `STOCK_BELOW_RESERVED`, tồn vẫn là 5.
- *Given* như trên, *when* điều chỉnh −3, *then* `onHand = 2`, `available = 0`, nhật ký có một dòng −3.

**Ví dụ (INV-11):** ngưỡng ⚙3. `available` = 0 → `OUT_OF_STOCK`; 1 → `LOW_STOCK`; 3 → `LOW_STOCK`; 4 → `IN_STOCK`.

---

## 5. Danh mục và menu (NAV), US-01

| ID | Yêu cầu | Nguồn | Kiểm chứng | TT |
|---|---|---|---|---|
| NAV-01 | Hệ thống phải trả cây danh mục 2 cấp (nhóm → loại), mỗi nút có tên, `path`, thứ tự hiển thị. | US-01, ADR-0008 | `CategoryMenuServiceTest#NAV01_typesHangUnderTheirGroupInDisplayOrder`, `CategoryMenuServiceTest#NAV01_aGroupIsFoundWithItsTypesAndATypeByItsFullPath`, `CategoryControllerTest#NAV01_answersTheTreeToAGuestAndLetsBrowsersKeepItAMinute`, `CategoryControllerTest#NAV01_aTypeIsAskedForByGroupAndType`, `CategoryApiIT#NAV01_theTreeHasEveryGroupWithItsTypesInOrder`, `CatalogAccessMatrixTest#BR54_eachRoleMayCallOnlyItsUseCases` | ✅ |
| NAV-02 | Với mỗi giới tính `MEN`, `WOMEN`, `KIDS`, hệ thống phải cho biết loại nào có ít nhất một sản phẩm `ACTIVE` dành cho giới tính đó (sản phẩm `UNISEX` tính cho cả `MEN` và `WOMEN`), để menu ẩn loại rỗng. | ADR-0008 | `GenderTest#NAV02_aUnisexProductIsListedUnderMenAndWomenButNotKids`, `GenderTest#NAV02_anyOtherProductIsListedUnderItsOwnMenuOnly`, `CategoryMenuServiceTest#NAV02_eachNodeListsTheMenusThatShowIt`, `CategoryMenuServiceTest#NAV02_aGroupWithNothingOnSaleIsInNoMenu`, `CategoryApiIT#NAV02_aTypeIsInTheMenusOfItsProductsOnSale`, `CategoryApiIT#NAV02_aTypeLeavesTheMenuWhenItsLastProductStopsSelling` | ✅ |
| NAV-03 | Hệ thống phải hiểu đường dẫn `/{giới-tính}/{nhóm}[/{loại}]` với giới tính là `nam`, `nu` hoặc `tre-em`. Đường dẫn nhóm bao gồm mọi loại bên dưới. | US-01, ADR-0008 | — | ⬜ 7 |
| NAV-04 | **Nếu** đường dẫn danh mục không tồn tại, **thì** hệ thống phải trả 404. | US-01 | `CategoryMenuServiceTest#NAV04_aPathThatIsNotInTheTreeIs404`, `CategoryControllerTest#NAV04_anUnknownPathIs404`, `CategoryApiIT#NAV04_aPathThatDoesNotExistIs404` | ✅ |

---

## 6. Danh sách, lọc, sắp xếp (BRW), US-02 và US-04

| ID | Yêu cầu | Nguồn | Kiểm chứng | TT |
|---|---|---|---|---|
| BRW-01 | Hệ thống phải liệt kê mỗi **phối màu** của sản phẩm `ACTIVE` thành một thẻ; sản phẩm không ở `ACTIVE` không bao giờ xuất hiện. | US-04, ADR-0003 | — | ⬜ 6 |
| BRW-02 | Mỗi thẻ phải có: tên sản phẩm, tên màu, ảnh chính, ảnh rê chuột (nếu có), giá hiện hành, giá gốc và % giảm khi đang sale, số phối màu của sản phẩm, đường dẫn tới phối màu. | US-04 | — | ⬜ 6 |
| BRW-03 | Hệ thống phải lọc được theo: giới tính (gộp `UNISEX` khi lọc `MEN` hoặc `WOMEN`), danh mục (nhóm hoặc loại), size, nhóm màu, khoảng giá, môn thể thao, đang sale. | US-02, ADR-0008 | — | ⬜ 6 |
| BRW-04 | **Khi** khách lọc theo size, hệ thống phải chỉ trả phối màu có **ít nhất một** size được chọn đang `IN_STOCK` hoặc `LOW_STOCK`. | US-02 | — | ⬜ 6 |
| BRW-05 | Nhiều giá trị trong cùng một nhóm lọc phải kết hợp bằng OR; các nhóm lọc kết hợp với nhau bằng AND. | US-02 | — | ⬜ 6 |
| BRW-06 | Lọc theo giá phải dùng **giá hiện hành** (BR-02) tại thời điểm truy vấn, hai đầu khoảng đều tính (`priceMin ≤ giá ≤ priceMax`). | US-02, BR-02 | — | ⬜ 6 |
| BRW-07 | Hệ thống phải sắp xếp được theo: **mới nhất** (mặc định; theo thời điểm sản phẩm được đăng bán lần đầu, mới trước), **giá tăng** và **giá giảm** (theo giá hiện hành), **bán chạy** (theo số cái đã bán trong ⚙30 ngày gần nhất, Q-S6). Hai thẻ bằng nhau thì xếp theo ID để thứ tự ổn định giữa các trang. | US-02 | — | ⬜ 6 |
| BRW-08 | Hệ thống phải trả, cùng với kết quả, số thẻ khớp với từng giá trị của mỗi nhóm lọc (facet), tính trên tập kết quả của các nhóm lọc **khác**. | US-02 | — | ⬜ 6 |
| BRW-09 | Mọi tham số lọc, sắp xếp và trang phải nằm trên URL, để mở lại link thì ra cùng kết quả. | US-02 | — | ⬜ 7 |
| BRW-10 | **Nếu** tham số lọc có giá trị không hợp lệ (size, màu không có trong danh sách; `priceMin > priceMax`), **thì** hệ thống phải bỏ qua giá trị đó thay vì báo lỗi, để link cũ không vỡ. | US-02 | — | ⬜ 6 |
| BRW-11 | **Khi** tồn, giá hoặc trạng thái sản phẩm thay đổi, kết quả danh sách phải phản ánh thay đổi trong vòng ⚙10 giây. | Kiến trúc §7.5 | — | ⬜ 6 |
| BRW-12 | API danh sách phải đạt p95 ≤ 300 ms ở 50 request/giây với dữ liệu demo (phụ lục F của PRD). | NFR-03 | — | ⬜ M8 |

**Ví dụ (BRW-04, BRW-05):** phối màu A còn size 41; B còn size 42; C chỉ còn 40. Lọc `size=41,42` → A, B. Lọc `size=41,42&color=WHITE` khi chỉ A màu trắng → A.

---

## 7. Trang chi tiết sản phẩm (PDP), US-06 và US-07

| ID | Yêu cầu | Nguồn | Kiểm chứng | TT |
|---|---|---|---|---|
| PDP-01 | **Khi** khách mở một sản phẩm `ACTIVE` theo slug, hệ thống phải trả tên, mô tả, chất liệu, cách bảo quản, danh mục, giới tính, môn thể thao, và mọi phối màu theo thứ tự hiển thị. | US-06 | — | ⬜ 5 |
| PDP-02 | Mỗi phối màu phải có: mã, tên màu, nhóm màu, ảnh theo thứ tự (kèm alt), giá hiện hành, giá gốc và % giảm khi đang sale, danh sách size theo `sizeOrder`. | US-06, US-07 | — | ⬜ 5 |
| PDP-03 | Hệ thống phải mở được trực tiếp một phối màu theo mã (`/p/{slug}/{code}`) và cho biết đó là phối màu đang chọn. | US-07 | — | ⬜ 5 |
| PDP-04 | **Nếu** slug hoặc mã phối màu không tồn tại, hoặc sản phẩm không ở `ACTIVE`, **thì** hệ thống phải trả 404 như nhau cho cả ba trường hợp. | US-07 | — | ⬜ 5 |
| PDP-05 | **Nếu** mã phối màu đúng nhưng thuộc sản phẩm khác với slug trên URL, **thì** hệ thống phải trả 404. | US-07 | — | ⬜ 5 |
| PDP-06 | Tình trạng từng size trên trang chi tiết phải lấy theo INV-11 và INV-12; size `OUT_OF_STOCK` vẫn được liệt kê nhưng đánh dấu không chọn được, size `LOW_STOCK` hiện "Sắp hết". | US-07, BR-25 | — | ⬜ 5 |
| PDP-07 | Trang chi tiết phải trả giới hạn số lượng mỗi đơn của sản phẩm (BR-10), để giao diện chặn trước. | BR-10 | — | ⬜ 5 |
| PDP-08 | API chi tiết sản phẩm phải đạt p95 ≤ 200 ms ở 50 request/giây. | NFR-03 | — | ⬜ M8 |

---

## 8. Câu hỏi mở của SRS

Những chỗ PRD chưa nói đủ để viết yêu cầu. Mỗi câu có **đề xuất**; người duyệt chốt trước khi slice tương ứng bắt đầu.

| # | Câu hỏi | Đề xuất | Chặn | Trạng thái |
|---|---|---|---|---|
| Q-S1 | Điều kiện để đăng bán là gì? | Mỗi phối màu có ≥ 1 size và ≥ ⚙3 ảnh (lấy mức tối thiểu của BR-63). Xóa ảnh xuống dưới mức đó khi đang bán thì bị chặn (IMG-08). | 2b-4 | **Đã chốt** (v0.4) theo đề xuất |
| Q-S2 | Ảnh lưu ở đâu khi chạy demo (chi phí ≤ 10 USD/tháng)? | Đây là câu hỏi thiết kế: viết ADR trong slice 2b. SRS chỉ yêu cầu IMG-01, IMG-09. | 2b-3 | **Đã chốt** (v0.4): ảnh đi qua backend, vì IMG-02, IMG-03 đòi kiểm tra cỡ và nội dung file **trước** khi lưu, điều URL ký sẵn (presigned) không làm được. Chi tiết ở ADR-0012 (2b-3) |
| Q-S3 | Tồn kho kiểm tra SKU có tồn tại bằng cách nào (INV-08), khi `inventory` hiện không phụ thuộc `catalog`? | Thiết kế: `inventory` gọi API công khai của `catalog` (catalog không biết inventory, nên không có vòng). Ghi vào kiến trúc §5 trong slice 3. | 3 | **Đã chốt** (v0.13) theo đề xuất: gọi đồng bộ `catalog.CatalogApi`; lý do và các phương án ở ADR-0013 |
| Q-S4 | Nhập/điều chỉnh tồn có cần `Idempotency-Key` không (INV-07)? | Có: bấm "Lưu" hai lần sẽ nhập kho hai lần, sai số thật. | 3 | **Đã chốt** (v0.13): **bắt buộc**, thiếu key thì 400 `IDEMPOTENCY_KEY_REQUIRED` (INV-07) |
| Q-S5 | Độ trễ cho phép của danh sách (BRW-11)? | ⚙10 giây. Trang chi tiết luôn đọc tồn thật (INV-12), nên khách không đặt được size đã hết. | 6 | Mở |
| Q-S6 | "Bán chạy" tính thế nào khi M2 chưa có đơn hàng (đơn hàng có từ M3)? | Số cái đã bán trong ⚙30 ngày. Trước M3 mọi sản phẩm bằng 0, nên thứ tự rơi về mới nhất; dữ liệu demo (phụ lục F) sẽ có đơn để thử. | 6 | Mở |
| Q-S7 | Size chưa từng nhập kho có hiện trong danh sách sắp hết (INV-10) không? `inventory` chưa có dòng tồn cho size đó và không biết catalog có những size nào. | Không: danh sách chỉ gồm size đã từng nhập kho. Size mới tạo xem ở INV-09 vẫn thấy tồn 0. Hiện cả size chưa nhập thì phải hỏi catalog mọi size, hoặc thêm event để tạo sẵn dòng tồn 0. | 3c | **Đã chốt** (v0.15) theo đề xuất |

---

## 9. Quy trình làm việc theo SRS

### 9.1. Mỗi slice

1. **Trước khi code:** đọc phần **Bài** trong thẻ học của từng ID ([srs-learning.md](srs-learning.md)); đọc các yêu cầu ⬜ của slice; chốt các câu hỏi mở đang chặn; đổi trạng thái sang 🟡. Thiếu yêu cầu thì **thêm vào SRS trước** (PR riêng hoặc commit đầu của slice).
2. **Khi code:** mỗi yêu cầu có ít nhất một test. Tên test chứa ID luật khi có (`BR02_…`); với yêu cầu không có BR thì tên test mô tả hành vi, và cột Kiểm chứng trỏ tới test đó.
3. **Trước khi mở PR:** tự trả lời các câu **Vì sao?** trong thẻ học của từng ID mà không mở đáp án; thêm thẻ cho ID mới; điền cột Kiểm chứng, đổi 🟡 → ✅, chạy `task srs:check`. Thân PR liệt kê các ID SRS đã làm.
4. **Đổi yêu cầu giữa chừng:** sửa SRS (và PRD nếu đổi luật BR) trong cùng PR, tăng phiên bản, ghi vào mục 11.

### 9.2. Kế hoạch slice của M2

| Slice | Nội dung | Yêu cầu |
|---|---|---|
| 2a ✅ | Ghi sản phẩm, phối màu, giá, size; API quản trị | CAT-01 → CAT-18, CAT-25, GEN-09 → GEN-14 |
| 2b-1 | Sửa phân quyền STAFF (ma trận vai trò × use case); test cho GEN-08 | CAT-26, CAT-27, GEN-08 |
| 2b-2 | Danh sách sản phẩm cho quản trị | CAT-24, CAT-28, CAT-29 |
| 2b-3a | ADR-0012 nơi lưu ảnh; adapter lưu trữ theo API S3 | (chuẩn bị cho IMG-01, IMG-09) |
| 2b-3b | Tải ảnh lên | IMG-01 → IMG-05, IMG-09, IMG-10 (thêm ảnh) |
| 2b-3c-1 | Đổi thứ tự ảnh; ảnh chính và ảnh rê chuột | IMG-06, IMG-07, IMG-10 (đổi thứ tự) |
| 2b-3c-2 | Xóa ảnh, giữ ít nhất ⚙3 ảnh khi đang bán | IMG-08, IMG-10 (xóa) |
| 2b-4 | Đăng bán, ngừng bán (cần ảnh để kiểm điều kiện của CAT-20) | CAT-19 → CAT-22 |
| 3 | Tồn kho quản trị: nhập, điều chỉnh, nhật ký, cảnh báo sắp hết | INV-01 → INV-10 |
| 4 | Tình trạng size cho khách | INV-11, INV-12 |
| 5a ✅ | Menu danh mục | NAV-01, NAV-02, NAV-04 |
| 5b-1 | Chi tiết sản phẩm theo slug | PDP-01, PDP-02, PDP-04, PDP-07 |
| 5b-2 | Mở thẳng một phối màu; tình trạng size trên trang chi tiết | PDP-03, PDP-05, PDP-06 |
| 6 | Read model danh sách, lọc, sắp xếp, facet | BRW-01 → BRW-08, BRW-10, BRW-11 |
| 7 | Storefront: menu, trang danh sách, trang chi tiết | NAV-03, BRW-09 (cùng các yêu cầu hiển thị ở trên) |

### 9.3. Kiểm tra tự động

`task srs:check` (script `scripts/srs-check.sh`) báo lỗi khi:
- một class test được nhắc trong cột Kiểm chứng không còn tồn tại (đổi tên mà quên cập nhật SRS);
- một yêu cầu ✅ không có test nào trong cột Kiểm chứng;
- một ID còn hiệu lực chưa có thẻ học trong `srs-learning.md`, hoặc thẻ học trỏ tới ID không còn trong SRS;
- một class test được nhắc trong `srs-learning.md` không còn tồn tại.

Cũng như G2.04 mục 6.4 đã nói: công cụ này chỉ bắt **lỗi quên**, không bắt được test sai.

---

## 10. Học được gì từ từng yêu cầu

Mỗi ID ở trên là một use case nhỏ và cũng là một bài thực hành. [srs-learning.md](srs-learning.md) có một thẻ cho mỗi ID còn hiệu lực:
- **Bài:** mục cần đọc trong `D:\LearningSE\Lessons` trước khi làm ID đó;
- **Học được:** kỹ năng làm được sau khi xong;
- **Vì sao?:** câu hỏi "tại sao" kèm đáp án ẩn, để tự kiểm tra trước khi mở PR;
- **Bẫy:** lỗi hay mắc khi làm ID đó;
- **Kiểm chứng:** test chứng minh.

Cuối file có bảng ánh xạ ngược từ bài học sang ID, để học xong một bài thì biết luyện ở đâu.

## 11. Ma trận truy vết rút gọn

| Story | Yêu cầu SRS | Đã có test |
|---|---|---|
| US-22 | CAT-01 → CAT-29 (trừ CAT-23 đã bỏ), IMG-01 → IMG-10 | 38 / 38 |
| US-23 | INV-01 → INV-10 | 10 / 10 |
| US-07 | INV-11, INV-12, PDP-03 → PDP-07, CAT-05, CAT-09 | 4 / 9 |
| US-06 | PDP-01, PDP-02 | 0 / 2 |
| US-01 | NAV-01 → NAV-04 | 3 / 4 |
| US-02, US-04 | BRW-01 → BRW-12 | 0 / 12 |
| US-24 (phần phân quyền) | CAT-26, CAT-27 | 2 / 2 |

## 12. Lịch sử thay đổi

| Phiên bản | Thay đổi | Lý do |
|---|---|---|
| 0.19 | CAT-14: thêm `ProductPersistenceAdapterIT#racingSizeIsCaughtByTheUniqueConstraint`. Hai admin cùng thêm một size trước đây nhận 500, vì constraint `ux_skus_code` báo trước `ux_skus_variant_size` và chưa được dịch sang 409 | Bug tìm thấy khi dọn dẹp trước M3 |
| 0.18 | Slice 5a: NAV-01, NAV-02, NAV-04 ✅. `GET /api/v1/categories` và `/categories/{nhóm}[/{loại}]` mở cho khách; mỗi nút kèm các menu (`MEN`, `WOMEN`, `KIDS`) có sản phẩm đang bán, `UNISEX` tính cho Nam và Nữ; trình duyệt được giữ 60 giây (`Cache-Control: public, max-age=60`), chưa cache ở backend. Tách slice 5 thành 5a, 5b-1, 5b-2. PDP-06: frontend ghép tình trạng size (INV-11) với chi tiết sản phẩm theo `skuCode`, vì catalog không được phụ thuộc inventory | Slice 5 trong một PR quá 400 dòng |
| 0.17 | Slice 4: INV-11, INV-12 ✅. `GET /api/v1/variants/{code}/availability` mở cho khách, trả mức chứ không trả số; ngưỡng ⚙3 đọc từ `shop.inventory.customer-low-stock-threshold`; phối màu của sản phẩm DRAFT hoặc ARCHIVED trả 404 như mã không tồn tại; size chưa nhập kho là `OUT_OF_STOCK`; không cache, trả `Cache-Control: no-store` | Trang chi tiết cần tình trạng size luôn mới (US-07) |
| 0.16 | Slice 3c-2: INV-10 ✅. Ngưỡng ⚙5 đọc từ `shop.inventory.low-stock-threshold`; danh sách phân trang theo số trang; size không còn trong catalog vẫn hiện, không có nhãn | US-23 hoàn tất |
| 0.15 | Slice 3c-1: INV-09 ✅ (nhật ký phân trang bằng con trỏ, `limit` mặc định 20, tối đa 100). Chốt Q-S7: danh sách sắp hết chỉ gồm size đã từng nhập kho. Tách slice 3c thành 3c-1 (INV-09) và 3c-2 (INV-10) | Cả 3c trong một PR quá 400 dòng |
| 0.14 | Slice 3b: INV-07 ✅. Key được ghi nhận trong cùng transaction với việc đổi tồn (ADR-0014); key phải là UUID, sai định dạng trả 400 `VALIDATION_FAILED` | Nhập kho gửi lại không còn bị cộng hai lần |
| 0.13 | Slice 3a: INV-01 → INV-06, INV-08 ✅. Chốt Q-S3 (gọi `catalog.CatalogApi`, ADR-0013) và Q-S4 (`Idempotency-Key` bắt buộc; INV-07 viết lại). Tách slice 3 thành 3a (nhập, điều chỉnh), 3b (INV-07), 3c (INV-09, INV-10) | Cả slice 3 trong một PR quá 400 dòng |
| 0.12 | Slice 2b-4b: CAT-21, CAT-22 ✅; US-22 đủ 38/38. Event "đã ngừng bán" để sang slice 6, cùng read model sẽ nghe nó (G3.09 §9.4). `Clock` của ứng dụng đếm theo micro giây cho khớp `TIMESTAMPTZ`: trước đó response có thể trả thời điểm khác với thời điểm đã lưu | Chưa có bên nghe thì chưa phát event; test tích hợp bắt được lệch độ chính xác của thời gian |
| 0.11 | Slice 2b-4a: CAT-19, CAT-20 ✅, CAT-22 🟡 (còn nửa ngừng bán). CAT-20 thêm điều kiện có mô tả (PDP-01 hiển thị mô tả; javadoc và migration đã ghi luật này nhưng SRS thiếu). CAT-19 ghi thời điểm đăng bán lần đầu cho BRW-07. GEN-01 thêm `arguments` | Client cần biết thiếu gì mà không phải đọc thông điệp |
| 0.10 | Slice 2b-3c-2: IMG-08, IMG-10 ✅. ⚙3 ảnh tối thiểu thành cấu hình `shop.catalog.min-images-per-variant`, dùng lại cho CAT-20. File của ảnh bị xóa được xóa sau commit qua outbox của Spring Modulith (ADR-0004). Sửa số đếm US-22 (bản 0.8 quên tăng) | Hết nhóm IMG |
| 0.9 | GEN-03 mở rộng: tham số query, path, multipart sai cũng trả `VALIDATION_FAILED` kèm danh sách trường (trước đó trả `BAD_REQUEST` không có danh sách). GEN-11 thêm test: request cũ trả 412 trước khi kiểm mã trùng | Review toàn bộ code tìm ra một loại lỗi mang hai mã |
| 0.8 | Slice 2b-3c-1: IMG-06, IMG-07 ✅; IMG-10 thêm phần đổi thứ tự. Tách 2b-3c thành 2b-3c-1 (đổi thứ tự) và 2b-3c-2 (xóa) | Cả 2b-3c trong một PR ra khoảng 600 dòng |
| 0.7 | Slice 2b-3b: IMG-01 → IMG-05, IMG-09 ✅; IMG-10 🟡 (thêm ảnh xong, còn xóa và đổi thứ tự ở 2b-3c) | Slice tải ảnh lên đã có test |
| 0.6 | Tách slice 2b-3 thành 2b-3a (ADR-0012 và adapter lưu trữ), 2b-3b (tải ảnh lên), 2b-3c (đổi thứ tự, xóa); IMG-01 → IMG-05, IMG-09, IMG-10 chuyển 🟡 | Làm cả 10 ID trong một PR ra khoảng 850 dòng code chính |
| 0.5 | Viết lại CAT-24 (thứ tự, nội dung mỗi dòng); tách hai yêu cầu mới CAT-28 (lọc theo nhiều trạng thái) và CAT-29 (tìm theo tên hoặc slug, không phân biệt hoa thường và dấu); thêm ví dụ. Slice 2b-2: CAT-24, CAT-28, CAT-29 ✅ | Câu cũ chưa đủ để viết test; gộp ba ý vào một câu thì không đơn nhất (G2.04) |
| 0.4 | Chốt Q-S1 (điều kiện đăng bán) và Q-S2 (ảnh đi qua backend); tách slice 2b thành 2b-1 → 2b-4, mỗi phần một PR. Slice 2b-1: CAT-26, CAT-27, GEN-08 ✅ | Slice 2b có khoảng 20 ID, quá lớn cho một lần review |
| 0.3 | Thêm mục 10 "Học được gì sau mỗi slice": bài học và mục cần đọc, kỹ năng làm được, bằng chứng trong repo, câu hỏi tự kiểm; ánh xạ ngược bài học → yêu cầu | Mỗi slice vừa là việc của sản phẩm vừa là bài thực hành của lộ trình học |
| 0.2 | Tự review theo G2.04: tách CAT-14 (thêm CAT-25 cho GTIN); bỏ CAT-23, INV-13 (là cách làm, không kiểm chứng được); thêm CAT-26, CAT-27 (STAFF không được sửa sản phẩm và giá, theo US-24 và BR-54); định nghĩa "mới nhất" và "bán chạy" (BRW-07, Q-S6); bổ sung test kiểm chứng cho CAT-07, CAT-16 | Câu không đơn nhất, câu mơ hồ, và một yêu cầu PRD bị bỏ sót |
| 0.1 | Bản đầu: quy ước chung, toàn bộ M2 (CAT, IMG, INV, NAV, BRW, PDP); đánh dấu phần đã làm ở slice 2a; 5 câu hỏi mở | Ghi chú AC của PRD chưa đủ để code M2 mà không phải đoán |
