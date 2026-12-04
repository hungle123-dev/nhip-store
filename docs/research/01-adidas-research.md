# Nghiên cứu adidas.com.vn — làm nền cho dự án Fashion-shop

> Ngày khảo sát: 2026-12-04 · Nguồn: adidas.com.vn/vi (desktop 1440px + mobile), đã đăng nhập tài khoản adiClub.
> Mục đích: hiểu adidas làm gì và làm thế nào, để **lấy cảm hứng** (không sao chép thương hiệu, hình ảnh hay nội dung).

---

## 1. Tóm tắt nhanh

| Khía cạnh | adidas làm gì | Bài học cho dự án |
|---|---|---|
| Điều hướng | Mega menu 3 tầng: Giới tính → Nhóm (Giày/Quần áo/Phụ kiện/Thể thao) → Loại | Taxonomy là xương sống: thiết kế bảng `category` dạng cây ngay từ đầu |
| Trang danh sách (PLP) | 48 sp/trang, bộ lọc ở drawer bên phải, đếm "Tìm thấy 1893 sản phẩm" | Search + facet filter + phân trang = bài toán index/search thật |
| Trang chi tiết (PDP) | Gallery ảnh lưới 2 cột, chọn màu (mỗi màu là 1 sản phẩm), chọn size, tồn kho theo size | Mô hình **Product → Color article → SKU (size)** |
| Cá nhân hóa | "Được đề xuất cho bạn", "Chỉ dành cho bạn", "Hoàn thiện phong cách", "Bạn có thể sẽ thích" | Chỗ cắm **AI recommendation** tự nhiên nhất |
| Membership | adiClub: điểm thưởng (≈ giá/2800 điểm), freeship cho hội viên, ưu đãi 10% | Loyalty/points = domain logic hay để thể hiện DDD |
| Kiến trúc | Micro-frontends (`microfrontends.glass.adidas.com`), API gateway, Cloudinary CDN, Salesforce Commerce (demandware) | Đủ chất liệu cho phần System Design trong portfolio |

---

## 2. Kiến trúc thông tin (IA)

**Header (desktop)**
- Thanh trên cùng: banner adiClub (có dropdown), link phụ: *tìm cửa hàng · trợ giúp · yêu thích · theo dõi đơn hàng · chọn quốc gia/ngôn ngữ*.
- Thanh chính: Logo · `NAM` `NỮ` `TRẺ EM` `THỂ THAO` `CÁC NHÃN HIỆU` `OUTLET` · ô tìm kiếm · tài khoản · wishlist · giỏ hàng.
- Mobile: hamburger + icon, ô tìm kiếm mở dạng panel.

**Mega menu "NAM"** (hover mở, toàn chiều ngang):
| Nổi bật | Giày | Quần áo | Phụ kiện | Thể thao | Sale |
|---|---|---|---|---|---|
| Hàng mới về, Độc quyền hội viên, Bước yêu thích trong tháng, QR tải app | Hàng mới, Originals, Bóng đá, Chạy bộ, Tập luyện, Ngoài trời, Bóng rổ, Dép, Quần vợt, Sportswear, Đánh gôn… | Áo thun, Áo khoác, Hoodie, Đồ thể thao, Quần, Short, Tracksuits… | Tất, Túi, Mũ, Găng tay, Ống bảo vệ, Bóng | Bóng đá, Chạy, Tập, Bóng rổ, Pickleball, Cầu lông, Trên cát… | Giày, Quần áo, Phụ kiện, Last Sizes |
+ 2 banner campaign bên phải, + dòng link "Tất cả sản phẩm nam / Tất cả giày nam…".

**URL pattern (SEO-friendly, rất đáng học):**
- Danh mục: `/vi/nam`, `/vi/giay-nam` → redirect về `/vi/nam-giay` (canonical), `/vi/outlet`
- Sản phẩm: `/vi/{slug}/{articleId}.html` → `/vi/giay-samba-og/B75806.html`
- Từ khóa tìm kiếm phổ biến → landing riêng: tìm "samba" → redirect `/vi/samba`
- Tracking recommendation bằng query: `?pr=taxonomy_rr&slot=1&rec=mt`

**Footer:** Sản phẩm · Thể thao · Bộ sưu tập · Công ty · Hỗ trợ (bảng size, thanh toán, giao hàng, trả hàng) · Mạng xã hội · block CTA "Trở thành hội viên & hưởng ưu đãi 10%".

---

## 3. Từng trang

### 3.1 Trang chủ
Cấu trúc dạng **các "rail" xếp chồng** — rất dễ build bằng component tái sử dụng:
1. Hero campaign (ảnh triptych, tiêu đề + 1 dòng + CTA "Mua ngay")
2. Tab chip (Marathon Kits / Adizero / Hybrid Training…) + carousel sản phẩm + "Xem tất cả"
3. "Discover your next pair" — carousel dòng sản phẩm
4. Hero campaign 2 + carousel theo tab (adiSignature / Winter / Hàng mới / Bán chạy)
5. **"Sản phẩm bạn quan tâm"** — đề xuất theo sở thích (Running, Originals, Soccer, Training) + "Lên đồ: thêm sở thích"
6. Collab spotlight, **"Chỉ dành cho bạn"** (cá nhân hóa)
7. "What's hot" — lưới bài editorial
8. Link nhanh theo nhóm + đoạn văn SEO dài + khảo sát ý kiến

