# SportHub – Giai đoạn 4 (Check-in QR) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Chủ sân xem và chia sẻ mã QR của từng sân, xem "Lịch hôm nay" cập nhật realtime; người chơi quét QR tại sân (camera hoặc ảnh trong thư viện) để check-in lượt đặt, và chủ sân thấy trạng thái đổi ngay.

**Architecture:** MVVM như các giai đoạn trước. Logic thuần có unit test: nội dung QR `SPORTHUB:COURT:{courtId}` (`CourtQr`), cửa sổ check-in (`BookingRules`), chọn lượt để check-in và lý do từ chối (`CheckInResolver`), gom lịch hôm nay theo sân (`TodaySchedule`). Màn quét dùng CameraX `ImageAnalysis` → ML Kit `BarcodeScanner` (chỉ QR); ảnh từ thư viện đi qua Photo Picker → `InputImage.fromFilePath`. Check-in là lệnh `update` `status = CHECKED_IN`, `checkedInAt = serverTimestamp()` mà luật giai đoạn 3 đã cho phép, nên **không đổi `firestore.rules`**.

**Tech Stack:** như giai đoạn 3, thêm CameraX 1.7.0 (`camera-camera2`, `camera-lifecycle`, `camera-view`), ML Kit `barcode-scanning` 17.3.0 (mô hình đóng gói sẵn, chạy offline), ZXing `core` 3.5.4 (chỉ để sinh ảnh QR).

**Spec:** [docs/superpowers/specs/2026-12-16-sporthub-design.md](../specs/2026-12-16-sporthub-design.md) (mục 2 "Phải tránh", 5 "nút quét QR ở trang chủ và ở từng lượt đặt", 6 "Lịch hôm nay của chủ sân", 7 "Check-in", 8 "Giới hạn đã biết", 10 "đọc và tạo nội dung QR", 12 "Animation màn check-in"). Kế hoạch gốc: [docs/SportHub_KeHoach.md](../../SportHub_KeHoach.md) mục 4 (ML Kit, CameraX, ZXing), 5.2.6, 5.3.2–5.3.3, 7.3, 8 giai đoạn 4, 9 (màn 7, 9, 10).

## Global Constraints

- Ràng buộc giai đoạn 0–3 vẫn áp dụng: Java 17, View Binding, mọi chuỗi có bản `values-en`, lint `HardcodedText`/`MissingTranslation`/`NewApi` là lỗi, chú thích tiếng Việt ở chỗ khó (camera, phân tích ảnh, listener), `UiState.error(@StringRes int)`, lệnh ghi bọc `TimeoutCallback` 15 giây, listener gỡ trong `onCleared`, commit không có `Co-Authored-By`, file văn bản LF.
- Nội dung QR đúng Kế hoạch 7.3: **`SPORTHUB:COURT:{courtId}`**.
- Cửa sổ check-in (Kế hoạch 7.3, spec 7): lượt `BOOKED`, `date` = hôm nay, thời điểm hiện tại trong **`[startMinute − 15, endMinute)`**. Hai lượt hợp lệ cùng sân thì check-in **lượt bắt đầu sớm hơn**.
- Lý do từ chối phải rõ (Kế hoạch 7.3): mã không hợp lệ, sai sân, chưa đến giờ (kèm giờ mở check-in), không có lượt đặt, đã check-in rồi.
- ML Kit chỉ bật `FORMAT_QR_CODE`; `ImageAnalysis` dùng `STRATEGY_KEEP_ONLY_LATEST`; đọc được một mã thì dừng phân tích. Có nút **"Chọn ảnh QR từ thư viện"**. Xin quyền `CAMERA` lúc chạy, từ chối thì vẫn dùng được nút thư viện.
- Ảnh QR sinh bằng ZXing, có nút chia sẻ ảnh (FileProvider, ảnh PNG trong cache).
- Lịch hôm nay của chủ sân: `bookings` where `ownerId ==` và `date ==` hôm nay (chỉ `whereEqualTo`), realtime. Chủ sân **chỉ xem**, không hủy hay check-in hộ (spec mục 2).
- Animation check-in thành công: AnimatedVectorDrawable hoặc ViewPropertyAnimator, không thêm Lottie.
- Ngoài phạm vi: thống kê, thông báo nhắc giờ (giai đoạn 5).
- Máy 7,4 GB RAM: `gradlew --stop` trước khi bật máy ảo, tắt máy ảo trước khi build.

