# SportHub – Kế hoạch thực hiện đồ án

> Tài liệu này dùng làm bối cảnh cho Claude Code. Đọc hết trước khi viết code. Làm theo từng giai đoạn (mục 8), xong giai đoạn nào thì build, chạy thử rồi mới sang giai đoạn sau.

## 1. Thông tin đề tài

- **Môn học:** Lập trình cho thiết bị di động – Trường Đại học Kiến trúc Hà Nội (GV: TS. Nguyễn Quốc Huy)
- **Nhóm:** Nhóm 8 (4 thành viên)
- **Tên đề tài:** Xây dựng ứng dụng đặt sân thể thao và check-in QR theo thời gian thực SportHub trên nền tảng Android sử dụng Google Firebase và ML Kit
- **Hình thức đánh giá:** 50% điểm nhóm (demo + báo cáo), 50% vấn đáp cá nhân. Mỗi thành viên phải hiểu toàn bộ chương trình, nên code cần rõ ràng, có chú thích tiếng Việt ở các đoạn quan trọng.
- **Lưu ý của giảng viên:** thầy đánh giá cao **giao diện đẹp**, nên phải đầu tư phần UI (Material 3, màu sắc thống nhất, bo góc, ảnh sân, trạng thái rỗng và trạng thái loading đẹp).

## 2. Mục tiêu sản phẩm

Ứng dụng Android cho phép **người chơi** tìm và đặt sân thể thao (bóng đá mini, cầu lông, pickleball, tennis…), xem khung giờ trống **cập nhật theo thời gian thực**, và **quét mã QR tại sân để check-in**. **Chủ sân** quản lý sân, lịch đặt, theo dõi check-in theo thời gian thực và xem thống kê doanh thu.

## 3. Ràng buộc kỹ thuật (bắt buộc theo môn học)

| Hạng mục      | Yêu cầu                                                                                                                                             |
| ------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| Ngôn ngữ      | **Java** (không dùng Kotlin cho mã nguồn app)                                                                                                       |
| Giao diện     | **XML Views**, KHÔNG dùng Jetpack Compose                                                                                                           |
| Mẫu project   | Empty Views Activity                                                                                                                                |
| SDK           | minSdk 24, targetSdk 36, compileSdk 36 trở lên                                                                                                      |
| Build script  | Kotlin DSL (`build.gradle.kts`) + version catalog `gradle/libs.versions.toml`                                                                       |
| Java version  | `JavaVersion.VERSION_17`                                                                                                                            |
| Truy cập View | **View Binding** (không dùng findViewById trong code mới)                                                                                           |
| Theme         | `Theme.Material3.DayNight.NoActionBar`, có **chế độ tối** (`values-night`)                                                                          |
| Tài nguyên    | Mọi chuỗi trong `strings.xml` + bản dịch `values-en`; màu trong `colors.xml`; kích thước trong `dimens.xml`; không viết cứng chuỗi/màu trong layout |
| Layout        | ConstraintLayout là chính; danh sách dùng RecyclerView; điều hướng bằng Fragment + Navigation Component + BottomNavigationView                      |
| Kiến trúc     | **MVVM**: Activity/Fragment → ViewModel (LiveData) → Repository → Firebase                                                                          |
| Package       | `vn.edu.hau.sporthub`                                                                                                                               |
| Edge-to-edge  | Giữ `EdgeToEdge.enable` và listener insets như mẫu của Android Studio                                                                               |

## 4. Công nghệ sử dụng

