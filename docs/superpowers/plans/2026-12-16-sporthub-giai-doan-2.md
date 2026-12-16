# SportHub – Giai đoạn 2 (Sân) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Chủ sân thêm/sửa/xóa (xóa mềm) sân và tạo 8 sân mẫu bằng nút debug; người chơi xem danh sách sân đẹp (realtime), tìm theo tên không phân biệt dấu, lọc theo môn, mở chi tiết sân.

**Architecture:** MVVM như giai đoạn 1. `CourtRepository` dùng `addSnapshotListener` cho danh sách (trả `ListenerRegistration`, ViewModel gỡ trong `onCleared`) và `TimeoutCallback` cho lệnh ghi. Lọc/tìm, kiểm tra form sân, định dạng tiền/giờ, dữ liệu mẫu là lớp thuần Java có unit test. Bìa sân lấy lại `CourtCover` của app cũ; có `imageUrl` thì tải bằng Glide.

**Tech Stack:** như giai đoạn 1, thêm Glide (bản ổn định mới nhất build được với AGP 9.5; thử 5.x trước, không được thì 4.16.0, ghi Ruling).

**Spec:** [docs/superpowers/specs/2026-12-16-sporthub-design.md](../specs/2026-12-16-sporthub-design.md) (mục 5, 6, 7 "Tìm kiếm", 8 `courts`, 9, 10). Kế hoạch gốc: [docs/SportHub_KeHoach.md](../../SportHub_KeHoach.md) mục 5.2 (1–2), 5.3 (1), 6.1 `courts`, 6.2, 8 giai đoạn 2, 9 (màn 3, 4, 8).

## Global Constraints

- Ràng buộc giai đoạn 0–1 vẫn áp dụng: Java 17, View Binding, mọi chuỗi có bản `values-en`, lint `HardcodedText`/`MissingTranslation`/`NewApi` là lỗi, chú thích tiếng Việt ở chỗ khó, `UiState.error(@StringRes int)`, commit không có `Co-Authored-By`.
- `courts/{courtId}` **đúng các trường Kế hoạch**: `name, sport, address, pricePerHour (number, VNĐ), openMinute, closeMinute (number, phút trong ngày), imageUrl (string, có thể rỗng), ownerId, active`. Không thêm trường.
- `sport` ∈ `football | badminton | pickleball | tennis`.
- Xóa sân = `active = false`. Người chơi chỉ thấy sân `active == true`.
- Truy vấn chỉ dùng `whereEqualTo` (không composite index): người chơi `active == true`; chủ sân `ownerId == uid` và `active == true`. Sắp xếp phía client theo tên.
- Listener Firestore luôn được gỡ (`ListenerRegistration.remove()` trong `onCleared`).
- Mọi danh sách có trạng thái loading, rỗng và lỗi. Mọi lệnh ghi có loading, khóa nút, giới hạn 15 giây (`TimeoutCallback`).
- Máy 7,4 GB RAM: `gradlew --stop` trước khi bật máy ảo; gõ chữ trên máy ảo khi app để tiếng Anh (bàn phím tiếng Việt làm hỏng email).

## Review Focus

1. **Bấm "Tạo dữ liệu mẫu" hai lần (hoặc bấm lại hôm sau)** → không tạo sân trùng; lần sau báo "Đã có đủ 8 sân mẫu". Test `SeedCourtsTest.missingSkipsExistingNamesIgnoringCase` + kiểm tra máy ảo.
2. **Giờ mở/đóng cửa sai** (đóng ≤ mở, không phải bội số 30, mở < 60 phút) và **giá gõ kiểu "250.000" / "250 000đ"** → báo lỗi dưới ô hoặc hiểu đúng số. Test `CourtFormTest`.
3. **Tìm "cau long", "CẦU LÔNG", có khoảng trắng thừa** → khớp sân "Cầu lông …". Test `CourtFilterTest.searchIgnoresAccentsCaseAndSpaces`.
4. **`imageUrl` sai/không tải được/mất mạng** → vẫn hiện bìa minh họa theo môn, không ô trống, không crash. Kiểm tra máy ảo (dán URL hỏng).
5. **Chủ sân sửa/xóa sân khi người chơi đang xem danh sách hoặc chi tiết** → danh sách cập nhật ngay; chi tiết của sân vừa xóa hiện trạng thái "Sân không còn nhận đặt", không crash. Kiểm tra máy ảo.

