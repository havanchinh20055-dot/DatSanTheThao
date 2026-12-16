# SportHub – Giai đoạn 3 (Đặt sân realtime) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Người chơi chọn ngày (7 ngày tới) và các ô 30 phút liền nhau trên lưới giờ realtime ở chi tiết sân, xác nhận và đặt sân bằng transaction giữ ô (không ai đặt trùng được), xem "Lịch của tôi" (Sắp tới / Đã qua) và hủy lượt còn hơn 1 giờ; có nút debug "Tạo lịch sử đặt mẫu".

**Architecture:** MVVM như giai đoạn 1–2. `BookingRepository` mới: lưới giờ nghe `slots` (where `courtId ==`, `date ==`), đặt sân bằng `runTransaction` theo mô hình khóa ô của Kế hoạch mục 7.2, hủy sân bằng transaction xóa ô. Mọi quy tắc thời gian (ô đã qua, 7 ngày, tối thiểu 60 phút, hủy trước 1 giờ, tiền), chọn ô liền nhau, chia tab và kế hoạch dữ liệu mẫu là lớp thuần Java có unit test. Id lượt đặt được tạo trước và dùng lại khi thử lại, nên đặt sân là thao tác lặp lại an toàn (idempotent).

**Tech Stack:** như giai đoạn 2. Không thêm thư viện.

**Spec:** [docs/superpowers/specs/2026-12-16-sporthub-design.md](../specs/2026-12-16-sporthub-design.md) (mục 2 "Phải tránh", 5, 6, 7, 8 `bookings`/`slots`, 9 "Tạo lịch sử đặt mẫu", 11 "hai máy ảo"). Kế hoạch gốc: [docs/SportHub_KeHoach.md](../../SportHub_KeHoach.md) mục 5.2 (2–5), 6.1 `bookings`/`slots`, 6.3, 7.1, 7.2, 8 giai đoạn 3, 9 (màn 4, 5, 6).

## Global Constraints

- Ràng buộc giai đoạn 0–2 vẫn áp dụng: Java 17, View Binding, mọi chuỗi có bản `values-en`, lint `HardcodedText`/`MissingTranslation`/`NewApi` là lỗi, chú thích tiếng Việt ở chỗ khó (transaction, listener), `UiState.error(@StringRes int)`, lệnh ghi bọc `TimeoutCallback` 15 giây, listener gỡ trong `onCleared`, commit không có `Co-Authored-By`, file văn bản giữ xuống dòng LF (Python trên Windows: `open(..., newline='')`).
- `bookings/{bookingId}` đúng trường Kế hoạch: `courtId, courtName, ownerId, userId, userName, date ("yyyy-MM-dd"), startMinute, endMinute (khoảng [start, end), bội số 30), totalPrice (VNĐ), status (BOOKED | CHECKED_IN | CANCELLED), createdAt (serverTimestamp), checkedInAt (null nếu chưa)`.
- `slots/{courtId}_{date}_{minute}`: `courtId, date, minute, bookingId`. Hủy lượt thì xóa các ô trong cùng transaction.
- Luật nghiệp vụ (spec mục 7): ô 30 phút; đặt **tối thiểu 60 phút**, tối đa tới giờ đóng cửa; chỉ **hôm nay + 6 ngày**; ô đã bắt đầu là "đã qua" (xám); **tổng tiền = `Math.round(pricePerHour × phút / 60.0)`**; hủy khi `BOOKED` và **còn hơn 60 phút** trước giờ bắt đầu; lượt `BOOKED` đã kết thúc hiển thị "Không đến" (không lưu).
- Màu lưới (Kế hoạch 5.2.3): xanh = trống, đỏ = đã đặt, xám = đã qua, ô đang chọn nổi bật (nền màu nhấn).
- Truy vấn chỉ `whereEqualTo`: lưới `slots` (`courtId`, `date`); Lịch của tôi `bookings` (`userId`). Sắp xếp phía client.
- Không đặt được sân `active = false` (kiểm tra trong transaction và trong luật).
- Ngoài phạm vi giai đoạn này: check-in QR, lịch hôm nay của chủ sân (giai đoạn 4), thông báo nhắc giờ (giai đoạn 5).
- Máy 7,4 GB RAM: `gradlew --stop` trước khi bật máy ảo. Hai máy ảo: máy thứ hai chạy cùng AVD với `-read-only`, cả hai `-memory 1536`.

## Review Focus

1. **Hai người bấm xác nhận cùng một ô cùng lúc** → đúng một lượt được tạo; người còn lại thấy "Khung giờ vừa có người đặt" và lưới đổi đỏ. Kiểm tra hai máy ảo (Task 5 bước 4) + đếm `bookings` bằng REST.
2. **Ô đang chọn bị người khác đặt mất** (realtime) → bỏ chọn, báo cho người dùng, không đi tiếp được với ô đã mất. Test `SlotPlannerTest.reloadDropsSelectionWhenASelectedSlotIsTaken`.
3. **Mất mạng khi xác nhận, hết 15 giây rồi bấm lại** → không tạo hai lượt (dùng lại id; transaction thấy lượt đã có của mình thì coi là thành công). Kiểm tra máy ảo (Task 5 bước 8).
4. **Biên thời gian:** sân đóng 24:00 (ô cuối 23:30), lượt kết thúc đúng giờ đóng cửa, ô đã bắt đầu hôm nay, ngày thứ 7 / thứ 8, hủy đúng 60 phút trước giờ chơi (không được) và 61 phút (được). Test `BookingRulesTest`.
5. **Hủy rồi đặt lại cùng ô; người khác hủy hộ** → ô xanh lại ngay trên máy kia và đặt lại được; luật chặn hủy/sửa lượt của người khác. Kiểm tra hai máy ảo + REST (Task 5 bước 5, 7).

---

### Task 1: Logic thuần – lượt đặt, quy tắc giờ, chọn ô, chia tab, lịch sử mẫu

