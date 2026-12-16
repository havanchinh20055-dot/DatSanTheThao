# Thiết kế: SportHub (làm lại app đặt sân theo kế hoạch Firebase + ML Kit)

Ngày: 2026-12-16 · Nhóm 8 · Người viết: Claude Code, theo yêu cầu của Hà Văn Chính

**Nguồn gốc yêu cầu:** [docs/SportHub_KeHoach.md](../../SportHub_KeHoach.md) (gọi tắt là *Kế hoạch*). Tài liệu này **không chép lại** Kế hoạch. Nó chỉ ghi những gì Kế hoạch chưa nói rõ, các quyết định cách làm, và chỗ nào lấy lại từ app cũ. Khi hai tài liệu khác nhau thì **Kế hoạch thắng**, trừ những chỗ ghi rõ "khác Kế hoạch" dưới đây.

## 1. Vì sao làm lại

Tên đề tài nhóm đã đăng ký là *"Xây dựng ứng dụng đặt sân thể thao và check-in QR theo thời gian thực SportHub trên nền tảng Android sử dụng Google Firebase và ML Kit"*. App hiện có trong repo (bản "Đặt Sân") chạy offline bằng SQLite, quét QR bằng ZXing, không có MVVM, View Binding, Navigation Component hay tiếng Anh. Nó lệch ngay ở tên đề tài, nên phải làm lại cho đúng Kế hoạch.

Điểm môn học: 50% điểm nhóm (demo + báo cáo) và 50% vấn đáp cá nhân, mỗi người phải hiểu toàn bộ chương trình. Vì thế code phải **dễ giải thích**: Java thường, không dùng thư viện "ma thuật", có chú thích tiếng Việt ở các đoạn khó (transaction, listener, xử lý QR, vòng đời).

Chính chọn để Claude Code viết toàn bộ 6 giai đoạn (phương án A). Ba thành viên còn lại sẽ đọc hiểu code sau. Chia việc học và vấn đáp không thuộc phạm vi tài liệu này.

## 2. Mục tiêu, không làm, phải tránh

**Mục tiêu:** đủ chức năng mục 5, đủ 12 màn hình mục 9, đúng ràng buộc mục 3, đúng CSDL mục 6, đúng thuật toán mục 7 của Kế hoạch; xong lần lượt 6 giai đoạn mục 8.

**Không làm** (vì Kế hoạch không yêu cầu):
- Đánh giá/chấm sao sân, yêu thích, thanh toán, bản đồ, chat, vai trò admin.
- Chủ sân hủy lượt hoặc check-in hộ (Kế hoạch chỉ cho chủ sân *xem* lịch).
- Firebase Storage, Cloud Functions, nâng gói Blaze.
- Báo cáo tiểu luận, slide, video demo: làm sau, ngoài bản thiết kế này. Giai đoạn 6 ở đây chỉ gồm APK, ảnh chụp màn hình và README.

**Phải tránh (chạy được vẫn coi là hỏng):**
- App crash hoặc treo khi demo, kể cả khi mất mạng.
- Thao tác Firebase không có trạng thái loading, hoặc lỗi mà người dùng không thấy gì.
- Listener Firestore không được gỡ, gây rò rỉ hoặc cập nhật vào màn hình đã đóng.
- Hai người đặt trùng một ô giờ.
- Chuỗi, màu hoặc kích thước viết cứng trong layout/code; thiếu bản tiếng Anh của một chuỗi.
- Giao diện trông như mẫu mặc định của Android Studio. Thầy đánh giá cao giao diện đẹp.
- Kotlin, Compose, Room, Hilt/Dagger, RxJava.

## 3. Các phương án đã cân nhắc

| Phương án | Ưu | Nhược |
|---|---|---|
| **A. Project mới trong repo `DatSanTheThao`, thay app cũ; lấy lại giao diện và logic thuần** *(đã chọn)* | Đúng Kế hoạch từ gốc; giữ thành viên, luật bảo vệ `main` và hướng dẫn Git của repo; tận dụng phần giao diện đã đầu tư | Phải viết lại toàn bộ lớp dữ liệu và màn hình |
| B. Sửa dần app cũ | Giữ lịch sử từng file | Gần như file nào cũng phải đổi (dữ liệu đồng bộ → listener, Activity → MVVM + Navigation, findViewById → View Binding); chậm hơn viết mới và dễ sót |
| C. Repo GitHub mới | Lịch sử sạch | Phải mời lại thành viên, cài lại luật repo; hướng dẫn Git đang trỏ vào repo này |