---

### Task 1: Logic thuần – môn, sân, lọc/tìm, form sân, tiền/giờ, dữ liệu mẫu

**Files:**
- Create: `data/model/Sport.java`, `data/model/Court.java`, `util/MoneyFormat.java`, `util/TimeUtils.java`, `ui/player/CourtFilter.java`, `ui/owner/CourtForm.java`, `data/SeedCourts.java`
- Modify: `util/TextNormalizer.java` (thêm `normalize`), cả hai `strings.xml`
- Test: `data/model/SportTest`, `util/TextNormalizerTest` (thêm), `util/MoneyFormatTest`, `util/TimeUtilsTest`, `ui/player/CourtFilterTest`, `ui/owner/CourtFormTest`, `data/SeedCourtsTest`

**Interfaces (Produces):**
- `enum Sport { FOOTBALL("football"), BADMINTON("badminton"), PICKLEBALL("pickleball"), TENNIS("tennis"); String key(); @StringRes int labelRes; @DrawableRes int iconRes; @ColorRes int coverStart, coverEnd; static Sport fromKey(String) }`, key lạ → `null`. Màu bìa dùng `cover_*` đã có trong `colors.xml`; icon `ic_sport_*` đã có.
- `Court` (POJO Firestore): `@DocumentId String id; String name, sport, address, imageUrl, ownerId; long pricePerHour; int openMinute, closeMinute; boolean active;` constructor rỗng; `@Exclude Sport sportEnum()`.
- `TextNormalizer.normalize(String) → String`: chữ thường, bỏ dấu, `đ→d`, gộp khoảng trắng, trim; null → `""` (lấy lại từ tag `ban-offline-sqlite`).
- `MoneyFormat.full(long) → String` ("250.000đ").
- `TimeUtils.formatMinute(int) → String` ("06:00", 1320 → "22:00").
- `CourtFilter.apply(List<Court> courts, String query, @Nullable Sport sport) → List<Court>`: lọc theo môn và theo tên (normalize, `contains`), sắp theo tên (normalize); không sửa list vào.
- `CourtForm.Field { NAME, SPORT, ADDRESS, PRICE, HOURS, IMAGE_URL }`; `CourtForm.validate(String name, @Nullable Sport sport, String address, String price, int openMinute, int closeMinute, String imageUrl) → Map<Field,Integer>` (giá trị `@StringRes`, thứ tự theo ô); `CourtForm.parsePrice(String) → Long` (null nếu sai). Giới hạn: tên ≤ 60; giá 1 … 10.000.000; `openMinute`, `closeMinute` bội số 30 trong [0, 1440]; `closeMinute − openMinute ≥ 60`; `imageUrl` rỗng hoặc bắt đầu `http://`/`https://`.
- `SeedCourts.all(String ownerId) → List<Court>` (8 sân, đủ 4 môn, giờ mở khác nhau, `imageUrl=""`, `active=true`); `SeedCourts.missing(List<Court> all, Collection<String> existingNames) → List<Court>` (bỏ sân đã có tên trùng, so sánh bằng `TextNormalizer.normalize`).

Chuỗi mới (vi / en): `sport_all` Tất cả/All, `sport_football` Bóng đá/Football, `sport_badminton` Cầu lông/Badminton, `sport_pickleball` Pickleball/Pickleball, `sport_tennis` Tennis/Tennis; `err_court_name_required` Nhập tên sân/Enter the court name; `err_court_name_too_long` Tên sân tối đa 60 ký tự/Court name can be at most 60 characters; `err_sport_required` Chọn môn/Choose a sport; `err_address_required` Nhập địa chỉ/Enter the address; `err_price_invalid` Giá từ 1đ đến 10.000.000đ/Price must be 1 to 10,000,000 VND; `err_hours_invalid` Giờ đóng cửa phải sau giờ mở cửa ít nhất 1 tiếng/Closing time must be at least 1 hour after opening; `err_image_url_invalid` Đường dẫn ảnh phải bắt đầu bằng http:// hoặc https:///Image link must start with http:// or https://.

- [ ] **Step 1: Viết test thất bại**

