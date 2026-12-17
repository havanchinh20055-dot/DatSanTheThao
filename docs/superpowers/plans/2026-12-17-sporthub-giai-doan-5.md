# SportHub – Giai đoạn 5 (Hoàn thiện) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Chủ sân xem thống kê 7 ngày (doanh thu, số lượt, tỉ lệ check-in); người chơi được nhắc trước giờ chơi 30 phút; màn Tài khoản có đổi ngôn ngữ, sửa hồ sơ, đổi mật khẩu; luật Firestore kiểm tra thêm tên sân, tổng tiền, giờ mở cửa và hồ sơ người dùng.

**Architecture:** MVVM như các giai đoạn trước. Logic thuần có unit test: gom số liệu (`OwnerStats`), thang trục biểu đồ và tiền rút gọn (`ChartScale`, `MoneyFormat.compact`), kế hoạch nhắc giờ (`ReminderPlan`), kiểm tra form đổi mật khẩu (`AccountForms`). Thống kê nghe `bookings` where `ownerId ==` và lọc 7 ngày phía client. Nhắc giờ dùng WorkManager `OneTimeWorkRequest` tên duy nhất theo `bookingId`. Ngôn ngữ đổi bằng `AppCompatDelegate.setApplicationLocales`.

**Tech Stack:** như giai đoạn 4, thêm WorkManager (`androidx.work:work-runtime`, bản ổn định mới nhất trên maven.google.com, ≥ 2.10.0).

**Spec:** [docs/superpowers/specs/2026-12-16-sporthub-design.md](../specs/2026-12-16-sporthub-design.md) (mục 6 "Thống kê", 7 "Thống kê chủ sân", "Thông báo nhắc giờ", "Sửa tài khoản", "Ngôn ngữ", 8 Security Rules, 10 `RevenueBarChartView`). Kế hoạch gốc: [docs/SportHub_KeHoach.md](../../SportHub_KeHoach.md) mục 5.1 (Cài đặt), 5.2.7, 5.3.4, 8 giai đoạn 5, 9 (màn 11, 12). Kế hoạch giai đoạn 1 đã hẹn sửa hồ sơ, đổi mật khẩu, ngôn ngữ cho giai đoạn này.

## Global Constraints

- Ràng buộc giai đoạn 0–4 vẫn áp dụng: Java 17, View Binding, mọi chuỗi có bản `values-en`, lint `HardcodedText`/`MissingTranslation`/`NewApi` là lỗi, chú thích tiếng Việt ở chỗ khó, `UiState.error(@StringRes int)`, lệnh ghi bọc `TimeoutCallback` 15 giây, listener gỡ trong `onCleared`, commit không có `Co-Authored-By`, file văn bản LF.
- **Thống kê (spec 7):** 7 ngày gần nhất **tính cả hôm nay** (hôm nay − 6 … hôm nay). Doanh thu chỉ tính lượt **đã check-in**. Số lượt đặt không tính lượt đã hủy. Tỉ lệ check-in = đã check-in ÷ (đã check-in + không đến), **chỉ xét lượt đã kết thúc**. Biểu đồ cột tự vẽ bằng Canvas (lấy lại `RevenueBarChartView` từ tag `ban-offline-sqlite`), không dùng MPAndroidChart.
- **Nhắc giờ (spec 7):** WorkManager `OneTimeWorkRequest`, hẹn lúc **giờ bắt đầu − 30 phút**, tên duy nhất theo `bookingId`, hủy khi lượt bị hủy. Đặt lúc còn dưới 30 phút thì **không nhắc**. Mỗi khi người chơi mở app, đồng bộ lại lịch nhắc các lượt sắp tới. Xin `POST_NOTIFICATIONS` (Android 13+) **ngay lần đầu đặt sân thành công**, không xin lúc mở app.
- **Sửa tài khoản (spec 7):** sửa họ tên và số điện thoại; email và vai trò không sửa được. Đổi mật khẩu: nhập mật khẩu cũ để xác thực lại, rồi đặt mật khẩu mới (tối thiểu 6 ký tự).
- **Ngôn ngữ (spec 7):** tiếng Việt mặc định, tiếng Anh ở `values-en`; `AppCompatDelegate.setApplicationLocales`; `AppLocalesMetadataHolderService` với `autoStoreLocales` cho Android < 13; khai báo `res/xml/locales_config.xml` (vi, en) và `android:localeConfig`.
- Luật mới phải được **Chính đăng lên Firebase Console**; kiểm tra lại bằng REST sau khi đăng.
- Máy 7,4 GB RAM: `gradlew --stop` trước khi bật máy ảo, tắt máy ảo trước khi build.

