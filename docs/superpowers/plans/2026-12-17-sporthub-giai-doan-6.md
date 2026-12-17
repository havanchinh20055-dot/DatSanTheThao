# SportHub – Giai đoạn 6 (Đóng gói) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Có file APK release đã ký, tải được qua GitHub Releases kèm mã QR trỏ tới link tải; ảnh chụp màn hình mới; README hoàn chỉnh.

**Architecture:** Ký bản release bằng `signingConfigs` đọc `keystore.properties` ở gốc repo (cả keystore và file mật khẩu đều đã gitignore). Thiếu `keystore.properties` thì bản release không ký (máy khác vẫn build debug bình thường). Ảnh chụp từ chính bản release trên máy ảo. Bản phát hành `v1.0` tạo trên GitHub từ `main` sau khi merge.

**Tech Stack:** như giai đoạn 5; `keytool` và `apksigner` của JDK / Android SDK; ZXing (jar trong bộ đệm Gradle) để sinh mã QR link tải.

**Spec:** [docs/superpowers/specs/2026-12-16-sporthub-design.md](../specs/2026-12-16-sporthub-design.md) (mục 1 "Giai đoạn 6 ở đây chỉ gồm APK, ảnh chụp màn hình và README"; mục 4 "Keystore ký bản release không được commit… README ghi cách tạo lại"; mục 10 "Ảnh docs/screenshots/ … thay bằng ảnh mới"). Kế hoạch gốc mục 10.2 (APK + link tải + mã QR link tải), 10.4 (ảnh: dọc, sáng/tối, Việt/Anh). Báo cáo, slide, video **ngoài phạm vi** (spec mục 1).

## Global Constraints

- Không commit keystore (`*.jks`) và `keystore.properties` (đã có trong `.gitignore`); kiểm tra bằng `git check-ignore` trước khi commit.
- Chính chọn **GitHub Releases** trên repo public `havanchinh20055-dot/DatSanTheThao`: tag `v1.0`, file `SportHub-v1.0.apk`.
- `versionCode = 1`, `versionName = "1.0"` (giữ nguyên).
- Không đổi code chức năng; chỉ cấu hình build, tài liệu, ảnh.
- Máy 7,4 GB RAM: `gradlew --stop` trước khi bật máy ảo, tắt máy ảo trước khi build. Trong phiên này gradle, gh, curl, adb chạy ngoài sandbox.

## Review Focus

1. **Bản release chạy được thật:** R8 chỉ tối ưu `androidx.**`/`kotlin.**`; cài APK release lên máy ảo, đi hết các luồng chính (đăng nhập hai vai trò, danh sách sân, lưới giờ, đặt + hủy, quét ảnh QR, lịch hôm nay, thống kê, đổi ngôn ngữ, thông báo nhắc được hẹn) — không crash, dữ liệu Firestore đọc đúng.
2. **Clone mới không có keystore:** `gradlew assembleDebug` vẫn chạy; `assembleRelease` ra APK chưa ký, không lỗi cấu hình.
3. **Bí mật không lọt:** `git status`/`git check-ignore` cho thấy `.jks` và `keystore.properties` bị bỏ qua; mật khẩu không xuất hiện trong commit, PR, release notes.
4. **Link tải và mã QR đúng:** quét ảnh QR ra đúng URL tải, URL trả về file APK (HTTP 200 sau chuyển hướng), APK tải về có chữ ký hợp lệ (`apksigner verify`).
5. **Cài đè lên bản debug:** khác chữ ký nên phải gỡ bản debug trước; README ghi rõ.

---

### Task 1: Ký bản release

**Files:** Modify `app/build.gradle.kts` (`signingConfigs { create("release") }` đọc `rootProject.file("keystore.properties")` nếu tồn tại: `storeFile`, `storePassword`, `keyAlias`, `keyPassword`; `buildTypes.release.signingConfig` chỉ gán khi file tồn tại), `README.md` (mục "Build APK release": lệnh `keytool -genkeypair -v -keystore sporthub-release.jks -alias sporthub -keyalg RSA -keysize 2048 -validity 10000`, mẫu `keystore.properties`, lệnh `gradlew assembleRelease`, đường dẫn APK, lưu ý gỡ bản debug).
Tạo (không commit): `sporthub-release.jks`, `keystore.properties` ở gốc repo, mật khẩu ngẫu nhiên 20 ký tự.