| Công nghệ                                                                  | Dùng cho                                                                                                       |
| -------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| **Firebase Authentication** (Email/Password)                               | Đăng ký, đăng nhập, quên mật khẩu                                                                              |
| **Cloud Firestore**                                                        | Cơ sở dữ liệu chính trên cloud; `addSnapshotListener` để cập nhật realtime; **transaction** để chống đặt trùng |
| **Google ML Kit – Barcode Scanning** (`com.google.mlkit:barcode-scanning`) | Quét mã QR check-in                                                                                            |
| **CameraX** (`camera-camera2`, `camera-lifecycle`, `camera-view`)          | Hiển thị camera preview, đưa khung hình cho ML Kit                                                             |
| **ZXing core** (`com.google.zxing:core`)                                   | Sinh ảnh mã QR của sân (cho chủ sân in ra dán tại sân)                                                         |
| **Glide**                                                                  | Tải ảnh sân từ URL                                                                                             |
| **Material Components 3**                                                  | Card, Chip, BottomNavigation, DatePicker, Snackbar…                                                            |
| **WorkManager** hoặc AlarmManager + NotificationCompat                     | Thông báo nhắc giờ chơi (local notification, không cần server)                                                 |
| MPAndroidChart (tuỳ chọn)                                                  | Biểu đồ thống kê cho chủ sân; nếu ngại thêm repo JitPack thì tự vẽ biểu đồ cột đơn giản                        |

Dùng **Firebase BoM** để quản lý phiên bản Firebase. Khai báo mọi thư viện trong `libs.versions.toml`.

**Không dùng Firebase Storage**: bucket mới yêu cầu gói trả phí Blaze. Ảnh sân dùng URL ảnh công khai hoặc ảnh trong `res/drawable`. Toàn bộ dự án chạy trên **gói Spark miễn phí**, không cần Cloud Functions.

## 5. Phân quyền và chức năng

### 5.1. Chung
- Màn hình chờ (Splash) → kiểm tra đăng nhập → vào trang chính theo **vai trò và trạng thái** tài khoản (xem bảng điều hướng ở mục 5.4).
- Đăng ký (họ tên, email, số điện thoại, mật khẩu, chọn vai trò: người chơi / chủ sân), đăng nhập, quên mật khẩu (gửi email đặt lại). Chọn **Chủ sân** thì điền thêm **Thông tin cụm sân** (tên cụm sân, địa chỉ, SĐT), nút đổi thành **Gửi hồ sơ**; hồ sơ ở trạng thái **Chờ duyệt** cho tới khi Quản trị viên duyệt.
- Trạng thái tài khoản được lắng nghe realtime: Admin khoá / duyệt / từ chối thì máy người đó chuyển màn hình ngay, không cần đăng nhập lại.
- Cài đặt: xem/sửa thông tin tài khoản, đổi ngôn ngữ Việt/Anh (`AppCompatDelegate.setApplicationLocales`), chế độ sáng/tối/theo hệ thống, đăng xuất.

### 5.2. Người chơi (role `player`)
1. **Trang chủ:** danh sách sân dạng card có ảnh, tên, môn, địa chỉ, giá/giờ; thanh tìm kiếm theo tên; Chip lọc theo môn.
2. **Chi tiết sân:** ảnh lớn, thông tin, giờ mở cửa, giá; chọn ngày (DatePicker hoặc thanh ngày ngang 7 ngày).
3. **Lịch khung giờ realtime:** lưới các ô 30 phút trong giờ mở cửa. Màu: xanh = trống, đỏ = đã đặt, xám = đã qua giờ, viền nổi bật = đang chọn. Dữ liệu lắng nghe bằng `addSnapshotListener`, nên máy khác đặt sân thì ô đổi màu ngay.
4. **Đặt sân:** chọn khung giờ liên tục → màn xác nhận (sân, ngày, giờ, tổng tiền) → ghi bằng transaction (mục 7). Đặt trùng thì báo lỗi thân thiện.
5. **Lịch của tôi:** 2 tab "Sắp tới" và "Đã qua"; trạng thái mỗi lượt đặt; hủy được lượt đặt chưa check-in và còn trên 1 giờ nữa mới đến giờ chơi.
6. **Check-in QR:** nút quét ở trang chủ hoặc ở lượt đặt → mở màn hình camera → ML Kit đọc QR của sân → kiểm tra hợp lệ (mục 7.3) → cập nhật trạng thái `CHECKED_IN` → màn hình thành công (có animation).
7. **Thông báo:** nhắc trước giờ chơi 30 phút.