## Review Focus

1. **Biên 7 ngày của thống kê:** lượt ngày hôm nay − 6 có tính, hôm nay − 7 không; lượt hôm nay chưa chơi tính vào số lượt nhưng không vào doanh thu và không vào tỉ lệ; lượt hủy không tính ở đâu cả; chưa có lượt nào kết thúc → tỉ lệ hiện "—" (không chia cho 0). Test `OwnerStatsTest`.
2. **Lượt sắp bắt đầu hoặc qua nửa đêm:** đặt lúc còn 29 phút → không nhắc; lượt 00:00 ngày mai → nhắc 23:30 hôm nay; lượt đã hủy, đã check-in hoặc đã qua giờ nhắc → hủy lịch nhắc nếu có. Test `ReminderPlanTest`.
3. **Từ chối quyền thông báo:** đặt sân vẫn thành công, không crash, không hỏi lại mỗi lần đặt; Worker kiểm tra quyền trước khi hiện thông báo. Kiểm tra máy ảo (Task 5).
4. **Đăng xuất / đổi tài khoản trên cùng máy:** đăng xuất hủy mọi lịch nhắc, để người dùng sau không nhận nhắc của người trước; Worker bỏ qua nếu lượt đã không còn `BOOKED`. Kiểm tra máy ảo + đọc code.
5. **Đổi mật khẩu sai mật khẩu cũ hoặc mất mạng:** báo "Mật khẩu hiện tại không đúng" (không phải lỗi đăng nhập chung), mất mạng báo "Không có kết nối mạng" trong ≤ 15 giây, nút không bấm được hai lần. Test `AccountFormsTest` (phần form) + máy ảo.

---

### Task 1: Logic thuần – thống kê, thang biểu đồ, kế hoạch nhắc giờ, form đổi mật khẩu

**Files:**
- Create: `ui/owner/OwnerStats.java`, `util/ChartScale.java`, `notify/ReminderPlan.java`
- Modify: `util/MoneyFormat.java` (`compact`), `ui/auth/AccountForms.java` (`Field.CURRENT`, `validateChangePassword`)
- Test: `ui/owner/OwnerStatsTest.java`, `util/ChartScaleTest.java`, `notify/ReminderPlanTest.java`, thêm vào `util/MoneyFormatTest.java` và `ui/auth/AccountFormsTest.java` (dùng `TestBookings`: D = 2026-12-18, NOW = D 17:10)

**Interfaces:**
- Produces:
  - `OwnerStats.compute(List<Booking> all, LocalDateTime now) → OwnerStats` với `LocalDate[] days` (7 ngày, cũ nhất trước, phần tử cuối = hôm nay), `long[] revenue` và `int[] bookings` (theo `days`), `long totalRevenue`, `int totalBookings`, `int checkedIn`, `int noShow`, `int ratePercent` (làm tròn, **−1** khi `checkedIn + noShow == 0`). `checkedIn`/`noShow` chỉ đếm lượt đã kết thúc trong 7 ngày.
  - `ChartScale.niceMax(long max) → long`: giá trị ≥ max dạng {1, 1,2, 1,5, 2, 2,5, 3, 4, 5, 6, 8, 10} × 10^k; `niceMax(0) = 1`. `ChartScale.highlight(long[] values) → int` (vị trí lớn nhất đầu tiên, −1 nếu tất cả 0).
  - `MoneyFormat.compact(long vnd) → String`: `950000 → "950k"`, `1200000 → "1,2tr"`, `15000000 → "15tr"`, `0 → "0"`, `500 → "500"`.
  - `ReminderPlan.REMIND_BEFORE_MINUTES = 30`; `ReminderPlan.remindAt(Booking b) → LocalDateTime` (= bắt đầu − 30 phút); `ReminderPlan.plan(List<Booking> mine, LocalDateTime now) → ReminderPlan` với `List<Booking> schedule` (lượt `BOOKED` có `remindAt` sau `now`) và `List<String> cancel` (id các lượt còn lại có ngày ≥ hôm qua, để không gọi hủy cho cả lịch sử).
  - `AccountForms.Field.CURRENT`; `AccountForms.validateChangePassword(String current, String next, String confirm) → Map<Field,Integer>`: `current` rỗng → `CURRENT: err_password_required`; `next` rỗng → `PASSWORD: err_password_required`, < 6 ký tự → `err_password_short`, bằng `current` → `err_password_same`; `confirm` khác `next` → `CONFIRM: err_confirm_mismatch`.

