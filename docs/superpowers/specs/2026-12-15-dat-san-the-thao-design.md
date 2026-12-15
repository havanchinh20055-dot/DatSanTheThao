# Thiết kế: Ứng dụng đặt sân thể thao (Nhóm 8)

Ngày: 2026-12-15 · Người viết: Hà Văn Chính (cùng Claude) · Trạng thái: chờ duyệt

> Các mục ghi *(quyết định của người viết)* là chỗ Claude tự quyết khi Chính chưa nêu ý kiến; Chính có thể đổi.

## 1. Mục đích và bối cảnh

Đồ án cuối môn *Phát triển ứng dụng cho thiết bị di động* của nhóm 8 (Tạ Trần Đại Dương – nhóm trưởng, Hà Văn Chính, Nguyễn Minh Hiếu, Đỗ Thị Quỳnh Hương). Đề tài: **Xây dựng ứng dụng đặt sân thể thao**, gồm năm nhóm chức năng do nhóm đăng ký:

1. Đăng ký / đăng nhập / quên mật khẩu, phân quyền người chơi và chủ sân.
2. Xem danh sách sân, tìm kiếm, lọc theo môn, xem chi tiết sân.
3. Đặt sân theo khung giờ; trạng thái sân trống / đã đặt cập nhật theo thời gian.
4. Quét mã QR tại sân để check-in.
5. Chủ sân quản lý sân, lịch đặt và thống kê doanh thu.

Cách làm việc: Chính làm một mình bản đầu tiên đủ cả năm nhóm chức năng; các thành viên khác bổ sung sau. Vì vậy code phải dễ đọc, dễ chia việc, và dùng đúng những gì môn học dạy để cả nhóm bảo vệ được.

**Ưu tiên số một là giao diện và trải nghiệm (UI/UX).** Backend để đơn giản: bản này chạy **hoàn toàn offline**; sau này có thể cân nhắc chuyển sang dịch vụ online.

## 2. Mục tiêu, không làm, và những điều phải tránh

**Mục tiêu**
- Đủ năm nhóm chức năng ở trên, chạy ổn định trên máy ảo và điện thoại thật.
- Giao diện đẹp, nhất quán, có **chế độ sáng và tối** với nút đổi chế độ.
- Có dữ liệu mẫu phong phú để demo ngay sau khi cài.
- Mã nguồn chia theo chức năng, có README, đưa lên git khi xong.

**Không làm trong bản này** (để nhóm bổ sung sau nếu muốn)
- Đồng bộ online giữa nhiều máy, máy chủ, Firebase.
- Thanh toán trong app (kể cả thanh toán giả).
- Viết đánh giá / chấm sao sân (điểm sao chỉ là dữ liệu mẫu để hiển thị).
- Bản đồ, GPS, khoảng cách thật.
- Vai trò quản trị viên (admin), chat, đa ngôn ngữ (chỉ tiếng Việt).
- "Vé QR" do chủ sân quét (cách 2) – chỉ chừa chỗ trong thiết kế.

**Phải tránh (dù chạy được vẫn coi là hỏng)**
- Giao diện trông như mẫu mặc định của Android Studio.
- App bị crash hoặc treo khi demo.
- Code mà nhóm không giải thích được: **không** Kotlin, **không** Room, **không** Hilt/Dagger, **không** RxJava.
- Luồng thanh toán giả gây hiểu nhầm.

## 3. Ràng buộc kỹ thuật