```java
// SportTest
@Test public void roundTripsKeys() { assertEquals(Sport.PICKLEBALL, Sport.fromKey("pickleball")); assertEquals("tennis", Sport.TENNIS.key()); assertNull(Sport.fromKey("golf")); assertNull(Sport.fromKey(null)); }
// TextNormalizerTest (thêm)
@Test public void normalizeStripsVietnameseMarks() { assertEquals("san cau long duc giang", TextNormalizer.normalize("  Sân  Cầu LÔNG Đức Giang ")); assertEquals("", TextNormalizer.normalize(null)); }
// MoneyFormatTest
@Test public void formatsVnd() { assertEquals("250.000đ", MoneyFormat.full(250_000)); assertEquals("1.250.000đ", MoneyFormat.full(1_250_000)); assertEquals("0đ", MoneyFormat.full(0)); }
// TimeUtilsTest
@Test public void formatsMinuteOfDay() { assertEquals("06:00", TimeUtils.formatMinute(360)); assertEquals("22:30", TimeUtils.formatMinute(1350)); assertEquals("00:00", TimeUtils.formatMinute(0)); }
// CourtFilterTest — courts: "Sân Cầu Lông Đức Giang"(BADMINTON), "Bóng đá Mỹ Đình"(FOOTBALL), "Cầu lông Thanh Xuân"(BADMINTON)
@Test public void searchIgnoresAccentsCaseAndSpaces() { assertEquals(names("Cầu lông Thanh Xuân", "Sân Cầu Lông Đức Giang"), names(CourtFilter.apply(courts, "  CAU long ", null))); }
@Test public void sportChipCombinesWithSearch() { assertEquals(names("Bóng đá Mỹ Đình"), names(CourtFilter.apply(courts, "", Sport.FOOTBALL))); assertTrue(CourtFilter.apply(courts, "my dinh", Sport.BADMINTON).isEmpty()); }
@Test public void emptyQueryAllSportsReturnsAllSortedByName() { assertEquals(3, CourtFilter.apply(courts, "", null).size()); assertEquals("Bóng đá Mỹ Đình", CourtFilter.apply(courts, null, null).get(0).name); }
// CourtFormTest
@Test public void valid_hasNoErrors() { assertTrue(CourtForm.validate("Sân A", Sport.TENNIS, "1 Láng", "250.000", 360, 1320, "").isEmpty()); }
@Test public void parsePriceAcceptsGroupedInput() { assertEquals(Long.valueOf(250_000), CourtForm.parsePrice("250 000đ")); assertEquals(Long.valueOf(1_500_000), CourtForm.parsePrice("1.500.000")); assertNull(CourtForm.parsePrice("abc")); assertNull(CourtForm.parsePrice("")); }
@Test public void allWrong_reportedInFieldOrder() {
    Map<CourtForm.Field, Integer> e = CourtForm.validate(" ", null, "", "0", 600, 630, "ftp://x");
    assertEquals(Arrays.asList(Field.NAME, Field.SPORT, Field.ADDRESS, Field.PRICE, Field.HOURS, Field.IMAGE_URL), new ArrayList<>(e.keySet()));
    assertEquals(Integer.valueOf(R.string.err_hours_invalid), e.get(Field.HOURS)); }
@Test public void hoursMustBeHalfHourAlignedAndOrdered() { assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 1320, 360, "").containsKey(Field.HOURS)); assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 365, 1320, "").containsKey(Field.HOURS)); assertFalse(CourtForm.validate("A", Sport.TENNIS, "x", "1", 0, 1440, "").containsKey(Field.HOURS)); }
@Test public void priceAboveLimitRejected() { assertEquals(Integer.valueOf(R.string.err_price_invalid), CourtForm.validate("A", Sport.TENNIS, "x", "10.000.001", 360, 1320, "").get(Field.PRICE)); }
// SeedCourtsTest
@Test public void eightValidCourtsCoveringAllSports() { List<Court> all = SeedCourts.all("owner1"); assertEquals(8, all.size()); assertEquals(EnumSet.allOf(Sport.class), sportsOf(all)); for (Court c : all) { assertEquals("owner1", c.ownerId); assertTrue(c.active); assertTrue(CourtForm.validate(c.name, c.sportEnum(), c.address, String.valueOf(c.pricePerHour), c.openMinute, c.closeMinute, c.imageUrl).isEmpty()); } }
@Test public void missingSkipsExistingNamesIgnoringCase() { List<Court> all = SeedCourts.all("o"); String first = all.get(0).name; assertEquals(7, SeedCourts.missing(all, Collections.singleton(first.toUpperCase(Locale.ROOT))).size()); assertTrue(SeedCourts.missing(all, namesOf(all)).isEmpty()); }
```