- [ ] **Step 1: Viết test thất bại**
  - `OwnerStatsTest`:
    - `sevenDaysIncludeToday`: `days[0]` = D−6, `days[6]` = D.
    - `revenueCountsOnlyCheckedIn`: D−1 CHECKED_IN 200000 + D−1 BOOKED đã qua 100000 → `revenue[5] = 200000`, `bookings[5] = 2`, `noShow = 1`, `checkedIn = 1`, `ratePercent = 50`.
    - `cancelledCountsNowhere`: D−2 CANCELLED → `bookings[4] = 0`, `totalBookings = 0`.
    - `windowEdges`: lượt D−6 có tính, D−7 không tính, lượt D+1 không tính.
    - `todayNotEndedCountsAsBookingOnly`: D 18:00–19:00 BOOKED (NOW 17:10) → `bookings[6] = 1`, `noShow = 0`, `ratePercent = -1`.
    - `rateRounds`: 2 check-in + 1 không đến → `ratePercent = 67`.
  - `ChartScaleTest`: `niceMax(0) = 1`, `niceMax(1) = 1`, `niceMax(1100) = 1200`, `niceMax(2600000) = 3000000`, `niceMax(9100) = 10000`; `highlight({0,5,5,2}) = 1`, `highlight({0,0}) = -1`.
  - `MoneyFormatTest.compactShortensMillionsAndThousands`: các giá trị ở Interfaces.
  - `ReminderPlanTest`:
    - `remindsThirtyMinutesBefore`: D 18:00 → `remindAt` = D 17:30, có trong `schedule` (NOW 17:10).
    - `noReminderWhenLessThanThirtyMinutesLeft`: D 17:30 (nhắc 17:00 < NOW) → không trong `schedule`, có trong `cancel`.
    - `midnightBookingRemindsPreviousEvening`: D+1 00:00 → `remindAt` = D 23:30, trong `schedule`.
    - `cancelledAndCheckedInAreCancelled`: D+1 CANCELLED, D CHECKED_IN → cả hai trong `cancel`, không trong `schedule`.
    - `oldHistoryIsIgnored`: D−3 BOOKED → không trong `schedule` và không trong `cancel`.
  - `AccountFormsTest.changePassword…`: các trường hợp ở Interfaces + hợp lệ ("123456", "abcdef", "abcdef") → map rỗng.
- [ ] **Step 2: Chạy, phải FAIL** – `gradlew.bat testDebugUnitTest`. Expected: lỗi biên dịch "cannot find symbol".
- [ ] **Step 3: Viết code** cho các chữ ký ở Interfaces (tham khảo `StatsFormat.niceMax`/`highlight` và `MoneyFormat.compact` ở tag `ban-offline-sqlite`; chuỗi `err_password_same` "Mật khẩu mới phải khác mật khẩu hiện tại" / "The new password must be different from the current one").
- [ ] **Step 4: Chạy lại, phải PASS** – `gradlew.bat testDebugUnitTest`.
- [ ] **Step 5: Commit** – `feat: logic thuần giai đoạn 5 (số liệu thống kê, thang biểu đồ, kế hoạch nhắc giờ, form đổi mật khẩu)`

---

### Task 2: Chủ sân – màn Thống kê

**Files:**
- Create: `ui/common/RevenueBarChartView.java` (lấy lại từ tag, đổi package, màu `sh_*`, dùng `ChartScale` và `MoneyFormat.compact`; nhãn tip nhận một `LongFunction<String>` để cột "lượt đặt" hiện số thường), `ui/owner/StatsFragment.java`, `ui/owner/StatsViewModel.java`, `fragment_stats.xml`, màu `sh_chart_bar` (sáng/tối)
- Modify: `res/navigation/owner_nav_graph.xml` (`statsFragment` → `StatsFragment`), `BookingRepository.java`, cả hai `strings.xml`

**Interfaces:**
- Consumes: `OwnerStats.compute`, `ChartScale`, `MoneyFormat.compact`/`full`, `EmptyStateView`, `UiState`.
- Produces: `BookingRepository.listenOwner(String ownerId, ResultCallback<List<Booking>> cb) → ListenerRegistration` (`whereEqualTo("ownerId")`).