Về **ai viết code**: Chính chọn để Claude Code viết toàn bộ (thay vì chỉ dựng khung rồi chia tính năng cho từng thành viên như mục 11 của Kế hoạch).

## 4. Ràng buộc và môi trường

- Máy phát triển Windows. SDK ở `D:\AndroidSDK`, Gradle cache ở `D:\GradleCache`. Gradle daemon chạy bằng JDK JetBrains (`gradle/gradle-daemon-jvm.properties`, `toolchainVendor=JETBRAINS`), giống project cũ.
- Lấy lại bộ build đã chạy được trên máy: **AGP 9.5, Gradle 9.6, compileSdk 37**. Kế hoạch ghi *compileSdk 36 trở lên*, nên 37 vẫn đúng. **targetSdk 36, minSdk 24** theo Kế hoạch.
- minSdk 24 không có sẵn `java.time`, nên bật **core library desugaring** để dùng `LocalDate`/`LocalTime` trong logic thuần như app cũ.
- Máy ảo: **Medium_Phone_API_36** (Android 16, có Google Play, camera sau dạng *virtualscene*). Để demo thời gian thực cần chạy **hai máy ảo cùng lúc**. Builder tạo thêm AVD thứ hai từ cùng system image `android-36/google_apis_playstore`.
- Rủi ro cần kiểm tra ngay ở giai đoạn 0: plugin `com.google.gms.google-services` có tương thích AGP 9.5 không. Nếu không, chọn bản plugin mới nhất chạy được, và ghi lại lựa chọn đó.
- Firebase: project `SportHub` trên gói Spark. Firestore đặt ở `asia-southeast1`, tạo ở **production mode**. Những bước trên Console do Chính làm. Builder không giả định là đã xong mà phải hỏi.
- **`google-services.json` được commit vào repo** để cả nhóm build được. File này không phải bí mật: an toàn của dữ liệu dựa vào Security Rules.
- **Keystore ký bản release không được commit.** Mật khẩu để trong `keystore.properties` (đã gitignore). README ghi cách tạo lại.

## 5. Kiến trúc

**MVVM** theo Kế hoạch: Fragment/Activity → ViewModel (LiveData) → Repository → Firebase.

- **Repository** là lớp Java thường, mỗi loại dữ liệu một lớp: `AuthRepository`, `UserRepository`, `CourtRepository`, `BookingRepository`, `StatsRepository`. Repository trả kết quả bằng **callback** đơn giản do nhóm tự định nghĩa (`onSuccess` / `onError`) hoặc trả về `ListenerRegistration` cho dữ liệu realtime. Không bọc thêm lớp trừu tượng. Một interface Repository cho mỗi loại là thừa, vì chỉ có một bản cài đặt.
- **ViewModel** giữ `MutableLiveData` cho dữ liệu, trạng thái loading và lỗi. Mẫu chung là một lớp nhỏ `UiState<T>` gồm `LOADING / SUCCESS / ERROR`. ViewModel giữ `ListenerRegistration` và gọi `remove()` trong `onCleared()`. Khi danh sách realtime chỉ cần lúc màn hình hiện thì Fragment tự gỡ trong `onStop`.
- Không dùng thư viện DI. Repository được tạo qua một lớp `ServiceLocator` đơn giản, hoặc `ViewModelProvider.Factory` nhận repository.
- **Điều hướng:** 3 Activity, mỗi Activity có một nav graph.
  - `AuthActivity`: đăng nhập, đăng ký, quên mật khẩu.
  - `PlayerActivity`: BottomNavigationView gồm Trang chủ, Lịch của tôi, Tài khoản; nút quét QR ở trang chủ và ở từng lượt đặt.
  - `OwnerActivity`: BottomNavigationView gồm Sân của tôi, Lịch hôm nay, Thống kê, Tài khoản.
  - Splash dùng `core-splashscreen` trong Activity khởi chạy. Nếu đã đăng nhập thì đọc `users/{uid}.role` để mở Activity đúng vai trò.
- **Package** `vn.edu.hau.sporthub`, chia theo chức năng: `data/model`, `data/repository`, `ui/auth`, `ui/player/...`, `ui/owner/...`, `ui/scan`, `ui/settings`, `ui/common`, `util` (logic thuần), `notification`.

## 6. Dữ liệu (Firestore)

Theo đúng mục 6.1 của Kế hoạch. Bổ sung và làm rõ:

- **`courts` giữ đúng các trường của Kế hoạch**, không thêm giá giờ vàng, quận hay tiện ích như app cũ. Nếu builder thấy một màn hình trong Kế hoạch thật sự cần thêm trường thì được thêm, nhưng phải ghi lý do trong PR.
- **`imageUrl` có thể để trống.** Khi trống, app hiện **ảnh bìa minh họa theo môn**, lấy lại từ app cũ (`CourtCover` và drawable). Dữ liệu mẫu để trống `imageUrl`, nên demo không phụ thuộc ảnh trên mạng. Chủ sân dán URL thì tải bằng Glide, có placeholder và ảnh lỗi.
- **Xóa sân = đặt `active = false`** (xóa mềm), để lượt đặt cũ vẫn hiện tên sân. Nút "Xóa" trên giao diện chỉ làm việc này. Sân `active = false` không hiện với người chơi. *(khác Kế hoạch: Kế hoạch ghi "thêm/sửa/xoá", ở đây xóa là xóa mềm. Lý do: tránh lượt đặt mồ côi.)*
- Không đặt được sân có `active = false`.
- **`date`** dạng `yyyy-MM-dd` theo giờ máy (Việt Nam). `startMinute`/`endMinute` là phút trong ngày, bội số của 30.
- **Truy vấn không cần composite index.** Chỉ dùng lọc bằng (`whereEqualTo`) trên một hoặc nhiều trường, rồi sắp xếp/lọc khoảng phía client. Nếu buộc phải có index thì thêm `firestore.indexes.json` và ghi hướng dẫn.
  - Lưới giờ realtime: `slots` where `courtId ==` và `date ==`.
  - Lịch của tôi: `bookings` where `userId ==`.
  - Lịch hôm nay của chủ sân: `bookings` where `ownerId ==` và `date ==`.
  - Thống kê: `bookings` where `ownerId ==`, lọc 7 ngày phía client. Với quy mô đồ án thì chấp nhận được.

## 7. Luật nghiệp vụ

Những chỗ Kế hoạch để ngỏ. Đây là quyết định của người viết, Chính có thể sửa:

- **Ô giờ 30 phút**; đặt **tối thiểu 60 phút** (2 ô liên tiếp), không giới hạn tối đa ngoài giờ đóng cửa.
- Chỉ đặt được trong **7 ngày tới** (hôm nay + 6), khớp với thanh ngày ngang 7 ngày. Ô đã qua giờ hiện màu xám.
- **Tổng tiền** = `pricePerHour × số phút / 60`, làm tròn đến đồng.
- **Hủy:** người đặt hủy được lượt `BOOKED` còn **hơn 1 giờ** trước giờ bắt đầu (theo Kế hoạch). Hủy thì xóa các document `slots` trong cùng transaction hoặc batch.
- **Check-in:** theo mục 7.3 của Kế hoạch, cửa sổ `[startMinute − 15, endMinute)`. Nếu cùng lúc có hai lượt hợp lệ ở cùng sân thì check-in lượt bắt đầu sớm hơn.
- **Lượt quá giờ mà không check-in** vẫn giữ `status = BOOKED` trong CSDL. App hiển thị là *"Không đến"* (suy ra từ thời gian, không lưu).
- **Lịch của tôi:** tab *Sắp tới* gồm lượt `BOOKED` chưa kết thúc. Tab *Đã qua* gồm các lượt còn lại (đã check-in, đã hủy, không đến), mới nhất trước.
- **Thống kê chủ sân (7 ngày gần nhất, tính cả hôm nay):**
  - Doanh thu chỉ tính lượt **đã check-in**, vì trả tiền tại sân.
  - Số lượt đặt không tính lượt đã hủy.
  - Tỉ lệ check-in = đã check-in ÷ (đã check-in + không đến), chỉ xét lượt đã kết thúc.
  - Biểu đồ cột tự vẽ bằng Canvas, lấy lại `RevenueBarChartView` của app cũ. Không dùng MPAndroidChart, để khỏi thêm repo JitPack.