## Review Focus

1. **Mã QR lạ** (mã của app khác, chuỗi rác, `SPORTHUB:COURT:` rỗng, id sân không tồn tại) → báo "Mã QR không phải của sân SportHub", không crash, quét tiếp được. Test `CourtQrTest` + `CheckInResolverTest.unknownCourtIsInvalid`.
2. **Hai lượt liền nhau cùng sân** (18:00–19:00 đã check-in, 19:00–20:00, quét lúc 18:50) → báo "Bạn đã check-in rồi", không check-in nhầm lượt sau; quét lúc 19:00 → check-in lượt sau. Test `CheckInResolverTest.rescanDuringCheckedInBookingIsAlready` và `nextBookingAfterFirstEnds`.
3. **Camera đọc liên tục cùng một mã** → chỉ một lần check-in, không hiện kết quả chồng nhau. Kiểm tra máy ảo (Task 4) + ViewModel bỏ qua khi đang xử lý.
4. **Biên cửa sổ**: đúng `start − 15` được, `start − 16` "chưa đến giờ", đúng `end` "không có lượt", lượt hôm qua không tính. Test `BookingRulesTest`.
5. **Mất mạng khi check-in** → đọc lượt từ bộ đệm, lệnh ghi hết giờ chờ báo "Không có kết nối mạng" trong ≤ 15 giây, có mạng thì lệnh ghi đã xếp hàng tự đồng bộ (không check-in hai lần). Kiểm tra máy ảo (Task 4).

---

### Task 1: Logic thuần – nội dung QR, cửa sổ check-in, chọn lượt, lịch hôm nay

**Files:**
- Create: `util/CourtQr.java`, `ui/scan/CheckInResolver.java`, `ui/owner/TodaySchedule.java`
- Modify: `util/BookingRules.java`
- Test: `util/CourtQrTest.java`, `ui/scan/CheckInResolverTest.java`, `ui/owner/TodayScheduleTest.java`, thêm vào `util/BookingRulesTest.java` (dùng `TestBookings`: D = 2026-12-18, NOW = 17:10)

**Interfaces:**
- Produces:
  - `CourtQr.encode(String courtId) → String` ("SPORTHUB:COURT:" + id); `CourtQr.parse(String raw) → String` (courtId, hoặc `null` nếu sai định dạng; cắt khoảng trắng hai đầu; id rỗng hoặc chứa `/` hay khoảng trắng → `null`).
  - `BookingRules.CHECK_IN_EARLY_MINUTES = 15`; `canCheckIn(Booking b, LocalDateTime now) → boolean`; `checkInOpensAt(Booking b) → LocalDateTime` (= `at(date, start) − 15 phút`).
  - `CheckInResolver.resolve(String courtId, boolean courtExists, List<Booking> mine, LocalDateTime now) → CheckInResolver.Result` với `Result.kind` ∈ `enum Kind { INVALID, SUCCESS, ALREADY, TOO_EARLY, WRONG_COURT, NONE }`, `Result.booking` (lượt liên quan hoặc `null`), `Result.opensAt` (chỉ có khi `TOO_EARLY`).
  - `TodaySchedule.build(List<Booking> all, LocalDateTime now) → TodaySchedule` với `List<Section> sections` (`Section { String courtName; List<Booking> bookings }`, sân sắp theo tên đã bỏ dấu, lượt trong sân sắp theo giờ bắt đầu, **bỏ lượt `CANCELLED`**), `int total` (lượt không hủy), `int checkedIn`.

**Thứ tự quyết định của `resolve`** (chỉ xét lượt `date` = hôm nay):
1. `courtId == null` hoặc `!courtExists` → `INVALID`.
2. Lượt `CHECKED_IN` ở sân này mà `now` trong `[start − 15, end)` → `ALREADY` (quét lại không check-in nhầm lượt kế tiếp).
3. Lượt `BOOKED` ở sân này có `canCheckIn` → `SUCCESS`, lượt bắt đầu sớm nhất.
4. Lượt `BOOKED` ở sân này chưa tới cửa sổ → `TOO_EARLY`, lượt sớm nhất, `opensAt`.
5. Lượt `BOOKED` có `canCheckIn` ở sân **khác** → `WRONG_COURT` (kèm lượt đó để hiện tên sân đúng).
6. Còn lại → `NONE`.