### 5.3. Chủ sân (role `owner`)
1. **Quản lý sân:** thêm/sửa/xoá sân (tên, môn, địa chỉ, giá/giờ, giờ mở – đóng cửa, URL ảnh). Chỉ chủ sân **đã duyệt** và **không bị khoá** mới tạo/sửa được sân. Thẻ sân có chip **Đang hiện** / **Admin đã ẩn** / **Tạm ẩn** (ẩn do hồ sơ bị thu hồi hoặc tài khoản bị khoá).
2. **Mã QR của sân:** hiển thị ảnh QR (sinh bằng ZXing) để in/dán tại sân; có nút chia sẻ ảnh.
3. **Lịch đặt hôm nay:** danh sách lượt đặt theo sân, cập nhật realtime; khi khách check-in thì trạng thái đổi ngay.
4. **Thống kê:** doanh thu và số lượt đặt theo 7 ngày gần nhất, tỉ lệ check-in.

### 5.4. Quản trị viên (role `admin`)
Không đăng ký được trong app: đăng ký một tài khoản người chơi bình thường, rồi vào Firebase Console sửa `users/{uid}.role` thành `"admin"`.

1. **Tổng quan:** lời chào, 4 ô số liệu (người dùng, chủ sân chờ duyệt, sân đang hiện, lượt đặt hôm nay). Ô "chờ duyệt" viền vàng khi > 0, bấm vào mở tab Duyệt chủ sân với bộ lọc Chờ duyệt. Doanh thu 7 ngày toàn hệ thống (chỉ lượt đã check-in) có biểu đồ cột, cột hôm nay màu lime. 5 hoạt động gần đây, realtime.
2. **Duyệt chủ sân:** huy hiệu đỏ trên tab = số hồ sơ chờ duyệt; chip Chờ duyệt (n) / Đã duyệt / Từ chối; mỗi thẻ có nút **Từ chối** / **Duyệt**; bấm thẻ mở chi tiết.
3. **Người dùng:** tìm theo tên hoặc email (không dấu), chip Tất cả / Người chơi / Chủ sân / Bị khoá; mỗi dòng có chữ cái đầu, chip vai trò và chip trạng thái.
4. **Tài khoản:** dùng lại màn Tài khoản chung, chip **Admin**.
5. **Chi tiết người dùng** (nút quay lại, không có thanh tab): thông tin, số lượt đặt; với chủ sân có thẻ hồ sơ cụm sân và nút theo trạng thái (Chờ duyệt → Từ chối / Duyệt; Đã duyệt → Thu hồi duyệt; Từ chối → Duyệt lại), danh sách sân kèm công tắc Hiện / Ẩn; nút **Khoá tài khoản** (viền đỏ) / **Mở khoá tài khoản** (nền lime).

Mọi thao tác đều mở bảng xác nhận (bottom sheet); **Từ chối** và **Thu hồi duyệt** bắt buộc nhập lý do (≤ 300 ký tự). Xong hiện Snackbar và ghi một dòng vào `activities`. Mỗi thao tác là **một WriteBatch** (user + các sân + hoạt động) nên không bao giờ ghi dở.

**Quy tắc nghiệp vụ** (lớp thuần `AdminPlan`, có unit test):

| Thao tác | Hồ sơ | Sân của chủ sân |
| --- | --- | --- |
| Duyệt | `ownerStatus = APPROVED`, xoá `rejectReason`, ghi `reviewedBy/At` | Hiện lại sân `hiddenBy = system` (nếu tài khoản không bị khoá) |
| Từ chối / Thu hồi | `ownerStatus = REJECTED`, `rejectReason` | Ẩn mọi sân đang hiện, `hiddenBy = system` |
| Khoá | `accountStatus = LOCKED` | Ẩn mọi sân đang hiện, `hiddenBy = system` |
| Mở khoá | `accountStatus = ACTIVE` | Nếu đã duyệt: hiện lại sân `hiddenBy = system` |
| Công tắc Ẩn / Hiện | – | `active = false, hiddenBy = admin` / `active = true, hiddenBy = null` |