- **Thông báo nhắc giờ:** dùng WorkManager `OneTimeWorkRequest`, hẹn lúc giờ bắt đầu − 30 phút, đặt tên duy nhất theo `bookingId`, hủy khi lượt bị hủy. Nếu đặt lúc còn dưới 30 phút thì không nhắc. Mỗi khi người chơi mở app, đồng bộ lại lịch nhắc của các lượt sắp tới (để vẫn nhắc nếu cài lại app hoặc đăng nhập máy khác). Xin quyền `POST_NOTIFICATIONS` trên Android 13+ ngay lần đầu đặt sân thành công, không xin lúc mở app.
- **Tìm kiếm** theo tên sân, không phân biệt dấu và hoa thường (lấy lại `TextNormalizer`). Chip lọc theo môn.
- **Đăng ký:** họ tên, email, số điện thoại, mật khẩu (tối thiểu 6 ký tự, theo Firebase), xác nhận mật khẩu, chọn vai trò. Tạo tài khoản Auth xong thì ghi `users/{uid}`. Nếu ghi Firestore lỗi thì báo lỗi và cho thử lại, không để tài khoản mồ côi im lặng.
- **Sửa tài khoản:** sửa họ tên và số điện thoại. Email và vai trò không sửa được. Đổi mật khẩu: nhập mật khẩu cũ để xác thực lại, rồi đặt mật khẩu mới.
- **Ngôn ngữ:** tiếng Việt mặc định (`values/`), tiếng Anh ở `values-en/`. Đổi bằng `AppCompatDelegate.setApplicationLocales`, bật lưu tự động cho Android < 13 (`AppLocalesMetadataHolderService` với `autoStoreLocales`) và khai báo `locales_config.xml`.

## 8. Security Rules

Theo mục 6.3 của Kế hoạch, viết trong `firestore.rules` ở gốc repo. Làm rõ thêm:

- `users/{uid}`: người đã đăng nhập đọc được (chủ sân cần tên và số điện thoại khách); chỉ chính chủ tạo/sửa; không được đổi `role` sau khi tạo.
- `courts`: người đã đăng nhập đọc được; tạo khi `ownerId == request.auth.uid` và người đó có `role == 'owner'`; sửa/xóa khi `resource.data.ownerId == request.auth.uid`, không đổi được `ownerId`.
- `bookings`:
  - **Tạo** khi `userId == request.auth.uid`, `status == 'BOOKED'`, và `ownerId` khớp với `ownerId` của sân (`get(/courts/...)`).
  - **Đọc** khi là người đặt hoặc là chủ sân của lượt đó.
  - **Sửa** chỉ người đặt, chỉ đổi `status` từ `BOOKED` sang `CANCELLED` hoặc `CHECKED_IN` (kèm `checkedInAt`). Các trường khác giữ nguyên.
- `slots/{id}`: người đã đăng nhập đọc được; **chỉ tạo khi chưa tồn tại**, và `bookingId` trỏ tới booking mà người tạo là chủ (dùng `getAfter` vì booking được tạo trong cùng transaction); **xóa** khi người xóa là `userId` của booking đó; không cho sửa.
- **Giới hạn đã biết** (ghi vào báo cáo phần hạn chế): luật thời gian (cửa sổ check-in, hủy trước 1 giờ) chỉ kiểm tra ở app. Firestore Rules không biết giờ địa phương, và gói Spark không có Cloud Functions.
- Dữ liệu mẫu (mục 9) phải ghi được dưới đúng các luật này.
- Builder kiểm tra luật bằng **Rules Playground** trên Console, hoặc Firebase Emulator nếu tiện. Ghi các trường hợp đã thử vào PR.

## 9. Dữ liệu mẫu và tài khoản demo

- Hai tài khoản demo **tạo bằng màn Đăng ký của app**: `player@sporthub.test` (người chơi) và `owner@sporthub.test` (chủ sân). Mật khẩu ghi trong README. Email `.test` không nhận được thư, nên muốn demo *Quên mật khẩu* thì dùng một email thật.
- **Nút "Tạo dữ liệu mẫu"** chỉ có ở bản debug (`BuildConfig.DEBUG`), nằm trong màn Tài khoản của chủ sân. Nút ghi 8 sân thuộc tài khoản chủ sân đang đăng nhập (đủ 4 môn, giờ mở cửa khác nhau). Bấm lại không tạo trùng: kiểm tra theo tên sân của chủ sân đó.
- Lượt đặt mẫu cho phần thống kê: rules không cho chủ sân tạo booking đứng tên người khác, nên chủ sân **không** tạo lượt đặt mẫu. Thay vào đó, có **nút "Tạo lịch sử đặt mẫu"** chỉ ở bản debug, nằm trong màn Tài khoản của **người chơi**:
  - Nút tạo các lượt đặt **của chính người chơi đó** trong 7–14 ngày trước, ở các sân của chủ sân demo, đi qua đúng transaction giữ ô như đặt thật.
  - Phần lớn lượt được đặt `CHECKED_IN`, một ít để `BOOKED` (thành "Không đến") và vài lượt `CANCELLED`.
  - Nhờ vậy biểu đồ 7 ngày và tỉ lệ check-in có số liệu ngay.
  - Bấm lại không tạo trùng (ô đã giữ sẽ bị transaction từ chối, bỏ qua).
  - *(quyết định của người viết, sau khi người đọc thử nêu rằng chỉ dựa vào lượt đặt thật thì biểu đồ dễ trống lúc demo. Các luật thời gian chỉ nằm ở app nên rules không chặn việc này, và không có gì đứng tên người khác.)*

