# PRD: Fashion-shop, bản 1

| Trạng thái | Phiên bản | Người viết | Người duyệt | Cập nhật |
|---|---|---|---|---|
| Đã duyệt | 0.5 | <bạn> | <bạn> (vai Product Owner) | 2026-12-04 |

> Tên thương hiệu tạm: **NHỊP** (xem Q1). Luật nghiệp vụ chi tiết: [phụ lục E](#e-luật-nghiệp-vụ-br). Nghiên cứu đầu vào: [../research/01-adidas-research.md](../research/01-adidas-research.md).
> Hành vi chính xác từng yêu cầu (biên, lỗi, trạng thái, test kiểm chứng): [srs.md](srs.md).
> PRD này nói **cái gì** và **vì sao**. Còn **làm thế nào** thì xem [../architecture/architecture.md](../architecture/architecture.md) và [../adr/](../adr/).

---

## 0. Tóm tắt

Các shop thời trang thể thao nhỏ ở Việt Nam thường bán qua Facebook, Shopee và một bảng tính tồn kho. Vì vậy hay bán quá số hàng đang có ở size hot, khách khó lọc đúng size và màu, và shop không giữ chân được khách quen. Bản 1 làm một web shop: khách tìm và lọc theo size, màu, giá; chọn đúng phối màu và size còn hàng; thanh toán online; theo dõi đơn hàng. Chủ shop quản lý sản phẩm, tồn kho theo từng size và đơn hàng. Thành công nghĩa là **không có đơn nào bán vượt tồn kho** và **≥ 2% phiên truy cập dẫn tới đặt hàng thành công**.

Dự án có thêm một mục tiêu song song: làm **sản phẩm portfolio**, thể hiện được năng lực kỹ sư phần mềm qua thiết kế, chất lượng code, kiểm thử, vận hành và bảo mật. Sau đó mở rộng sang AI (gợi ý sản phẩm, tìm kiếm ngữ nghĩa, trợ lý mua sắm).

## 1. Bối cảnh và vấn đề

Các số liệu dưới đây là **giả định cho dự án học**, dựng theo một shop giả tưởng bán khoảng 300 mẫu và 2.000 SKU:

- Shop bán trên nhiều kênh, tồn kho cập nhật tay. Với mẫu hot ở size phổ biến (40–42), khoảng 5% đơn phải gọi điện hủy vì hết hàng.
- Khách nhắn tin hỏi "size 41 màu trắng còn không?" chiếm phần lớn tin nhắn tư vấn. Nhu cầu thật ở đây là **lọc theo size còn hàng**.
- Khi có drop mẫu giới hạn, lượng truy cập tăng gấp 10–20 lần trong 10 phút đầu. Kênh hiện tại không chịu được và không công bằng: ai nhắn nhanh thì mua được.
- Shop không có dữ liệu khách quen, nên không có cơ chế tích điểm hay ưu đãi thành viên.

Tham chiếu: adidas giải các bài toán trên bằng mô hình phối màu → size, bộ lọc theo size và số lượng, giới hạn 2 sản phẩm mỗi đơn, phòng chờ cho mẫu hot và chương trình thành viên adiClub (xem tài liệu nghiên cứu, mục 3–4).

## 2. Mục tiêu và chỉ số

| Loại | Chỉ số | Hiện tại | Mục tiêu bản 1 |
|---|---|---|---|
| Mục tiêu | Tỉ lệ chuyển đổi: phiên truy cập → đặt hàng thành công | không đo được | ≥ 2% |
| Mục tiêu | Tỉ lệ giỏ hàng → đặt hàng thành công (1 − tỉ lệ bỏ giỏ) | không đo được | ≥ 30% |
| Mục tiêu | Thời gian từ trang chủ tới khi đặt hàng xong (trung vị, khách đã có tài khoản) | không đo được | ≤ 3 phút |
| Mục tiêu | Tỉ lệ tìm kiếm hoặc lọc có kết quả | không đo được | ≥ 90% |
| Rào chắn | Số đơn đã thanh toán nhưng không có hàng (oversell) | ~5% đơn mẫu hot | **0** |
| Rào chắn | Bị trừ tiền 2 lần cho cùng một đơn | chưa ghi nhận | **0** |
| Rào chắn | Thời gian tải trang danh sách và chi tiết sản phẩm (LCP p75, 4G) | — | ≤ 2,5 giây |
| Portfolio | Có ADR cho mọi quyết định lớn; CI xanh; coverage domain ≥ 70%; demo chạy online | — | Đạt |

## 3. Ngoài phạm vi bản 1

- **App di động native**: web responsive là đủ, xem lại khi có PWA.
- **Bán đa kênh và đồng bộ Shopee/Lazada**: cần tích hợp API bên ngoài, để bản 3.
- **Nhiều kho và giao hàng từ cửa hàng gần nhất (ship-from-store)**: một kho là đủ cho shop nhỏ.
- **Tự xử lý thẻ thanh toán**: dùng cổng thanh toán có sandbox, không lưu số thẻ.
- **Nhiều ngôn ngữ và nhiều loại tiền**: bản 1 chỉ tiếng Việt và VND. Code vẫn để sẵn khả năng i18n.
- **Cá nhân hóa bằng AI**: bản 1 chỉ có gợi ý theo luật (cùng danh mục, bán chạy). AI vào ở bản 2 (xem mục 12).
- **Đánh giá có ảnh và hỏi đáp sản phẩm**: bản 1 chỉ có sao và đánh giá chữ (P2).
- **Tích hợp API đơn vị vận chuyển (GHN, GHTK)**: bản 1 dùng phí ship cố định toàn quốc, mã vận đơn nhập tay (BR-20). Tích hợp ở bản 2.
- **Xuất hóa đơn VAT điện tử**: giá đã gồm VAT (BR-04); hóa đơn đỏ cần tích hợp nhà cung cấp hóa đơn điện tử, để bản 3.
- **Hoàn tiền tự động qua cổng**: bản 1 admin hoàn tiền thủ công rồi đánh dấu trên hệ thống (BR-31).
- **Hạng thành viên (tier)**: bản 1 chỉ có tích và dùng điểm (BR-40). Hạng thành viên để bản 2.

## 4. Người dùng

- **Minh** (khách, 24 tuổi, dân văn phòng chạy bộ cuối tuần): mua trên điện thoại giờ nghỉ trưa, biết rõ size của mình. Ghét nhất là "đặt xong mới báo hết size".
- **Trang** (khách, 19 tuổi, mê sneaker): canh drop mẫu giới hạn, cần **công bằng** và biết rõ mình đang ở vị trí nào trong hàng chờ.
- **Anh Khoa** (chủ shop): nhập hàng theo lô, cần biết size nào sắp hết, đơn nào cần đóng gói hôm nay, mẫu nào bán chậm.
- **Linh** (nhân viên kho): đóng gói, cập nhật trạng thái giao hàng. Chỉ được xem đơn, không được sửa giá.

## 5. Hành trình và phạm vi bản 1

```
Khám phá → Tìm/Lọc → Xem chi tiết → Chọn màu + size → Giỏ hàng → Thanh toán → Theo dõi đơn → (Đổi trả)
```

Bản 1 phủ 7 bước đầu ở mức tối thiểu. Đổi trả chỉ ở mức "gửi yêu cầu" (US-19), còn xử lý thì làm tay.

## 6. Yêu cầu chức năng

Ưu tiên: **P0** bắt buộc cho bản 1 · **P1** nên có · **P2** có thì tốt.

### 6.1. Khám phá và danh mục
| ID | User story | Ưu tiên | Ghi chú AC |
|---|---|---|---|
| US-01 | Là khách, tôi muốn duyệt sản phẩm qua menu Nam / Nữ / Trẻ em → Giày / Quần áo / Phụ kiện → loại, để tìm nhanh đúng nhóm | P0 | Menu 3 cấp = giới tính × cây danh mục 2 cấp ([ADR-0008](../adr/0008-gender-as-attribute-category-by-type.md)); sản phẩm unisex hiện ở cả Nam và Nữ; URL dễ đọc (`/nam/giay/chay-bo`) |
| US-02 | Là khách, tôi muốn lọc theo size, màu, khoảng giá, môn thể thao, đang giảm giá, và sắp xếp (mới nhất, giá tăng/giảm, bán chạy), để bớt phải lướt | P0 | Lọc size nghĩa là **còn hàng ở size đó**; nhiều giá trị trong cùng một nhóm lọc là OR, giữa các nhóm là AND; đếm số kết quả; bộ lọc nằm trên URL để chia sẻ được |
| US-03 | Là khách, tôi muốn tìm kiếm bằng từ khóa và thấy gợi ý khi đang gõ, để tới thẳng sản phẩm | P0 | Không phân biệt dấu ("giay chay bo" vẫn khớp "giày chạy bộ"); gợi ý ≤ 200 ms |
| US-04 | Là khách, tôi muốn thấy thẻ sản phẩm có ảnh, giá (giá gốc gạch ngang nếu giảm), số phối màu và nhãn (Mới, Bán chạy), để so sánh nhanh | P0 | Rê chuột vào thì đổi sang ảnh thứ hai |
| US-05 | Là khách, tôi muốn trang chủ có banner chiến dịch và các dải sản phẩm (Hàng mới, Bán chạy), để biết shop đang có gì hot | P1 | Admin cấu hình được, không phải sửa code |

### 6.2. Chi tiết sản phẩm
| ID | User story | Ưu tiên | Ghi chú AC |
|---|---|---|---|
| US-06 | Là khách, tôi muốn xem bộ ảnh, mô tả, chất liệu, cách bảo quản của sản phẩm, để quyết định mua | P0 | |
| US-07 | Là khách, tôi muốn đổi giữa các phối màu và chọn size, thấy ngay size nào hết hàng, để không chọn nhầm | P0 | Mỗi phối màu có URL riêng; size hết hàng bị vô hiệu; **không hiện số tồn thật**, chỉ hiện "Sắp hết" khi ≤ 3 |
| US-08 | Là khách, tôi muốn xem bảng size và gợi ý "đúng size / rộng / chật", để chọn đúng | P1 | |
| US-09 | Là khách, tôi muốn thấy "Sản phẩm tương tự" và "Phối cùng", để mua thêm | P1 | Bản 1: gợi ý theo luật. Bản 2: AI (US-30, US-31) |
| US-10 | Là khách đã mua, tôi muốn đánh giá sao kèm nhận xét, để giúp người sau | P2 | Chỉ người đã nhận hàng mới được đánh giá |

### 6.3. Giỏ hàng, wishlist, thanh toán
| ID | User story | Ưu tiên | Ghi chú AC |
|---|---|---|---|
| US-11 | Là khách (chưa hoặc đã đăng nhập), tôi muốn thêm hàng vào giỏ, sửa số lượng, xóa, để chuẩn bị mua | P0 | Giới hạn số lượng: BR-10; giỏ của khách vãng lai được **gộp** vào giỏ tài khoản khi đăng nhập (BR-11) |
| US-12 | Là khách, tôi muốn lưu sản phẩm vào wishlist, để mua sau | P1 | Cần đăng nhập |
| US-13 | Là khách, tôi muốn nhập địa chỉ, chọn cách giao, thấy phí ship và tổng tiền, để thanh toán | P0 | Phí ship và ngưỡng miễn phí: BR-19, BR-20; địa chỉ 2 cấp (Q8) |
| US-14 | Là khách, tôi muốn thanh toán online (cổng thanh toán) hoặc COD, để hoàn tất đơn | P0 | Use case UC-01 (phụ lục B): thất bại, hết thời gian, cổng gọi lại nhiều lần |
| US-15 | Là khách, tôi muốn nhập mã giảm giá, để được ưu đãi | P1 | BR-14 → BR-18 |
| US-16 | Là khách, tôi muốn hàng trong đơn được **giữ** trong lúc tôi thanh toán, để không bị người khác mua mất | P0 | Giữ 15 phút; hết giờ thì trả hàng về kho |
| US-34 | Là khách vãng lai, tôi muốn đặt hàng **không cần tạo tài khoản**, để mua nhanh | P0 | Bắt buộc email + SĐT; không tích điểm; sau khi đặt xong, gợi ý tạo tài khoản bằng chính email đó; đơn đã đặt được gắn vào tài khoản sau khi email được xác thực |
| US-35 | Là khách, tôi muốn biết ngay khi giá hoặc tồn kho trong giỏ thay đổi, để không bất ngờ lúc thanh toán | P0 | Giỏ không giữ hàng; mỗi lần mở giỏ và lúc đặt hàng đều tính lại giá và tồn (BR-12, BR-13) |

### 6.4. Tài khoản và đơn hàng
| ID | User story | Ưu tiên | Ghi chú AC |
|---|---|---|---|
| US-17 | Là khách, tôi muốn đăng ký và đăng nhập (email + mật khẩu, Google), để lưu thông tin | P0 | Đăng xuất khỏi mọi thiết bị: P2; luật mật khẩu và phiên đăng nhập: BR-50 → BR-53 |
| US-36 | Là khách, tôi muốn đặt lại mật khẩu qua email khi quên, để vào lại tài khoản | P0 | Link dùng 1 lần, hết hạn sau 30 phút; luôn trả lời giống nhau dù email có tồn tại hay không (chống dò email) |
| US-37 | Là khách, tôi muốn xác thực email, để bảo vệ tài khoản và dùng được điểm thưởng | P1 | Chưa xác thực vẫn mua hàng được, nhưng chưa dùng được điểm |
| US-38 | Là khách, tôi muốn hủy đơn khi shop chưa đóng gói, để đổi ý | P0 | BR-30, BR-31 |
| US-18 | Là khách, tôi muốn xem lịch sử đơn và trạng thái từng đơn, để biết khi nào nhận hàng | P0 | Khách vãng lai tra đơn bằng mã đơn + email (giới hạn ⚙10 lần thử/giờ mỗi IP, chống dò); trả lời giống nhau khi sai mã hay sai email |
| US-19 | Là khách, tôi muốn gửi yêu cầu đổi/trả trong 30 ngày, để đổi size | P2 | |
| US-20 | Là khách, tôi muốn quản lý sổ địa chỉ, để đặt hàng nhanh | P1 | |
| US-21 | Là thành viên, tôi muốn tích điểm khi đơn hoàn tất và dùng điểm để giảm giá, để được lợi khi mua thường xuyên | P1 | BR-40 → BR-44 |

### 6.5. Quản trị (admin, nhân viên)
| ID | User story | Ưu tiên | Ghi chú AC |
|---|---|---|---|
| US-22 | Là chủ shop, tôi muốn tạo và sửa sản phẩm, phối màu, size, giá, ảnh, để đăng bán | P0 | Có trạng thái nháp / đang bán / ngừng bán |
| US-23 | Là chủ shop, tôi muốn nhập kho và điều chỉnh tồn theo SKU kèm lý do, để tồn kho luôn đúng | P0 | Mọi thay đổi tồn đều có nhật ký (ai, khi nào, vì sao) |
| US-24 | Là nhân viên kho, tôi muốn xem đơn cần xử lý và chuyển trạng thái (đóng gói → đã giao cho bên vận chuyển → đã giao), để vận hành | P0 | Phân quyền: nhân viên không sửa được giá và sản phẩm |
| US-25 | Là chủ shop, tôi muốn xem doanh thu, mẫu bán chạy và SKU sắp hết, để nhập hàng | P1 | |
| US-26 | Là chủ shop, tôi muốn tạo mã giảm giá và chương trình sale theo %, để kích cầu | P1 | BR-14 → BR-18 |
| US-39 | Là chủ shop, tôi muốn tạo tài khoản nhân viên và khóa tài khoản khi nhân viên nghỉ, để kiểm soát quyền | P0 | Tài khoản ADMIN đầu tiên được tạo từ biến môi trường lúc khởi động; không ai tự đăng ký được vai trò STAFF hay ADMIN |
| US-40 | Là chủ shop, tôi muốn xem phễu chuyển đổi (xem sản phẩm → thêm giỏ → đặt hàng → thanh toán), để đo được mục tiêu ở mục 2 | P1 | Không có cái này thì các chỉ số ở mục 2 không đo được (BR-60) |
| US-41 | Là khách, tôi muốn đọc chính sách bảo mật, đổi trả, giao hàng và điều khoản, để yên tâm mua | P1 | Trang tĩnh, admin sửa được nội dung |

### 6.6. Drop mẫu giới hạn
| ID | User story | Ưu tiên | Ghi chú AC |
|---|---|---|---|
| US-27 | Là chủ shop, tôi muốn đặt giờ mở bán cho một mẫu và giới hạn mỗi tài khoản 1 đôi, để bán công bằng | P1 | |
| US-28 | Là khách, tôi muốn vào **phòng chờ** khi mở bán và thấy vị trí của mình, để biết còn cơ hội hay không | P1 | Ai vào trước được phục vụ trước; khi hết hàng, báo ngay cho toàn bộ hàng chờ |

## 7. Yêu cầu phi chức năng

| ID | Yêu cầu | Kiểm chứng |
|---|---|---|
| NFR-01 | Không bao giờ bán vượt tồn kho: tổng hàng đang giữ + đã bán của một SKU ≤ tồn đã nhập | Test 200 luồng cùng mua SKU còn 1 cái, lặp 100 lần (M4); truy vấn đối soát hằng ngày |
| NFR-02 | Mỗi đơn chỉ thanh toán thành công tối đa 1 lần, kể cả khi cổng gọi lại nhiều lần hoặc khách bấm 2 lần | Integration test gửi trùng request và webhook (M4) |
| NFR-03 | API danh sách và tìm kiếm: p95 ≤ 300 ms với 50 request/giây; trang chi tiết: p95 ≤ 200 ms | Load test k6 (M8) |
| NFR-04 | Drop: chịu 1.000 request/giây trong 5 phút, lỗi 5xx < 0,1% | Load test kịch bản drop (M8) |
| NFR-05 | Luồng đặt hàng sẵn sàng 99,5% mỗi tháng | Health check + SLO dashboard (M7) |
| NFR-06 | Bảo mật: OWASP Top 10, mật khẩu băm bằng thuật toán chậm, không lưu số thẻ, phân quyền theo vai trò, giới hạn tần suất ở đăng nhập | Checklist OWASP + quét dependency trên CI (M6) |
| NFR-07 | SEO: trang danh sách và chi tiết render sẵn phía server, có meta, canonical, sitemap, dữ liệu có cấu trúc (schema.org Product) | Lighthouse SEO ≥ 90 (M5) |
| NFR-08 | Truy cập được: dùng bàn phím được, đủ độ tương phản, ảnh có alt | Lighthouse Accessibility ≥ 90 (M5) |
| NFR-09 | Chất lượng: coverage domain ≥ 70%, CI chạy test + lint mọi PR, quyết định lớn có ADR | CI (từ M0) |
| NFR-10 | Quan sát được: log có cấu trúc kèm trace id, metrics nghiệp vụ (đơn/phút, tỉ lệ thanh toán lỗi) | Dashboard (M7) |
| NFR-11 | Dữ liệu cá nhân: chỉ thu thập họ tên, email, SĐT, địa chỉ; khách xóa được tài khoản. Tuân thủ Nghị định 13/2023/NĐ-CP về bảo vệ dữ liệu cá nhân: có **sự đồng ý rõ ràng** khi đăng ký và đặt hàng (checkbox chính sách bảo mật, không tích sẵn), ghi lại thời điểm và phiên bản chính sách đã đồng ý; email marketing phải có đồng ý riêng | Review schema + luồng đăng ký (M3) |
| NFR-12 | Sao lưu: mất tối đa 24 giờ dữ liệu (RPO), khôi phục trong ≤ 4 giờ (RTO); mỗi tháng thử khôi phục 1 lần | Biên bản thử khôi phục (M5 trở đi) |

Chuỗi suy luận con số tải: phụ lục D.

## 8. Ràng buộc và phụ thuộc

- Một người làm, vừa làm vừa học, theo lộ trình `D:\LearningSE\Lessons`. Backend dùng Java (theo bộ bài học).
- **Trọng tâm đầu tư: backend.** Frontend phải đủ đẹp và đủ chuẩn (SEO, responsive, accessibility) nhưng ưu tiên dùng thư viện có sẵn. Thời gian và độ sâu kỹ thuật (thiết kế domain, concurrency, nhất quán dữ liệu, hiệu năng, bảo mật, quan sát) dồn vào backend. Tỉ lệ công sức dự kiến: BE ~70%, FE ~30%.
- Cần cổng thanh toán có **sandbox và webhook**. Nếu chưa đăng ký được, dùng cổng giả lập tự viết.
- Ảnh sản phẩm: tự chụp, ảnh stock miễn phí hoặc ảnh AI tạo. **Không dùng** ảnh, logo, tên hay nội dung của adidas.
- Chi phí hạ tầng demo ≤ 10 USD/tháng.

## 9. Giả định

- A1. ~80% khách mua trên điện thoại.
- A2. Shop có ~300 mẫu, ~1.000 phối màu, ~2.000–8.000 SKU, nghĩa là dữ liệu vừa trong một database quan hệ.
- A3. Lượng truy cập ngày thường ~5.000 phiên/ngày; ngày drop tăng 10–20 lần trong 10 phút đầu.
- A4. Giữ hàng 15 phút là đủ cho khách thanh toán bằng ví hoặc ngân hàng.

## 10. Câu hỏi mở

| # | Câu hỏi | Người trả lời | Trạng thái |
|---|---|---|---|
| Q1 | Tên thương hiệu và logo? | Bạn | **Chốt tạm (v0.2):** **NHỊP**, gợi nhịp chạy và nhịp sống, tiếng Việt, dễ nhớ. Tên mã trong code vẫn là `fashionshop`. Logo dạng chữ (wordmark) đơn giản, làm ở M5. Đổi tên sau không ảnh hưởng code. |
| Q2 | Cổng thanh toán nào? | Bạn | **Chốt (v0.2):** M3 tự viết **cổng giả lập** (có trang "thanh toán", chữ ký HMAC, webhook, bấm được thành công/thất bại/không gửi webhook) để test mọi nhánh của UC-01. M6 thêm **VNPay sandbox**. Hai cổng phải thay nhau được mà luồng mua không đổi (cách làm: tài liệu kiến trúc mục 9). |
| Q3 | Có COD ở bản 1 không? | Bạn | **Chốt (v0.2):** Có, P0, vì COD phổ biến ở VN. Luật: BR-21 → BR-23. |
| Q4 | Tỉ lệ quy đổi điểm? | Bạn | **Chốt (v0.2):** tích 1 điểm cho mỗi 10.000₫ đã trả; 1 điểm = 100₫ khi dùng, tức hoàn lại ~1%. Chi tiết: BR-40 → BR-44. |
| Q5 | Drop làm ở bản 1 hay bản 2? | Bạn | **Chốt (v0.2):** M8, sau khi luồng mua bình thường đã có test và quan sát đầy đủ. |
| Q6 | Ngưỡng miễn phí ship tính trước hay sau giảm giá? | Bạn | **Chốt (v0.2):** tính trên số tiền **sau voucher, trước khi trừ điểm** (BR-19). |
| Q7 | Khách vãng lai có mua được không? | Bạn | **Chốt (v0.2):** Có (US-34). Riêng drop thì bắt buộc tài khoản, để giới hạn mỗi người 1 đôi. |
| Q8 | Địa chỉ giao hàng mấy cấp? | Bạn | **Chốt (v0.2):** 2 cấp **Tỉnh/Thành → Phường/Xã** theo đơn vị hành chính từ 01/07/2025 (34 tỉnh, bỏ cấp huyện), cộng địa chỉ chi tiết. Danh mục hành chính lưu thành bảng tham chiếu, cập nhật được. |
| Q9 | Đo các chỉ số ở mục 2 bằng gì? | Bạn | **Chốt (v0.2):** hệ thống tự ghi các event nghiệp vụ (BR-60); dùng một công cụ web analytics tự host, không cookie (ví dụ Umami) cho lượt xem trang và phiên. Không dùng Google Analytics, để giữ quyền riêng tư và tránh banner cookie. |
| Q10 | Dữ liệu demo lấy đâu? | Bạn | **Chốt (v0.2):** script seed sinh ~60 sản phẩm, ~150 phối màu, ~900 SKU; ảnh lấy từ Unsplash/Pexels (giấy phép miễn phí) hoặc AI tạo; mô tả tự viết. Phụ lục F. |

## 11. Rủi ro

| Rủi ro | Khả năng | Ảnh hưởng | Cách giảm |
|---|---|---|---|
| Bán vượt tồn khi nhiều người mua cùng lúc | Cao (ngày drop) | Rất cao | Thiết kế giữ hàng nguyên tử từ M2; test NFR-01 ở M4 |
| Cổng thanh toán gọi lại trễ, trùng hoặc không gọi | Cao | Cao | Webhook idempotent + job đối soát định kỳ |
| Bot gom hàng ngày drop | Trung bình | Cao | Giới hạn mỗi tài khoản, rate limit, phòng chờ |
| Phạm vi phình to (vừa học vừa làm) | Cao | Trung bình | Bám P0; mỗi mốc phải demo được; tính năng mới phải thêm vào PRD trước |
| Vi phạm thương hiệu khi "lấy cảm hứng" | Thấp | Cao | Chỉ học UX và kỹ thuật; dùng tài sản tự tạo (mục 8) |

## 12. Kế hoạch phát hành

| Mốc | Nội dung | Bài học chính |
|---|---|---|
| M0 | Khởi tạo repo, công cụ đồng bộ, CI, khung backend và frontend chạy được end-to-end (một endpoint health + một trang) | G1.x |
| M1 | ✅ PRD, kiến trúc, ERD, ADR-0001 → 0007, coding conventions (đã xong 2026-12-04, làm trước M0) | G2.03–04, G3.06, G3.10 |
| M2 | Catalog + Inventory: US-01, 02, 04, 06, 07, 22, 23 | G0, G3.01–09, G4.01–05 |
| M3 | Identity + Cart + Checkout + Order + Payment (giả lập) + COD: US-03, 11, 13, 14, 16, 17, 18, 24, 34, 35, 36, 38, 39 | G4.06–12, G8.02–03 |
| M4 | Kiểm thử sâu: NFR-01, NFR-02, test tích hợp, E2E | G5.x |
| M5 | Storefront hoàn chỉnh, SEO, accessibility, deploy staging | G6.01–03 |
| M6 | Bảo mật + P1 (voucher, wishlist, loyalty, dashboard admin, VNPay sandbox, đo lường): US-05, 08, 09, 12, 15, 20, 21, 25, 26, 37, 40, 41 | G8.x |
| M7 | Quan sát: log, metrics, tracing, SLO | G7.x |
| M8 | Drop + phòng chờ + load test (US-27, 28; NFR-03, 04); đo k6 khi bật và tắt virtual thread rồi mới quyết định bật (bài G4.03, quyết định 7) | G9.x |
| M9 | **Bản 2: lớp AI**: tìm kiếm ngữ nghĩa, gợi ý, trợ lý mua sắm, tư vấn size | (AI Engineer) |

### Định hướng bản 2 (AI): ghi trước để thiết kế chừa chỗ
| ID | User story | Ghi chú |
|---|---|---|
| US-30 | Là khách, tôi muốn tìm bằng câu tự nhiên ("giày chạy bộ nhẹ, màu sáng, dưới 2 triệu") | Tìm theo nghĩa (vector) + bộ lọc có cấu trúc |
| US-31 | Là khách, tôi muốn được gợi ý "phối cùng" hợp phong cách | Gợi ý từ embedding ảnh và văn bản |
| US-32 | Là khách, tôi muốn hỏi trợ lý: "đôi nào hợp chạy 10 km, chân bè?" và được dẫn tới sản phẩm thật | Trợ lý LLM gọi tool truy vấn catalog và tồn kho; không bịa sản phẩm |
| US-33 | Là khách, tôi muốn được gợi ý size dựa trên các đôi đã mua và lịch sử đổi trả | |

## 13. Lịch sử thay đổi

| Phiên bản | Thay đổi | Lý do |
|---|---|---|
| 0.1 | Bản nháp đầu | Sau khi nghiên cứu adidas.com.vn |
| 0.2 | Chốt Q1–Q10; thêm US-34 → US-41 (khách vãng lai, giá/tồn thay đổi trong giỏ, quên mật khẩu, xác thực email, hủy đơn, quản lý nhân viên, phễu chuyển đổi, trang chính sách); thêm phụ lục E (luật nghiệp vụ BR) và F (dữ liệu demo); bổ sung ngoài phạm vi | Rà soát: các chỗ chưa rõ sẽ chặn việc viết code ở M2–M3 |
| 0.3 | Sửa chỉ số chuyển đổi (≥ 2% phiên → đơn, ≥ 30% giỏ → đơn); thêm BR-45 (trừ tạm điểm); làm rõ BR-17 (webhook trễ); NFR-11 thêm Nghị định 13/2023; thêm NFR-12 (sao lưu); gỡ chi tiết kỹ thuật khỏi Q2, Q9 | Review trước khi bắt đầu M0 |
| 0.5 | Menu theo ADR-0008 (giới tính là thuộc tính); BR-02 thêm khung giờ sale; BR-63 phục vụ WebP/AVIF qua Next.js; dữ liệu demo theo cây mới | Chốt trước khi viết code M2 |
| 0.4 | Sửa bảng BR-17/BR-18 bị vỡ; ví dụ tính tiền (phụ lục C) khớp BR-14, BR-19, BR-42; chống dò mã voucher và tra đơn; nhân viên cập nhật `DELIVERED`; sắp lại mốc M0/M1 | Review vòng 2 |

## Phụ lục

### A. Story map (rút gọn)
```
Khám phá     | Tìm/Lọc       | Chi tiết       | Giỏ           | Thanh toán      | Sau mua
-------------+---------------+----------------+---------------+-----------------+--------------
US-01 menu   | US-02 lọc     | US-06 thông tin| US-11 giỏ     | US-13 địa chỉ   | US-18 đơn hàng
US-05 home   | US-03 tìm     | US-07 màu/size | US-12 wishlist| US-14 trả tiền  | US-21 điểm
             | US-04 thẻ SP  | US-08 bảng size|               | US-15 mã giảm   | US-19 đổi trả
             |               | US-09 gợi ý    |               | US-16 giữ hàng  | US-10 đánh giá
```

### B. UC-01: Thanh toán online
- **Luồng chính:** Khách bấm "Đặt hàng" → hệ thống tạo đơn ở trạng thái `PENDING_PAYMENT` và giữ hàng 15 phút → chuyển sang cổng thanh toán → cổng gọi webhook báo thành công → đơn chuyển `PAID`, hàng đang giữ chuyển thành đã bán → gửi email xác nhận.
- **Bấm "Đặt hàng" 2 lần:** request mang cùng idempotency key, nên chỉ tạo 1 đơn.
- **Thanh toán thất bại:** đơn vẫn `PENDING_PAYMENT`, khách được thử lại trong thời gian còn giữ hàng.
- **Hết 15 phút chưa trả tiền:** đơn chuyển `EXPIRED`, trả hàng về kho.
- **Cổng gọi webhook nhiều lần:** lần thứ 2 trở đi không làm gì thêm, vẫn trả 200.
- **Webhook tới sau khi đơn đã `EXPIRED`:** nếu còn hàng thì giữ lại và chuyển `PAID`; nếu hết hàng thì `REFUND_PENDING` và báo admin.
- **Không có webhook:** job đối soát hỏi trạng thái giao dịch ở cổng mỗi 5 phút.

### C. Ví dụ tính tiền
| Khách | Tạm tính | Mã giảm | Sau voucher | Phí ship | Điểm dùng | Tổng |
|---|---|---|---|---|---|---|
| Vãng lai | 2.900.000₫ | −10%, trần 200.000₫ → −200.000₫ | 2.700.000₫ | 0₫ (≥ 1.000.000₫) | — | 2.700.000₫ |
| Vãng lai | 1.100.000₫ | −150.000₫ (cố định) | 950.000₫ | 30.000₫ (< 1.000.000₫ sau voucher) | — | 980.000₫ |
| Thành viên đã xác thực | 800.000₫ | — | 800.000₫ | 0₫ (BR-19, thành viên) | −500 điểm = −50.000₫ | 750.000₫ |
| Thành viên, dùng điểm vượt trần | 300.000₫ | — | 300.000₫ | 0₫ | xin 2.000 điểm → chỉ được dùng 1.500 (trần 50%, BR-42) | 150.000₫ |
> Thứ tự tính tiền: BR-03. Ngưỡng miễn phí ship tính trên số tiền sau voucher, trước khi trừ điểm (BR-19).

### D. Ước lượng tải ngày drop
- 20.000 người chờ × trung bình 3 request/phút ÷ 60 ≈ **1.000 request/giây** đỉnh ở API phòng chờ và thanh toán.
- Hàng: 200 đôi → tối đa 200 lượt giữ hàng thành công. Phần lớn request phải được trả lời "đang chờ" hoặc "hết hàng" **mà không chạm tới database chính**.

### E. Luật nghiệp vụ (BR)

> Mỗi luật có ID để truy vết: tên test nên chứa ID, ví dụ `BR13_priceChangedInCart_showsNotice()`. Các con số đánh dấu ⚙ là **cấu hình được** (admin hoặc biến môi trường), con số ghi ở đây là giá trị mặc định.

#### E.1. Giá và tiền
| ID | Luật |
|---|---|
| BR-01 | Tiền là VND, số nguyên (đồng), không có số lẻ. Hiển thị theo dạng `2.900.000₫`. |
| BR-02 | Mỗi phối màu có `list_price` và có thể có `sale_price`. Giá hiện hành = `sale_price` nếu có và đang trong thời gian sale (`sale_starts_at` ≤ bây giờ < `sale_ends_at`; không đặt mốc nào thì sale không giới hạn thời gian), ngược lại là `list_price`. `sale_price` phải nhỏ hơn `list_price`. % giảm hiển thị = làm tròn xuống của `(list − sale) / list`. |
| BR-03 | Thứ tự tính tiền: **tạm tính** (Σ giá hiện hành × số lượng) → **trừ voucher** → **tính phí ship** (dựa trên số tiền sau voucher) → **trừ điểm** → **tổng thanh toán**. Tổng không bao giờ âm. |
| BR-04 | Giá đã gồm VAT 10%. Bản 1 không tách thuế trên hóa đơn; chỉ lưu `vat_rate` trong đơn để dùng sau này. |
| BR-05 | Đơn hàng **chụp lại (snapshot)** tên, phối màu, size, đơn giá, các khoản giảm, địa chỉ tại thời điểm đặt. Sửa sản phẩm sau đó không làm đổi đơn cũ. |
| BR-06 | Sản phẩm có cờ `excluded_from_promotions` (giống adidas: "không áp dụng khuyến mãi") thì không được giảm bằng voucher, nhưng vẫn được dùng điểm. |

#### E.2. Giỏ hàng
| ID | Luật |
|---|---|
| BR-10 | Mỗi dòng giỏ tối đa ⚙5 cái cho một SKU; sản phẩm có `max_qty_per_order` (ví dụ 2) thì lấy theo đó. Mỗi đơn tối đa ⚙10 cái tất cả. |
| BR-11 | Giỏ của khách vãng lai được nhận diện bằng cookie, giữ ⚙30 ngày. Khi đăng nhập thì gộp vào giỏ tài khoản: cùng SKU thì cộng số lượng rồi cắt theo BR-10. Giỏ tài khoản không hết hạn, nhưng dòng nào để quá 90 ngày thì tự xóa. |
| BR-12 | **Giỏ không giữ hàng.** Chỉ lúc đặt hàng mới giữ (US-16). |
| BR-13 | Mỗi lần mở giỏ và lúc đặt hàng đều tính lại giá và tồn. Giá đổi thì hiện thông báo "Giá đã thay đổi từ X → Y". SKU hết hàng thì dòng đó bị đánh dấu, không thanh toán được cho tới khi khách xóa. Còn ít hơn số lượng trong giỏ thì tự giảm xuống và báo cho khách. |

#### E.3. Voucher
| ID | Luật |
|---|---|
| BR-14 | 2 loại: **giảm %** (bắt buộc có mức giảm tối đa, ví dụ 10% tối đa 200.000₫) và **giảm số tiền cố định**. |
| BR-15 | Điều kiện: thời gian hiệu lực, giá trị đơn tối thiểu (tính trên phần hàng được áp voucher), tổng số lượt dùng, số lượt mỗi khách (mặc định 1; khách vãng lai được nhận diện bằng email + SĐT). |
| BR-16 | Mỗi đơn tối đa 1 voucher. Voucher **dùng chung được với điểm**. |
| BR-17 | Lượt dùng voucher được tính khi đơn được tạo (giữ lượt cùng lúc với giữ hàng). Đơn `EXPIRED` hoặc `CANCELLED` thì trả lại lượt. Nhiều người dùng cùng lúc thì **không bao giờ vượt tổng số lượt** (giống NFR-01). Đơn `EXPIRED` mà sau đó vẫn thanh toán thành công (webhook trễ) thì vẫn giữ giảm giá cho khách, kể cả khi mã đã hết lượt: khách đã trả tiền theo giá đó. |
| BR-18 | Mã voucher không phân biệt hoa thường, chỉ gồm chữ và số, 4–20 ký tự. Nhập sai mã thì báo chung chung "Mã không hợp lệ hoặc đã hết hạn", không nói rõ lý do. Mỗi phiên/tài khoản thử sai tối đa ⚙10 lần/giờ (chống dò mã). |

#### E.4. Giao hàng và COD
| ID | Luật |
|---|---|
| BR-19 | Miễn phí ship khi số tiền sau voucher ≥ ⚙1.000.000₫. Thành viên đã xác thực email được miễn phí ship với mọi đơn (giống adiClub). |
| BR-20 | Phí ship cố định ⚙30.000₫ toàn quốc. Nhân viên nhập tay tên đơn vị vận chuyển và mã vận đơn khi chuyển đơn sang `SHIPPED`, và tự cập nhật `DELIVERED` / `DELIVERY_FAILED` theo thông tin từ đơn vị vận chuyển (bản 2 tự động qua API). |
| BR-21 | Đơn COD **không qua `PENDING_PAYMENT`**: tạo xong là `CONFIRMED` và hàng được **trừ hẳn** (giữ hàng chuyển `COMMITTED` ngay, không có TTL). |
| BR-22 | COD chỉ áp dụng cho đơn có tổng ≤ ⚙5.000.000₫ và không áp dụng cho sản phẩm drop (drop bắt buộc trả trước). |
| BR-23 | Khách giao hàng thất bại (bom hàng) thì nhân viên chuyển đơn sang `DELIVERY_FAILED`, hàng được nhập lại kho khi shop nhận lại hàng. Một SĐT có ⚙2 lần `DELIVERY_FAILED` thì bị khóa COD. |

#### E.5. Giữ hàng, hủy, hoàn tiền
| ID | Luật |
|---|---|
| BR-24 | Giữ hàng cho đơn online: ⚙15 phút. Trong thời gian đó khách được thử thanh toán lại không giới hạn số lần. |
| BR-25 | Tồn hiển thị: không hiện số thật; còn ≤ ⚙3 thì hiện "Sắp hết"; còn 0 thì hiện "Hết hàng". Admin được cảnh báo khi một SKU ≤ ⚙5. |
| BR-30 | Khách tự hủy được khi đơn đang `PENDING_PAYMENT`, `PAID` hoặc `CONFIRMED`. Từ `PACKING` trở đi chỉ admin hủy được. Hủy thì trả hàng về kho, trả lượt voucher, trả điểm đã dùng. |
| BR-31 | Đơn đã thanh toán bị hủy thì chuyển `REFUND_PENDING`. Admin hoàn tiền thủ công rồi bấm "Đã hoàn tiền" (ghi số tham chiếu giao dịch) để chuyển `REFUNDED`. |
| BR-32 | Đổi/trả (P2): yêu cầu trong vòng 30 ngày kể từ `DELIVERED`; sản phẩm drop và đồ lót, tất không được trả. |

#### E.6. Điểm thành viên
| ID | Luật |
|---|---|
| BR-40 | Chỉ tài khoản (không phải khách vãng lai) mới tích điểm. Tích ⚙1 điểm cho mỗi 10.000₫ **tiền hàng thực trả** (tổng thanh toán trừ phí ship), làm tròn xuống. |
| BR-41 | Điểm được cộng **ngay khi đơn `DELIVERED`**, không chờ hết hạn đổi trả, để khách thấy giá trị sớm. Nếu đơn bị trả hàng sau đó thì ghi bút toán `REVERSE` (số dư điểm được phép âm, lần tích sau sẽ bù vào). |
| BR-42 | Dùng điểm: 1 điểm = ⚙100₫; tối thiểu 100 điểm mỗi lần; tối đa ⚙50% tạm tính sau voucher. Cần email đã xác thực (US-37). |
| BR-43 | Điểm hết hạn sau ⚙12 tháng kể từ ngày được cộng (P2: job tính hết hạn theo kiểu FIFO). |
| BR-44 | Sổ điểm chỉ ghi thêm, không sửa (`EARN`, `REDEEM`, `REVERSE`, `EXPIRE`, `ADJUST`). Số dư = tổng các dòng. Admin điều chỉnh tay phải ghi lý do. |
| BR-45 | Điểm dùng cho đơn bị **trừ tạm** ngay khi tạo đơn (giống giữ hàng). Đơn `EXPIRED` hoặc `CANCELLED` thì trả lại điểm. Không bao giờ dùng được nhiều điểm hơn số dư, kể cả khi đặt 2 đơn cùng lúc. |

#### E.7. Tài khoản và bảo mật
| ID | Luật |
|---|---|
| BR-50 | Mật khẩu từ 8 ký tự; chặn các mật khẩu phổ biến (danh sách top 10.000); không bắt buộc ký tự đặc biệt (theo NIST 800-63B). |
| BR-51 | Đăng nhập sai ⚙5 lần trong 15 phút (theo email + IP) thì chặn đăng nhập 15 phút. Thông báo lỗi luôn là "Email hoặc mật khẩu không đúng". |
| BR-52 | Phiên đăng nhập: access token 15 phút; refresh token 7 ngày, hoặc 30 ngày nếu chọn "Ghi nhớ tôi"; xoay vòng refresh token, phát hiện dùng lại thì thu hồi cả chuỗi. |
| BR-53 | Xóa tài khoản: xóa hoặc ẩn danh thông tin cá nhân (tên, email, SĐT, địa chỉ) và xóa điểm. **Giữ** đơn hàng đã ẩn danh để phục vụ kế toán. Đơn đang xử lý thì phải xong hoặc hủy trước khi được xóa tài khoản. |
| BR-54 | Vai trò: `CUSTOMER`, `STAFF` (xem và xử lý đơn, nhập kho), `ADMIN` (toàn quyền). Mọi thao tác của STAFF/ADMIN trên đơn, giá, kho đều ghi nhật ký kiểm toán (ai, khi nào, trước/sau). |

#### E.8. Khác
| ID | Luật |
|---|---|
| BR-60 | Event đo lường: `product_viewed`, `added_to_cart`, `checkout_started`, `order_placed`, `payment_succeeded`, `search_performed` (kèm số kết quả). Không lưu thông tin cá nhân trong event; dùng id phiên ẩn danh. |
| BR-61 | Mã đơn có dạng `NP-YYMMDD-XXXX` (4 ký tự Crockford base32, không có ký tự dễ nhầm như O/0, I/1). Không dùng số tăng dần, để không lộ số lượng đơn. |
| BR-62 | Thời gian lưu dạng UTC, hiển thị theo giờ `Asia/Ho_Chi_Minh`. |
| BR-63 | Ảnh: mỗi phối màu ⚙3–8 ảnh; upload ≤ 5 MB, nhận JPEG/PNG/WebP; lưu ảnh gốc, storefront phục vụ dạng WebP/AVIF qua tối ưu ảnh của Next.js (không chuyển định dạng ở backend); ảnh đầu tiên là ảnh chính, ảnh thứ hai dùng khi rê chuột (US-04). |
| BR-64 | Email gửi khách: xác nhận đơn, thanh toán thành công, đơn đã gửi đi (kèm mã vận đơn), đơn bị hủy hoặc hết hạn, đặt lại mật khẩu, xác thực email. |
| BR-65 | Đánh giá (P2): chỉ người có đơn `DELIVERED` chứa sản phẩm đó; mỗi sản phẩm mỗi người 1 đánh giá; admin ẩn được đánh giá vi phạm. |

### F. Dữ liệu demo

| Thứ | Số lượng | Ghi chú |
|---|---|---|
| Danh mục | 3 nhóm × ~5 loại; sản phẩm phủ đủ 4 giới tính | Theo ADR-0008 |
| Sản phẩm / phối màu / SKU | ~60 / ~150 / ~900 | Có đủ các trường hợp: đang sale, `excluded_from_promotions`, `max_qty_per_order = 2`, SKU hết hàng, SKU "Sắp hết" |
| Tài khoản | 1 ADMIN, 1 STAFF, 3 CUSTOMER | Mật khẩu chỉ nằm trong file seed của môi trường dev, **không** dùng cho staging/prod |
| Đơn hàng | ~200 đơn rải đều trong 90 ngày | Để dashboard (US-25) và phễu (US-40) có số liệu |
| Voucher | 3 mã: % có trần, tiền cố định, đã hết hạn | Để test BR-14 → BR-18 |
| Ảnh | Unsplash/Pexels (giấy phép miễn phí) hoặc AI tạo | Ghi nguồn trong `infra/seed/CREDITS.md` |

Seed chạy được nhiều lần (idempotent) và chỉ bật ở profile `local`/`staging`.