Sân **Admin đã ẩn** không tự hiện lại khi duyệt hay mở khoá. Admin không khoá được chính mình và không thao tác lên tài khoản Admin khác. Người bị khoá không đặt sân, không check-in được (vẫn hủy được lượt của mình). Người chơi chỉ thấy sân `active = true`.

**Điều hướng theo vai trò và trạng thái** (`AccessRoute`, có unit test):

| Tài khoản | Màn hình |
| --- | --- |
| Bị khoá (mọi vai trò) | Màn **Tài khoản bị khoá** (biểu tượng khoá đỏ) |
| Admin | `AdminActivity` |
| Chủ sân chờ duyệt | Màn **Đang chờ duyệt** (đồng hồ cát vàng, thẻ tóm tắt hồ sơ, chip Chờ duyệt) |
| Chủ sân bị từ chối | Màn **Hồ sơ bị từ chối** (dấu X đỏ, lý do, nút **Sửa và gửi lại** → về Chờ duyệt) |
| Chủ sân đã duyệt | `OwnerActivity` |
| Người chơi | `PlayerActivity` |

## 6. Cơ sở dữ liệu – Cloud Firestore

### 6.1. Collections

**`users/{uid}`**
| Trường    | Kiểu      | Ghi chú               |
| --------- | --------- | --------------------- |
| fullName  | string    |                       |
| email     | string    |                       |
| phone     | string    |                       |
| role      | string    | `player`, `owner` hoặc `admin` (admin chỉ đặt tay trên Console) |
| createdAt | timestamp |                       |
| accountStatus | string | `ACTIVE` hoặc `LOCKED`. Thiếu trường = `ACTIVE` |
| ownerStatus | string | Chỉ chủ sân: `PENDING`, `APPROVED`, `REJECTED`. Thiếu trường = `APPROVED` (chủ sân cũ) |
| ownerProfile | map | Chỉ chủ sân: `{venueName, address, phone}` |
| submittedAt | timestamp | Lúc gửi (hoặc gửi lại) hồ sơ chủ sân |
| rejectReason | string | Lý do từ chối / thu hồi; xoá khi được duyệt |
| reviewedBy, reviewedAt | string, timestamp | uid Admin và lúc duyệt / từ chối gần nhất |

Dữ liệu cũ không cần chuyển đổi: thiếu `accountStatus` coi là đang hoạt động, chủ sân thiếu `ownerStatus` coi là đã duyệt.

**`courts/{courtId}`**
| Trường       | Kiểu    | Ghi chú                                          |
| ------------ | ------- | ------------------------------------------------ |
| name         | string  |                                                  |
| sport        | string  | `football`, `badminton`, `pickleball`, `tennis`… |
| address      | string  |                                                  |
| pricePerHour | number  | VNĐ                                              |
| openMinute   | number  | Phút trong ngày, ví dụ 360 = 06:00               |
| closeMinute  | number  | Ví dụ 1320 = 22:00                               |
| imageUrl     | string  |                                                  |
| ownerId      | string  | uid chủ sân                                      |
| active       | boolean | Người chơi chỉ thấy sân `active = true`          |
| hiddenBy     | string  | `admin`, `system` hoặc không có. `active = false` mà không có `hiddenBy` = chủ sân đã xoá |

**`bookings/{bookingId}`**
| Trường                 | Kiểu      | Ghi chú                             |
| ---------------------- | --------- | ----------------------------------- |
| courtId, courtName     | string    | Lưu kèm tên để hiển thị nhanh       |
| ownerId                | string    | Để chủ sân truy vấn                 |
| userId, userName       | string    |                                     |
| date                   | string    | `yyyy-MM-dd`                        |
| startMinute, endMinute | number    | Khoảng [start, end), bội số của 30  |
| totalPrice             | number    |                                     |
| status                 | string    | `BOOKED`, `CHECKED_IN`, `CANCELLED` |
| createdAt              | timestamp |                                     |
| checkedInAt            | timestamp | null nếu chưa check-in              |