**Files:**
- Create: `data/model/Booking.java`, `data/model/BookingStatus.java`, `data/model/Slot.java`, `util/BookingRules.java`, `util/DateText.java`, `ui/player/SlotPlanner.java`, `ui/player/BookingTabs.java`, `data/SeedBookings.java`, `data/repository/SlotTakenException.java`, `data/repository/CourtUnavailableException.java`, `data/repository/BookingNotCancellableException.java`
- Modify: `util/TimeUtils.java` (`isOverlap`), `ui/owner/CourtForm.java` (độ dài địa chỉ, URL), `ui/auth/AuthErrors.java` (3 lỗi mới), cả hai `strings.xml`
- Test: `util/TimeUtilsTest` (thêm), `util/BookingRulesTest`, `util/DateTextTest`, `ui/player/SlotPlannerTest`, `ui/player/BookingTabsTest`, `data/SeedBookingsTest`, `ui/owner/CourtFormTest` (thêm), `ui/auth/AuthErrorsTest` (thêm)

**Interfaces (Produces):**
- `enum BookingStatus { BOOKED, CHECKED_IN, CANCELLED }` (`name()` là giá trị lưu).
- `Booking` (POJO Firestore): `@DocumentId String id; String courtId, courtName, ownerId, userId, userName, date, status; int startMinute, endMinute; long totalPrice; @ServerTimestamp Date createdAt; Date checkedInAt;` constructor rỗng; `@Exclude LocalDate localDate()`; `@Exclude Display display(LocalDateTime now)` với `enum Display { UPCOMING, CHECKED_IN, CANCELLED, NO_SHOW }` (BOOKED chưa kết thúc → UPCOMING, BOOKED đã kết thúc → NO_SHOW).
- `Slot` (POJO): `String courtId, date, bookingId; int minute;`.
- `TimeUtils.isOverlap(int s1, int e1, int s2, int e2) → boolean` (`s1 < e2 && s2 < e1`, đúng tên Kế hoạch 7.1).
- `BookingRules`: hằng `SLOT_MINUTES = 30, MIN_BOOKING_MINUTES = 60, BOOKING_DAYS = 7, CANCEL_BEFORE_MINUTES = 60`;
  `LocalDateTime at(LocalDate d, int minute)` (1440 → 00:00 ngày sau); `boolean isPast(LocalDate d, int minute, LocalDateTime now)` (`!now.isBefore(at(d, minute))`);
  `List<LocalDate> bookableDays(LocalDate today)` (7 ngày từ hôm nay);
  `boolean isBookable(LocalDate d, int start, int end, int open, int close, LocalDateTime now)` (trong 7 ngày, bội số 30, `open ≤ start`, `end ≤ close`, `end − start ≥ 60`, ô đầu chưa qua);
  `boolean canCancel(Booking b, LocalDateTime now)` (`BOOKED` và `now < at(date, start) − 60 phút`); `boolean hasEnded(Booking b, LocalDateTime now)`;
  `long totalPrice(long pricePerHour, int minutes)`; `List<Integer> slotMinutes(int start, int end)` (start, start+30, …, end−30); `String slotId(String courtId, String date, int minute)` (`courtId + "_" + date + "_" + minute`).
- `DateText`: `String iso(LocalDate)` ("2026-12-18"); `LocalDate parseIso(String)`; `String dayMonth(LocalDate)` ("18/12"); `String dayMonthYear(LocalDate)` ("18/12/2026"); `enum Relative { TODAY, TOMORROW, YESTERDAY, OTHER }` + `Relative relative(LocalDate d, LocalDate today)`. Tên thứ lấy từ `string-array` (`weekdays_short`, `weekdays_long`, Thứ Hai đứng đầu) trong UI, không viết cứng trong Java.
- `SlotPlanner` (lấy lại app cũ, đổi sang phút): `enum State { FREE, TAKEN, PAST, SELECTED }`, `enum Pick { SELECTED, DESELECTED, NOT_CONTIGUOUS, UNAVAILABLE }`;
  `boolean load(LocalDate date, int open, int close, Set<Integer> taken, LocalDateTime now)` (đổi ngày → bỏ chọn, trả `false`; cùng ngày mà có ô đã chọn không còn FREE hoặc nằm ngoài giờ → bỏ chọn hết, trả `true`); PAST ưu tiên hơn TAKEN;
  `List<Integer> minutes()`; `State state(int minute)`; `Pick toggle(int minute)` (bấm ô đầu/cuối của vùng chọn → bỏ ô đó; bấm ô giữa → giữ phần trước nó); `int start()`, `int end()` (−1 nếu chưa chọn); `int selectedMinutes()`; `boolean canContinue()` (≥ 60); `void clear()`.
- `BookingTabs.split(List<Booking> all, LocalDateTime now) → BookingTabs` với `List<Booking> upcoming` (UPCOMING, sớm nhất trước) và `List<Booking> past` (còn lại, mới nhất trước, so theo ngày rồi `startMinute`).
- `SeedBookings`: `enum Outcome { CHECKED_IN, NO_SHOW, CANCELLED }`; `final class Item { Court court; LocalDate date; int start, end; Outcome outcome; }`;
  `List<Item> plan(List<Court> courts, LocalDate today)`: 2 lượt/ngày từ `today − 13` tới `today − 1` (26 lượt); sân xoay vòng theo danh sách đã sắp theo tên; mỗi lượt 60/90/120 phút, nằm trong giờ mở cửa, hai lượt cùng sân cùng ngày không trùng; outcome theo thứ tự `i % 10`: 0–6 CHECKED_IN, 7–8 NO_SHOW, 9 CANCELLED. `courts` rỗng → danh sách rỗng.
  `String bookingId(String userId, Item it)` = `"seed_" + userId + "_" + slotId(courtId, iso(date), start)` (id cố định → bấm lại không tạo trùng).