- [ ] **Step 2: Chạy, phải FAIL** – `gradlew.bat testDebugUnitTest`. Expected: lỗi biên dịch `cannot find symbol`.
- [ ] **Step 3: Viết code** theo Interfaces. Lấy lại `normalize`, `MoneyFormat.full`, `parsePrice` từ tag `ban-offline-sqlite`. 8 sân mẫu: tên tiếng Việt có dấu, địa chỉ ở Hà Nội, giá 100.000–500.000đ, giờ mở 05:00–07:00, đóng 21:00–23:00.
- [ ] **Step 4: Chạy, phải PASS** – `gradlew.bat testDebugUnitTest lintDebug`. Expected: toàn bộ pass, lint 0 lỗi.
- [ ] **Step 5: Commit** – `feat: logic thuần cho sân (môn, lọc/tìm, form sân, định dạng tiền/giờ, sân mẫu)`

---

### Task 2: Lớp dữ liệu sân và luật bảo mật `courts`

**Files:**
- Create: `data/repository/CourtRepository.java`
- Modify: `util/ServiceLocator.java` (`courts()`), `firestore.rules`, `gradle/libs.versions.toml` + `app/build.gradle.kts` (Glide)

**Interfaces:**
- Consumes: `Court`, `SeedCourts`, `TimeoutCallback`, `ResultCallback`.
- Produces (`CourtRepository`):
  - `ListenerRegistration listenActive(ResultCallback<List<Court>> cb)`: `courts` where `active == true`.
  - `ListenerRegistration listenByOwner(String ownerId, ResultCallback<List<Court>> cb)`: where `ownerId ==` và `active == true`.
  - `ListenerRegistration listen(String courtId, ResultCallback<Court> cb)`: tài liệu không tồn tại → `onSuccess(null)`.
  - `void create(Court c, ResultCallback<String> cb)` (trả id mới; id tạo trước bằng `document()` để timeout vẫn biết id), `void update(Court c, ResultCallback<Void> cb)` (`set` đè cả tài liệu, giữ `ownerId` và `active`), `void deactivate(String courtId, ResultCallback<Void> cb)` (`update("active", false)`).
  - `void seed(String ownerId, ResultCallback<Integer> cb)`: đọc sân của chủ (cả `active=false`, `whereEqualTo("ownerId")`), tính `SeedCourts.missing`, ghi bằng một `WriteBatch`, trả số sân đã tạo (0 nếu đủ).
  - Mọi lệnh ghi bọc `TimeoutCallback` 15 giây (gom hằng số và `Handler` vào chỗ dùng chung với `UserRepository`, ví dụ `TimeoutCallback.schedule(cb)`).

- [ ] **Step 1: Thêm luật `courts` vào `firestore.rules`**:

```
    function isOwnerRole() { return get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'owner'; }
    function validCourt(d) {
      return d.keys().hasOnly(['name','sport','address','pricePerHour','openMinute','closeMinute','imageUrl','ownerId','active'])
        && d.name is string && d.name.size() > 0 && d.name.size() <= 60
        && d.sport in ['football','badminton','pickleball','tennis']
        && d.address is string && d.address.size() > 0
        && d.pricePerHour is int && d.pricePerHour > 0 && d.pricePerHour <= 10000000
        && d.openMinute is int && d.closeMinute is int && d.openMinute >= 0 && d.closeMinute <= 1440
        && d.closeMinute - d.openMinute >= 60
        && d.imageUrl is string && d.active is bool;
    }
    match /courts/{courtId} {
      allow read: if signedIn();
      allow create: if signedIn() && request.resource.data.ownerId == request.auth.uid && isOwnerRole() && validCourt(request.resource.data);
      allow update: if signedIn() && resource.data.ownerId == request.auth.uid
        && request.resource.data.ownerId == resource.data.ownerId && validCourt(request.resource.data);
      allow delete: if false; // xóa = active=false
    }
```