- **Java 17 + giao diện XML + SQLite viết tay** (`SQLiteOpenHelper`, `ContentValues`, `Cursor`, `rawQuery` có tham số `?`) – giống Lab 04.
- Material Components (Material 3), ConstraintLayout, RecyclerView.
- Thư viện ngoài được dùng: **ZXing** (`com.journeyapps:zxing-android-embedded` để quét bằng camera, `com.google.zxing:core` để tạo mã và đọc mã từ ảnh), `androidx.core:core-splashscreen`. Thêm thư viện khác phải có lý do rõ.
- Máy phát triển: Windows; Android Studio ở `D:\Android Studio`; SDK ở `D:\AndroidSDK`; Gradle cache ở `D:\GradleCache`. Máy ảo dùng **Medium_Phone_API_36** (ảnh hệ thống API 37 trên máy bị hỏng).
- Gradle daemon phải chạy bằng JDK của Android Studio: file `gradle/gradle-daemon-jvm.properties` có `toolchainVendor=JETBRAINS` (tránh lỗi `jlink` do JRE của extension Java trong VS Code).
- Khung project lấy từ project mẫu đã build được trên máy này (AGP 9.5, Gradle 9.6, compileSdk/targetSdk 37).
- **minSdk 26** (Android 8.0) – đủ để dùng Database Inspector như Lab 04 yêu cầu. *(quyết định của người viết)*
- Thư mục dự án: `D:\DatSanTheThao`. Package: `vn.edu.hau.datsan`. Tên hiển thị: **"Đặt Sân"**. *(quyết định của người viết)*

## 4. Các phương án đã cân nhắc

| Phương án | Ưu | Nhược |
|---|---|---|
| **A. Java + XML + SQLite viết tay** *(đã chọn)* | Đúng nội dung môn học; cả nhóm đọc và bảo vệ được; Material 3 vẫn cho giao diện đẹp | Nhiều code hơn; hiệu ứng phức tạp tốn công |
| B. Kotlin + Jetpack Compose + Room | Hiện đại, làm giao diện và hiệu ứng dễ nhất | Lệch môn học; cả nhóm phải học Kotlin; khó bảo vệ |
| C. Java + XML + Room | Ít lỗi SQL | Che mất `SQLiteOpenHelper`/`Cursor` mà thầy dạy và hay hỏi |

Lý do chọn A: điểm đồ án phụ thuộc vào việc cả nhóm hiểu và bảo vệ được code; giao diện đẹp vẫn đạt được bằng Material 3.

Về QR check-in đã chọn **cách 1: người chơi quét mã QR dán tại sân** (chạy offline trên một máy). Cách 2 (vé QR, chủ sân quét) cần dữ liệu dùng chung giữa hai máy nên để dành cho khi có online.

## 5. Giao diện và trải nghiệm

### 5.1 Phong cách
- **Chế độ sáng ("Sân cỏ")**: nền `#F4F8F3`, màu chính xanh lá `#16A34A` (đậm `#15803D`, nhạt `#DCFCE7`), chữ `#14231A`, thẻ trắng bo góc 16–20dp, bóng đổ nhẹ.
- **Chế độ tối ("Đêm thi đấu")**: nền `#0E1113`, bề mặt `#171B1E` viền `#23292D`, màu nhấn xanh neon `#C6F432` (chữ trên nền neon là màu nền tối), chữ `#F2F5F3`.
- Màu trạng thái dùng chung: chờ (vàng `#B45309` trên `#FEF3C7`), đã đến (xanh), vắng mặt / hủy (đỏ `#B91C1C` trên `#FEE2E2`), đều có biến thể tối.
- Phông chữ **Be Vietnam Pro** (giấy phép OFL, đóng gói trong `res/font`), đậm 800 cho tiêu đề.
- Biểu tượng: vector Material Symbols (không dùng emoji trong app thật).
- Dùng theme Material 3 `DayNight`; màu đặt trong `values/colors.xml` và `values-night/colors.xml`.
- **Đổi chế độ**: trong trang Tài khoản có 3 lựa chọn *Theo hệ thống / Sáng / Tối*, lưu lại trong SharedPreferences, áp dụng ngay bằng `AppCompatDelegate.setDefaultNightMode`.
- Bản phác giao diện (đã duyệt) nằm trong `.superpowers/brainstorm/…/content/`: `visual-style.html`, `player-flow.html`, `owner-flow.html`.