- `SlotTakenException`, `CourtUnavailableException`, `BookingNotCancellableException` (extends `RuntimeException`). `AuthErrors.messageFor` tìm trong chuỗi `getCause()`: lần lượt → `err_slot_taken`, `err_court_unavailable`, `err_cannot_cancel`.
- `CourtForm`: thêm địa chỉ ≤ 200 ký tự (`err_address_too_long`), URL ảnh ≤ 1000 ký tự (`err_image_url_invalid`).

Chuỗi (vi / en) của Task 1: `err_slot_taken` Khung giờ vừa có người đặt. Chọn giờ khác nhé./Someone just booked this time. Please pick another.; `err_court_unavailable` Sân không còn nhận đặt hoặc đã đổi giờ mở cửa./This court is no longer taking bookings or its hours changed.; `err_cannot_cancel` Lượt này không còn hủy được./This booking can no longer be cancelled.; `err_address_too_long` Địa chỉ tối đa 200 ký tự/Address can be at most 200 characters; `string-array weekdays_short` T2…CN / Mon…Sun; `weekdays_long` Thứ Hai…Chủ nhật / Monday…Sunday.

- [ ] **Step 1: Viết test thất bại**

```java
// TimeUtilsTest (thêm)
@Test public void overlapIsHalfOpen() { assertTrue(TimeUtils.isOverlap(600, 660, 630, 720)); assertFalse(TimeUtils.isOverlap(600, 660, 660, 720)); assertTrue(TimeUtils.isOverlap(600, 720, 630, 660)); }
// BookingRulesTest — D = 2026-12-18; NOW = 2026-12-18T17:10
@Test public void slotIsPastOnceItStarts() { assertTrue(BookingRules.isPast(D, 1020, NOW)); assertFalse(BookingRules.isPast(D, 1050, NOW)); assertFalse(BookingRules.isPast(D.plusDays(1), 0, NOW)); }
@Test public void bookableWindowIsTodayPlusSixDays() { assertEquals(7, BookingRules.bookableDays(D).size()); assertTrue(BookingRules.isBookable(D.plusDays(6), 360, 420, 360, 1320, NOW)); assertFalse(BookingRules.isBookable(D.plusDays(7), 360, 420, 360, 1320, NOW)); assertFalse(BookingRules.isBookable(D.minusDays(1), 360, 420, 0, 1440, NOW)); }
@Test public void bookableNeedsSixtyMinutesInsideOpeningHours() { assertTrue(BookingRules.isBookable(D, 1380, 1440, 360, 1440, NOW)); assertFalse(BookingRules.isBookable(D, 1080, 1110, 360, 1320, NOW)); assertFalse(BookingRules.isBookable(D, 1290, 1350, 360, 1320, NOW)); assertFalse(BookingRules.isBookable(D, 1020, 1080, 360, 1320, NOW)); assertFalse(BookingRules.isBookable(D, 1095, 1155, 360, 1320, NOW)); }
@Test public void cancelNeedsMoreThanOneHour() { assertFalse(BookingRules.canCancel(booking(D, 1080, 1140, "BOOKED"), NOW)); assertTrue(BookingRules.canCancel(booking(D, 1110, 1170, "BOOKED"), NOW)); assertFalse(BookingRules.canCancel(booking(D, 1200, 1260, "CHECKED_IN"), NOW)); } // 17:10: 18:00 còn 50 phút → không; 18:30 còn 80 phút → được
@Test public void cancelExactlyOneHourBeforeIsRefused() { assertFalse(BookingRules.canCancel(booking(D, 1090, 1150, "BOOKED"), NOW)); assertTrue(BookingRules.canCancel(booking(D, 1091, 1151, "BOOKED"), NOW)); } // 18:10 − 60 = 17:10 = NOW → không; 18:11 → được
@Test public void priceRoundsToDong() { assertEquals(375_000, BookingRules.totalPrice(250_000, 90)); assertEquals(116_667, BookingRules.totalPrice(100_000, 70)); }
@Test public void slotIdsCoverHalfOpenRange() { assertEquals(Arrays.asList(1080, 1110, 1140), BookingRules.slotMinutes(1080, 1170)); assertEquals("c1_2026-12-18_1080", BookingRules.slotId("c1", "2026-12-18", 1080)); }
@Test public void endAtMidnightMeansNextDay() { assertEquals(D.plusDays(1).atStartOfDay(), BookingRules.at(D, 1440)); }
// DateTextTest
@Test public void isoRoundTrip() { assertEquals("2026-01-05", DateText.iso(LocalDate.of(2026, 1, 5))); assertEquals(LocalDate.of(2026, 1, 5), DateText.parseIso("2026-01-05")); assertEquals("05/01", DateText.dayMonth(LocalDate.of(2026, 1, 5))); }
@Test public void relativeDays() { assertEquals(DateText.Relative.TODAY, DateText.relative(D, D)); assertEquals(DateText.Relative.TOMORROW, DateText.relative(D.plusDays(1), D)); assertEquals(DateText.Relative.YESTERDAY, DateText.relative(D.minusDays(1), D)); assertEquals(DateText.Relative.OTHER, DateText.relative(D.plusDays(2), D)); }
// SlotPlannerTest — sân 17:00–20:00 (1020–1200), NOW = D 17:10
@Test public void startedSlotsArePastAndTakenSlotsAreTaken() { p.load(D, 1020, 1200, set(1110), NOW); assertEquals(Arrays.asList(1020, 1050, 1080, 1110, 1140, 1170), p.minutes()); assertEquals(State.PAST, p.state(1020)); assertEquals(State.FREE, p.state(1050)); assertEquals(State.TAKEN, p.state(1110)); }
@Test public void onlyContiguousFreeSlotsCanBeSelected() { p.load(D, 1020, 1200, set(1110), NOW); assertEquals(Pick.SELECTED, p.toggle(1050)); assertEquals(Pick.NOT_CONTIGUOUS, p.toggle(1140)); assertEquals(Pick.UNAVAILABLE, p.toggle(1110)); assertEquals(Pick.UNAVAILABLE, p.toggle(1020)); assertFalse(p.canContinue()); assertEquals(Pick.SELECTED, p.toggle(1080)); assertTrue(p.canContinue()); assertEquals(1050, p.start()); assertEquals(1110, p.end()); }
@Test public void tappingMiddleKeepsSlotsBeforeIt() { p.load(D.plusDays(1), 1020, 1200, set(), NOW); p.toggle(1020); p.toggle(1050); p.toggle(1080); p.toggle(1050); assertEquals(1020, p.start()); assertEquals(1050, p.end()); }
@Test public void reloadDropsSelectionWhenASelectedSlotIsTaken() { p.load(D, 1020, 1200, set(), NOW); p.toggle(1050); p.toggle(1080); assertTrue(p.load(D, 1020, 1200, set(1080), NOW)); assertEquals(-1, p.start()); assertEquals(State.TAKEN, p.state(1080)); }
@Test public void reloadKeepsSelectionWhenOtherSlotsChange() { p.load(D, 1020, 1200, set(), NOW); p.toggle(1050); p.toggle(1080); assertFalse(p.load(D, 1020, 1200, set(1170), NOW)); assertEquals(1050, p.start()); }
@Test public void changingDateClearsSelectionSilently() { p.load(D, 1020, 1200, set(), NOW); p.toggle(1050); assertFalse(p.load(D.plusDays(1), 1020, 1200, set(), NOW)); assertEquals(-1, p.start()); }
@Test public void lastSlotEndsAtMidnight() { p.load(D.plusDays(1), 1320, 1440, set(), NOW); p.toggle(1380); p.toggle(1410); assertEquals(1440, p.end()); }
// BookingTabsTest — NOW = D 17:10
@Test public void splitsUpcomingAndPast() {
    Booking soon = booking(D, 1200, 1260, "BOOKED"), later = booking(D.plusDays(2), 600, 660, "BOOKED"), noShow = booking(D, 900, 960, "BOOKED"),
            done = booking(D.minusDays(1), 600, 660, "CHECKED_IN"), cancelled = booking(D.plusDays(1), 600, 660, "CANCELLED");
    BookingTabs t = BookingTabs.split(Arrays.asList(later, done, noShow, cancelled, soon), NOW);
    assertEquals(Arrays.asList(soon, later), t.upcoming); assertEquals(Arrays.asList(cancelled, noShow, done), t.past);
    assertEquals(Booking.Display.NO_SHOW, noShow.display(NOW)); assertEquals(Booking.Display.UPCOMING, soon.display(NOW)); }
// SeedBookingsTest — courts = SeedCourts.all("o") (id gán "c0".."c7")
@Test public void planCoversThirteenPastDaysInsideOpeningHours() { List<SeedBookings.Item> p = SeedBookings.plan(courts, D); assertEquals(26, p.size()); for (SeedBookings.Item it : p) { assertTrue(it.date.isBefore(D) && !it.date.isBefore(D.minusDays(13))); assertTrue(it.start >= it.court.openMinute && it.end <= it.court.closeMinute); assertTrue(it.end - it.start >= 60 && it.start % 30 == 0); } }
@Test public void planHasNoOverlapOnSameCourtAndDay() { /* mọi cặp cùng court.id và date: !TimeUtils.isOverlap */ }
@Test public void outcomesMostlyCheckedIn() { Map<Outcome, Long> n = countByOutcome(SeedBookings.plan(courts, D)); assertTrue(n.get(Outcome.CHECKED_IN) > n.get(Outcome.NO_SHOW)); assertTrue(n.get(Outcome.CANCELLED) >= 1); assertTrue(n.get(Outcome.NO_SHOW) >= 1); }
@Test public void bookingIdIsStable() { SeedBookings.Item it = SeedBookings.plan(courts, D).get(0); assertEquals(SeedBookings.bookingId("u1", it), SeedBookings.bookingId("u1", it)); assertTrue(SeedBookings.plan(Collections.emptyList(), D).isEmpty()); }
// CourtFormTest (thêm)
@Test public void addressAndUrlLengthLimited() { assertEquals(Integer.valueOf(R.string.err_address_too_long), CourtForm.validate("A", Sport.TENNIS, repeat("x", 201), "1", 360, 1320, "").get(Field.ADDRESS)); assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 360, 1320, "https://" + repeat("a", 1000)).containsKey(Field.IMAGE_URL)); }
// AuthErrorsTest (thêm)
@Test public void bookingErrorsFoundThroughCauses() { assertEquals(R.string.err_slot_taken, AuthErrors.messageFor(new RuntimeException(new SlotTakenException()))); assertEquals(R.string.err_court_unavailable, AuthErrors.messageFor(new CourtUnavailableException())); assertEquals(R.string.err_cannot_cancel, AuthErrors.messageFor(new BookingNotCancellableException())); }
```