- [ ] **Step 1: Viết test thất bại**
  - `CourtQrTest`: `encode("abc")` = `"SPORTHUB:COURT:abc"`; `parse(encode("abc"))` = `"abc"`; `parse("  SPORTHUB:COURT:abc\n")` = `"abc"`; `parse(null)`, `parse("")`, `parse("SPORTHUB:COURT:")`, `parse("DATSAN|COURT|1|x")`, `parse("https://example.com")`, `parse("SPORTHUB:COURT:a b")`, `parse("SPORTHUB:COURT:a/b")` đều `null`.
  - `BookingRulesTest`: lượt D 17:30–18:30, `canCheckIn` lúc 17:15 → true, 17:14 → false, 18:29 → true, 18:30 → false; lượt `CHECKED_IN` → false; lượt ngày D−1 lúc 17:15 ngày D → false; `checkInOpensAt` = D 17:15.
  - `CheckInResolverTest` (sân "c1", "c2"; NOW = D 17:10): `unknownCourtIsInvalid` (`courtExists=false` → INVALID; `courtId=null` → INVALID); `successPicksEarliestValid` (17:00–18:00 và 17:30–18:30 cùng c1, cả hai trong cửa sổ → lượt 17:00); `tooEarlyGivesOpeningTime` (c1 18:00–19:00 → TOO_EARLY, opensAt 17:45); `wrongCourtWhenValidBookingElsewhere` (c2 17:00–18:00, quét c1 → WRONG_COURT, booking là lượt c2); `noneWhenNothingToday` (chỉ có lượt hôm qua ở c1 → NONE); `cancelledIsIgnored` (c1 17:00–18:00 CANCELLED → NONE); `rescanDuringCheckedInBookingIsAlready` (c1 17:00–18:00 CHECKED_IN, c1 18:00–19:00 BOOKED, now 17:50 → ALREADY); `nextBookingAfterFirstEnds` (cùng dữ liệu, now 18:00 → SUCCESS lượt 18:00).
  - `TodayScheduleTest`: ba lượt ở "Sân B", "Ân A" (bỏ dấu đứng trước "Sân B"), một lượt CANCELLED → 2 section, section đầu là "Ân A", lượt trong section theo giờ tăng dần, lượt CANCELLED không có, `total` = 3, `checkedIn` đếm đúng.
- [ ] **Step 2: Chạy, phải FAIL** – `gradlew.bat testDebugUnitTest`. Expected: lỗi biên dịch "cannot find symbol".
- [ ] **Step 3: Viết code** cho các chữ ký ở Interfaces (sắp tên sân bằng `TextNormalizer` có sẵn).
- [ ] **Step 4: Chạy lại, phải PASS** – `gradlew.bat testDebugUnitTest`.
- [ ] **Step 5: Commit** – `feat: logic thuần check-in QR (nội dung QR, cửa sổ check-in, chọn lượt, lịch hôm nay)`

---