- [ ] **Step 1:** Tạo keystore + `keystore.properties`; `git check-ignore` cả hai. Expected: cả hai bị ignore.
- [ ] **Step 2:** Sửa `build.gradle.kts`; `gradlew assembleRelease testDebugUnitTest lintDebug`. Expected: PASS, có `app/build/outputs/apk/release/app-release.apk`.
- [ ] **Step 3:** `apksigner verify --print-certs app-release.apk`. Expected: "Verified using v2 scheme… true", CN khớp keystore.
- [ ] **Step 4:** Tạm đổi tên `keystore.properties` → `assembleDebug assembleRelease` vẫn chạy (APK release chưa ký); trả lại tên.
- [ ] **Step 5: Commit** – `build: ký bản release bằng keystore.properties (không commit keystore)`

### Task 2: Kiểm tra bản release trên máy ảo + ảnh chụp màn hình

**Files:** Create `docs/screenshots/*.png` (khoảng 16 ảnh dọc, đặt tên theo số màn Kế hoạch mục 9: `01-splash.png`, `02-dang-nhap.png`, `02b-dang-ky.png`, `03-trang-chu.png`, `04-chi-tiet-san.png`, `05-xac-nhan.png`, `06-lich-cua-toi.png`, `07-quet-qr.png`, `07b-check-in-thanh-cong.png`, `08-san-cua-toi.png`, `09-ma-qr-san.png`, `10-lich-hom-nay.png`, `11-thong-ke.png`, `12-tai-khoan.png`, `13-toi-trang-chu.png`, `14-en-thong-ke.png`), nén PNG nếu > 300 KB.

- [ ] **Step 1:** Gỡ bản debug, cài APK release, đi hết luồng ở Review Focus 1 (ghi lại kết quả vào ledger). Expected: không crash (`adb logcat -b crash` rỗng).
- [ ] **Step 2:** Chụp ảnh (sáng/Việt là chính; 13 tối, 14 tiếng Anh), giao diện sạch (không thanh debug — bản release không có nút "bản debug").
- [ ] **Step 3: Commit** – `docs: ảnh chụp màn hình SportHub (bản release)`

### Task 3: Mã QR link tải, README hoàn chỉnh, giao giai đoạn 6

**Files:** Create `docs/qr-tai-apk.png` (ZXing, nội dung `https://github.com/havanchinh20055-dot/DatSanTheThao/releases/download/v1.0/SportHub-v1.0.apk`); Modify `README.md` (đầu trang: giới thiệu, nút tải + mã QR; bỏ dòng "đang làm lại"; bảng ảnh chụp; giữ các mục hướng dẫn hiện có).

- [ ] **Step 1:** Sinh `docs/qr-tai-apk.png`; đọc lại bằng ZXing/ML Kit ra đúng URL.
- [ ] **Step 2:** Viết lại README; commit `docs: README hoàn chỉnh (tải APK, mã QR, ảnh chụp màn hình)`.
- [ ] **Step 3:** Review toàn nhánh (executing-plans), sửa Critical/Important.
- [ ] **Step 4:** PR "SportHub giai đoạn 6: đóng gói", merge squash.
- [ ] **Step 5:** Từ `main` sau merge: build lại `assembleRelease`, đổi tên `SportHub-v1.0.apk`, `gh release create v1.0` (notes: chức năng, tài khoản demo, cách cài; **không** có mật khẩu keystore). Kiểm tra URL tải trả 200 và APK tải về verify được.
- [ ] **Step 6:** Nhắc Chính sao lưu `sporthub-release.jks` + `keystore.properties` (mất thì không cập nhật được APK cùng chữ ký).