- [ ] **Step 2: Chạy, phải FAIL** – `gradlew.bat testDebugUnitTest`. Expected: lỗi biên dịch `cannot find symbol`.
- [ ] **Step 3: Viết code** theo Interfaces. Lấy lại `SlotPlanner`, `TimeRules`, `BookingTabs`, `DateText` từ tag `ban-offline-sqlite`, đổi giờ → phút và bỏ trạng thái MINE (Kế hoạch chỉ có 4 màu).
- [ ] **Step 4: Chạy, phải PASS** – `gradlew.bat testDebugUnitTest lintDebug`. Expected: toàn bộ pass, lint 0 lỗi.
- [ ] **Step 5: Commit** – `feat: logic thuần đặt sân (quy tắc giờ, chọn ô liền nhau, chia tab, lịch sử mẫu, isOverlap)`

---

### Task 2: Lớp dữ liệu đặt sân và luật `bookings`, `slots`

**Files:**
- Create: `data/repository/BookingRepository.java`
- Modify: `util/ServiceLocator.java` (`bookings()`), `data/repository/CourtRepository.java` (`getActive`), `firestore.rules`

**Interfaces:**
- Consumes: `Booking`, `Slot`, `Court`, `BookingRules`, `DateText`, `SeedBookings`, 3 exception của Task 1, `TimeoutCallback`, `ResultCallback`.
- Produces:
  - `CourtRepository.getActive(ResultCallback<List<Court>> cb)`: đọc một lần `active == true`.
  - `BookingRepository.newBookingId() → String`.
  - `ListenerRegistration listenTakenSlots(String courtId, String date, ResultCallback<Set<Integer>> cb)`: tập `minute` của các ô đã giữ.
  - `void book(String bookingId, Booking draft, ResultCallback<Boolean> cb)`: `runTransaction`, theo thứ tự (mọi lệnh đọc trước mọi lệnh ghi):
    1. đọc `courts/{draft.courtId}`: không tồn tại, `active == false`, hoặc `[start, end)` không nằm trong giờ mở cửa → `CourtUnavailableException`;
    2. đọc `bookings/{bookingId}`: đã tồn tại và `userId` là mình → kết thúc, trả `false` (lần thử lại sau khi hết giờ chờ, hoặc lượt mẫu đã có);
    3. đọc mọi ô `BookingRules.slotMinutes(start, end)`: có ô nào tồn tại → `SlotTakenException`;
    4. ghi booking (`courtName`, `ownerId` lấy từ sân vừa đọc; `totalPrice = BookingRules.totalPrice(court.pricePerHour, end − start)`; `status = BOOKED`; `checkedInAt = null`) rồi ghi từng ô; trả `true`.
    Không kiểm tra "đã qua giờ" ở đây (ViewModel kiểm tra; lịch sử mẫu cần ngày cũ). Bọc `TimeoutCallback`.
  - `void cancel(String bookingId, ResultCallback<Void> cb)`: transaction đọc booking; `status != BOOKED` → `BookingNotCancellableException`; đổi `status = CANCELLED` và xóa mọi ô của lượt. Bọc `TimeoutCallback`.
  - `void markCheckedIn(String bookingId, ResultCallback<Void> cb)`: `update(status = CHECKED_IN, checkedInAt = serverTimestamp())` (lịch sử mẫu dùng; giai đoạn 4 dùng lại).
  - `ListenerRegistration listenMine(String userId, ResultCallback<List<Booking>> cb)`.
  - `void seedHistory(List<Court> courts, String userId, String userName, LocalDate today, ResultCallback<Integer> cb)`: chạy lần lượt (không song song) các `SeedBookings.plan`: `book(SeedBookings.bookingId(...))`; nếu `true` thì CHECKED_IN → `markCheckedIn`, CANCELLED → `cancel`, NO_SHOW → giữ BOOKED; `SlotTakenException` → bỏ qua lượt đó; lỗi khác → dừng và báo lỗi. Trả số lượt mới tạo.