### 5.2 Nguyên tắc trải nghiệm
- Mỗi màn hình có trạng thái **rỗng** (hình minh họa + câu hướng dẫn + nút hành động) và trạng thái **lỗi** rõ ràng.
- Lỗi nhập liệu hiện ngay dưới ô nhập (`TextInputLayout`), không chỉ dùng Toast.
- Thao tác phá hủy (hủy lượt đặt, xóa sân) luôn có hộp thoại xác nhận.
- Thông báo kết quả bằng Snackbar; check-in thành công có rung nhẹ và thẻ xác nhận.
- Chuyển cảnh có hiệu ứng Material (ví dụ: thẻ sân mở rộng thành trang chi tiết); nút bấm có hiệu ứng gợn sóng; vùng chạm tối thiểu 48dp.
- Hiển thị tràn viền (edge-to-edge) đúng cách với `WindowInsets` (targetSdk 37 bắt buộc).
- Màn hình khởi động (Splash) dùng `core-splashscreen`.
- Ảnh sân: nếu chủ sân chưa chọn ảnh thì dùng **bìa minh họa** (dải màu + hình vẽ vector của môn). Dữ liệu mẫu dùng bìa minh họa; nhóm có thể thay bằng ảnh thật sau (cần có quyền sử dụng ảnh).

## 6. Chức năng chi tiết

### 6.1 Tài khoản và phân quyền
- **Đăng ký**: họ tên, số điện thoại (duy nhất), email (duy nhất), mật khẩu (tối thiểu 6 ký tự, nhập lại để xác nhận), vai trò *Người chơi* hoặc *Chủ sân*. Một tài khoản chỉ có một vai trò.
- **Đăng nhập**: bằng số điện thoại **hoặc** email + mật khẩu. Form có lựa chọn vai trò; nếu vai trò chọn không khớp tài khoản thì báo rõ ("Tài khoản này là tài khoản Chủ sân").
- Đăng nhập xong vào thẳng giao diện của vai trò; lần sau mở app tự vào (lưu phiên trong SharedPreferences) cho tới khi đăng xuất.
- Mật khẩu lưu dạng **băm SHA-256 kèm salt ngẫu nhiên** (`MessageDigest`), không lưu chữ thường.
- **Quên mật khẩu** (giả lập OTP, chạy offline): nhập số điện thoại hoặc email → app tạo mã 6 số, hiệu lực 5 phút, **hiện trong thông báo của điện thoại** → nhập mã → đặt mật khẩu mới. Trên Android 13+ cần quyền thông báo; nếu người dùng từ chối thì hiện mã trong hộp thoại thay thế. Nhập sai 5 lần thì phải lấy mã mới.

### 6.2 Người chơi
Thanh điều hướng dưới: **Trang chủ · Lịch đặt · [nút Quét QR nổi ở giữa] · Yêu thích · Tài khoản**.

- **Trang chủ**: lời chào theo buổi; ô tìm kiếm (theo tên hoặc địa chỉ); chip lọc theo môn (Tất cả, Bóng đá, Cầu lông, Tennis, Pickleball); danh sách thẻ sân (bìa, tên, quận/địa chỉ, điểm sao, giá từ, số khung còn trống hôm nay). Bảng lọc trượt từ dưới lên: khoảng giá, "còn trống hôm nay", sắp xếp (giá tăng / giảm, điểm sao). Không hiển thị khoảng cách (không có GPS).
- Sân đang **tạm đóng** không xuất hiện trong danh sách và kết quả tìm kiếm của người chơi. Nhưng nếu người chơi mở sân đó từ **Yêu thích** hoặc từ **vé cũ**, trang chi tiết vẫn mở, có nhãn "Tạm đóng" và nút Đặt sân bị khóa; trong Yêu thích thẻ sân hiện mờ kèm nhãn "Tạm đóng". Lượt đã đặt ở sân tạm đóng **vẫn check-in được** bằng QR. Sân đã xóa thì biến mất khỏi Yêu thích. *(quyết định của người viết)*
- **Chi tiết sân**: bìa lớn, nút quay lại và yêu thích, tên, điểm sao, địa chỉ, loại sân, tiện ích, giá giờ thường và giờ vàng, tóm tắt "hôm nay còn X khung, gần nhất HH:00", nút **Đặt sân**.
- **Đặt sân**:
  - Dải 7 ngày (hôm nay + 6 ngày tới).
  - Lưới khung 1 giờ từ **06:00 đến 23:00** (khung cuối 22:00–23:00).
  - Trạng thái khung: *trống*, *đã đặt* (bởi người khác), *của bạn*, *đã qua* (mờ, không chọn được), *đang chọn*.
  - Chọn được **nhiều khung liền nhau** trong cùng một ngày (không liền nhau thì báo).
  - **Khung đã qua tự cập nhật theo đồng hồ**: màn hình tự làm mới mỗi phút khi đang mở; một khung coi là đã qua khi giờ hiện tại ≥ giờ bắt đầu của khung.
  - Thanh dưới hiện số giờ, khoảng giờ và tổng tiền; bấm **Tiếp tục** → bảng xác nhận (sân, ngày, giờ, tiền từng khung, tổng, ghi chú "Thanh toán tại sân") → **Xác nhận đặt**.
  - Khi lưu, kiểm tra lại trong một transaction rằng các khung vẫn trống (tránh trùng); nếu bị trùng thì báo và làm mới lưới.
  - Đặt xong trạng thái là **Đã đặt** ngay (không có bước chủ sân duyệt).