**`slots/{courtId}_{date}_{startMinute}`** – "khoá" từng ô 30 phút để chống đặt trùng
| Trường        | Kiểu   | Ghi chú |
| ------------- | ------ | ------- |
| courtId, date | string |         |
| minute        | number |         |
| bookingId     | string |         |

Khi hủy lượt đặt thì xoá các document slot tương ứng (trong cùng transaction hoặc batch).

**`activities/{id}`** – nhật ký cho mục "Hoạt động gần đây" của Admin
| Trường    | Kiểu      | Ghi chú |
| --------- | --------- | ------- |
| type      | string    | `PLAYER_REGISTERED`, `OWNER_SUBMITTED`, `OWNER_RESUBMITTED`, `OWNER_APPROVED`, `OWNER_REJECTED`, `OWNER_REVOKED`, `USER_LOCKED`, `USER_UNLOCKED`, `COURT_HIDDEN`, `COURT_SHOWN`, `COURT_CREATED`, `BOOKING_CREATED` |
| message   | string    | Tên người / sân liên quan, ≤ 200 ký tự |
| userId    | string    | Người tạo ra hoạt động |
| createdAt | timestamp | `serverTimestamp()` |

Không sửa, không xoá được. Chỉ Admin đọc.

### 6.2. Dữ liệu mẫu
Tạo màn hình/nút ẩn chỉ dành cho bản debug (hoặc lớp `SeedData`) để ghi khoảng 8 sân mẫu thuộc một tài khoản chủ sân demo. Kèm hướng dẫn tạo 2 tài khoản demo: `player@sporthub.test` và `owner@sporthub.test`.

### 6.3. Security Rules (bắt buộc trước khi nộp)
Không để Test mode (sau 30 ngày sẽ khoá mọi truy cập). Yêu cầu tối thiểu:
- Chỉ người đã đăng nhập mới đọc được `courts`, `bookings`, `slots`.
- `users/{uid}`: chỉ chính chủ được ghi.
- `courts`: chỉ người có `ownerId == request.auth.uid` được tạo/sửa/xoá.
- `bookings`: người chơi chỉ tạo booking với `userId == request.auth.uid`; người đặt được hủy hoặc check-in booking của mình; chủ sân đọc được booking có `ownerId` là mình.
- `slots`: chỉ được tạo khi chưa tồn tại; chỉ được xoá bởi người sở hữu booking tương ứng.

Bổ sung cho vai trò Admin:
- `users`: chính chủ, Admin và chủ sân (để xem tên / SĐT người đặt) đọc được một hồ sơ; chỉ Admin **liệt kê** được tất cả. Đăng ký chủ sân bắt buộc `ownerStatus = PENDING` kèm `ownerProfile`. Chính chủ không tự đổi được `role`, `accountStatus`, `rejectReason`, `reviewedBy/At`; chỉ được chuyển `REJECTED → PENDING` khi gửi lại hồ sơ. Admin chỉ đổi được `accountStatus`, `ownerStatus`, `rejectReason`, `reviewedBy/At` của người khác (không phải Admin); từ chối bắt buộc có lý do.
- `courts`: chỉ chủ sân **đã duyệt và không bị khoá** tạo/sửa được sân; chủ sân không đổi được `active` / `hiddenBy` (trừ xoá mềm). Admin chỉ đổi được `active` / `hiddenBy` của sân chưa bị xoá.
- `bookings`: Admin đọc được (chỉ đọc) để tính doanh thu và số lượt; người bị khoá không tạo được lượt đặt, không check-in được.
- `activities`: Admin đọc; người đăng nhập chỉ tạo được dòng có `userId` là mình, `createdAt = request.time`; không sửa, không xoá.

Lưu file `firestore.rules` trong repo để đưa vào báo cáo.

## 7. Thuật toán và logic chính

### 7.1. Kiểm tra trùng khung giờ (Interval Overlap)
Hai khoảng [s1, e1) và [s2, e2) trùng nhau khi và chỉ khi `s1 < e2 && s2 < e1`.
- Dùng phía client để tô màu ô và kiểm tra nhanh trước khi gửi.
- Viết thành hàm thuần `TimeUtils.isOverlap(...)` và có **unit test JUnit** (đưa kết quả test vào báo cáo).