- [ ] **Step 1: Sửa `firestore.rules`** – thêm vào `validCourt`: `d.openMinute % 30 == 0 && d.closeMinute % 30 == 0 && d.address.size() <= 200 && d.imageUrl.size() <= 1000`; thay dòng "bookings, slots chưa có luật" bằng:

```
    function courtDoc(id) { return get(/databases/$(database)/documents/courts/$(id)).data; }
    function bookingAfter(id) { return getAfter(/databases/$(database)/documents/bookings/$(id)).data; }
    function slotPath(courtId, date, minute) {
      return /databases/$(database)/documents/slots/$(courtId + '_' + date + '_' + string(minute));
    }
    // Lượt đặt hợp lệ: đúng các trường Kế hoạch, ô 30 phút, tối thiểu 60 phút, trong ngày.
    function validBooking(d) {
      return d.keys().hasOnly(['courtId', 'courtName', 'ownerId', 'userId', 'userName', 'date', 'startMinute',
                               'endMinute', 'totalPrice', 'status', 'createdAt', 'checkedInAt'])
        && d.courtId is string && d.courtName is string && d.userName is string
        && d.date is string && d.date.matches('^[0-9]{4}-[0-9]{2}-[0-9]{2}$')
        && d.startMinute is int && d.endMinute is int && d.startMinute % 30 == 0 && d.endMinute % 30 == 0
        && d.startMinute >= 0 && d.endMinute <= 1440 && d.endMinute - d.startMinute >= 60
        && d.totalPrice is int && d.totalPrice >= 0;
    }
    match /bookings/{bookingId} {
      // resource == null: transaction đặt sân đọc thử id chưa tồn tại để biết lượt đã ghi chưa.
      allow read: if signedIn() && (resource == null || resource.data.userId == request.auth.uid
                                    || resource.data.ownerId == request.auth.uid);
      // Tạo: đứng tên mình, BOOKED, đúng chủ của sân đang hoạt động, và ô đầu, ô cuối đã được giữ
      // cho chính lượt này trong cùng transaction (chặn lượt đặt không giữ ô).
      allow create: if signedIn() && validBooking(request.resource.data)
        && request.resource.data.userId == request.auth.uid
        && request.resource.data.status == 'BOOKED' && request.resource.data.checkedInAt == null
        && request.resource.data.createdAt == request.time
        && courtDoc(request.resource.data.courtId).active == true
        && courtDoc(request.resource.data.courtId).ownerId == request.resource.data.ownerId
        && getAfter(slotPath(request.resource.data.courtId, request.resource.data.date,
                             request.resource.data.startMinute)).data.bookingId == bookingId
        && getAfter(slotPath(request.resource.data.courtId, request.resource.data.date,
                             request.resource.data.endMinute - 30)).data.bookingId == bookingId;
      // Sửa: chỉ người đặt, chỉ từ BOOKED sang CANCELLED hoặc CHECKED_IN (kèm giờ check-in).
      allow update: if signedIn() && resource.data.userId == request.auth.uid && resource.data.status == 'BOOKED'
        && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['status', 'checkedInAt'])
        && ((request.resource.data.status == 'CANCELLED' && request.resource.data.checkedInAt == null)
            || (request.resource.data.status == 'CHECKED_IN' && request.resource.data.checkedInAt == request.time));
      allow delete: if false;
    }
    // Ô 30 phút: "khóa" để không ai đặt trùng. Chỉ tạo khi chưa tồn tại (ghi đè = update, bị chặn),
    // id phải khớp nội dung, và trỏ tới lượt BOOKED của chính người tạo bao trùm ô này.
    match /slots/{slotId} {
      allow read: if signedIn();
      allow create: if signedIn()
        && request.resource.data.keys().hasOnly(['courtId', 'date', 'minute', 'bookingId'])
        && request.resource.data.minute is int
        && slotId == request.resource.data.courtId + '_' + request.resource.data.date + '_'
                     + string(request.resource.data.minute)
        && bookingAfter(request.resource.data.bookingId).userId == request.auth.uid
        && bookingAfter(request.resource.data.bookingId).status == 'BOOKED'
        && bookingAfter(request.resource.data.bookingId).courtId == request.resource.data.courtId
        && bookingAfter(request.resource.data.bookingId).date == request.resource.data.date
        && request.resource.data.minute >= bookingAfter(request.resource.data.bookingId).startMinute
        && request.resource.data.minute < bookingAfter(request.resource.data.bookingId).endMinute;
      allow delete: if signedIn()
        && get(/databases/$(database)/documents/bookings/$(resource.data.bookingId)).data.userId == request.auth.uid;
      allow update: if false;
    }
```