- **Giá**: mỗi khung tính riêng; khung bắt đầu trong **17:00–21:00** (tức 17h–22h) tính giá giờ vàng, còn lại giá thường. Tổng = cộng các khung.
- **Lịch đặt của tôi**: 3 tab *Sắp tới / Đã qua / Đã hủy*, hiển thị dạng "vé".
  - Hủy được nếu còn **hơn 2 giờ** trước giờ bắt đầu (có hộp thoại xác nhận).
  - Nút **Quét QR** trên vé chỉ bật từ **15 phút trước giờ bắt đầu đến hết giờ kết thúc**.
- **Yêu thích**: thêm/bỏ từ thẻ sân hoặc trang chi tiết; danh sách riêng.
- **Tài khoản**: thông tin cá nhân (sửa họ tên, số điện thoại), đổi mật khẩu, chế độ sáng/tối, đăng xuất.

### 6.3 Quét QR check-in (cách 1)
- Mỗi sân có một **mã QR cố định**: nội dung `DATSAN|COURT|<court_id>|<qr_token>` (`qr_token` là chuỗi ngẫu nhiên tạo khi tạo sân, để mã không đoán được từ số id).
- Người chơi mở màn quét (từ nút giữa thanh dưới hoặc từ vé), quét bằng camera **hoặc chọn ảnh QR từ thư viện** (để demo trên máy ảo).
- Xử lý:
  - Mã không đúng định dạng / không có sân → "Mã QR không hợp lệ".
  - Có lượt đặt của người này ở sân này, trạng thái *Đã đặt*, và thời điểm hiện tại nằm trong [bắt đầu − 15 phút, kết thúc) → chuyển sang **Đã check-in**, ghi thời gian, hiện thẻ "Check-in thành công" + rung nhẹ.
  - Có lượt đặt nhưng còn sớm → "Còn sớm, bạn có thể check-in từ HH:mm".
  - Đã check-in rồi → báo đã check-in lúc HH:mm.
  - Không có lượt đặt phù hợp hôm nay ở sân này → "Bạn không có lượt đặt nào ở sân này lúc này" kèm nút "Đặt sân này" (mở trang chi tiết sân; nếu sân tạm đóng thì không hiện nút này).
  - Sân đã xóa → coi như mã không hợp lệ.
  - Nếu một lượt đặt gồm nhiều khung liền nhau thì check-in một lần cho cả lượt.
- Cần quyền camera; nếu bị từ chối thì vẫn dùng được nút chọn ảnh.

### 6.4 Chủ sân
Thanh điều hướng dưới: **Tổng quan · Lịch đặt · Sân của tôi · Thống kê · Tài khoản**.

