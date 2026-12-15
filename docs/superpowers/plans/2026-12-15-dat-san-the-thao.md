# Ứng dụng Đặt Sân – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** App Android offline "Đặt Sân" cho người chơi và chủ sân: tài khoản, tìm/đặt sân theo khung giờ, check-in bằng QR, quản lý sân, lịch đặt, thống kê doanh thu; giao diện Material 3 sáng/tối.

**Architecture:** Java + XML, một Activity chính cho mỗi vai trò (tab = Fragment), màn sâu là Activity/BottomSheet. Dữ liệu SQLite viết tay sau các interface repository (`data/repo`), tạo qua `ServiceLocator`. Logic thuần (giá, khung giờ, check-in, kỳ thống kê, băm mật khẩu, QR, định dạng) nằm trong `util`/`stats`, không phụ thuộc Android, có JUnit.

**Tech Stack:** Java 17, AGP 9.5 / Gradle 9.6, compileSdk/targetSdk 37, minSdk 26, Material Components 1.12.0, ConstraintLayout, RecyclerView, core-splashscreen 1.0.1, zxing-android-embedded 4.3.0 + zxing core 3.5.3, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-15-dat-san-the-thao-design.md`

## Global Constraints

- Không Kotlin, không Room, không Hilt/Dagger, không RxJava; SQL qua `SQLiteOpenHelper` + `rawQuery` có `?`.
- Thư mục `D:\DatSanTheThao`, package `vn.edu.hau.datsan`, tên app "Đặt Sân", minSdk 26.
- `gradle/gradle-daemon-jvm.properties` có `toolchainVendor=JETBRAINS`.
- Màu sáng: nền `#F4F8F3`, chính `#16A34A`, đậm `#15803D`, nhạt `#DCFCE7`, chữ `#14231A`. Màu tối: nền `#0E1113`, bề mặt `#171B1E`, viền `#23292D`, nhấn `#C6F432`, chữ `#F2F5F3`.
- Phông Be Vietnam Pro (OFL) trong `res/font`; biểu tượng vector Material Symbols, không emoji.
- Giờ mở cửa 06:00–23:00, khung 1 giờ; giờ vàng = khung bắt đầu 17..21; đặt trước tối đa 7 ngày (hôm nay + 6).
- Hủy khi còn > 2 giờ; check-in từ bắt đầu − 15 phút đến trước giờ kết thúc.
- Doanh thu chỉ tính `CHECKED_IN`, theo `date` của lượt đặt. Vắng mặt = `BOOKED` đã qua giờ kết thúc (suy ra, không lưu).
- Mọi chuỗi giao diện tiếng Việt, đặt trong `strings.xml`.
- Mỗi task kết thúc: `gradlew assembleDebug testDebugUnitTest` thành công và app chạy trên máy ảo `Medium_Phone_API_36`.

## Review Focus

1. Đặt trùng giờ (hai lượt cùng sân giao nhau) → phải bị chặn kể cả khi lưới đã cũ → test `TimeRulesTest.overlaps*` (Task 2) + kiểm tra trong transaction (Task 6).
2. Biên thời gian: khung 22:00–23:00, đúng phút bắt đầu − 15, đúng giờ kết thúc, khung "đã qua" đúng phút :00 → test trong `TimeRulesTest` (Task 2).
3. Tìm kiếm tiếng Việt có dấu / hoa thường ("hoang mai" phải ra "Hoàng Mai", "đống đa" ra "Đống Đa") → `TextNormalizerTest` (Task 2), lọc trong Java (Task 5).
4. Đăng nhập với số điện thoại có khoảng trắng / `+84`, email viết hoa / có khoảng trắng → `TextNormalizerTest.phone*`, `email*` (Task 2), dùng ở Task 4.
5. Tiền lớn và kỳ thống kê cuối tháng (31/3 so với tháng 2; 29/2) → `MoneyFormatTest`, `StatsPeriodTest` (Task 2).

---