### Task 2: Chủ sân – mã QR của sân và Lịch hôm nay realtime

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts` (ZXing `com.google.zxing:core:3.5.4`), `AndroidManifest.xml` (FileProvider `${applicationId}.fileprovider`, `res/xml/file_paths.xml` cho thư mục `cache/qr/`), `res/navigation/owner_nav_graph.xml` (`todayScheduleFragment` → `TodayScheduleFragment`; `myCourtsFragment` → action `toCourtQr` → `courtQrFragment` arg `courtId: string`), `item_owner_court.xml` + `OwnerCourtAdapter` (nút icon QR trên thẻ, `contentDescription` "Mã QR của sân"), `data/repository/BookingRepository.java`, `data/repository/UserRepository.java` nếu cần, cả hai `strings.xml`
- Create: `util/QrImage.java` (`static Bitmap generate(String text, int sizePx)`, ZXing `QRCodeWriter`, mức sửa lỗi M, lề 2 ô), `ui/owner/CourtQrFragment.java` + `CourtQrViewModel.java` + `fragment_court_qr.xml`, `ui/owner/TodayScheduleFragment.java` + `TodayScheduleViewModel.java` + `TodayScheduleAdapter.java` + `fragment_today_schedule.xml` + `item_schedule_header.xml` + `item_schedule_booking.xml`

**Interfaces:**
- Consumes: `CourtQr.encode`, `TodaySchedule.build`, `CourtRepository.get`, `UserRepository.get`, `Booking.display`, `SafeNav`, `EmptyStateView`.
- Produces: `BookingRepository.listenOwnerDay(String ownerId, String date, ResultCallback<List<Booking>> cb) → ListenerRegistration`.

**Hành vi:**
- **Mã QR của sân** (Kế hoạch màn 9): tên sân, môn · địa chỉ, ảnh QR lớn (vuông, nền trắng kể cả chế độ tối), dòng hướng dẫn "In mã này và dán tại sân. Người chơi quét để check-in.", dòng nhỏ nội dung mã (`SPORTHUB:COURT:…`), nút **Chia sẻ** (ghi PNG vào `cache/qr/{courtId}.png`, `Intent.ACTION_SEND` `image/png` qua FileProvider, `FLAG_GRANT_READ_URI_PERMISSION`, chooser). Sân không còn → trạng thái "Sân không còn nhận đặt". ViewModel sinh ảnh QR một lần và giữ Bitmap, xoay màn hình không sinh lại.
- **Lịch hôm nay** (Kế hoạch màn 10, tab thứ hai của chủ sân): tiêu đề "Lịch hôm nay" + ngày đầy đủ ("Thứ Sáu, 18/12/2026"); hai số tóm tắt "Lượt đặt" (`total`) và "Đã check-in" (`checkedIn`); danh sách theo sân (header tên sân), mỗi lượt: giờ "18:00 – 19:30", tên người đặt, số điện thoại (đọc `users/{userId}` một lần mỗi người, ViewModel nhớ lại; chưa có thì ẩn dòng), tổng tiền, nhãn trạng thái như Lịch của tôi (Đã đặt / Đã check-in / Không đến). Realtime: người chơi check-in thì nhãn đổi ngay. Loading, lỗi + Thử lại, rỗng "Hôm nay chưa có lượt đặt nào". `onResume` tính lại theo giờ hiện tại; qua ngày mới thì nghe lại ngày mới.

Chuỗi chính (vi / en): `court_qr_title` Mã QR của sân/Court QR code; `court_qr_hint` In mã này và dán tại sân. Người chơi quét để check-in./Print this code and put it up at the court. Players scan it to check in.; `court_qr_share` Chia sẻ/Share; `court_qr_share_title` Chia sẻ mã QR/Share QR code; `cd_court_qr` Mã QR của sân/Court QR code; `today_title` Lịch hôm nay/Today's schedule; `today_total` Lượt đặt/Bookings; `today_checked_in` Đã check-in/Checked in; `today_empty_title` Hôm nay chưa có lượt đặt nào/No bookings today; `today_empty_body` Lượt đặt của người chơi sẽ hiện ở đây ngay khi có./Players' bookings will show up here as soon as they're made.; `err_share_failed` Không chia sẻ được ảnh/Couldn't share the image.

- [ ] **Step 1: Thêm thư viện, viết code** theo Hành vi.
- [ ] **Step 2: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 3: Commit** – `feat: chủ sân xem và chia sẻ mã QR của sân, lịch hôm nay realtime`

---

### Task 3: Người chơi – màn quét QR (CameraX + ML Kit, ảnh thư viện) và check-in

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts` (CameraX 1.7.0: `camera-camera2`, `camera-lifecycle`, `camera-view`; `com.google.mlkit:barcode-scanning:17.3.0`), `AndroidManifest.xml` (`<uses-permission android:name="android.permission.CAMERA"/>`, `<uses-feature android:name="android.hardware.camera" android:required="false"/>`), `res/navigation/player_nav_graph.xml` (`scanFragment`; action `toScan` từ `playerHomeFragment` và `myBookingsFragment`), `fragment_home.xml` + `HomeFragment` (nút tròn quét QR cạnh lời chào), `item_booking.xml` + `BookingAdapter` + `MyBookingsFragment` (nút **Check-in** trên thẻ Sắp tới khi lượt là hôm nay và chưa kết thúc), `BookingRepository` (`getMine`), cả hai `strings.xml`
- Create: `ui/scan/ScanFragment.java`, `ui/scan/ScanViewModel.java`, `ui/scan/ScanOverlayView.java` (lấy lại từ tag `ban-offline-sqlite`, đổi package và màu `sh_scan_line`), `fragment_scan.xml`, drawable `avd_check_success.xml` (vòng tròn + dấu tích vẽ dần)