- **Tổng quan**: doanh thu hôm nay (so với cùng thứ tuần trước), số lượt đặt hôm nay, số đã đến / tổng lượt đã tới giờ, danh sách lượt sắp diễn ra trong ngày.
- **Sân của tôi**:
  - Danh sách sân của chủ này; công tắc **Tạm đóng / Mở** (tạm đóng: người chơi không thấy và không đặt được; lượt đã đặt giữ nguyên).
  - **Thêm / sửa sân**: ảnh (chọn từ thư viện, sao chép vào bộ nhớ riêng của app), tên, môn, loại sân (chọn theo môn, ví dụ "Sân 5 người"), địa chỉ, quận, giá giờ thường, giá giờ vàng (≥ giá thường), tiện ích (chọn nhiều: gửi xe, đèn đêm, phòng tắm, nước uống, cho thuê dụng cụ, wifi).
  - **Xóa sân**: chỉ khi không còn lượt *Đã đặt* sắp tới; nếu còn thì gợi ý tạm đóng. Xóa là **xóa mềm** (đặt `is_deleted = 1`): sân biến mất khỏi mọi danh sách và không đặt/quét được nữa, nhưng **lịch sử đặt và doanh thu cũ vẫn giữ** để số liệu thống kê đã xem không bị thay đổi; trong bảng xếp hạng sân đã xóa ghi "(đã xóa)". *(quyết định của người viết)*
  - Giờ mở cửa chung cho mọi sân: 06:00–23:00.
- **Mã QR của sân**: hiển thị mã lớn kèm tên sân; nút **Lưu ảnh vào máy** (thư mục Ảnh) và **Chia sẻ** (để in).
- **Lịch đặt**: dải ngày (có thể lùi về quá khứ); lưới *giờ × sân*, mỗi ô có màu theo trạng thái. Bấm ô → bảng chi tiết: khách (họ tên, số điện thoại), giờ, tiền, trạng thái; hành động **Check-in hộ** (khi đang trong khung check-in) và **Hủy lượt đặt** (chỉ với lượt chưa diễn ra; có xác nhận).
- **Thống kê doanh thu**:
  - Chọn kỳ: *7 ngày / Tháng / Năm*. Tổng doanh thu kỳ này và % so với kỳ trước liền kề.
  - Biểu đồ cột (7 ngày: theo ngày; Tháng: theo ngày trong tháng hoặc theo tuần; Năm: theo tháng), cột cao nhất được tô màu nhấn; vẽ bằng **View tự viết** (Canvas), có hiệu ứng mọc cột, chạm vào cột hiện giá trị.
  - Xếp hạng sân theo doanh thu; tỉ lệ lấp đầy; tỉ lệ vắng mặt.
  - **Doanh thu chỉ tính lượt đã check-in**, tính theo **ngày chơi** (`date` của lượt đặt).
  - **Cách tính kỳ** *(quyết định của người viết)*:
    - *7 ngày*: 7 ngày gần nhất tính cả hôm nay; so với 7 ngày liền trước đó.
    - *Tháng*: từ ngày 1 của tháng này đến hôm nay; so với **cùng khoảng ngày** của tháng trước (ví dụ 1–15/12 so với 1–15/11), để so sánh công bằng khi tháng chưa hết. Biểu đồ: mỗi cột một ngày của tháng (cả các ngày chưa tới, để trống).
    - *Năm*: từ 1/1 đến hôm nay; so với cùng khoảng của năm trước. Biểu đồ: mỗi cột một tháng.
    - Kỳ trước không có doanh thu thì hiện "—" thay vì %.
  - **Tỉ lệ lấp đầy** = tổng số giờ của các lượt **không bị hủy** trong kỳ ÷ (số sân chưa bị xóa × 17 giờ × số ngày của kỳ đã trôi qua, tính cả hôm nay). Sân tạm đóng vẫn tính ở mẫu số (không lưu lịch sử đóng/mở), nên tỉ lệ không bao giờ vượt 100%. *(quyết định của người viết)*
  - **Tỉ lệ vắng mặt** = số lượt vắng mặt ÷ (số lượt đã check-in + số lượt vắng mặt), chỉ xét các lượt đã kết thúc trong kỳ. *(quyết định của người viết)*

