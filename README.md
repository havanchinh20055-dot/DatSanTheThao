# SportHub

Ứng dụng Android đặt sân thể thao (bóng đá mini, cầu lông, pickleball, tennis) và check-in bằng mã QR tại sân, cập nhật theo thời gian thực. Dùng Google Firebase (Authentication, Cloud Firestore) và ML Kit.
Đồ án môn *Lập trình cho thiết bị di động*, Trường Đại học Kiến trúc Hà Nội, nhóm 8.

> **Đang làm lại theo kế hoạch mới: xong giai đoạn 2/6 (tài khoản, sân).** Đã có đăng ký theo vai trò, đăng nhập, quên mật khẩu, tab Tài khoản; chủ sân thêm/sửa/xóa sân; người chơi xem danh sách sân (tìm theo tên không cần dấu, lọc theo môn) và chi tiết sân. Đặt sân, check-in QR, thống kê vẫn hiển thị "Đang xây dựng". README đầy đủ (ảnh màn hình) sẽ có ở giai đoạn 6.

## Tài liệu

- [Kế hoạch thực hiện đồ án](docs/SportHub_KeHoach.md): đề tài, chức năng, CSDL, thuật toán, các giai đoạn.
- [Bản thiết kế](docs/superpowers/specs/2026-12-16-sporthub-design.md): những gì kế hoạch chưa nói rõ và các quyết định cách làm.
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

## Tài khoản demo

| Vai trò | Email | Mật khẩu |
|---|---|---|
| Người chơi | `player@sporthub.test` | `123456` |
| Chủ sân | `owner@sporthub.test` | `123456` |

Email đuôi `.test` không nhận được thư. Muốn thử **Quên mật khẩu** thật thì đăng ký thêm một tài khoản bằng email thật của bạn.

## Dữ liệu mẫu

Bản debug có nút tạo 8 sân mẫu ở Hà Nội (2 sân mỗi môn) cho chủ sân `owner@sporthub.test`:

1. Đăng nhập `owner@sporthub.test` → tab **Tài khoản** → **Tạo dữ liệu mẫu**.
2. Sân hiện ngay ở tab **Sân của tôi** của chủ sân và ở **Trang chủ** của người chơi.

Bấm lại lần nữa không tạo trùng: app chỉ thêm những sân mẫu còn thiếu (so theo tên). Nút này không có trong bản release.

## Thiết lập Firebase

App dùng project Firebase `sporthub-97e05` (file `app/google-services.json` đã có trong repo). Khi sửa luật bảo mật trong [firestore.rules](firestore.rules), phải đăng lại lên Firebase thì mới có hiệu lực:

1. [Firebase Console](https://console.firebase.google.com) → project **sporthub-97e05** → **Firestore Database** → tab **Rules**.
2. Xóa nội dung cũ, dán toàn bộ nội dung `firestore.rules`, bấm **Publish**.

Luật hiện có: mỗi người chỉ tạo/sửa hồ sơ của mình (`users`); mọi người đã đăng nhập xem được sân, chỉ tài khoản **chủ sân** tạo được sân của chính mình, chỉ chủ của sân sửa được sân đó và không đổi được chủ (`courts`). Không ai xóa hẳn sân: "Xóa sân" trong app chỉ đặt `active = false` để giữ lịch sử đặt sân.

> Giai đoạn 2 thêm luật cho `courts`. Nếu Trang chủ báo lỗi quyền truy cập thì là chưa đăng lại luật.

## Công nghệ

- Java 17, giao diện XML + View Binding, Material 3 (sáng/tối), minSdk 24, targetSdk 36.
- Kiến trúc MVVM: Activity/Fragment → ViewModel (LiveData) → Repository → Firebase.
- Điều hướng bằng Navigation Component + BottomNavigationView.
- Danh sách sân cập nhật theo thời gian thực (Firestore snapshot listener); ảnh sân tải bằng Glide, không có ảnh thì dùng bìa minh họa theo môn.
- Tiếng Việt (mặc định) và tiếng Anh.

## Bản cũ

Bản đầu tiên của nhóm ("Đặt Sân", chạy offline bằng SQLite) được giữ ở tag [`ban-offline-sqlite`](https://github.com/havanchinh20055-dot/DatSanTheThao/tree/ban-offline-sqlite).