### 7.2. Chống đặt trùng khi nhiều người bấm cùng lúc (Firestore Transaction)
Client Android không chạy được query bên trong transaction, nên dùng mô hình **khoá theo ô (slot lock)**:
1. Từ [start, end) sinh danh sách id slot: `{courtId}_{date}_{m}` với m = start, start+30, …, end−30.
2. Trong `runTransaction`: `get` tất cả document slot đó. Nếu có bất kỳ document nào đã tồn tại → huỷ, báo "Khung giờ vừa có người đặt".
3. Nếu tất cả trống: tạo document `bookings` mới và `set` từng document slot trỏ về bookingId.
4. Firestore tự retry khi có xung đột, nên đảm bảo hai người không thể cùng giữ một ô.

### 7.3. Check-in bằng QR
- Nội dung QR của sân: `SPORTHUB:COURT:{courtId}`.
- Khi quét: kiểm tra đúng định dạng → tìm booking của user hiện tại có `courtId` khớp, `date` = hôm nay, `status == BOOKED` và thời điểm hiện tại nằm trong [startMinute − 15 phút, endMinute).
- Hợp lệ → cập nhật `status = CHECKED_IN`, `checkedInAt = serverTimestamp()`.
- Không hợp lệ → thông báo rõ lý do: sai sân, chưa đến giờ, không có lượt đặt, đã check-in rồi.
- Phân tích ảnh: CameraX `ImageAnalysis` (STRATEGY_KEEP_ONLY_LATEST) → `InputImage.fromMediaImage` → `BarcodeScanner` chỉ bật định dạng `FORMAT_QR_CODE`; quét thành công thì dừng phân tích để tránh xử lý lặp.
- Thêm nút **"Chọn ảnh QR từ thư viện"** (Photo Picker + `InputImage.fromFilePath`) để test được trên máy ảo không có camera.
- Xin quyền `CAMERA` lúc chạy (`ActivityResultContracts.RequestPermission`), xử lý trường hợp người dùng từ chối.

## 8. Kế hoạch theo giai đoạn

| Giai đoạn                          | Nội dung                                                                                                                                                                                                 | Kết quả cần đạt                                                  |
| ---------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------- |
| **0. Khởi tạo** (tuần 1)           | Tạo project theo mục 3; tạo Firebase project, bật Authentication (Email/Password), tạo Firestore; thêm `google-services.json`; khung MVVM, theme, màu, font, Navigation + BottomNavigation; tạo repo Git | App chạy được, có thanh điều hướng, chuyển sáng/tối đúng màu     |
| **1. Tài khoản** (tuần 1–2)        | Splash, đăng ký, đăng nhập, quên mật khẩu, lưu `users`, điều hướng theo role                                                                                                                             | Đăng nhập 2 vai trò vào 2 giao diện khác nhau                    |
| **2. Sân** (tuần 2)                | Seed data; trang chủ danh sách sân, tìm kiếm, lọc theo môn; chi tiết sân; chủ sân thêm/sửa/xoá sân                                                                                                       | Xem được danh sách sân đẹp, lọc/tìm hoạt động                    |
| **3. Đặt sân realtime** (tuần 3)   | Lưới khung giờ realtime, chọn giờ, xác nhận, transaction slot lock, Lịch của tôi, hủy đặt                                                                                                                | 2 máy ảo: máy A đặt → máy B thấy ô đỏ ngay; không đặt trùng được |
| **4. Check-in QR** (tuần 4)        | Sinh QR cho sân (ZXing); màn quét CameraX + ML Kit; chọn ảnh từ thư viện; logic 7.3; chủ sân thấy check-in realtime                                                                                      | Quét QR → trạng thái đổi trên máy chủ sân ngay                   |
| **5. Hoàn thiện** (tuần 5)         | Thống kê chủ sân; thông báo nhắc giờ; cài đặt ngôn ngữ/giao diện; `values-en`, `values-night`; trạng thái rỗng/loading/lỗi; Security Rules; unit test                                                    | Đủ chức năng mục 5                                               |
| **6. Đóng gói & báo cáo** (tuần 6) | Build APK release có ký; link tải + mã QR link tải; chụp màn hình; viết báo cáo; làm slide; quay video demo                                                                                              | Đủ sản phẩm đầu ra mục 10                                        |

