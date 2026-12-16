# Đặt Sân Thể Thao

Ứng dụng Android đặt sân thể thao (bóng đá, cầu lông, tennis, pickleball) cho hai vai trò: **người chơi** và **chủ sân**.
Đồ án cuối môn *Phát triển ứng dụng cho thiết bị di động*, Đại học Kiến trúc Hà Nội, nhóm 8.

Bản hiện tại chạy **hoàn toàn offline**: dữ liệu nằm trong SQLite trên máy, không cần server hay tài khoản dịch vụ nào.

| Người chơi | Chủ sân |
|---|---|
| <img src="docs/screenshots/light-02-trang-chu.png" width="240"> <img src="docs/screenshots/dark-04-chon-gio.png" width="240"> | <img src="docs/screenshots/light-07-chu-san-lich-dat.png" width="240"> <img src="docs/screenshots/dark-09-chu-san-thong-ke.png" width="240"> |

Toàn bộ ảnh ở cả hai chế độ sáng/tối nằm trong [docs/screenshots/](docs/screenshots/).

## Chức năng

**Chung**
- Đăng ký, đăng nhập theo vai trò, quên mật khẩu (mã 6 số gửi qua thông báo trên máy, hết hạn sau 5 phút).
- Tài khoản: sửa hồ sơ, đổi mật khẩu, chọn giao diện *Theo hệ thống / Sáng / Tối*, đăng xuất.

**Người chơi**
- Danh sách sân, tìm theo tên/địa chỉ/quận (gõ không dấu vẫn tìm được), lọc theo môn, sân yêu thích.
- Chi tiết sân; đặt theo khung giờ trong 7 ngày tới, thấy ngay khung trống/đã đặt/giờ vàng.
- Lịch đặt của tôi: Sắp tới / Đã qua / Đã hủy; hủy miễn phí trước giờ chơi 2 tiếng.
- Check-in tại sân: quét mã QR dán ở sân bằng camera, hoặc chọn ảnh QR trong thư viện.

**Chủ sân**
- Tổng quan hôm nay: doanh thu (so với cùng thứ tuần trước), số lượt, đã check-in, các lượt sắp diễn ra.
- Lịch đặt dạng lưới giờ × sân, lùi xem 30 ngày trước; bấm một ô để gọi khách, check-in hộ hoặc hủy lượt.
- Sân của tôi: thêm/sửa/xóa sân, ảnh sân, giá giờ thường và giờ vàng, tạm đóng sân; mã QR của từng sân (lưu ảnh để in, chia sẻ).
- Thống kê: doanh thu 7 ngày / tháng / năm, biểu đồ cột, xếp hạng sân, tỉ lệ lấp đầy và vắng mặt.

## Tài khoản demo

Mật khẩu của tất cả tài khoản: `123456`

| Vai trò | Họ tên | Số điện thoại | Email |
|---|---|---|---|
| Chủ sân | Nguyễn Văn An | 0900000001 | an.chusan@datsan.vn |
| Chủ sân | Trần Thị Bình | 0900000002 | binh.chusan@datsan.vn |
| Người chơi | Hà Văn Chính | 0911111111 | chinh@datsan.vn |
| Người chơi | Phạm Thu Trang | 0922222222 | trang@datsan.vn |
| Người chơi | Lê Đức Mạnh | 0933333333 | manh@datsan.vn |
| Người chơi | Vũ Hoàng Long | 0944444444 | long@datsan.vn |

Dữ liệu mẫu (sân, lượt đặt khoảng 3 tháng gần đây) được tạo ở lần mở app đầu tiên, tính theo ngày hôm đó.
Muốn làm lại từ đầu: *Cài đặt → Ứng dụng → Đặt Sân → Bộ nhớ → Xóa dữ liệu*.

## Mở và chạy

Cần **Android Studio** bản mới (dự án dùng AGP 9.5, Gradle 9.6, JDK 17 đi kèm Android Studio), Android SDK 37.

1. Android Studio → *File → Open* → chọn thư mục dự án → chờ Gradle sync xong.
2. Tạo máy ảo ở *Device Manager* (Android 8.0 / API 26 trở lên, nên dùng API 34+), hoặc cắm điện thoại thật đã bật USB debugging.
3. Bấm **Run ▶** (cấu hình `app`).

Dòng lệnh (Windows):

```bat
gradlew.bat assembleDebug          :: tạo APK ở app\build\outputs\apk\debug\
gradlew.bat testDebugUnitTest      :: chạy unit test
```