### Task 1: Khung project, theme sáng/tối, phông, git cục bộ

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/` (copy từ `D:\AndroidProjects`, thêm `toolchainVendor=JETBRAINS`), `gradle/libs.versions.toml`, `app/build.gradle.kts`, `.gitignore`
- Create: `app/src/main/AndroidManifest.xml`, `res/values/{colors,themes,strings,dimens}.xml`, `res/values-night/{colors,themes}.xml`, `res/font/be_vietnam_pro*.ttf` + `res/font/be_vietnam_pro.xml`
- Create: `app/src/main/java/vn/edu/hau/datsan/DatSanApp.java` (Application: áp dụng chế độ sáng/tối đã lưu)

- [ ] Step 1: Copy khung Gradle, đổi namespace/applicationId `vn.edu.hau.datsan`, minSdk 26, thêm dependency ở Tech Stack; `.gitignore` bỏ `build/`, `.gradle/`, `local.properties`, `.superpowers/`, `.idea/`, `*.iml`.
- [ ] Step 2: Tải 4 file TTF Be Vietnam Pro (Regular, Medium, SemiBold, ExtraBold) từ `github.com/google/fonts/ofl/bevietnampro`; font-family XML.
- [ ] Step 3: Theme `Theme.DatSan` kế thừa `Theme.Material3.DayNight.NoActionBar`; khai báo `colorPrimary/onPrimary/primaryContainer/surface/background/outline/error` theo Global Constraints cho cả hai chế độ; `fontFamily` mặc định; shape bo góc 16dp (thẻ), 14dp (nút).
- [ ] Step 4: `MainActivity` tạm hiển thị một thẻ mẫu + nút để kiểm tra theme; chạy trên máy ảo ở cả hai chế độ (`adb shell cmd uimode night yes/no`), chụp màn hình.
- [ ] Step 5: `git init`, commit "chore: khung project Đặt Sân".

### Task 2: Logic thuần + unit test

**Files:**
- Create: `util/PriceCalculator.java`, `util/TimeRules.java`, `util/PasswordHasher.java`, `util/QrPayload.java`, `util/TextNormalizer.java`, `util/MoneyFormat.java`, `stats/StatsPeriod.java`, `stats/DateRange.java`
- Test: `app/src/test/java/vn/edu/hau/datsan/...` một file test cho mỗi lớp

**Interfaces (Produces):**
- `PriceCalculator`: `boolean isPeakHour(int startHour)`; `int priceForHour(int startHour, int normal, int peak)`; `int totalPrice(int startHour, int endHour, int normal, int peak)`.
- `TimeRules`: hằng `OPEN_HOUR=6, CLOSE_HOUR=23, CANCEL_MIN_HOURS=2, CHECKIN_EARLY_MINUTES=15, BOOKING_DAYS=7`; `boolean isSlotPast(LocalDate d, int hour, LocalDateTime now)`; `boolean canCancel(LocalDate d, int startHour, LocalDateTime now)`; `enum CheckInState {TOO_EARLY, OPEN, ENDED}`; `CheckInState checkInState(LocalDate d, int startHour, int endHour, LocalDateTime now)`; `LocalDateTime checkInOpensAt(LocalDate d, int startHour)`; `boolean isContiguous(List<Integer> hours)`; `boolean overlaps(int s1, int e1, int s2, int e2)`; `boolean hasEnded(LocalDate d, int endHour, LocalDateTime now)`.
- `PasswordHasher`: `String newSalt()`; `String hash(String password, String salt)` (hex SHA-256 của salt+password); `boolean verify(String password, String salt, String expectedHash)`.
- `QrPayload`: fields `long courtId`, `String token`; `static String encode(long courtId, String token)` → `"DATSAN|COURT|<id>|<token>"`; `static QrPayload parse(String raw)` → `null` nếu sai định dạng.
- `TextNormalizer`: `String normalize(String s)` (chữ thường, bỏ dấu, `đ→d`, gộp khoảng trắng, trim; null → ""); `String normalizePhone(String s)` (bỏ khoảng trắng/./-, `+84`/`84` đầu → `0`); `String normalizeEmail(String s)` (trim, lowercase); `boolean isValidPhone(String normalized)` (10 số, bắt đầu 0); `boolean isValidEmail(String s)`.
- `MoneyFormat`: `String full(long vnd)` → `"1.250.000đ"`; `String compact(long vnd)` → `"950k"`, `"18,2tr"`, `"1,2 tỷ"`.
- `DateRange(LocalDate start, LocalDate end)` (bao gồm hai đầu), `int days()`.
- `StatsPeriod`: `enum Kind {WEEK, MONTH, YEAR}`; `DateRange current(Kind k, LocalDate today)`; `DateRange previous(Kind k, LocalDate today)`; `Integer percentChange(long current, long previous)` (null khi previous = 0, làm tròn).

- [ ] Step 1: Viết test (đều phải fail trước):
```java
// PriceCalculatorTest
assertFalse(isPeakHour(16)); assertTrue(isPeakHour(17)); assertTrue(isPeakHour(21)); assertFalse(isPeakHour(22));
assertEquals(250000+350000+350000, totalPrice(16, 19, 250000, 350000));
// TimeRulesTest (d = 2026-12-15)
assertFalse(isSlotPast(d, 17, at(d,16,59))); assertTrue(isSlotPast(d, 17, at(d,17,0)));
assertTrue(canCancel(d, 17, at(d,14,59))); assertFalse(canCancel(d, 17, at(d,15,0)));
assertEquals(TOO_EARLY, checkInState(d,17,19, at(d,16,44))); assertEquals(OPEN, checkInState(d,17,19, at(d,16,45)));
assertEquals(OPEN, checkInState(d,17,19, at(d,18,59))); assertEquals(ENDED, checkInState(d,17,19, at(d,19,0)));
assertEquals(OPEN, checkInState(d,22,23, at(d,22,30)));
assertTrue(isContiguous(List.of(17,18,19))); assertFalse(isContiguous(List.of(17,19))); assertTrue(isContiguous(List.of(19,17,18)));
assertTrue(overlaps(17,19,18,20)); assertFalse(overlaps(17,19,19,20)); assertTrue(overlaps(17,20,18,19));
// PasswordHasherTest
String s = newSalt(); assertTrue(verify("123456", s, hash("123456", s))); assertFalse(verify("1234567", s, hash("123456", s)));
assertNotEquals(hash("123456", newSalt()), hash("123456", newSalt()));
// QrPayloadTest
assertEquals("DATSAN|COURT|7|ab12", encode(7, "ab12")); QrPayload p = parse("DATSAN|COURT|7|ab12"); assertEquals(7, p.courtId);
assertNull(parse("hello")); assertNull(parse("DATSAN|COURT|x|ab")); assertNull(parse(null));
// TextNormalizerTest
assertEquals("hoang mai", normalize("  Hoàng   MAI ")); assertEquals("dong da", normalize("Đống Đa"));
assertEquals("0912345678", normalizePhone("+84 912 345 678")); assertEquals("0912345678", normalizePhone("0912.345.678"));
assertEquals("a@b.com", normalizeEmail(" A@B.Com ")); assertFalse(isValidPhone("091234567")); assertFalse(isValidEmail("a@b"));
// MoneyFormatTest
assertEquals("1.250.000đ", full(1250000)); assertEquals("0đ", full(0)); assertEquals("950k", compact(950000));
assertEquals("18,2tr", compact(18200000)); assertEquals("1,2 tỷ", compact(1200000000));
// StatsPeriodTest
DateRange m = previous(MONTH, LocalDate.of(2026,3,31)); assertEquals(LocalDate.of(2026,2,1), m.start); assertEquals(LocalDate.of(2026,2,28), m.end);
assertEquals(new DateRange(LocalDate.of(2026,12,9), LocalDate.of(2026,12,15)), current(WEEK, LocalDate.of(2026,12,15)));
assertEquals(new DateRange(LocalDate.of(2026,12,2), LocalDate.of(2026,12,8)), previous(WEEK, LocalDate.of(2026,12,15)));
assertEquals(LocalDate.of(2027,2,28), previous(YEAR, LocalDate.of(2028,2,29)).end);
assertNull(percentChange(500, 0)); assertEquals(Integer.valueOf(-50), percentChange(50, 100));
```
- [ ] Step 2: `gradlew testDebugUnitTest` → FAIL (lớp chưa có).
- [ ] Step 3: Cài đặt các lớp theo Interfaces.
- [ ] Step 4: `gradlew testDebugUnitTest` → PASS.
- [ ] Step 5: Commit "feat: logic thuần (giá, khung giờ, QR, thống kê) + unit test".

### Task 3: CSDL, model, repository, dữ liệu mẫu

**Files:**
- Create: `data/db/DbContract.java`, `data/db/AppDatabase.java` (`datsan.db` v1, schema đúng spec §7.1 kèm `is_deleted`, chỉ mục, `onConfigure` bật khóa ngoại), `data/db/SeedData.java`
- Create: `data/model/{User,Court,Booking,BookingDetails,Role,Sport,BookingStatus,Amenity,CourtRevenue,TodaySummary}.java`
- Create: `data/repo/{UserRepository,CourtRepository,BookingRepository,FavoriteRepository,StatsRepository}.java` + `data/repo/sqlite/Sqlite*Repository.java`, `util/ServiceLocator.java`

**Interfaces (Produces):**
- `Sport` enum `FOOTBALL, BADMINTON, TENNIS, PICKLEBALL` với `labelRes`, `iconRes`, `coverRes`; `Role {PLAYER, OWNER}`; `BookingStatus {BOOKED, CHECKED_IN, CANCELLED}`; `Amenity {PARKING, LIGHTS, SHOWER, DRINKS, RENTAL, WIFI}` với `labelRes`, `iconRes`.
- `Court`: `id, ownerId, name, sport, courtType, address, district, priceNormal, pricePeak, List<Amenity> amenities, imagePath, rating, ratingCount, open, deleted, qrToken`.
- `Booking`: `id, courtId, userId, date(LocalDate), startHour, endHour, totalPrice, status, cancelledBy(Role), checkedInAt(Long)`; `boolean isAbsent(LocalDateTime now)`.
- `BookingDetails`: `Booking booking; Court court; User user`.
- `UserRepository`: `enum RegisterResult {OK, PHONE_TAKEN, EMAIL_TAKEN}`; `RegisterResult register(String fullName, String phone, String email, String password, Role role)`; `User login(String phoneOrEmail, String password)` (null nếu sai); `User findByLogin(String phoneOrEmail)`; `User findById(long id)`; `RegisterResult updateProfile(long id, String fullName, String phone)`; `boolean changePassword(long id, String oldPw, String newPw)`; `String createResetCode(long userId, long nowMillis)` (6 số, hết hạn sau 5 phút, lưu dạng băm); `enum ResetCheck {OK, WRONG, EXPIRED, TOO_MANY}`; `ResetCheck verifyResetCode(long userId, String code, long nowMillis)` (sai 5 lần → TOO_MANY); `void setPassword(long userId, String newPw)`.
- `CourtRepository`: `List<Court> listForPlayer()` (mở, chưa xóa); `List<Court> listByOwner(long ownerId)` (chưa xóa); `Court findById(long id)`; `Court findByQr(QrPayload p)` (null nếu không khớp hoặc đã xóa); `long insert(Court c)` (tự sinh `qrToken`); `void update(Court c)`; `void setOpen(long id, boolean open)`; `boolean softDelete(long id, LocalDateTime now)` (false nếu còn `BOOKED` chưa kết thúc).
- `BookingRepository`: `List<Booking> activeForCourtOnDate(long courtId, LocalDate d)` (không hủy); `enum BookStatus {OK, CONFLICT, COURT_CLOSED}`; `BookStatus book(long userId, Court c, LocalDate d, int startHour, int endHour)` (transaction, kiểm tra `overlaps`, giá bằng `PriceCalculator`); `List<BookingDetails> forUser(long userId)`; `boolean cancel(long bookingId, Role by, LocalDateTime now)`; `enum CheckInOutcome {SUCCESS, ALREADY, TOO_EARLY, NONE}`; `CheckInResult checkIn(long userId, long courtId, LocalDateTime now)` (`outcome`, `BookingDetails details`, `LocalDateTime opensAt`); `boolean ownerCheckIn(long bookingId, LocalDateTime now)`; `List<BookingDetails> forOwnerOnDate(long ownerId, LocalDate d)`; `int freeSlotsToday(long courtId, LocalDateTime now)`; `Integer nextFreeHourToday(long courtId, LocalDateTime now)`.
- `FavoriteRepository`: `boolean toggle(long userId, long courtId)` (trả trạng thái mới); `boolean isFavorite(long userId, long courtId)`; `List<Court> list(long userId)` (gồm sân tạm đóng, bỏ sân đã xóa).
- `StatsRepository`: `long revenue(long ownerId, DateRange r)`; `long[] revenueSeries(long ownerId, StatsPeriod.Kind k, LocalDate today)` (WEEK 7 phần tử theo ngày, MONTH = số ngày của tháng, YEAR 12 tháng); `List<CourtRevenue> ranking(long ownerId, DateRange r)` (gồm sân đã xóa, đánh dấu); `double occupancy(long ownerId, DateRange r)` (công thức spec §6.4); `double absenceRate(long ownerId, DateRange r, LocalDateTime now)`; `TodaySummary today(long ownerId, LocalDateTime now)` (`revenue, revenueLastWeekSameDay, bookingCount, checkedIn, dueCount, List<BookingDetails> upcoming`).
- `ServiceLocator`: `static void init(Context)`; `users()`, `courts()`, `bookings()`, `favorites()`, `stats()`.
- `SeedData.populate(SQLiteDatabase db, LocalDate today)`: 2 chủ sân (`0900000001`, `0900000002`), 4 người chơi (`0911111111`…`0944444444`), tất cả mật khẩu `123456`; 10 sân (4 môn, vài quận Hà Nội, 1 sân tạm đóng); lượt đặt từ today−90 đến today+6, `Random(2026)`, tối và cuối tuần đông hơn, trạng thái trộn.

- [ ] Step 1: Viết DbContract, AppDatabase, model, repository interfaces + SQLite impl, SeedData, ServiceLocator.
- [ ] Step 2: `DatSanApp` gọi `ServiceLocator.init`; MainActivity tạm gọi `courts().listForPlayer().size()` và `stats().revenue(...)` rồi log.
- [ ] Step 3: Chạy trên máy ảo; kéo `datsan.db` bằng `run-as` và kiểm bằng sqlite3 (Python): 6 users, 10 courts, ≥ 500 bookings, `SELECT ... ` không có cặp lượt không hủy nào giao nhau cùng sân cùng ngày; `PRAGMA user_version` = 1.
- [ ] Step 4: Commit "feat: CSDL SQLite, repository và dữ liệu mẫu".

### Task 4: Khởi động, đăng nhập, đăng ký, quên mật khẩu

**Files:**
- Create: `ui/auth/{SplashActivity,LoginActivity,RegisterActivity,ForgotPasswordActivity}.java` + layouts; `util/SessionManager.java`, `util/ThemeManager.java`, `util/OtpNotifier.java`; `ui/player/PlayerMainActivity.java`, `ui/owner/OwnerMainActivity.java` (khung rỗng có thanh điều hướng)
- Modify: `AndroidManifest.xml` (launcher = Splash, quyền `POST_NOTIFICATIONS`)

**Interfaces:**
- `SessionManager`: `void login(User u)`; `long userId()` (-1 nếu chưa); `Role role()`; `void logout()`.
- `ThemeManager`: `enum Mode {SYSTEM, LIGHT, DARK}`; `void apply(Context)`; `void set(Context, Mode)`; `Mode get(Context)`.
- `OtpNotifier.show(Context, String code)` – thông báo kênh "Mã xác thực"; trả `false` nếu không có quyền (khi đó màn hình hiện mã trong hộp thoại).

- [ ] Step 1: Splash (core-splashscreen) giữ màn hình tới khi CSDL sẵn sàng, rồi đi tới Player/Owner main nếu có phiên, ngược lại Login.
- [ ] Step 2: Login theo mockup `player-flow.html` màn 1 (segmented vai trò, `TextInputLayout` có lỗi tại chỗ, "Quên mật khẩu?", "Đăng ký"); chuẩn hóa đầu vào bằng `TextNormalizer`; sai vai trò → lỗi "Tài khoản này là tài khoản Chủ sân/Người chơi".
- [ ] Step 3: Register (họ tên, SĐT, email, mật khẩu ≥ 6, nhập lại, vai trò) với lỗi tại chỗ cho từng ô và `PHONE_TAKEN/EMAIL_TAKEN`.
- [ ] Step 4: ForgotPassword 3 bước trong một màn (nhập SĐT/email → nhập mã 6 số → mật khẩu mới), dùng `createResetCode`/`verifyResetCode`/`setPassword`.
- [ ] Step 5: Thử trên máy ảo: đăng ký mới, đăng nhập `0900000001/123456` vào Owner, `0911111111/123456` vào Player, quên mật khẩu nhận thông báo; chụp màn hình sáng/tối. Commit.

### Task 5: Người chơi – Trang chủ, chi tiết sân, yêu thích

**Files:**
- Create: `ui/player/{HomeFragment,FavoritesFragment,CourtAdapter,FilterSheet,CourtDetailActivity}.java` + layouts; `ui/common/{EmptyStateView,CourtCover}.java`; vector icon và bìa minh họa 4 môn
- Modify: `PlayerMainActivity` (BottomNavigationView 4 mục + nút Quét QR nổi giữa)

- [ ] Step 1: Trang chủ theo `visual-style.html` A/B: lời chào theo buổi, ô tìm (lọc trong Java bằng `TextNormalizer.normalize` trên tên + địa chỉ + quận), chip môn, `FilterSheet` (khoảng giá theo `priceNormal`, chỉ còn trống hôm nay, sắp xếp giá tăng/giảm/điểm sao); thẻ sân hiện "Còn X khung trống" qua `freeSlotsToday`; trạng thái rỗng.
- [ ] Step 2: CourtDetail theo `player-flow.html` màn 2; sân tạm đóng: nhãn + nút Đặt sân khóa; yêu thích bật/tắt.
- [ ] Step 3: Favorites: danh sách, thẻ mờ + nhãn "Tạm đóng" cho sân đóng; trạng thái rỗng.
- [ ] Step 4: Thử: tìm "hoang mai", lọc Cầu lông, mở chi tiết, thích/bỏ thích; sáng/tối. Commit.

### Task 6: Đặt sân và Lịch đặt của tôi

**Files:**
- Create: `ui/player/{BookingActivity,SlotAdapter,BookingConfirmSheet,MyBookingsFragment,TicketAdapter}.java` + layouts

- [ ] Step 1: BookingActivity theo `player-flow.html` màn 3: dải 7 ngày, lưới 17 khung (06..22), trạng thái trống/đã đặt/của bạn/đã qua/đang chọn; chọn không liền nhau → Snackbar; `Handler` làm mới mỗi 60 giây khi `onResume`; thanh dưới tổng giờ/tổng tiền.
- [ ] Step 2: BookingConfirmSheet: tiền từng khung (giờ vàng đánh dấu), tổng, "Thanh toán tại sân"; `book(...)`: OK → Snackbar + về Lịch đặt; CONFLICT → báo và tải lại lưới; COURT_CLOSED → báo.
- [ ] Step 3: MyBookings 3 tab (Sắp tới = BOOKED chưa kết thúc; Đã qua = CHECKED_IN + vắng mặt; Đã hủy); vé theo mockup màn 4; nút Hủy khi `canCancel` (hộp thoại xác nhận); nút Quét QR bật khi `checkInState == OPEN`.
- [ ] Step 4: Thử: đặt 2 khung liền nhau, thấy ở Lịch đặt, hủy, thử đặt khung đã có người. Commit.

### Task 7: Quét QR check-in

**Files:**
- Create: `util/QrUtils.java` (`Bitmap generate(String text, int sizePx)`, `String decodeFromUri(Context, Uri)`), `ui/scan/ScanActivity.java` + layout (DecoratedBarcodeView tùy biến theo mockup màn 5, nút chọn ảnh), `ui/scan/CheckInResultSheet.java`
- Modify: `AndroidManifest.xml` (quyền CAMERA)

- [ ] Step 1: ScanActivity: xin quyền camera (từ chối → vẫn dùng chọn ảnh); quét một lần rồi dừng; `QrPayload.parse` → `findByQr` → `checkIn`; hiển thị kết quả theo spec §6.3 (thành công: rung + thẻ; ALREADY; TOO_EARLY với giờ mở; NONE với nút "Đặt sân này" trừ khi sân đóng; mã sai).
- [ ] Step 2: Mở từ nút giữa thanh dưới và từ vé.
- [ ] Step 3: Thử trên máy ảo: tạo ảnh QR bằng `QrUtils` của một sân có lượt đặt đang mở (đặt bằng tay trong khung hiện tại), đẩy ảnh vào máy ảo (`adb push` + media scan), chọn ảnh → thành công; thử mã sai. Commit.

### Task 8: Chủ sân – Sân của tôi, thêm/sửa sân, mã QR

**Files:**
- Create: `ui/owner/{MyCourtsFragment,OwnerCourtAdapter,CourtEditActivity,CourtQrActivity}.java` + layouts; `util/ImageStore.java` (`String copyToInternal(Context, Uri)`)

- [ ] Step 1: MyCourts theo `owner-flow.html` màn 2: công tắc mở/đóng (`setOpen`), FAB "Thêm sân", nút Mã QR, Sửa.
- [ ] Step 2: CourtEdit: ảnh (Photo Picker), tên, môn, loại sân (theo môn), địa chỉ, quận, giá thường, giá vàng (≥ giá thường), chip tiện ích; lỗi tại chỗ; Xóa (xác nhận; `softDelete` false → hộp thoại gợi ý tạm đóng).
- [ ] Step 3: CourtQr theo màn 3: `QrUtils.generate(QrPayload.encode(...))`, "Lưu ảnh vào máy" (MediaStore, thư mục Pictures/DatSan), "Chia sẻ".
- [ ] Step 4: Thử: thêm sân có ảnh, sửa giá, tạm đóng (người chơi không thấy), xóa sân có lịch tới (bị chặn), lưu QR. Commit.

### Task 9: Chủ sân – Lịch đặt

**Files:**
- Create: `ui/owner/{ScheduleFragment,ScheduleGridView or ScheduleAdapter,BookingDetailSheet}.java` + layouts

- [ ] Step 1: Dải ngày (lùi được về quá khứ 30 ngày, tới +6); lưới giờ × sân (cuộn ngang khi nhiều sân), ô màu theo trạng thái Chờ / Đã đến / Vắng mặt; ô trống không bấm.
- [ ] Step 2: BookingDetailSheet: khách (tên, SĐT – bấm để gọi), giờ, tiền, trạng thái; "Check-in hộ" khi `checkInState == OPEN`; "Hủy lượt đặt" khi chưa bắt đầu (xác nhận, `cancel(id, OWNER, now)`).
- [ ] Step 3: Thử với dữ liệu mẫu hôm nay và một ngày trong quá khứ. Commit.

### Task 10: Chủ sân – Tổng quan và Thống kê

**Files:**
- Create: `ui/owner/{DashboardFragment,StatsFragment}.java` + layouts; `ui/common/RevenueBarChartView.java`

**Interfaces:**
- `RevenueBarChartView`: `void setData(long[] values, String[] labels, int highlightIndex)`; vẽ bằng Canvas, màu lấy từ theme (`colorPrimary` cho cột cao nhất, `colorOutline` cho cột khác), animation mọc cột 600ms, chạm cột → tooltip `MoneyFormat.compact`.

- [ ] Step 1: Dashboard theo `owner-flow.html` màn 1 dùng `today(...)`; % so với cùng thứ tuần trước (`percentChange`, null → "—").
- [ ] Step 2: Stats theo màn 5: segmented 7 ngày/Tháng/Năm; tổng + % so kỳ trước; biểu đồ; xếp hạng sân (sân đã xóa ghi "(đã xóa)"); lấp đầy và vắng mặt dạng %.
- [ ] Step 3: Đối chiếu một con số doanh thu với truy vấn SQL trực tiếp trên `datsan.db` kéo về. Commit.

### Task 11: Tài khoản dùng chung và hoàn thiện UI/UX

**Files:**
- Create: `ui/common/AccountFragment.java` + layout, `ui/common/EditProfileSheet.java`, `ui/common/ChangePasswordSheet.java`
- Modify: các màn đã có (chuyển cảnh, trạng thái rỗng, insets)

- [ ] Step 1: AccountFragment (dùng cho cả hai vai trò): thông tin, sửa hồ sơ, đổi mật khẩu, chế độ *Theo hệ thống / Sáng / Tối* (`ThemeManager`), đăng xuất (xác nhận).
- [ ] Step 2: Rà mọi màn: edge-to-edge/insets, chế độ tối, trạng thái rỗng, vùng chạm ≥ 48dp, chuyển cảnh Material (thẻ sân → chi tiết dùng `MaterialContainerTransform`/shared element), xoay màn hình giữ dữ liệu form.
- [ ] Step 3: Chạy kịch bản thử đầy đủ (spec §9) ở cả hai chế độ, chụp ảnh màn hình vào `docs/screenshots/`. Commit.

### Task 12: README và chuẩn bị git

**Files:**
- Create: `README.md`

- [ ] Step 1: README: giới thiệu, ảnh màn hình, tài khoản demo, mở bằng Android Studio, chạy, cấu trúc thư mục, gợi ý chia việc cho nhóm, ghi chú offline.
- [ ] Step 2: `gradlew clean assembleDebug testDebugUnitTest` thành công; commit.
- [ ] Step 3: Hỏi Chính về tài khoản GitHub, tên repo, công khai/riêng tư rồi mới tạo repo và push.