### 3.2 Trang danh sách (PLP) — `/vi/nam-giay`
- Breadcrumb · H1 "GIÀY NAM" + số lượng (1893) · mô tả ngắn SEO
- Hàng tab danh mục con (Hàng mới về, Sneaker, Chạy bộ, Bóng đá, Tập, Lifestyle…)
- Nút **"Lọc & Sắp xếp"** mở drawer bên phải:
  - Bộ lọc đang áp dụng (chip có ×), "Xóa tất cả"
  - Sắp xếp: Giá thấp→cao, Mới nhất, Bán chạy, Giá cao→thấp
  - Facet: Kích cỡ, Hoa văn, Môn thể thao, Nhãn hiệu, Loại sản phẩm, Màu, Bộ sưu tập, New arrivals, Giảm giá, **Khoảng giá** (slider 300.000₫–12.000.000₫), Kiểu buộc
  - Nút sticky "Hiển thị sản phẩm" kèm số kết quả cập nhật trực tiếp
- **Product card:** ảnh (hover đổi ảnh thứ 2), ♡ wishlist, giá (hoặc giá sale + giá gốc gạch + % giảm), tên, dòng phụ (Nam Performance), "N colours", badge (Mới / Best Seller / Trending / Độc quyền trên ứng dụng)
- API: `GET /api/plp/content-engine?query=nam-giay` → `viewSize: 48`, `count`, `startIndex`, `ranking` (ưu tiên còn hàng → không phải outlet → điểm ranking)

### 3.3 Trang chi tiết (PDP) — Samba OG
- Cột trái: lưới ảnh 2 cột lớn (nhiều góc chụp), "Trở lại" + breadcrumb
- Cột phải (sticky): nhãn hiệu, badge, ⭐ 4.1 (102 đánh giá), tên, subtitle, giá, callout ("không áp dụng khuyến mãi")
  - **Màu sắc:** thumbnail các phối màu (mỗi màu = 1 article id khác)
  - **Kích cỡ:** lưới size UK, size hết hàng bị gạch/disabled, "Hướng dẫn chọn kích cỡ", thanh fit ("Đúng kích cỡ")
  - Nút **THÊM VÀO GIỎ HÀNG** + ♡, "Mua sắm và nhận 1036 điểm adiClub"
  - Freeship cho hội viên · Hoàn trả dễ dàng
- Accordion: Đánh giá · Mô tả · Thông tin chi tiết
- Rail: "Hoàn thiện phong cách" (complete the look) + "Bạn có thể sẽ thích"
- Có link "Bỏ qua để thêm vào giỏ hàng" — chú ý **accessibility** (skip links)

### 3.4 Giỏ hàng — `/vi/cart`
- Trống: "Túi của bạn trống" + CTA, rail "Sản phẩm xem gần đây" (recently viewed), rail "Gợi ý cho bạn"
- Giới hạn `max_order_quantity: 2` mỗi sản phẩm (chống đầu cơ)

### 3.5 Tài khoản (adiClub)
- Menu: Tổng quan · Thông tin cá nhân · Sổ địa chỉ · Tùy chọn · Tài khoản liên kết · Đăng xuất
- Bảo mật đáng học: **Passkey**, "Đăng xuất khỏi tất cả trình duyệt", Xóa tài khoản (quyền dữ liệu cá nhân)
- Trang riêng: Wishlist, Order history/tracker, Sở thích (interests → dùng cho đề xuất)

---

## 4. Data model suy ra từ API (rất giá trị)

`GET /api/products/{articleId}` và `/api/products/{articleId}/availability` cho thấy mô hình 3 tầng:

```
Model (base_model_number: "BSZ08")          ← "Samba OG" nói chung, gom review
 └─ Article / Color variant (id: "B75806")   ← 1 phối màu, có ảnh, giá, URL riêng
     └─ SKU / Variation ("B75806_530", size "3.5 UK", gtin)  ← đơn vị tồn kho
```

Trường đáng chú ý:
- `pricing_information`: `currentPrice`, `standard_price`, `standard_price_no_vat` (tách VAT)
- `attribute_list`: brand, category, gender (`U` = unisex), sport, surface, closure, material, collection[], `search_color`, `max_order_quantity`, `is_orderable`, `outlet`, `sale`, `size_chart_id`, `size_fit_bar`, `isWaitingRoomProduct` (hàng hot có phòng chờ!), weight
- `product_link_list[type=color-variation]`: các article cùng model
- `view_list`: ảnh từ Cloudinary, có metadata `asset_usage: [pdp, plp]`, `view`, `sortOrder`
- `availability`: tồn kho mỗi SKU **bị chặn trần ở 15** (không lộ số thật) + `IN_STOCK / NOT_AVAILABLE`
- `available_badges`, `callouts`, `meta_data` (SEO title/description/canonical)