## 9. Danh sách màn hình

| #   | Màn hình                                | Vai trò    |
| --- | --------------------------------------- | ---------- |
| 1   | Splash                                  | Chung      |
| 2   | Đăng nhập / Đăng ký / Quên mật khẩu     | Chung      |
| 3   | Trang chủ – danh sách sân               | Người chơi |
| 4   | Chi tiết sân + lưới khung giờ realtime  | Người chơi |
| 5   | Xác nhận đặt sân                        | Người chơi |
| 6   | Lịch của tôi (Sắp tới / Đã qua)         | Người chơi |
| 7   | Quét QR check-in + màn hình thành công  | Người chơi |
| 8   | Quản lý sân (danh sách + form thêm/sửa) | Chủ sân    |
| 9   | Mã QR của sân                           | Chủ sân    |
| 10  | Lịch đặt hôm nay (realtime)             | Chủ sân    |
| 11  | Thống kê                                | Chủ sân    |
| 12  | Tài khoản & Cài đặt                     | Chung      |
| 13  | Tài khoản bị khoá / Đang chờ duyệt / Hồ sơ bị từ chối (gửi lại) | Chung / Chủ sân |
| 14  | Tổng quan (số liệu, doanh thu 7 ngày, hoạt động gần đây) | Admin |
| 15  | Duyệt chủ sân                           | Admin      |
| 16  | Người dùng (tìm kiếm, lọc)              | Admin      |
| 17  | Chi tiết người dùng (duyệt, khoá, ẩn/hiện sân) | Admin |

### 9.1. Kịch bản kiểm thử vai trò Admin
Dùng 2 máy (hoặc 1 máy ảo + 1 điện thoại): máy A đăng nhập `admin@sporthub.test`, máy B dùng cho chủ sân.

1. **Đăng ký chủ sân:** máy B đăng ký `test.owner1@sporthub.test`, chọn **Chủ sân**, điền Thông tin cụm sân → **Gửi hồ sơ** → vào màn **Đang chờ duyệt**.
2. **Admin thấy hồ sơ:** máy A, tab Tổng quan: ô "Chủ sân chờ duyệt" tăng 1 và viền vàng, tab Duyệt có huy hiệu đỏ, Hoạt động gần đây có "… gửi hồ sơ chủ sân". Bấm ô số liệu → sang tab Duyệt, lọc Chờ duyệt.
3. **Duyệt:** bấm **Duyệt** → xác nhận → Snackbar "Đã duyệt hồ sơ". Máy B tự chuyển sang giao diện chủ sân, không cần đăng nhập lại.
4. **Chủ sân thêm 2 sân:** máy B thêm 2 sân; cả 2 có chip **Đang hiện**; người chơi thấy 2 sân ở Trang chủ.
5. **Từ chối hồ sơ khác:** đăng ký `test.owner2@sporthub.test` là chủ sân. Máy A bấm **Từ chối** mà để trống lý do → báo lỗi bắt nhập; nhập lý do → xác nhận. Máy owner2 chuyển sang màn **Hồ sơ bị từ chối**, thấy lý do; bấm **Sửa và gửi lại** → về **Đang chờ duyệt**, hồ sơ lại xuất hiện ở tab Duyệt.
6. **Admin ẩn 1 sân:** máy A, Người dùng → test.owner1 → tắt công tắc 1 sân → xác nhận. Máy B thấy chip **Admin đã ẩn**; người chơi không còn thấy sân đó.
7. **Khoá chủ sân:** máy A bấm **Khoá tài khoản** → xác nhận. Máy B chuyển sang màn **Tài khoản bị khoá**; sân còn lại thành **Tạm ẩn**, người chơi không thấy sân nào của owner1. Công tắc sân trên máy A bị khoá.
8. **Mở khoá:** máy A bấm **Mở khoá tài khoản**. Máy B vào lại giao diện chủ sân; sân **Tạm ẩn** hiện lại, sân **Admin đã ẩn** vẫn ẩn.
9. **Kiểm tra phụ:** Admin không thấy nút khoá trên chính mình (tài khoản Admin không có trong danh sách Người dùng); người chơi bị khoá không vào được màn đặt sân; mọi thao tác trên đều có dòng trong Hoạt động gần đây.