- [ ] **Step 2: DỪNG – nhờ Chính đăng lại luật** (Console → Firestore Database → Rules → dán toàn bộ `firestore.rules` → Publish). Viết code tiếp trong lúc chờ; kiểm tra bằng REST rằng luật đã có hiệu lực trước khi chạy máy ảo.
- [ ] **Step 3: Viết `BookingRepository`, `CourtRepository.getActive`, `ServiceLocator.bookings()`.** Chú thích tiếng Việt ở `book`: vì sao client không query được trong transaction nên khóa theo ô (Kế hoạch 7.2), vì sao mọi lệnh đọc phải đứng trước lệnh ghi, vì sao Firestore tự chạy lại hàm khi có xung đột, vì sao id lượt đặt tạo trước.
- [ ] **Step 4: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 5: Commit** – `feat: repository đặt sân (transaction giữ ô, hủy, lịch sử mẫu) và luật bookings, slots`

Rủi ro cần đo ở Task 5: luật dùng `get`/`getAfter` có giới hạn số lần gọi mỗi request. Phải thử một lượt dài (8 tiếng = 16 ô). Nếu bị từ chối thì ghi Ruling và đặt giới hạn độ dài lượt ở app và luật, kèm chuỗi lỗi.

---

### Task 3: Người chơi – lưới giờ realtime ở chi tiết sân và màn xác nhận đặt sân

**Files:**
- Create: `ui/player/DayStripAdapter.java`, `ui/player/SlotAdapter.java`, `ui/player/BookingConfirmFragment.java`, `ui/player/BookingConfirmViewModel.java`, `ui/player/DurationText.java`, layout `item_day.xml`, `item_slot.xml`, `fragment_booking_confirm.xml`, drawable nền ô theo trạng thái
- Modify: `ui/player/CourtDetailFragment.java`, `ui/player/CourtDetailViewModel.java`, `fragment_court_detail.xml` (thay ghi chú "giai đoạn 3"), `res/navigation/player_nav_graph.xml` (`courtDetailFragment` → action `toBookingConfirm` → `bookingConfirmFragment`, argument `courtId: string, date: string, startMinute: integer, endMinute: integer`), cả hai `strings.xml`, `colors.xml` + `values-night/colors.xml` nếu cần màu ô

**Interfaces:**
- Consumes: `BookingRules`, `DateText`, `SlotPlanner`, `BookingRepository.listenTakenSlots/newBookingId/book`, `UserRepository.get`, `CourtRepository.listen`, `PendingId` (chuyển từ `ui/owner` sang `ui/common`, đổi thành `public`), `SafeNav`, `LoadingButton`, `AuthErrors`.
- Produces: `CourtDetailFragment.KEY_BOOKED = "booked"` (khóa `SavedStateHandle`, màn xác nhận đặt vào back stack entry trước khi `navigateUp` để chi tiết sân hiện Snackbar "Đã đặt sân" + nút "Xem lịch").

**Hành vi:**
- **Chi tiết sân:** thanh 7 ngày ngang (thứ ngắn hoặc "Hôm nay", ngày "18/12"; chọn ngày giữ trong ViewModel qua xoay màn hình). Lưới ô 30 phút (`GridLayoutManager` 4 cột, chữ "18:00") tô theo `SlotPlanner.State`, kèm chú thích 4 màu. ViewModel nghe sân (đã có) và `listenTakenSlots(courtId, iso(ngày))`: đổi ngày thì gỡ listener cũ, nghe ngày mới. Mỗi lần sân, ô hoặc ngày đổi thì gọi `planner.load(..., LocalDateTime.now())`; `load` trả `true` → Snackbar "Khung giờ bạn chọn vừa có người đặt". `Pick.NOT_CONTIGUOUS` → Snackbar "Chỉ chọn được các ô liền nhau". Thanh dưới cùng (ẩn khi chưa chọn): "18:00 – 19:30 · 1 giờ 30 phút", tổng tiền, nút **Tiếp tục** (tắt và có dòng gợi ý "Chọn ít nhất 1 tiếng (2 ô liền nhau)" khi `!canContinue()`). `onResume` gọi lại `load` để ô vừa qua giờ chuyển xám.
- **Màn xác nhận** (Kế hoạch màn 5): bìa nhỏ, tên sân, môn, địa chỉ, ngày đầy đủ ("Thứ Sáu, 18/12/2026"), giờ, thời lượng, giá/giờ, **tổng tiền**, ghi chú "Thanh toán tại sân khi đến chơi". Nút **Xác nhận đặt sân** (`LoadingButton`) → ViewModel: kiểm tra lại `BookingRules.isBookable(…, now)` (quá giờ → lỗi `err_slot_past` "Khung giờ này đã qua"), lấy tên từ hồ sơ, gọi `book(pendingId.get(repo::newBookingId), draft)`. Thành công → đặt `KEY_BOOKED` rồi `navigateUp`. `SlotTakenException` → hộp thoại "Khung giờ vừa có người đặt" + OK quay lại chi tiết. Hết giờ chờ → Snackbar "Không có kết nối mạng", bấm lại dùng **cùng id**.
- Nút "Xem lịch" trong Snackbar chọn tab Lịch của tôi qua `BottomNavigationView.setSelectedItemId(R.id.myBookingsFragment)`.