**Interfaces:**
- Consumes: `CourtQr.parse`, `CheckInResolver.resolve`, `CourtRepository.get`, `BookingRepository.markCheckedIn`, `SafeNav`, `LoadingButton`, `AuthErrors`.
- Produces: `BookingRepository.getMine(String userId, ResultCallback<List<Booking>> cb)` (một lần, `whereEqualTo("userId")`; mất mạng thì Firestore trả bộ đệm).

**Hành vi:**
- **Quyền camera:** chưa có thì xin bằng `ActivityResultContracts.RequestPermission`. Từ chối → vùng camera hiện chữ "Cần quyền camera để quét mã" + nút **Cấp quyền** (bị từ chối hẳn thì mở Cài đặt ứng dụng); nút thư viện vẫn dùng được.
- **Camera:** `PreviewView` toàn màn hình + `ScanOverlayView` (khung vuông, vạch quét). `ImageAnalysis` `STRATEGY_KEEP_ONLY_LATEST`, executor riêng một luồng, `InputImage.fromMediaImage(..., rotationDegrees)`, `BarcodeScanning.getClient(BarcodeScannerOptions FORMAT_QR_CODE)`, luôn `imageProxy.close()` trong `addOnCompleteListener`. Đọc được chuỗi đầu tiên → dừng phân tích (cờ trong Fragment + `clearAnalyzer`), đưa cho ViewModel. Scanner `close()` và executor `shutdown()` ở `onDestroyView`.
- **Ảnh thư viện:** nút "Chọn ảnh QR từ thư viện" → `ActivityResultContracts.PickVisualMedia` (ImageOnly) → `InputImage.fromFilePath` → cùng scanner. Ảnh không có mã → Snackbar "Không tìm thấy mã QR trong ảnh".
- **ScanViewModel.onCode(String raw):** bỏ qua nếu đang xử lý hoặc đang hiện kết quả. `CourtQr.parse` → null thì INVALID ngay; có id thì `CourtRepository.get(id)` (sân không tồn tại → INVALID) và `getMine(uid)` → `CheckInResolver.resolve(..., LocalDateTime.now())`. `SUCCESS` → `markCheckedIn(booking.id)`; thành công mới hiện kết quả thành công; lỗi → kết quả lỗi theo `AuthErrors.messageFor` (hết giờ chờ "Không có kết nối mạng"). Kết quả giữ trong LiveData qua xoay màn hình; `rescan()` xóa kết quả và bật lại phân tích.
- **Kết quả** (thẻ ở nửa dưới màn hình, camera dừng phía sau):
  - SUCCESS: dấu tích animation (AVD `start()`, thẻ trượt lên + mờ dần vào bằng ViewPropertyAnimator), "Check-in thành công", tên sân, giờ "18:00 – 19:30", nút **Xong** (về màn trước).
  - INVALID "Mã QR không phải của sân SportHub"; WRONG_COURT "Bạn đang ở sai sân. Lượt đặt của bạn ở %1$s"; TOO_EARLY "Chưa đến giờ check-in. Bạn check-in được từ %1$s"; ALREADY "Bạn đã check-in lượt này rồi"; NONE "Bạn không có lượt đặt nào ở sân này lúc này". Mỗi loại có nút **Quét lại**.
- **Lối vào:** nút quét ở Trang chủ; nút Check-in trên thẻ lượt hôm nay ở Lịch của tôi (cùng một màn quét, không cần tham số: lượt được chọn theo mã QR).