### 6.5 Trạng thái lượt đặt
- Lưu trong CSDL: `BOOKED` (Đã đặt), `CHECKED_IN` (Đã check-in), `CANCELLED` (Đã hủy, ghi rõ ai hủy: người chơi hay chủ sân).
- **Vắng mặt** là trạng thái **suy ra**, không lưu: `BOOKED` và giờ kết thúc đã qua.
- "Chờ" trên giao diện chủ sân = `BOOKED` chưa tới giờ kết thúc.

## 7. Dữ liệu

### 7.1 Bảng (SQLite, tệp `datsan.db`, phiên bản 1)

```
users(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  full_name TEXT NOT NULL,
  phone TEXT NOT NULL UNIQUE,
  email TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  password_salt TEXT NOT NULL,
  role TEXT NOT NULL,            -- 'PLAYER' | 'OWNER'
  created_at INTEGER NOT NULL    -- epoch millis
)

courts(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  owner_id INTEGER NOT NULL REFERENCES users(id),
  name TEXT NOT NULL,
  sport TEXT NOT NULL,           -- 'FOOTBALL' | 'BADMINTON' | 'TENNIS' | 'PICKLEBALL'
  court_type TEXT,               -- ví dụ 'Sân 5 người'
  address TEXT NOT NULL,
  district TEXT,
  price_normal INTEGER NOT NULL, -- đồng / giờ
  price_peak INTEGER NOT NULL,   -- đồng / giờ, khung 17h–22h
  amenities TEXT,                -- danh sách mã cách nhau dấu phẩy
  image_path TEXT,               -- null = dùng bìa minh họa
  rating REAL,                   -- chỉ là dữ liệu mẫu
  rating_count INTEGER,
  is_open INTEGER NOT NULL DEFAULT 1,
  is_deleted INTEGER NOT NULL DEFAULT 0,  -- xóa mềm, giữ lịch sử
  qr_token TEXT NOT NULL UNIQUE,
  created_at INTEGER NOT NULL
)

bookings(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  court_id INTEGER NOT NULL REFERENCES courts(id),
  user_id INTEGER NOT NULL REFERENCES users(id),
  date TEXT NOT NULL,            -- 'yyyy-MM-dd'
  start_hour INTEGER NOT NULL,   -- 6..22
  end_hour INTEGER NOT NULL,     -- 7..23, > start_hour
  total_price INTEGER NOT NULL,
  status TEXT NOT NULL,          -- 'BOOKED' | 'CHECKED_IN' | 'CANCELLED'
  cancelled_by TEXT,             -- 'PLAYER' | 'OWNER'
  created_at INTEGER NOT NULL,
  checked_in_at INTEGER,
  cancelled_at INTEGER
)
-- chỉ mục: bookings(court_id, date), bookings(user_id, date)

favorites(
  user_id INTEGER NOT NULL REFERENCES users(id),
  court_id INTEGER NOT NULL REFERENCES courts(id),
  created_at INTEGER NOT NULL,
  PRIMARY KEY(user_id, court_id)
)

password_resets(
  user_id INTEGER PRIMARY KEY REFERENCES users(id),
  code_hash TEXT NOT NULL,
  expires_at INTEGER NOT NULL,
  attempts INTEGER NOT NULL DEFAULT 0
)
```

- Quy tắc không trùng: hai lượt đặt **không bị hủy** của cùng sân, cùng ngày không được giao nhau về giờ; kiểm tra trong transaction khi tạo.
- Bật khóa ngoại (`PRAGMA foreign_keys=ON` trong `onConfigure`).
- Thời gian dùng giờ máy, múi giờ của máy.

### 7.2 Dữ liệu mẫu (tạo trong `onCreate` lần đầu)
- 2 chủ sân, 4 người chơi; mật khẩu demo ghi trong README (ví dụ chủ sân `0900000001` / `123456`).
- Khoảng 10 sân thuộc 4 môn, ở vài quận Hà Nội, giá hợp lý; vài sân của mỗi chủ; 1 sân tạm đóng.
- Lịch sử đặt sân khoảng **3 tháng trước** đến **7 ngày tới**, phân bổ giống thật (tối và cuối tuần đông hơn), trộn các trạng thái đã check-in / vắng mặt / đã hủy, để biểu đồ và tỉ lệ có số liệu. Sinh bằng bộ sinh ngẫu nhiên có **seed cố định** để lần cài nào cũng ra cùng dữ liệu; ngày được tính tương đối so với ngày cài.