Chuỗi chính (vi / en): `day_today` Hôm nay/Today; `slots_title` Chọn giờ/Pick a time; `slot_legend_free` Trống/Free; `slot_legend_taken` Đã đặt/Booked; `slot_legend_past` Đã qua/Past; `slot_legend_selected` Đang chọn/Selected; `slot_min_hint` Chọn ít nhất 1 tiếng (2 ô liền nhau)/Pick at least 1 hour (2 adjacent slots); `slot_not_contiguous` Chỉ chọn được các ô liền nhau/You can only pick adjacent slots; `slot_selection_lost` Khung giờ bạn chọn vừa có người đặt/Someone just booked the time you picked; `slot_none_today` Hôm nay sân đã hết giờ mở cửa/This court is closed for the rest of today; `action_continue` Tiếp tục/Continue; `duration_hours` %1$d giờ/%1$d h; `duration_hours_minutes` %1$d giờ %2$d phút/%1$d h %2$d min; `duration_minutes` %1$d phút/%1$d min; `confirm_title` Xác nhận đặt sân/Confirm booking; `confirm_date` Ngày/Date; `confirm_time` Giờ chơi/Time; `confirm_duration` Thời lượng/Duration; `confirm_price` Giá thuê/Rate; `confirm_total` Tổng tiền/Total; `confirm_pay_note` Thanh toán tại sân khi đến chơi./Pay at the court when you arrive.; `confirm_button` Xác nhận đặt sân/Confirm booking; `err_slot_past` Khung giờ này đã qua/This time has already passed; `booked_done` Đã đặt sân/Booking confirmed; `action_view_bookings` Xem lịch/View. Xóa `court_booking_coming`.

- [ ] **Step 1: Viết test thất bại** cho phần thuần còn lại – `DurationTextTest`: `DurationText.parts(90)` → `{1, 30}`, `parts(120)` → `{2, 0}`, `parts(30)` → `{0, 30}` (UI chọn chuỗi theo phần khác 0).
- [ ] **Step 2: Chạy, phải FAIL**, rồi viết `DurationText`, chạy lại phải PASS – `gradlew.bat testDebugUnitTest`.
- [ ] **Step 3: Viết giao diện và ViewModel** theo Hành vi; chuyển `PendingId` sang `ui/common` (cập nhật `CourtEditViewModel`, di chuyển `PendingIdTest`).
- [ ] **Step 4: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 5: Commit** – `feat: lưới khung giờ realtime theo ngày và màn xác nhận đặt sân bằng transaction`

---

### Task 4: Người chơi – Lịch của tôi, hủy lượt, nút "Tạo lịch sử đặt mẫu"

**Files:**
- Create: `ui/player/MyBookingsFragment.java`, `ui/player/MyBookingsViewModel.java`, `ui/player/BookingAdapter.java`, layout `fragment_my_bookings.xml`, `item_booking.xml`
- Modify: `res/navigation/player_nav_graph.xml` (`myBookingsFragment` → `MyBookingsFragment`), `ui/settings/AccountViewModel.java` + `AccountFragment.java` + `fragment_account.xml` (nút `seedBookingsButton`, chỉ `BuildConfig.DEBUG` và `PlayerActivity`), cả hai `strings.xml`

**Interfaces:**
- Consumes: `BookingRepository.listenMine/cancel/seedHistory`, `CourtRepository.getActive`, `BookingTabs.split`, `BookingRules.canCancel`, `Booking.display`, `DateText`, `DurationText`, `MoneyFormat`, `EmptyStateView`.

**Hành vi:**
- **Lịch của tôi:** tiêu đề, hai tab **Sắp tới / Đã qua** (`Widget.SportHub.SegmentTabs`; tab đang chọn giữ trong ViewModel). Mỗi thẻ: tên sân, ngày ("Hôm nay", "Ngày mai", "Hôm qua" hoặc "T6, 18/12"), giờ "18:00 – 19:30", tổng tiền, nhãn trạng thái (`Widget.SportHub.StatusPill`): Đã đặt (`sh_wait_*`), Đã check-in (`sh_ok_*`), Đã hủy (`sh_bad_*`), Không đến (xám). Thẻ sắp tới: nút **Hủy** nếu `canCancel(b, now)`, không thì dòng "Chỉ hủy được trước giờ chơi hơn 1 tiếng". Danh sách realtime (`listenMine`, gỡ trong `onCleared`). Có loading, lỗi + Thử lại, rỗng theo tab: Sắp tới "Bạn chưa có lượt đặt nào sắp tới" + nút **Tìm sân** (chọn tab Trang chủ); Đã qua "Chưa có lượt đặt nào đã qua".
- **Hủy:** hộp thoại xác nhận → `cancel(id)` (ViewModel chặn bấm hai lần khi đang hủy; kiểm tra lại `canCancel` với giờ hiện tại trước khi gửi) → Snackbar "Đã hủy lượt đặt" hoặc lỗi (`err_cannot_cancel`, hết giờ chờ).
- **Tạo lịch sử đặt mẫu** (debug, Tài khoản của người chơi): `getActive` → rỗng thì Snackbar "Chưa có sân nào. Đăng nhập chủ sân và tạo dữ liệu mẫu trước."; không thì `seedHistory(courts, uid, fullName, today)` → plural "Đã tạo %d lượt đặt mẫu" hoặc "Đã có đủ lịch sử đặt mẫu". Nút tắt khi đang chạy.