### Thử check-in bằng QR trên máy ảo

Máy ảo không dễ quét QR bằng camera, nên dùng cách chọn ảnh:

1. Đăng nhập chủ sân → *Sân của tôi* → **Mã QR** của một sân → **Lưu ảnh vào máy**.
2. Đăng nhập người chơi có lượt đặt ở sân đó, trong khoảng từ 15 phút trước giờ chơi đến hết giờ.
3. Bấm nút quét QR ở giữa thanh dưới → biểu tượng ảnh → chọn ảnh mã QR vừa lưu.

## Công nghệ

- Java 17, giao diện XML, Material Components 3 (DayNight), minSdk 26, targetSdk 37.
- SQLite qua `SQLiteOpenHelper`, các repository được lấy qua `ServiceLocator`.
- Quét và tạo QR bằng ZXing (`zxing-android-embedded`).
- Biểu đồ doanh thu tự vẽ bằng Canvas, không dùng thư viện biểu đồ.
- Logic thuần (giá tiền, luật giờ, thống kê, kiểm tra form, mã QR…) có unit test JUnit trong `app/src/test`.

## Cấu trúc thư mục

```
app/src/main/java/vn/edu/hau/datsan/
├── data/
│   ├── db/            AppDatabase + DbContract (schema), SeedData (dữ liệu mẫu)
│   ├── model/         Court, Booking, User, … (đối tượng dữ liệu)
│   └── repo/          interface repository; repo/sqlite/ là bản cài đặt bằng SQLite
├── stats/             Kỳ thống kê (7 ngày/tháng/năm), chữ và nhãn cho màn thống kê
├── ui/
│   ├── auth/          Splash, đăng nhập, đăng ký, quên mật khẩu
│   ├── player/        Trang chủ, chi tiết sân, đặt sân, lịch đặt của tôi, yêu thích
│   ├── owner/         Tổng quan, lịch đặt, sân của tôi, sửa sân, mã QR, thống kê
│   ├── scan/          Màn quét QR và thẻ kết quả check-in
│   └── common/        Phần dùng chung: tài khoản, dải ngày, biểu đồ, trạng thái rỗng, …
└── util/              Tiền tệ, ngày giờ, luật giờ chơi, băm mật khẩu, QR, giao diện sáng/tối
app/src/test/          Unit test
docs/superpowers/      Bản thiết kế (specs) và kế hoạch thực hiện (plans)
docs/screenshots/      Ảnh màn hình sáng/tối
```

Muốn thay SQLite bằng dịch vụ online sau này: viết lớp mới cài đặt các interface trong `data/repo/`, rồi đổi chỗ khởi tạo trong `util/ServiceLocator.java`. Phần giao diện không phải sửa.

## Gợi ý chia việc cho nhóm

Bản này do một người dựng trước để cả nhóm có nền chung. Một cách chia phần tiếp theo cho 4 người:

| Thành viên | Phần phụ trách | Việc có thể làm tiếp |
|---|---|---|
| 1 | Người chơi: tìm và đặt sân | Lọc theo quận/giá, sắp xếp, đánh giá sân sau khi chơi |
| 2 | Chủ sân: quản lý sân và lịch | Giờ mở cửa riêng từng sân, khóa khung giờ bảo trì, nhiều ảnh cho một sân |
| 3 | Check-in và thống kê | Xuất báo cáo doanh thu (CSV/PDF), thống kê theo khung giờ đông khách |
| 4 | Kiểm thử, tài liệu, bản online | Viết thêm test, báo cáo đồ án, thử chuyển dữ liệu lên Firebase |

Cả nhóm làm việc theo [Hướng dẫn Git](docs/HUONG_DAN_GIT.md): mỗi việc một nhánh, vào `main` qua Pull Request.

## Ghi chú về bản offline

- Mỗi máy có một cơ sở dữ liệu riêng: người chơi và chủ sân chỉ "thấy nhau" khi dùng **cùng một máy**, ví dụ đăng xuất rồi đăng nhập tài khoản kia.
- Mã đặt lại mật khẩu hiện bằng thông báo trên máy, thay cho SMS hoặc email.
- Thanh toán là *trả tại sân*; doanh thu chỉ tính các lượt đã check-in.
- Chủ sân hủy lượt thì người chơi thấy lượt đó ở tab *Đã hủy*; bản offline chưa có thông báo đẩy.