---

## 5. Kiến trúc kỹ thuật quan sát được

- **Micro-frontends:** header, bag, order… là các MF riêng (`microfrontends.glass.adidas.com`, `latte-loader-latte-mf`)
- **BFF/API gateway:** `/api/products`, `/api/plp/content-engine`, `/api/search/…`, `/api/account/interests`, `/api/order-mf/...`, `/content-service/api/navigation` (menu do CMS quản lý)
- **Commerce engine:** Salesforce Commerce Cloud (đường dẫn `demandware.store`)
- **Ảnh:** CDN Cloudinary, biến đổi qua URL (`w_500,f_auto,q_auto`)
- **Review:** dịch vụ bên thứ ba (Bazaarvoice)
- Console có nhiều lỗi 404/500 nhỏ (bag, suggestions) → kể cả site lớn cũng cần **observability** và graceful degradation

---

## 6. Đề xuất phạm vi cho dự án của bạn

### MVP (thể hiện năng lực core)
1. Catalog: Category tree, Product → Variant(màu) → SKU(size), ảnh
2. PLP: filter theo facet + sort + phân trang, URL SEO
3. PDP: chọn màu/size, tồn kho theo SKU
4. Giỏ hàng (khách & đăng nhập, merge giỏ khi login), wishlist
5. Checkout + Order + thanh toán giả lập (sandbox) + **idempotency**
6. Auth (JWT/OAuth2), sổ địa chỉ, lịch sử đơn hàng
7. Admin: CRUD sản phẩm, nhập kho, quản lý đơn

### Nâng cao (thể hiện chiều sâu)
- **Flash sale / hàng hot** kiểu `isWaitingRoomProduct`: virtual queue + giữ hàng tạm (reservation TTL) + chống overselling (locking/Redis)
- Loyalty points (membership tier), voucher/promotion engine
- Search: Elasticsearch/OpenSearch với facet & typeahead
- Event-driven: OrderPlaced → trừ kho, gửi mail, cộng điểm (message queue + outbox)

### Lớp AI (giai đoạn sau)
| Tính năng | Nơi xuất hiện trên adidas | Cách làm |
|---|---|---|
| Đề xuất "Bạn có thể thích" | PDP, giỏ hàng | Collaborative filtering / embedding similarity |
| "Hoàn thiện phong cách" | PDP | Outfit compatibility (LLM hoặc rule + embedding ảnh) |
| Tìm kiếm ngữ nghĩa | Ô search | Vector search: "giày chạy bộ nhẹ dưới 2 triệu" |
| Tư vấn size | "Đúng kích cỡ" | Model dựa trên lịch sử trả hàng/feedback |
| Trợ lý mua sắm | (chưa có) | Chatbot LLM + tool calling vào catalog/đơn hàng (RAG) |
| Tìm bằng ảnh | (chưa có) | Image embedding (CLIP) |

---

## 7. Map với bộ bài học `D:\LearningSE\Lessons`

| Giai đoạn bài học | Áp dụng vào Fashion-shop |
|---|---|
| GĐ0 Nền tảng (hash map, heap, trie, graph, concurrency) | Trie cho typeahead, heap cho top bán chạy, concurrency cho trừ kho |
| GĐ1 Công cụ (Git, Maven, CI, clean code) | Repo chuẩn, Conventional Commits, GitHub Actions |
| GĐ2 Quy trình (user story, PRD) | Viết PRD + backlog từ chính tài liệu này |
| GĐ3 Thiết kế (SOLID, pattern, DDD, C4, ADR) | Bounded context: Catalog / Inventory / Cart / Order / Payment / Loyalty; Strategy cho khuyến mãi |
| GĐ4 Backend (REST, Spring Boot, SQL, index, transaction, locking, Redis, MQ, idempotency) | Toàn bộ core; locking chống overselling; idempotency khi thanh toán |
| GĐ5 Kiểm thử (unit, TDD, integration, E2E, load) | Testcontainers, load test flash sale |
| GĐ6 DevOps (Docker, CI/CD, cloud, K8s) | Docker Compose → deploy cloud |
| GĐ7 Giám sát (logging, metrics, tracing, SLO) | Dashboard, SLO cho checkout |
| GĐ8 Bảo mật (OWASP, authN/Z, secret) | JWT, phân quyền admin, passkey (bonus) |
| GĐ9 System Design (scale, sharding, CAP, rate limit) | Rate limit + waiting room cho drop sản phẩm hot |

---

## 8. Lưu ý pháp lý / thương hiệu
- Đặt tên & logo riêng cho shop, **không dùng** tên adidas, logo 3 sọc, ảnh sản phẩm hay copy văn bản của họ.
- Dùng ảnh tự chụp, ảnh stock miễn phí (Unsplash/Pexels) hoặc ảnh AI tự tạo; dữ liệu sản phẩm tự soạn/sinh giả.
- Chỉ học **cấu trúc, luồng UX và ý tưởng kỹ thuật**.