## 10. Lấy lại từ app cũ

**Lấy lại** (đổi package, sửa cho đúng ô 30 phút và đúng trường dữ liệu mới):
- Theme Material 3 sáng/tối, `colors.xml`, `dimens.xml`, phông Be Vietnam Pro, icon app, drawable minh họa sân, kiểu chữ.
- Layout làm mẫu cho các màn tương ứng. Viết lại cho View Binding, bỏ phần không còn trong phạm vi (yêu thích, giờ vàng, tiện ích).
- Chuỗi tiếng Việt còn dùng, kèm bản dịch tiếng Anh.
- Logic thuần kèm unit test: trùng khoảng (`TimeUtils.isOverlap`, đúng tên Kế hoạch), cửa sổ check-in và hủy, định dạng tiền và ngày, bỏ dấu khi tìm kiếm, gom số liệu thống kê, đọc và tạo nội dung QR (định dạng mới `SPORTHUB:COURT:{courtId}`), `RevenueBarChartView`, `EmptyStateView`, thanh ngày ngang.

**Bỏ:** SQLite, `SeedData` cũ, `SessionManager`, `PasswordHasher`, `OtpNotifier`, ZXing embedded (chỉ giữ `zxing:core` để sinh QR), yêu thích, giờ vàng.

**Repo:**
- Trước khi thay, đánh dấu commit cuối của app cũ bằng tag `ban-offline-sqlite`.
- App mới thay toàn bộ thư mục `app/` và file Gradle.
- `docs/superpowers/` cũ (thiết kế và kế hoạch của app cũ) giữ lại làm lịch sử. Ảnh `docs/screenshots/` cũ thay bằng ảnh mới ở giai đoạn 6.
- `README.md` viết lại cho SportHub. `docs/HUONG_DAN_GIT.md` giữ, sửa chỗ nào nhắc đến app cũ.
- Đóng Issue #4–#6, ghi lý do là đã chuyển sang SportHub.

## 11. Cách giao từng giai đoạn

- Mỗi giai đoạn (0–6, mục 8 Kế hoạch) là **một nhánh và một PR** vào `main`, squash merge.
- **Claude Code tự merge PR của giai đoạn** khi build, unit test và kịch bản chạy thử trên máy ảo đều qua, rồi làm ngay giai đoạn sau. Chỉ dừng lại chờ Chính khi cần thao tác trên Firebase Console, hoặc khi gặp một quyết định chỉ Chính trả lời được. *(quyết định của người viết: `main` không còn bắt buộc người duyệt, và Chính đã chọn để Claude Code làm toàn bộ. Chính muốn tự duyệt từng PR thì nói.)*
- Xong mỗi giai đoạn phải:
  1. `gradlew assembleDebug` và unit test qua.
  2. Chạy trên máy ảo theo kịch bản kiểm tra của giai đoạn đó. Từ giai đoạn 3 trở đi chạy **hai máy ảo**.
  3. Trong PR liệt kê file tạo/sửa và cách kiểm tra (theo mục 12 Kế hoạch).
- Bước nào Chính phải làm trên Firebase Console (dán Security Rules…) thì ghi từng bước và dừng chờ, không giả định là đã xong.
- Commit không ghi đồng tác giả Claude (theo yêu cầu của Chính). Email commit dùng địa chỉ noreply GitHub có sẵn trong cấu hình repo.

- **Không có hạn gấp** (Chính, 2026-12-16: "hạn nộp thoải mái"). Không gộp hay cắt giai đoạn nào. Ưu tiên làm kỹ hơn làm nhanh.

## 12. Để builder tự quyết

- Tên lớp, tên file, cách chia nhỏ Fragment và adapter.
- Chi tiết giao diện từng màn: bám phong cách app cũ, có trạng thái rỗng, loading (shimmer hoặc progress) và lỗi cho mọi danh sách.
- Animation màn check-in thành công. Dùng thứ có sẵn (AnimatedVectorDrawable hoặc ViewPropertyAnimator), không thêm Lottie.
- Phiên bản cụ thể của các thư viện (bản ổn định mới nhất chạy được với AGP 9.5).
- Thứ tự công việc trong từng giai đoạn.