- [ ] **Step 2: DỪNG – nhờ Chính đăng lại luật** (Console → Firestore Database → Rules → dán toàn bộ `firestore.rules` → Publish). Viết code tiếp trong lúc chờ; chỉ chạy thử trên máy ảo sau khi Chính xác nhận.
- [ ] **Step 3: Viết `CourtRepository`**, thêm Glide. Chú thích tiếng Việt: snapshot listener gọi lại mỗi lần dữ liệu đổi (kể cả từ máy khác), vì sao phải `remove()`, vì sao xóa mềm.
- [ ] **Step 4: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 5: Commit** – `feat: repository sân (realtime, ghi có giới hạn thời gian, tạo sân mẫu) và luật bảo mật courts`

---

### Task 3: Chủ sân – Sân của tôi, thêm/sửa/xóa, nút tạo dữ liệu mẫu

**Files:**
- Create: `ui/common/CourtCover.java` (lấy lại, thêm `setImageUrl(String)` dùng Glide: lỗi/rỗng → bìa minh họa), `ui/owner/MyCourtsFragment.java` + `MyCourtsViewModel.java` + `OwnerCourtAdapter.java`, `ui/owner/CourtEditFragment.java` + `CourtEditViewModel.java`, layout `fragment_my_courts.xml`, `item_owner_court.xml`, `fragment_court_edit.xml`
- Modify: `res/navigation/owner_nav_graph.xml` (myCourtsFragment → courtEditFragment, argument `courtId: string` mặc định rỗng = thêm mới), `ui/owner/OwnerActivity.java` (ẩn thanh tab ở màn không phải tab), `ui/settings/AccountFragment.java` + layout (nút debug "Tạo dữ liệu mẫu" chỉ khi `BuildConfig.DEBUG` và vai trò chủ sân), cả hai `strings.xml`

**Interfaces:**
- Consumes: Task 1–2, `HomeRouter`, `LoadingButton`, `EmptyStateView`, `SystemBarInsets`.
- Produces: `CourtCover.setSport(Sport)`, `CourtCover.setImageUrl(@Nullable String)` (Task 4 dùng lại).

**Hành vi:**
- **Sân của tôi:** danh sách thẻ (bìa nhỏ, tên, môn · địa chỉ, giá/giờ, giờ mở cửa), FAB "Thêm sân". Loading / rỗng ("Chưa có sân nào" + nút Thêm sân) / lỗi (Thử lại). Bấm thẻ → sửa.
- **Form thêm/sửa:** tên, môn (4 chip chọn một), địa chỉ, giá/giờ (tự chèn dấu chấm khi gõ), giờ mở và đóng cửa (MaterialTimePicker, phút làm tròn về 00/30), URL ảnh (không bắt buộc, xem trước bìa ngay khi gõ xong). Lỗi dưới ô theo `CourtForm`. Nút Lưu có loading. Chế độ sửa có nút **Xóa sân** (`DangerOutlined`) → hỏi lại → `deactivate` → quay về danh sách. Ghi xong → Snackbar "Đã lưu" và quay lại.
- **Nút debug "Tạo dữ liệu mẫu"** ở tab Tài khoản chủ sân: loading, xong báo "Đã tạo N sân mẫu" hoặc "Đã có đủ 8 sân mẫu".
- Xoay màn hình giữ dữ liệu đang nhập (ViewModel + id cho ô nhập; giờ mở/đóng giữ trong ViewModel).