## 8. Cấu trúc mã nguồn

Chia theo chức năng để mỗi thành viên nhận một phần:

```
vn.edu.hau.datsan
├── data
│   ├── db        AppDatabase (SQLiteOpenHelper), DbContract (tên bảng/cột), SeedData
│   ├── model     User, Court, Booking, Sport, BookingStatus, ...
│   └── repo      UserRepository, CourtRepository, BookingRepository, FavoriteRepository
│                 (interface) + SqliteUserRepository, ... (cài đặt bằng SQLite)
├── ui
│   ├── auth      Splash, Login, Register, ForgotPassword
│   ├── player    PlayerMainActivity + Home, MyBookings, Favorites; CourtDetail; Booking (lưới giờ)
│   ├── scan      ScanActivity (camera + chọn ảnh), xử lý check-in
│   ├── owner     OwnerMainActivity + Dashboard, Schedule, MyCourts, Stats; CourtEdit; CourtQr
│   └── common    AccountFragment (dùng chung), RevenueBarChartView, EmptyStateView, adapters dùng chung
└── util          PriceCalculator, TimeUtils, PasswordHasher, QrUtils, SessionManager,
                  ThemeManager, OtpNotifier, ServiceLocator (tạo repository)
```

- **Repository là interface**; giao diện chỉ gọi repository, không gọi thẳng SQL. Muốn chuyển sang online sau này chỉ cần viết cài đặt mới (ví dụ `FirebaseCourtRepository`) và đổi trong `ServiceLocator`.
- Mỗi vai trò dùng **một Activity chính + Fragment** cho các tab của thanh điều hướng dưới; các màn hình sâu (chi tiết sân, đặt sân, sửa sân, mã QR, quét) là Activity riêng hoặc bottom sheet.
- Truy vấn chạy trên luồng chính giống Lab 04 (dữ liệu nhỏ); riêng **tạo dữ liệu mẫu lần đầu** chạy nền trong lúc hiện màn khởi động. *(quyết định của người viết – giữ code đơn giản để nhóm dễ đọc)*
- Logic thuần (tính giá, khung giờ trống, cửa sổ check-in, băm mật khẩu, phân tích nội dung QR) để trong lớp riêng không phụ thuộc Android, có **unit test JUnit**.

## 9. Kiểm thử và hoàn thiện
- Unit test cho logic thuần ở mục 8.
- Kịch bản thử thủ công trên máy ảo cho từng chức năng (đăng ký → đăng nhập → tìm → đặt → hủy → check-in bằng ảnh QR → chủ sân xem lịch, check-in hộ, thống kê; đổi sáng/tối ở mọi màn hình).
- Kiểm tra trạng thái rỗng và lỗi; xoay màn hình không mất dữ liệu đang nhập ở các form chính.

## 10. Bàn giao và git
- `README.md`: giới thiệu, ảnh chụp màn hình, tài khoản demo, cách mở bằng Android Studio, cách chạy, cấu trúc thư mục và gợi ý chia việc cho nhóm.
- `.gitignore` chuẩn Android (bỏ `build/`, `.gradle/`, `local.properties`, `.superpowers/`, `.idea/` trừ các file cần chia sẻ).
- Tạo repo và push khi bản đầu hoàn chỉnh (chi tiết tài khoản GitHub, tên repo, công khai/riêng tư sẽ hỏi lúc đó).

## 11. Để người làm tự quyết
- Tên lớp, tên file layout, cách tổ chức adapter.
- Hiệu ứng chuyển cảnh cụ thể, thời lượng animation.
- Hình minh họa cho trạng thái rỗng và bìa sân (vector tự vẽ hoặc từ nguồn có giấy phép phù hợp).
- Nội dung dữ liệu mẫu cụ thể (tên sân, địa chỉ, giá) miễn là hợp lý và không dùng tên thương hiệu có thật.
- Thứ tự làm các phần, miễn là mỗi bước đều build và chạy được.