**Hành vi (Kế hoạch màn 11):** tiêu đề "Thống kê" + dòng "7 ngày gần nhất"; ba thẻ số: **Doanh thu** (`MoneyFormat.full(totalRevenue)`), **Lượt đặt** (`totalBookings`), **Tỉ lệ check-in** ("67%", hoặc "—" khi `ratePercent = -1`, kèm dòng nhỏ "%1$d/%2$d lượt đã kết thúc"); segmented tab **Doanh thu / Lượt đặt** đổi dữ liệu biểu đồ; nhãn trục = thứ viết tắt (`weekdays_short`), cột hôm nay in đậm, cột lớn nhất tô màu nhấn; chạm cột hiện số. Realtime (người chơi check-in → doanh thu tăng). Loading, lỗi + Thử lại, rỗng "Chưa có lượt đặt nào trong 7 ngày qua" (vẫn hiện thẻ số = 0). `onResume` tính lại theo giờ hiện tại. Tab đang chọn giữ trong ViewModel.

Chuỗi (vi / en): `stats_title` Thống kê/Statistics; `stats_period` 7 ngày gần nhất/Last 7 days; `stats_revenue` Doanh thu/Revenue; `stats_bookings` Lượt đặt/Bookings; `stats_checkin_rate` Tỉ lệ check-in/Check-in rate; `stats_rate_detail` %1$d/%2$d lượt đã kết thúc/%1$d of %2$d finished bookings; `stats_rate_none` —(translatable=false); `stats_empty` Chưa có lượt đặt nào trong 7 ngày qua/No bookings in the last 7 days; `stats_revenue_hint` Chỉ tính lượt đã check-in (trả tiền tại sân)/Only checked-in bookings count (paid at the court).

- [ ] **Step 1: Viết code** theo Hành vi.
- [ ] **Step 2: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 3: Commit** – `feat: màn thống kê 7 ngày của chủ sân (doanh thu, lượt đặt, tỉ lệ check-in)`

---

### Task 3: Người chơi – nhắc giờ chơi bằng WorkManager