Chuỗi chính (vi / en): `scan_title` Quét mã QR tại sân/Scan the court's QR code; `scan_hint` Đưa mã QR dán tại sân vào khung/Fit the QR code at the court inside the frame; `scan_pick_image` Chọn ảnh QR từ thư viện/Pick a QR image from gallery; `scan_no_permission` Cần quyền camera để quét mã/Camera permission is needed to scan; `scan_grant` Cấp quyền/Allow; `scan_no_code_in_image` Không tìm thấy mã QR trong ảnh/No QR code found in the image; `scan_checking` Đang kiểm tra…/Checking…; `checkin_success` Check-in thành công/Checked in!; `checkin_invalid` …; `checkin_wrong_court` …; `checkin_too_early` …; `checkin_already` …; `checkin_none` … (như trên; bản en: "This isn't a SportHub court code", "You're at the wrong court. Your booking is at %1$s", "Too early to check in. You can check in from %1$s", "You've already checked in for this booking", "You have no booking at this court right now"); `action_rescan` Quét lại/Scan again; `action_done` Xong/Done; `booking_check_in` Check-in/Check in; `cd_scan` Quét mã QR/Scan QR code.

- [ ] **Step 1: Thêm thư viện, viết code** theo Hành vi.
- [ ] **Step 2: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 3: Commit** – `feat: quét QR check-in bằng CameraX + ML Kit, chọn ảnh từ thư viện`

---

### Task 4: Kiểm tra máy ảo, tài liệu, giao giai đoạn 4

**Files:** Modify `README.md` (giai đoạn 4/6; mục "Thử check-in trên máy ảo": lưu ảnh QR từ màn chủ sân hoặc `adb push` ảnh QR vào `/sdcard/Pictures` rồi dùng nút thư viện; Công nghệ: CameraX, ML Kit, ZXing).

- [ ] **Step 1: Kiểm tra máy ảo** (chụp màn hình mỗi bước). Máy A = người chơi; chủ sân trên máy B, hoặc nếu thiếu RAM thì xem bằng tài khoản chủ sân trên cùng máy / REST, ghi Ruling:
  1. Chủ sân: thẻ sân có nút QR → màn QR hiện mã, nội dung `SPORTHUB:COURT:{id}`; Chia sẻ mở bảng chia sẻ (chọn Lưu/Drive hoặc kiểm tra file cache).
  2. Tạo ảnh QR (từ màn chủ sân, hoặc sinh bằng ZXing qua unit test/REST) và `adb push` vào thư viện máy ảo.
  3. Người chơi đặt một lượt bắt đầu trong ≤ 15 phút tới (hoặc đang diễn ra) ở sân đó → Lịch của tôi có nút Check-in → màn quét → chọn ảnh → "Check-in thành công" có animation; ở Lịch của tôi lượt đó chuyển sang tab Đã qua với nhãn "Đã check-in" (theo `BookingTabs`).
  4. Quét lại cùng ảnh → "Bạn đã check-in lượt này rồi".
  5. Ảnh QR sân khác → "sai sân"; ảnh QR rác (mã của web) → "không phải của sân SportHub"; lượt còn xa → "Chưa đến giờ… từ HH:mm".
  6. Chủ sân mở Lịch hôm nay trước khi người chơi check-in → nhãn đổi "Đã check-in" ngay, số "Đã check-in" tăng.
  7. Từ chối quyền camera → thông báo + nút Cấp quyền; nút thư viện vẫn chạy. Cấp quyền → camera preview hiện (máy ảo dùng virtual scene).
  8. Mất mạng khi check-in → báo lỗi ≤ 15 giây, không crash; có mạng lại thì trạng thái đồng bộ đúng một lần.
  9. Giao diện vi/en, sáng/tối: màn QR, Lịch hôm nay, màn quét + kết quả.
- [ ] **Step 2: Sửa README, commit** – `docs: README giai đoạn 4 (check-in QR, lịch hôm nay của chủ sân)`
- [ ] **Step 3: Review toàn nhánh** (executing-plans), sửa Critical/Important.
- [ ] **Step 4: Đẩy nhánh `sporthub/giai-doan-4`, mở PR** "SportHub giai đoạn 4: check-in QR" (file tạo/sửa, cách kiểm tra, ảnh QR thử), **merge squash**.