- [ ] **Step 1: Viết code**, `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 2: Commit** – `feat: chủ sân quản lý sân (danh sách realtime, thêm/sửa/xóa mềm) và nút tạo sân mẫu`

---

### Task 4: Người chơi – Trang chủ (tìm, lọc theo môn) và chi tiết sân

**Files:**
- Create: `ui/player/HomeFragment.java` + `HomeViewModel.java` + `CourtAdapter.java`, `ui/player/CourtDetailFragment.java` + `CourtDetailViewModel.java`, layout `fragment_home.xml`, `item_court.xml`, `fragment_court_detail.xml`
- Modify: `res/navigation/player_nav_graph.xml` (playerHomeFragment → HomeFragment; → courtDetailFragment, argument `courtId: string`), `ui/player/PlayerActivity.java` (ẩn thanh tab ở chi tiết), cả hai `strings.xml`

**Interfaces:** Consumes `CourtRepository.listenActive/listen`, `CourtFilter.apply`, `CourtCover`, `MoneyFormat`, `TimeUtils`.

**Hành vi:**
- **Trang chủ:** lời chào theo tên trong hồ sơ ("Xin chào, …"), ô tìm kiếm, hàng chip `Tất cả | Bóng đá | Cầu lông | Pickleball | Tennis`, danh sách thẻ sân (bìa lớn, tên, địa chỉ, giá/giờ, giờ mở cửa). Lọc ngay khi gõ. Trạng thái: loading, lỗi (Thử lại), chưa có sân nào, không có kết quả ("Không tìm thấy sân phù hợp" + nút **Xóa bộ lọc**). Từ khóa và chip giữ qua xoay màn hình (ViewModel).
- **Chi tiết sân:** bìa lớn (ảnh hoặc minh họa), nút quay lại, tên, môn, địa chỉ, giá/giờ, giờ mở cửa. Phần lịch đặt hiện ghi chú "Chọn giờ đặt sân sẽ có ở giai đoạn 3" (chuỗi tạm, giai đoạn 3 thay). Sân bị xóa mềm hoặc không tồn tại → `EmptyStateView` "Sân không còn nhận đặt" + nút quay lại.

- [ ] **Step 1: Viết code**, `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 2: Commit** – `feat: trang chủ người chơi (danh sách sân realtime, tìm không dấu, lọc theo môn) và chi tiết sân`

---

### Task 5: Kiểm tra trên máy ảo, tài liệu, giao giai đoạn 2

**Files:** Modify `README.md` (giai đoạn 2/6; mục Thiết lập Firebase nhắc đăng lại luật; mục Dữ liệu mẫu: đăng nhập `owner@sporthub.test` → Tài khoản → "Tạo dữ liệu mẫu").

- [ ] **Step 1: Kiểm tra máy ảo** (sau khi Chính đã đăng luật; chụp màn hình mỗi bước):
  1. Chủ sân: "Tạo dữ liệu mẫu" → 8 sân hiện ở Sân của tôi; bấm lại → "Đã có đủ 8 sân mẫu", vẫn 8 sân.
  2. Thêm sân với form sai (bỏ trống, giá "0", đóng trước mở) → lỗi đúng ô; sửa đúng → lưu, sân hiện trong danh sách.
  3. Sửa giá một sân; dán URL ảnh hỏng → bìa minh họa, không crash.
  4. Người chơi (sau khi đăng xuất/đăng nhập): thấy đủ sân; tìm "cau long" → chỉ sân cầu lông theo tên; chip Bóng đá; tổ hợp không có kết quả → "Xóa bộ lọc" đưa về đủ danh sách; xoay màn hình giữ từ khóa và chip.
  5. Chi tiết sân đúng thông tin, giá, giờ mở cửa.
  6. Chủ sân xóa một sân → người chơi mở lại Trang chủ không còn sân đó; chi tiết sân đã xóa (mở từ trước) hiện "Sân không còn nhận đặt".
  7. Luật: dùng REST (ID token của `player@sporthub.test`) thử tạo `courts` → bị từ chối 403; chủ sân sửa `ownerId` sân → bị từ chối. Ghi kết quả vào PR.
  8. Mất mạng: Trang chủ còn dữ liệu đệm hoặc báo lỗi có Thử lại; lưu sân khi mất mạng → sau 15 giây báo "Không có kết nối mạng".
  9. Giao diện tiếng Việt và tiếng Anh, sáng và tối.
- [ ] **Step 2: Sửa README, commit** – `docs: README giai đoạn 2 (dữ liệu mẫu, luật courts)`
- [ ] **Step 3: Review toàn nhánh** (executing-plans), sửa Critical/Important.
- [ ] **Step 4: Đẩy nhánh `sporthub/giai-doan-2`, mở PR** "SportHub giai đoạn 2: sân" (file tạo/sửa, cách kiểm tra, các trường hợp luật đã thử), **merge squash**.