**Files:**
- Create: `notify/Reminders.java` (lập lịch), `notify/ReminderWorker.java`, icon `ic_notification.xml`
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts` (WorkManager), `AndroidManifest.xml` (`POST_NOTIFICATIONS`), `SportHubApp` (tạo kênh thông báo), `BookingConfirmViewModel` (lập lịch sau khi đặt thành công), `CourtDetailFragment` (xin quyền lần đầu sau khi đặt thành công), `MyBookingsViewModel` (hủy lịch khi hủy lượt), `PlayerActivity` (đồng bộ khi mở app), `AccountViewModel.signOut` (hủy mọi lịch), cả hai `strings.xml`

**Interfaces:**
- Consumes: `ReminderPlan`, `BookingRepository.getMine`, `TimeUtils.formatMinute`.
- Produces: `Reminders.schedule(Context, Booking)`, `Reminders.cancel(Context, String bookingId)`, `Reminders.sync(Context, List<Booking> mine)`, `Reminders.cancelAll(Context)`; tên work `"reminder_" + bookingId`, tag `"reminder"`.

**Hành vi:**
- `schedule`: tính `ReminderPlan.remindAt`; đã qua thì không làm gì; còn lại `enqueueUniqueWork(name, REPLACE, OneTimeWorkRequest)` với `setInitialDelay` (phút đến giờ nhắc) và dữ liệu `bookingId`, `courtName`, `date`, `startMinute`, `endMinute`. `sync` dùng `ReminderPlan.plan` rồi gọi `schedule`/`cancelUniqueWork` tương ứng.
- `ReminderWorker.doWork`: Android 13+ chưa có quyền → `success()` không làm gì; đọc `bookings/{id}` (`Tasks.await` tối đa 10 giây; lỗi hay hết giờ thì vẫn nhắc), lượt không còn `BOOKED` → bỏ qua; hiện thông báo kênh `reminders` ("Nhắc giờ chơi"): tiêu đề "Sắp đến giờ chơi", nội dung "%1$s · %2$s. Nhớ quét mã QR tại sân để check-in.", chạm mở `SplashActivity`, `setAutoCancel(true)`, id thông báo = `bookingId.hashCode()`.
- Sau khi đặt thành công: `BookingConfirmViewModel` gọi `Reminders.schedule` với id lượt, tên sân, ngày, giờ. Quay về Chi tiết sân với `KEY_BOOKED`: Android 13+, chưa có quyền và chưa từng hỏi (cờ `notif_asked` trong SharedPreferences) → `RequestPermission(POST_NOTIFICATIONS)`, đặt cờ dù kết quả thế nào.
- Hủy lượt thành công → `Reminders.cancel`. `PlayerActivity.onCreate` (lần đầu, `savedInstanceState == null`) → `getMine` → `Reminders.sync`. Đăng xuất → `Reminders.cancelAll`.

Chuỗi (vi / en): `reminder_channel` Nhắc giờ chơi/Game reminders; `reminder_channel_desc` Nhắc 30 phút trước giờ chơi/A reminder 30 minutes before your booking; `reminder_title` Sắp đến giờ chơi/Your game starts soon; `reminder_body` %1$s · %2$s. Nhớ quét mã QR tại sân để check-in./%1$s · %2$s. Remember to scan the court\'s QR code to check in.

- [ ] **Step 1: Thêm thư viện, viết code** theo Hành vi.
- [ ] **Step 2: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 3: Commit** – `feat: nhắc trước giờ chơi 30 phút bằng WorkManager`

---

### Task 4: Tài khoản – ngôn ngữ, sửa hồ sơ, đổi mật khẩu

**Files:**
- Create: `ui/settings/EditProfileFragment.java` + `EditProfileViewModel.java` + `fragment_edit_profile.xml`, `ui/settings/ChangePasswordFragment.java` + `ChangePasswordViewModel.java` + `fragment_change_password.xml`, `res/xml/locales_config.xml`
- Modify: `fragment_account.xml` + `AccountFragment` (dòng "Sửa thông tin", "Đổi mật khẩu", khối **Ngôn ngữ** dạng segmented tab Theo hệ thống / Tiếng Việt / English giống khối Giao diện), `AndroidManifest.xml` (`android:localeConfig`, service `androidx.appcompat.app.AppLocalesMetadataHolderService` `enabled=false exported=false` + meta-data `autoStoreLocales=true`), cả hai nav graph (`editProfileFragment`, `changePasswordFragment`, action `toEditProfile`, `toChangePassword` từ `playerAccountFragment` và `ownerAccountFragment`), `UserRepository.java`, `AuthRepository.java`, `AuthErrors.java`, cả hai `strings.xml`

**Interfaces:**
- Consumes: `AccountForms.validateProfile`, `AccountForms.validateChangePassword`, `TextNormalizer.normalizePhone`, `TimeoutCallback`, `LoadingButton`.
- Produces: `UserRepository.updateProfile(String uid, String fullName, String phone, ResultCallback<Void> cb)` (`update` hai trường, `TimeoutCallback`); `AuthRepository.changePassword(String current, String next, ResultCallback<Void> cb)` (`reauthenticate(EmailAuthProvider.getCredential(email, current))` rồi `updatePassword(next)`, `TimeoutCallback`); `AuthErrors.messageForReauth(Exception) → int` (`ERROR_INVALID_CREDENTIAL`/`ERROR_WRONG_PASSWORD` → `err_current_password_wrong`, còn lại như `messageFor`).

**Hành vi:**
- **Ngôn ngữ:** chọn tab → `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(""|"vi"|"en"))`; tab đang chọn lấy từ `AppCompatDelegate.getApplicationLocales()`. Activity tự tạo lại.
- **Sửa thông tin:** họ tên, số điện thoại (điền sẵn), email chỉ đọc (ô tắt), vai trò không hiện; lỗi theo `validateProfile` (vai trò truyền vai trò hiện có); Lưu → `updateProfile` (SĐT đã chuẩn hóa) → về màn Tài khoản, Snackbar "Đã lưu thông tin"; màn Tài khoản đọc lại hồ sơ khi hiện lại.
- **Đổi mật khẩu:** ba ô (mật khẩu hiện tại, mật khẩu mới, nhập lại) có nút hiện/ẩn; lỗi theo `validateChangePassword`; Lưu → `changePassword` → về màn Tài khoản, Snackbar "Đã đổi mật khẩu"; sai mật khẩu hiện tại → lỗi ở ô đó.
- Cả hai: nút Lưu dùng `LoadingButton`, không bấm hai lần khi đang chờ; xoay màn hình giữ dữ liệu đang nhập (ViewModel).

Chuỗi (vi / en): `account_edit_profile` Sửa thông tin/Edit profile; `account_change_password` Đổi mật khẩu/Change password; `account_language` Ngôn ngữ/Language; `language_system` Theo hệ thống/System; `language_vi` Tiếng Việt (translatable=false); `language_en` English (translatable=false); `profile_saved` Đã lưu thông tin/Profile saved; `password_current` Mật khẩu hiện tại/Current password; `password_new` Mật khẩu mới/New password; `password_confirm_new` Nhập lại mật khẩu mới/Confirm new password; `password_changed` Đã đổi mật khẩu/Password changed; `err_current_password_wrong` Mật khẩu hiện tại không đúng/The current password is incorrect; `action_save` (dùng lại nếu đã có).

- [ ] **Step 1: Viết code** theo Hành vi.
- [ ] **Step 2: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 3: Commit** – `feat: tài khoản – đổi ngôn ngữ, sửa thông tin, đổi mật khẩu`

---

### Task 5: Luật Firestore, kiểm tra máy ảo, tài liệu, giao giai đoạn 5

**Files:** Modify `firestore.rules`, `README.md` (giai đoạn 5/6; mục Thống kê, Nhắc giờ, Tài khoản; danh sách luật).

**Luật thêm:**
- `users` create/update: `keys().hasOnly(['fullName','email','phone','role','createdAt'])` cả khi sửa; `fullName` chuỗi 1–50 ký tự; `phone` khớp `'^0[0-9]{9}$'`.
- `bookings` create: `courtName == courtDoc(...).name`; `startMinute >= courtDoc(...).openMinute && endMinute <= courtDoc(...).closeMinute`; `totalPrice == math.round(courtDoc(...).pricePerHour * (endMinute - startMinute) / 60)` (khớp `BookingRules.totalPrice`).

- [ ] **Step 1: Sửa `firestore.rules`, đưa Chính các bước đăng lên Console, chờ Chính báo "xong".**
- [ ] **Step 2: Kiểm tra luật bằng REST** (ghi bảng kết quả vào PR): sửa hồ sơ đúng → 200; thêm trường lạ / SĐT sai / tên rỗng → 403; đổi `role` → 403; đặt sân đúng → 200; sai `courtName` / sai `totalPrice` / ngoài giờ mở cửa → 403; đặt 34 ô vẫn 200 (không vượt giới hạn truy cập); đặt và hủy bằng app vẫn chạy.
- [ ] **Step 3: Kiểm tra máy ảo** (chụp màn hình mỗi bước):
  1. Chủ sân mở Thống kê: số liệu khớp dữ liệu (đếm bằng REST); đổi tab Doanh thu / Lượt đặt; chạm cột; người chơi check-in (REST) → doanh thu tăng ngay.
  2. Người chơi đặt sân lần đầu (Android 13+) → hỏi quyền thông báo; đặt lần hai không hỏi lại. Từ chối → đặt sân vẫn bình thường.
  3. Nhắc giờ: đặt lượt bắt đầu sau ~35 phút → `adb shell dumpsys jobscheduler`/`WorkManager` có work `reminder_{id}`; chờ hoặc chỉnh giờ máy ảo để thông báo hiện, chạm mở app. Hủy lượt → work bị hủy. Lượt bắt đầu trong < 30 phút → không có work.
  4. Đăng xuất → không còn work nhắc.
  5. Ngôn ngữ: đổi Tiếng Việt / English / Theo hệ thống, khởi động lại app vẫn giữ.
  6. Sửa thông tin: lưu tên + SĐT mới → màn Tài khoản và Lịch hôm nay của chủ sân hiện SĐT mới; SĐT sai → lỗi ở ô.
  7. Đổi mật khẩu: sai mật khẩu hiện tại → lỗi ở ô; đúng → đăng xuất, đăng nhập bằng mật khẩu mới; **đổi lại về 123456** (tài khoản demo).
  8. Mất mạng khi sửa thông tin / đổi mật khẩu → báo lỗi ≤ 15 giây, không crash.
  9. Giao diện vi/en, sáng/tối: Thống kê, Tài khoản, hai màn form, thông báo.
- [ ] **Step 4: Sửa README, commit** – `docs: README giai đoạn 5 (thống kê, nhắc giờ, tài khoản, luật)`
- [ ] **Step 5: Review toàn nhánh** (executing-plans), sửa Critical/Important.
- [ ] **Step 6: Đẩy nhánh `sporthub/giai-doan-5`, mở PR** "SportHub giai đoạn 5: hoàn thiện", **merge squash**.