Chuỗi chính (vi / en): `bookings_tab_upcoming` Sắp tới/Upcoming; `bookings_tab_past` Đã qua/Past; `status_booked` Đã đặt/Booked; `status_checked_in` Đã check-in/Checked in; `status_cancelled` Đã hủy/Cancelled; `status_no_show` Không đến/No-show; `day_tomorrow` Ngày mai/Tomorrow; `day_yesterday` Hôm qua/Yesterday; `booking_cancel` Hủy/Cancel booking; `booking_cancel_confirm` Hủy lượt đặt này? Khung giờ sẽ trống cho người khác đặt./Cancel this booking? The time will be freed for others.; `booking_cancelled` Đã hủy lượt đặt/Booking cancelled; `booking_cancel_too_late` Chỉ hủy được trước giờ chơi hơn 1 tiếng/You can only cancel more than 1 hour before; `bookings_empty_upcoming_title` Chưa có lượt đặt sắp tới/No upcoming bookings; `bookings_empty_upcoming_body` Tìm một sân và đặt giờ chơi nhé./Find a court and book a time.; `bookings_find_court` Tìm sân/Find a court; `bookings_empty_past_title` Chưa có lượt đặt đã qua/No past bookings; `bookings_empty_past_body` Các lượt đã chơi, đã hủy sẽ hiện ở đây./Played and cancelled bookings show up here.; `seed_bookings` Tạo lịch sử đặt mẫu/Create sample booking history; plurals `seed_bookings_created` Đã tạo %d lượt đặt mẫu/Created %d sample bookings; `seed_bookings_none` Đã có đủ lịch sử đặt mẫu/Sample booking history already exists; `seed_bookings_no_courts` Chưa có sân nào. Đăng nhập chủ sân và tạo dữ liệu mẫu trước./No courts yet. Sign in as the owner and create sample data first.

- [ ] **Step 1: Viết code** theo Hành vi.
- [ ] **Step 2: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 3: Commit** – `feat: lịch của tôi (sắp tới/đã qua, hủy lượt realtime) và nút tạo lịch sử đặt mẫu`

---

### Task 5: Kiểm tra hai máy ảo, tài liệu, giao giai đoạn 3

**Files:** Modify `README.md` (giai đoạn 3/6; mục Dữ liệu mẫu thêm "Tạo lịch sử đặt mẫu" ở Tài khoản người chơi; mục luật nhắc đăng lại luật; tóm tắt cách chống đặt trùng).

- [ ] **Step 1: Kiểm tra máy ảo** (sau khi Chính đã đăng luật; chụp màn hình mỗi bước). Máy A = `player@sporthub.test`; máy B = tài khoản người chơi thứ hai `player2@sporthub.test` (đăng ký bằng app trên máy B, mật khẩu `123456`):
  1. A: Tài khoản → "Tạo lịch sử đặt mẫu" → báo số lượt; bấm lại → "Đã có đủ…". Tab Đã qua có đủ Đã check-in / Không đến / Đã hủy, mới nhất trước.
  2. Lưới: hôm nay các ô đã bắt đầu màu xám; ô cuối kết thúc đúng giờ đóng cửa; chọn 1 ô → nút Tiếp tục tắt + gợi ý; chọn ô không liền nhau → báo; thanh ngày đủ 7 ngày; xoay màn hình giữ ngày và ô đang chọn.
  3. A và B cùng mở một sân, cùng ngày mai. A đặt 18:00–19:00 → B thấy hai ô đổi đỏ ngay. Tổng tiền đúng `giá × giờ`.
  4. A và B cùng chọn 20:00–21:00, mở màn xác nhận, bấm **Xác nhận** gần như cùng lúc (gửi `input tap` song song) → đúng một máy thành công, máy kia báo "Khung giờ vừa có người đặt". REST: chỉ có một booking và 2 ô cho khung đó.
  5. B đang chọn 21:00–22:00 thì A đặt mất → B bị bỏ chọn và thấy thông báo. A hủy một lượt ở Lịch của tôi → B thấy ô xanh lại ngay; B đặt lại được.
  6. Lượt đặt dài 8 tiếng (16 ô) đặt được (đo giới hạn `get`/`getAfter` của luật).
  7. Luật bằng REST (token thật). Mong đợi:
     - B đọc booking của A → 403;
     - B hủy booking của A → 403;
     - A tạo booking đứng tên B → 403;
     - A tạo booking với `ownerId` sai → 403;
     - A tạo booking không kèm ô → 403;
     - A tạo ô trỏ tới booking của B → 403;
     - A ghi đè ô đã có → 403;
     - A sửa `totalPrice` → 403;
     - A đổi `CANCELLED` → `BOOKED` → 403;
     - B xóa ô của A → 403;
     - chủ sân đọc booking ở sân mình → 200;
     - đặt sân `active = false` → 403.
     Ghi kết quả vào PR.
  8. Mất mạng: Lịch của tôi vẫn hiện dữ liệu đệm; xác nhận đặt khi mất mạng → báo lỗi trong ≤ 15 giây; có mạng lại bấm lần nữa → chỉ một lượt.
  9. Giao diện tiếng Việt và tiếng Anh, sáng và tối (chi tiết sân có lưới, màn xác nhận, Lịch của tôi).
  Không chạy được hai máy ảo vì thiếu RAM thì máy B thay bằng REST giả lập người chơi thứ hai (commit transaction-like qua `documents:commit`), ghi Ruling.
- [ ] **Step 2: Sửa README, commit** – `docs: README giai đoạn 3 (đặt sân realtime, lịch sử đặt mẫu, luật bookings/slots)`
- [ ] **Step 3: Review toàn nhánh** (executing-plans), sửa Critical/Important.
- [ ] **Step 4: Đẩy nhánh `sporthub/giai-doan-3`, mở PR** "SportHub giai đoạn 3: đặt sân realtime" (file tạo/sửa, cách kiểm tra hai máy ảo, các trường hợp luật đã thử), **merge squash**.
