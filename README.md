# SportHub

Ứng dụng Android đặt sân thể thao (bóng đá mini, cầu lông, pickleball, tennis) và check-in bằng mã QR tại sân, cập nhật theo thời gian thực. Dùng Google Firebase (Authentication, Cloud Firestore) và ML Kit.
Đồ án môn *Lập trình cho thiết bị di động*, Trường Đại học Kiến trúc Hà Nội, nhóm 8.

## Tải về

<img src="docs/qr-tai-apk.png" alt="Mã QR tải SportHub" width="160" align="right">

**[⬇ Tải SportHub bản mới nhất (APK, ~31 MB)](https://github.com/havanchinh20055-dot/DatSanTheThao/releases/latest/download/SportHub.apk)** – Android 7.0 trở lên. Hoặc quét mã QR bên cạnh bằng điện thoại.

Cài đặt: mở file APK vừa tải, cho phép "Cài ứng dụng không rõ nguồn gốc" khi máy hỏi. Nếu máy đã có bản build từ Android Studio (bản debug) thì gỡ bản đó trước, vì hai bản khác chữ ký. Đăng nhập bằng [tài khoản demo](#tài-khoản-demo).

## Chức năng

- **Chung:** đăng ký theo vai trò (người chơi / chủ sân; chủ sân gửi kèm thông tin cụm sân và chờ Quản trị viên duyệt), đăng nhập, quên mật khẩu; tab Tài khoản: sửa thông tin, đổi mật khẩu, giao diện sáng / tối / theo hệ thống, ngôn ngữ Việt / Anh.
- **Người chơi:** danh sách sân (tìm theo tên không cần dấu, lọc theo môn); lưới khung giờ 1 tiếng (06:00 – 07:00, 07:00 – 08:00…) cập nhật tức thì khi người khác đặt; đặt sân không trùng (transaction); **Lịch của tôi** (Sắp tới / Đã qua, hủy trước giờ chơi hơn 1 tiếng); bấm vào lượt đặt để **xem lịch** và **mã check-in**; **check-in** bằng quét mã QR tại sân (camera hoặc ảnh trong thư viện) hoặc nhập mã check-in; thông báo nhắc 30 phút trước giờ chơi.
- **Chủ sân:** thêm / sửa / xóa sân (giờ mở cửa tròn giờ, trong khoảng 06:00 – 22:00); **mã QR của sân** để in và chia sẻ; **Lịch hôm nay** cập nhật tức thì khi khách check-in; **Thống kê** 7 ngày (doanh thu, lượt đặt, tỉ lệ check-in, biểu đồ cột). Chỉ chủ sân đã được duyệt mới vào được giao diện này.
- **Quản trị viên (Admin):** **Tổng quan** (số người dùng, chủ sân chờ duyệt, sân đang hiện, lượt đặt hôm nay, doanh thu 7 ngày toàn hệ thống, hoạt động gần đây realtime); **Duyệt chủ sân** (duyệt / từ chối có lý do / thu hồi duyệt); **Người dùng** (tìm, lọc, khoá / mở khoá, ẩn / hiện từng sân). Người bị khoá, chủ sân chờ duyệt hoặc bị từ chối thấy màn hình trạng thái riêng, đổi ngay khi Admin thao tác.

## Ảnh chụp màn hình

| | | | |
|:-:|:-:|:-:|:-:|
| <img src="docs/screenshots/02-dang-nhap.png" width="180"><br>Đăng nhập | <img src="docs/screenshots/03-trang-chu.png" width="180"><br>Trang chủ | <img src="docs/screenshots/04-chi-tiet-san.png" width="180"><br>Chọn khung giờ | <img src="docs/screenshots/05-xac-nhan.png" width="180"><br>Xác nhận đặt sân |
| <img src="docs/screenshots/06-lich-cua-toi.png" width="180"><br>Lịch của tôi | <img src="docs/screenshots/07-quet-qr.jpg" width="180"><br>Quét QR | <img src="docs/screenshots/07b-check-in-thanh-cong.jpg" width="180"><br>Check-in thành công | <img src="docs/screenshots/12-tai-khoan.png" width="180"><br>Tài khoản |
| <img src="docs/screenshots/08-san-cua-toi.png" width="180"><br>Sân của tôi (chủ sân) | <img src="docs/screenshots/09-ma-qr-san.png" width="180"><br>Mã QR của sân | <img src="docs/screenshots/10-lich-hom-nay.png" width="180"><br>Lịch hôm nay | <img src="docs/screenshots/11-thong-ke.png" width="180"><br>Thống kê |
| <img src="docs/screenshots/01-splash.png" width="180"><br>Màn chờ | <img src="docs/screenshots/02b-dang-ky.png" width="180"><br>Đăng ký | <img src="docs/screenshots/13-toi-trang-chu.png" width="180"><br>Giao diện tối | <img src="docs/screenshots/14-en-thong-ke.png" width="180"><br>Tiếng Anh |

## Tài liệu

- [Kế hoạch thực hiện đồ án](docs/SportHub_KeHoach.md): đề tài, chức năng, CSDL, thuật toán, các giai đoạn.
- [Hướng dẫn làm việc với Git](docs/HUONG_DAN_GIT.md): mỗi việc một nhánh, vào `main` qua Pull Request.
- Phân công gợi ý: mục 11 của kế hoạch.

## Mở và chạy

Cần **Android Studio** bản mới (dự án dùng AGP 9.5, Gradle 9.6, JDK 17 đi kèm Android Studio), Android SDK 37, máy ảo Android có Google Play (nên dùng API 36).

1. Android Studio → *File → Open* → chọn thư mục dự án → chờ Gradle sync xong.
2. Chọn máy ảo hoặc điện thoại thật đã bật USB debugging.
3. Bấm **Run ▶** (cấu hình `app`).

Dòng lệnh (Windows):

```bat
gradlew.bat assembleDebug          :: tạo APK ở app\build\outputs\apk\debug\
gradlew.bat testDebugUnitTest      :: chạy unit test
gradlew.bat lintDebug              :: kiểm tra chuỗi viết cứng, chuỗi thiếu bản tiếng Anh
```

### Build APK release (đã ký)

Keystore và mật khẩu **không** có trong repo (đã gitignore). Muốn tự build bản release đã ký:

1. Tạo keystore ở thư mục gốc dự án (JDK có sẵn `keytool`):
   ```bat
   keytool -genkeypair -v -keystore sporthub-release.jks -alias sporthub -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Tạo file `keystore.properties` cạnh đó:
   ```properties
   storeFile=sporthub-release.jks
   storePassword=<mật khẩu keystore>
   keyAlias=sporthub
   keyPassword=<mật khẩu khóa>
   ```
3. `gradlew.bat assembleRelease` → APK ở `app\build\outputs\apk\release\app-release.apk`. Không có `keystore.properties` thì Gradle vẫn chạy nhưng ra `app-release-unsigned.apk` (chưa cài được).

Bản release khác chữ ký với bản debug, nên phải **gỡ bản debug** trên máy trước khi cài bản release (và ngược lại).

## Tài khoản demo

Mọi tài khoản dưới đây dùng mật khẩu **`123456`**. Dữ liệu đã có sẵn: 23 sân của 8 chủ sân và hơn 100 lượt đặt trong 3 tuần qua và tuần tới (đã check-in, không đến, đã hủy, sắp tới), nên Lịch của tôi, Lịch hôm nay và Thống kê đều có số liệu ngay.

**Người chơi**

| Họ tên | Email |
|---|---|
| Hà Văn Chính | `chinh@sporthub.test` |
| Nguyễn Minh Hiếu | `hieu@sporthub.test` |
| Tạ Trần Đại Dương | `duong@sporthub.test` |
| Đỗ Thị Quỳnh Hương | `huong@sporthub.test` |

**Chủ sân** (mỗi người một địa điểm, 2–3 sân)

| Họ tên | Email | Địa điểm | Môn | Địa chỉ |
|---|---|---|---|---|
| Nguyễn Văn Hùng | `hung@sporthub.test` | Sân bóng Hùng Phát | Bóng đá | 25 Trần Duy Hưng, Cầu Giấy |
| Trần Quốc Tuấn | `tuan@sporthub.test` | Sân bóng Tuấn Anh | Bóng đá | 128 Nguyễn Xiển, Thanh Xuân |
| Lê Thị Mai | `mai@sporthub.test` | Cầu lông Hoàng Mai | Cầu lông | 66 Tam Trinh, Hoàng Mai |
| Phạm Đức Anh | `ducanh@sporthub.test` | Cầu lông Đức Anh | Cầu lông | 15 Phạm Văn Đồng, Bắc Từ Liêm |
| Vũ Minh Khoa | `khoa@sporthub.test` | Pickleball Hồ Tây | Pickleball | 80 Âu Cơ, Tây Hồ |
| Đặng Thu Hà | `ha@sporthub.test` | Pickleball Bồ Đề | Pickleball | 210 Nguyễn Văn Cừ, Long Biên |
| Bùi Thanh Sơn | `son@sporthub.test` | Tennis Thanh Sơn | Tennis | 9 Hoàng Quốc Việt, Cầu Giấy |
| Hoàng Ngọc Lan | `lan@sporthub.test` | Tennis Ngọc Lan | Tennis | 36 Lê Văn Lương, Thanh Xuân |

**Quản trị viên:** `admin@sporthub.test`. Hai chủ sân để thử luồng duyệt: `test.owner1@sporthub.test`, `test.owner2@sporthub.test` (kịch bản ở mục 9.1 của [kế hoạch](docs/SportHub_KeHoach.md)).

Tạo thêm một tài khoản Admin: đăng ký trong app như **người chơi**, rồi vào [Firebase Console](https://console.firebase.google.com) → **Firestore Database** → `users` → tài liệu của tài khoản đó → sửa trường `role` thành `admin`. Máy đang đăng nhập tài khoản đó tự chuyển sang giao diện Admin. App không cho đăng ký Admin, và luật bảo mật không cho ai tự đổi vai trò.

Cả nhóm dùng chung các tài khoản này trên cùng một cơ sở dữ liệu: muốn thử đổi mật khẩu hay sửa hồ sơ thì tự đăng ký tài khoản riêng. Email đuôi `.test` không nhận được thư; muốn thử **Quên mật khẩu** thì đăng ký bằng email thật.

## Dữ liệu mẫu

Bản debug có nút tạo 8 sân mẫu ở Hà Nội (2 sân mỗi môn) cho tài khoản chủ sân đang đăng nhập. Nên dùng một tài khoản chủ sân tự đăng ký, để không lẫn với 8 chủ sân demo ở trên:

1. Đăng nhập tài khoản chủ sân đó → tab **Tài khoản** → **Tạo dữ liệu mẫu**.
2. Sân hiện ngay ở tab **Sân của tôi** của chủ sân và ở **Trang chủ** của người chơi.

Bấm lại lần nữa không tạo trùng: app chỉ thêm những sân mẫu còn thiếu (so theo tên). Nút này không có trong bản release.

Sau khi đã có sân, bản debug còn có nút tạo **lịch sử đặt sân** cho người chơi (dùng cho tab Đã qua và màn Thống kê của chủ sân):

1. Đăng nhập một tài khoản người chơi tự đăng ký → tab **Tài khoản** → **Tạo lịch sử đặt mẫu**.
2. App tạo 26 lượt đặt trong 13 ngày trước hôm nay (2 lượt mỗi ngày, rải đều các sân): phần lớn **Đã check-in**, một số **Không đến** và **Đã hủy**.

Các lượt mẫu đi qua đúng transaction giữ ô như đặt thật và có id cố định, nên bấm lại không tạo trùng.

## Check-in bằng mã QR

- **Chủ sân:** ở **Sân của tôi**, bấm biểu tượng QR trên thẻ sân để mở **Mã QR của sân** (nội dung `SPORTHUB:COURT:{id sân}`). Bấm **Chia sẻ** để gửi ảnh PNG (lưu, in, gửi qua tin nhắn). Tab **Hôm nay** liệt kê lượt đặt trong ngày theo từng sân, kèm tên và số điện thoại người đặt; người chơi check-in là nhãn đổi thành **Đã check-in** ngay.
- **Người chơi:** ở **Lịch của tôi**, bấm **Check-in** trên lượt đặt rồi đưa mã vào khung (hoặc **Chọn ảnh QR từ thư viện**). Check-in được từ **1 tiếng trước giờ bắt đầu đến lúc kết thúc**. App báo rõ khi mã không phải của SportHub, khi bạn đang ở sai sân, khi chưa đến giờ (kèm giờ hệ thống mở check-in, kể cả khi đến nhầm ngày), khi đã check-in rồi, hoặc khi không có lượt nào.
- **Mã check-in:** bấm vào một lượt ở **Lịch của tôi** để mở màn xem lịch (ngày, giờ, thời lượng, địa điểm, tổng tiền). Dưới cùng là mã check-in 6 ký tự (ví dụ `WMA-USJ`) và nút **Sao chép**. Không muốn quét QR thì sao chép mã, quay lại bấm **Check-in** → **Nhập mã check-in** → dán mã. Mã gắn với đúng lượt đặt đó và vẫn chỉ dùng được trong giờ check-in; không cần đứng ở sân. Quét lại trong giờ chơi chỉ báo "đã check-in", không check-in nhầm lượt kế tiếp.
- Mất mạng: app đọc lượt đặt trong bộ đệm, báo "Không có kết nối mạng" sau tối đa 15 giây; lệnh check-in đã gửi tự đồng bộ khi có mạng lại, không bị ghi hai lần.

### Thử check-in trên máy ảo

Máy ảo không cầm được mã giấy, nên dùng ảnh trong thư viện:

1. Đăng nhập chủ sân, mở **Mã QR của sân** → **Chia sẻ** → lưu ảnh (ví dụ Drive / Files). Hoặc đưa một ảnh mã QR có nội dung `SPORTHUB:COURT:{id sân}` vào máy ảo:
   ```
   adb push qr.png /sdcard/Pictures/qr.png
   adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/qr.png
   ```
2. Đăng nhập người chơi, đặt một lượt ở sân đó bắt đầu trong vòng 1 tiếng tới (hoặc đang diễn ra).
3. Mở màn quét → **Chọn ảnh QR từ thư viện** → chọn ảnh → "Check-in thành công".

Camera của máy ảo hiện cảnh 3D ảo (virtual scene), đủ để thấy màn quét hoạt động; trên điện thoại thật thì quét thẳng mã in.

## Thống kê, nhắc giờ, tài khoản

- **Thống kê (chủ sân):** 7 ngày gần nhất tính cả hôm nay. **Doanh thu** chỉ tính lượt đã check-in (trả tiền tại sân); **Lượt đặt** không tính lượt hủy; **Tỉ lệ check-in** = đã check-in ÷ (đã check-in + không đến), chỉ xét lượt đã kết thúc ("—" khi chưa có lượt nào kết thúc). Biểu đồ cột tự vẽ bằng Canvas, có tab Doanh thu / Lượt đặt, chạm cột để xem số. Dùng nút "Tạo lịch sử đặt mẫu" của người chơi (bản debug) để có số liệu demo.
- **Nhắc giờ (người chơi):** đặt sân xong, app hẹn một thông báo lúc **giờ bắt đầu − 30 phút** (WorkManager); còn dưới 30 phút thì không nhắc. Hủy lượt thì hủy nhắc. Mỗi lần mở app, lịch nhắc được đồng bộ lại; đăng xuất thì xóa hết lịch nhắc. Android 13+ xin quyền thông báo **một lần**, ngay sau lần đặt sân thành công đầu tiên.
  - Thử trên máy ảo: đặt một lượt bắt đầu sau khoảng 35–60 phút rồi chờ; xem lịch đã hẹn bằng `adb shell dumpsys jobscheduler | grep -A3 sporthub`.
- **Tài khoản:** sửa họ tên và số điện thoại (email, vai trò không đổi được); đổi mật khẩu phải nhập mật khẩu hiện tại; chọn ngôn ngữ Theo hệ thống / Tiếng Việt / English (app tự lưu lựa chọn, kể cả Android < 13).

## Thiết lập Firebase

App dùng project Firebase `sporthub-97e05` (file `app/google-services.json` đã có trong repo). Khi sửa luật bảo mật trong [firestore.rules](firestore.rules), phải đăng lại lên Firebase thì mới có hiệu lực:

1. [Firebase Console](https://console.firebase.google.com) → project **sporthub-97e05** → **Firestore Database** → tab **Rules**.
2. Xóa nội dung cũ, dán toàn bộ nội dung `firestore.rules`, bấm **Publish**.

Luật hiện có:

- `users`: mỗi người chỉ tạo/sửa hồ sơ của mình; họ tên 1–50 ký tự, số điện thoại 10 số bắt đầu bằng 0; không đổi được vai trò, email, ngày tạo, trạng thái khoá hay kết quả duyệt. Chủ sân đăng ký phải ở trạng thái **Chờ duyệt** kèm thông tin cụm sân; bị từ chối thì chỉ được gửi lại (về Chờ duyệt). Chỉ **Admin** liệt kê được mọi người dùng, và chỉ đổi được trạng thái khoá / duyệt của người khác (không phải Admin); từ chối phải có lý do. Không ai đăng ký được vai trò Admin.
- `courts`: mọi người đã đăng nhập xem được sân; giờ mở cửa phải tròn giờ, trong khoảng 06:00 – 22:00, mở ít nhất 1 tiếng; chỉ **chủ sân đã duyệt, không bị khoá** tạo được sân của chính mình, chỉ chủ của sân sửa được sân đó và không đổi được chủ. Ẩn / hiện sân (`active`, `hiddenBy`) chỉ Admin đổi được; người chơi chỉ thấy sân đang hiện. Không ai xóa hẳn sân: "Xóa sân" trong app chỉ đặt `active = false` để giữ lịch sử đặt sân.
- `bookings`: chỉ người đặt, chủ sân và Admin (chỉ đọc, để tính số liệu) đọc được lượt đặt. Tài khoản bị khoá không đặt sân, không check-in được. Người chơi chỉ đặt được cho chính mình, ở sân đang mở, đúng chủ và đúng tên sân, trong giờ mở cửa, tổng tiền đúng bằng giá × số phút / 60, trạng thái ban đầu `BOOKED`, và phải giữ ô cùng lúc. Chỉ người đặt đổi được trạng thái, và chỉ từ `BOOKED` sang `CANCELLED` hoặc `CHECKED_IN`; không sửa được giá, giờ hay sân. Không ai xóa lượt đặt.
- `slots`: mỗi khung 1 tiếng của một sân trong một ngày là một tài liệu có id `{courtId}_{ngày}_{phút}`. Chỉ tạo được ô trỏ tới lượt đặt của chính mình, đúng sân, đúng ngày, nằm trong khung giờ của lượt đó, và lượt đặt phải giữ đủ mọi ô từ đầu đến cuối (không bỏ được ô giữa). Không sửa được ô. Chỉ người đặt xóa được ô, và chỉ khi lượt đặt được hủy trong cùng lần ghi.
- `activities`: nhật ký cho Admin. Ai đăng nhập cũng ghi được dòng của chính mình (đăng ký, gửi hồ sơ, đặt sân, thêm sân); chỉ Admin đọc; không sửa, không xóa.

> Giai đoạn 3 thêm luật cho `bookings` và `slots`; giai đoạn 5 siết thêm `users` và `bookings`; bản 1.3 thêm vai trò Admin và `activities` (phải đăng lại). Nếu lưới giờ báo "Không tải được lịch giờ" hoặc Lịch của tôi báo lỗi quyền truy cập thì là chưa đăng lại luật.

### Chống đặt trùng giờ

Đặt sân chạy trong một **transaction** của Firestore: đọc sân (còn mở, đúng giờ mở cửa), đọc các khung 1 tiếng cần giữ, thấy ô nào đã có thì dừng và báo "Khung giờ vừa có người đặt"; nếu trống thì ghi lượt đặt và tất cả các ô cùng lúc. Hai người bấm xác nhận cùng một ô cùng lúc thì Firestore chỉ cho một transaction thành công, transaction kia chạy lại, thấy ô đã có và báo lỗi. Vì id ô là duy nhất theo sân, ngày và phút, luật bảo mật cũng không cho tạo ô đã có. Hủy lượt đặt thì xóa các ô trong cùng transaction nên ô trống lại ngay trên máy người khác.

Id lượt đặt được tạo trên máy trước khi gửi và dùng lại khi bấm xác nhận lần nữa (ví dụ sau khi mất mạng), nên bấm lại không sinh lượt thứ hai.

## Công nghệ

- Java 17, giao diện XML + View Binding, Material 3 (sáng/tối), minSdk 24, targetSdk 36.
- Kiến trúc MVVM: Activity/Fragment → ViewModel (LiveData) → Repository → Firebase.
- Điều hướng bằng Navigation Component + BottomNavigationView.
- Danh sách sân, lưới giờ và Lịch của tôi cập nhật theo thời gian thực (Firestore snapshot listener); đặt và hủy sân bằng transaction. Ảnh sân tải bằng Glide, không có ảnh thì dùng bìa minh họa theo môn.
- Check-in: CameraX (`Preview` + `ImageAnalysis`) đưa khung hình cho **ML Kit Barcode Scanning** (chỉ đọc mã QR, mô hình nằm sẵn trong app nên chạy cả khi mất mạng); ảnh mã QR của sân sinh bằng **ZXing**, chia sẻ qua `FileProvider`. Hiệu ứng check-in thành công dùng AnimatedVectorDrawable.
- Thống kê: biểu đồ cột tự vẽ (`RevenueBarChartView`, Canvas), không dùng thư viện biểu đồ. Nhắc giờ: **WorkManager** `OneTimeWorkRequest` + `NotificationCompat`.
- Tiếng Việt (mặc định) và tiếng Anh, đổi trong app bằng `AppCompatDelegate.setApplicationLocales`.