## 10. Sản phẩm đầu ra

1. **Mã nguồn** Android Studio project (Java + XML), đã `Build › Clean Project`, nén `.zip`; kèm `firestore.rules` và `README.md` hướng dẫn chạy.
2. **File APK release** đã ký, kèm link tải (Google Drive hoặc GitHub Releases) và **mã QR trỏ tới link tải** để đưa vào slide.
3. **Báo cáo tiểu luận** theo cấu trúc giảng viên yêu cầu:
   1. Đặt vấn đề (lý do chọn đề tài, phát biểu bài toán, các việc cần làm)
   2. Cơ sở lý thuyết (Android, MVVM, Firebase Authentication, Cloud Firestore và realtime listener, transaction, ML Kit Barcode Scanning, CameraX, thuật toán kiểm tra trùng khoảng thời gian)
   3. Phân tích thiết kế (use case, sơ đồ hoạt động đặt sân và check-in, cấu trúc dữ liệu Firestore, thiết kế màn hình)
   4. Cài đặt chương trình (code chính + ảnh chụp màn hình + thuyết minh)
   5. Đánh giá, kết luận (kết quả đạt được, hạn chế, hướng phát triển)
4. **Ảnh chụp màn hình** đủ: dọc, sáng/tối, tiếng Việt/tiếng Anh.
5. **Slide thuyết trình** và **video demo** (2 máy ảo chạy song song để thể hiện realtime; quét QR check-in).

## 11. Phân công gợi ý (4 thành viên)

Chia theo **tính năng trọn vẹn** (mỗi người làm cả giao diện lẫn logic của phần mình) để ai cũng hiểu luồng dữ liệu khi vấn đáp:
- **TV1 (nhóm trưởng):** khởi tạo project, kiến trúc MVVM, Firebase, đặt sân realtime + transaction (giai đoạn 0, 3).
- **TV2:** tài khoản, cài đặt, đa ngôn ngữ, chế độ tối (giai đoạn 1, một phần 5).
- **TV3:** danh sách sân, chi tiết sân, chức năng chủ sân, thống kê (giai đoạn 2, một phần 5).
- **TV4:** check-in QR (CameraX + ML Kit + ZXing), thông báo (giai đoạn 4, một phần 5).
- **Cả nhóm:** test, báo cáo, slide, video demo (giai đoạn 6).

## 12. Hướng dẫn dành cho Claude Code

- Viết code Java rõ ràng, đặt tên tiếng Anh, chú thích tiếng Việt ở chỗ quan trọng (transaction, listener, xử lý QR) để sinh viên dễ giải thích khi vấn đáp.
- Không dùng Kotlin, Compose, Hilt/Dagger hay thư viện quá nâng cao; ưu tiên thứ sinh viên giải thích được.
- Gỡ listener Firestore đúng vòng đời (`ListenerRegistration.remove()` trong `onStop`/`onCleared`).
- Mọi thao tác Firebase phải có trạng thái loading và xử lý lỗi (Snackbar/Toast thân thiện).
- Sau mỗi giai đoạn: build thành công, liệt kê file đã tạo/sửa và cách kiểm tra trên máy ảo.
- Những bước cần người dùng tự làm trên Firebase Console (tạo project, tải `google-services.json`, bật Email/Password, tạo Firestore, dán Security Rules) thì ghi rõ từng bước, không tự giả định là đã xong.
- Máy phát triển: Windows, Android Studio bản mới nhất, máy ảo API 36 có Google Play. Project nên đặt ở đường dẫn không dấu, không khoảng trắng.
