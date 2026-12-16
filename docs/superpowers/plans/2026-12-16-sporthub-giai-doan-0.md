# SportHub – Giai đoạn 0 (Khởi tạo) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Thay app "Đặt Sân" cũ bằng khung project SportHub chạy được: đúng ràng buộc mục 3 của Kế hoạch, giao diện sáng/tối lấy từ app cũ, có BottomNavigation qua Navigation Component cho hai vai trò, và Firebase đã nối.

**Architecture:** Một module `app`, package `vn.edu.hau.sporthub`. Có 3 Activity (Splash, Player, Owner). Player và Owner mỗi Activity có một nav graph và một BottomNavigationView. Các tab tạm thời dùng chung một `ComingSoonFragment`, riêng tab Tài khoản có chọn giao diện sáng/tối. Lớp `UiState<T>` là nền MVVM cho các giai đoạn sau.

**Tech Stack:** Java 17, XML Views + View Binding, Material 3, Navigation 2.10.2, Lifecycle 2.11.1, core-splashscreen 1.2.0, Firebase BoM 35.3.0 (Auth, Firestore), AGP 9.5.0, Gradle 9.6.0.

**Spec:** [docs/superpowers/specs/2026-12-16-sporthub-design.md](../specs/2026-12-16-sporthub-design.md). Kế hoạch gốc: [docs/SportHub_KeHoach.md](../../SportHub_KeHoach.md) (gọi tắt *Kế hoạch*).

## Global Constraints

- Java (không Kotlin cho mã nguồn app), XML Views (không Compose), View Binding (không `findViewById` trong code mới).
- `minSdk 24`, `targetSdk 36`, `compileSdk 37`, `JavaVersion.VERSION_17`, bật core library desugaring.
- Kotlin DSL (`build.gradle.kts`) + version catalog `gradle/libs.versions.toml`; mọi thư viện khai báo trong catalog.
- Theme gốc `Theme.Material3.DayNight.NoActionBar`, có `values-night`.
- Mọi chuỗi trong `strings.xml` **và** `values-en/strings.xml`; màu trong `colors.xml`; kích thước trong `dimens.xml`; không viết cứng chuỗi/màu trong layout (`tools:text` thì được).
- ConstraintLayout là layout chính; điều hướng bằng Fragment + Navigation Component + BottomNavigationView.
- Giữ `EdgeToEdge.enable(this)` và `ViewCompat.setOnApplyWindowInsetsListener` như mẫu Android Studio.
- Package `vn.edu.hau.sporthub`, `applicationId` `vn.edu.hau.sporthub`, tên app `SportHub`.
- Chú thích tiếng Việt ở chỗ quan trọng; tên lớp/hàm/biến tiếng Anh.
- Không Kotlin, Compose, Room, Hilt/Dagger, RxJava.
- Commit **không** có dòng `Co-Authored-By` của Claude. Email commit dùng cấu hình repo sẵn có (noreply GitHub).
- Gradle chạy bằng `gradlew.bat` ở gốc repo; Gradle daemon dùng JDK JetBrains theo `gradle/gradle-daemon-jvm.properties` (giữ nguyên file này).

## Review Focus

1. **Chế độ "Theo hệ thống" khi máy đang tối** → app phải ra màu tối ngay từ lần mở đầu, không nháy màu sáng (gồm cả màn splash). Test: `ThemeManagerTest` + kiểm tra máy ảo ở Task 4.
2. **Đổi sáng/tối hoặc xoay màn hình khi đang ở tab thứ 2** → Activity tạo lại nhưng vẫn ở đúng tab đó, không về tab đầu. Kiểm tra máy ảo ở Task 3 và Task 4.
3. **Máy để tiếng Anh** → mọi chữ trên màn hình là tiếng Anh, không còn chuỗi tiếng Việt lọt ra. Được chặn bằng lint `MissingTranslation` + `HardcodedText` ở mức error (Task 1), kiểm tra máy ảo ở Task 3.
4. **Thanh điều hướng 3 nút và cử chỉ** → BottomNavigationView không bị thanh hệ thống che, nội dung không chui dưới status bar. Kiểm tra máy ảo ở Task 3.
5. **Máy Android 7 (API 24–25)**: không có adaptive icon, `java.time` không có sẵn → phải có icon dự phòng và desugaring. Được chặn bằng lint `NewApi` (Task 1) và icon `mipmap-anydpi` (Task 2).

---

### Task 1: Đánh dấu app cũ, dựng khung Gradle mới

**Files:**
- Delete: `app/src/` (toàn bộ), `app/build.gradle.kts` (viết lại)
- Modify: `settings.gradle.kts` (`rootProject.name = "SportHub"`), `build.gradle.kts`, `gradle/libs.versions.toml` (viết lại), `.gitignore`
- Create: `app/build.gradle.kts`, `app/proguard-rules.pro` (rỗng), `app/src/main/AndroidManifest.xml`, `app/src/main/java/vn/edu/hau/sporthub/SportHubApp.java`, `app/src/main/java/vn/edu/hau/sporthub/ui/common/UiState.java`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-en/strings.xml`
- Test: `app/src/test/java/vn/edu/hau/sporthub/ui/common/UiStateTest.java`

**Interfaces:**
- Produces: `UiState<T>` với `enum Status { LOADING, SUCCESS, ERROR }`; factory tĩnh `UiState.loading()`, `UiState.success(T data)`, `UiState.error(@StringRes int messageRes)`; trường `public final Status status; public final T data; public final int messageRes` (0 khi không lỗi). *(Sửa sau review: thông báo lỗi là id chuỗi để luôn có bản tiếng Anh.)* Các giai đoạn sau dùng `MutableLiveData<UiState<T>>` trong ViewModel.
- Produces: `SportHubApp extends Application` (khai báo trong manifest). Task 4 thêm việc áp chế độ sáng/tối vào `onCreate`.

- [ ] **Step 1: Gắn tag app cũ**

```bash
git tag -a ban-offline-sqlite e6679f6 -m "Bản offline SQLite (Đặt Sân) trước khi làm lại thành SportHub"
git push origin ban-offline-sqlite
```
Expected: `git tag -l` có `ban-offline-sqlite`; GitHub nhận tag.

- [ ] **Step 2: Xóa mã app cũ** – `git rm -r -q app/src app/build.gradle.kts`. Các file sau giữ nguyên: `gradlew*`, `gradle/wrapper/`, `gradle/gradle-daemon-jvm.properties`, `gradle.properties`.

- [ ] **Step 3: Viết `gradle/libs.versions.toml`** với các phiên bản sau (đã kiểm tra là bản ổn định mới nhất trên Google Maven/Maven Central ngày 2026-12-16):

| key | phiên bản | thư viện (group:name) |
|---|---|---|
| agp | 9.5.0 | plugin `com.android.application` |
| googleServices | 4.6.0 | plugin `com.google.gms.google-services` (chưa áp dụng ở task này) |
| appcompat | 1.8.0 | androidx.appcompat:appcompat |
| material | 1.14.0 | com.google.android.material:material |
| activity | 1.13.0 | androidx.activity:activity |
| fragment | 1.9.1 | androidx.fragment:fragment |
| constraintlayout | 2.2.2 | androidx.constraintlayout:constraintlayout |
| recyclerview | 1.4.0 | androidx.recyclerview:recyclerview |
| navigation | 2.10.2 | androidx.navigation:navigation-fragment, navigation-ui |
| lifecycle | 2.11.1 | androidx.lifecycle:lifecycle-viewmodel, lifecycle-livedata |
| splashscreen | 1.2.0 | androidx.core:core-splashscreen |
| desugar | 2.1.5 | com.android.tools:desugar_jdk_libs |
| firebaseBom | 35.3.0 | com.google.firebase:firebase-bom, firebase-auth, firebase-firestore (khai báo sẵn, dùng ở Task 5) |
| junit | 4.13.2 | junit:junit |

Chưa khai báo CameraX, ML Kit, Glide, WorkManager, ZXing: các giai đoạn sau mới thêm.

- [ ] **Step 4: Viết `app/build.gradle.kts`**
  - `namespace` và `applicationId` là `vn.edu.hau.sporthub`.
  - `compileSdk { version = release(37) }`, `minSdk = 24`, `targetSdk = 36`, `versionCode = 1`, `versionName = "1.0"`, `vectorDrawables.useSupportLibrary = true`.
  - `buildFeatures { viewBinding = true; buildConfig = true }`.
  - `compileOptions`: Java 17 và `isCoreLibraryDesugaringEnabled = true`.
  - Khối `release { optimization { enable = true … } }` chép từ app cũ (xem `git show e6679f6:app/build.gradle.kts`).
  - `lint { error += setOf("HardcodedText", "MissingTranslation", "NewApi"); abortOnError = true }`.
  - Dependencies: appcompat, material, activity, fragment, constraintlayout, recyclerview, navigation fragment + ui, lifecycle viewmodel + livedata, splashscreen; `coreLibraryDesugaring(libs.desugar.jdk.libs)`; `testImplementation(libs.junit)`.
  - Root `build.gradle.kts`: thêm `alias(libs.plugins.google.services) apply false`.

- [ ] **Step 5: `.gitignore`** – thêm các dòng `keystore.properties`, `*.jks`, `*.keystore`, `/app/release/`.

- [ ] **Step 6: Viết test thất bại `UiStateTest`**

```java
@Test public void loadingHasNoDataAndNoMessage() {
    UiState<String> s = UiState.loading();
    assertEquals(UiState.Status.LOADING, s.status);
    assertNull(s.data); assertNull(s.message);
}
@Test public void successCarriesData() {
    UiState<Integer> s = UiState.success(42);
    assertEquals(UiState.Status.SUCCESS, s.status);
    assertEquals(Integer.valueOf(42), s.data);
}
@Test public void errorCarriesMessage() {
    UiState<Integer> s = UiState.error("Mất kết nối");
    assertEquals(UiState.Status.ERROR, s.status);
    assertEquals("Mất kết nối", s.message);
    assertNull(s.data);
}
```

- [ ] **Step 7: Chạy test, phải FAIL** – `gradlew.bat testDebugUnitTest`. Expected: lỗi biên dịch `cannot find symbol UiState`.

- [ ] **Step 8: Viết `UiState<T>`** (bất biến, constructor private, javadoc tiếng Việt giải thích vì sao ViewModel trả trạng thái thay vì dữ liệu trần). Viết `SportHubApp` (rỗng, chỉ có `onCreate`). Manifest có `android:name=".SportHubApp"`, `android:label="@string/app_name"`, `android:theme="@style/Theme.SportHub"`; tạm chưa có Activity, Task 3 thêm.
  - `strings.xml`: `app_name` = `SportHub`. `values-en/strings.xml`: `app_name` = `SportHub`.
  - Theme `Theme.SportHub` tạm là `<style name="Theme.SportHub" parent="Theme.Material3.DayNight.NoActionBar"/>`; Task 2 thay bằng theme đầy đủ.

- [ ] **Step 9: Chạy kiểm tra, phải PASS** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: `BUILD SUCCESSFUL`, 3 test pass, lint 0 error.

- [ ] **Step 10: Commit** – `chore: dựng khung Gradle SportHub thay cho app cũ (đã gắn tag ban-offline-sqlite)`

---

### Task 2: Chuyển hệ thống giao diện từ app cũ

**Files:**
- Create (chép từ `git show e6679f6:<đường dẫn cũ>`, đổi tên): `app/src/main/res/font/*` (6 file Be Vietnam Pro + `be_vietnam_pro.xml`), `values/colors.xml`, `values-night/colors.xml`, `values/bools.xml`, `values-night/bools.xml`, `values/dimens.xml`, `values/themes.xml`, `color/*.xml` (4 selector), `drawable/*` (trừ `ic_amenity_*`, `ic_favorite*`, `ic_store`), `mipmap-anydpi-v26/ic_launcher*.xml`
- Create: `app/src/main/res/mipmap-anydpi/ic_launcher.xml`, `mipmap-anydpi/ic_launcher_round.xml` (vector dự phòng cho API 24–25: nền `@color/sh_bg` + logo như foreground adaptive)

**Interfaces:**
- Produces: theme `Theme.SportHub`, `Theme.SportHub.Splash`; các style `Widget.SportHub.*`, `TextAppearance.SportHub.*`, `ShapeAppearance.SportHub.*`; màu tiền tố `sh_` (ví dụ `@color/sh_bg`, `@color/sh_accent`). Mọi task sau dùng các tên này.

- [ ] **Step 1: Chép tài nguyên** theo danh sách Files, rồi đổi tên đồng loạt: `DatSan` → `SportHub` trong tên style, `ds_` → `sh_` trong tên màu và bool. Xóa style chỉ phục vụ tính năng ngoài phạm vi: `Widget.DatSan.TextInput.Dropdown` (chọn quận), màu `ds_heart`.
- [ ] **Step 2: Kiểm tra không còn tên cũ** – `grep -rn "DatSan\|ds_\|datsan" app/src` → Expected: không có dòng nào.
- [ ] **Step 3: Chạy** `gradlew.bat assembleDebug lintDebug`. Expected: `BUILD SUCCESSFUL`, lint 0 error. Cảnh báo `UnusedResources` thì chấp nhận ở giai đoạn này.
- [ ] **Step 4: Commit** – `feat: chuyển theme sáng/tối, phông, màu, icon từ app cũ sang SportHub`

---

### Task 3: Khung điều hướng hai vai trò

**Files:**
- Create: `app/src/main/java/vn/edu/hau/sporthub/ui/auth/SplashActivity.java`, `ui/player/PlayerActivity.java`, `ui/owner/OwnerActivity.java`, `ui/common/ComingSoonFragment.java`, `ui/common/Insets.java`
- Create: `res/layout/activity_player.xml`, `activity_owner.xml`, `fragment_coming_soon.xml`; `res/menu/player_bottom_nav.xml`, `owner_bottom_nav.xml`; `res/navigation/player_nav_graph.xml`, `owner_nav_graph.xml`
- Modify: `AndroidManifest.xml`, `values/strings.xml`, `values-en/strings.xml`

**Interfaces:**
- Consumes: theme và style từ Task 2.
- Produces:
  - ID đích trong nav graph (dùng lại ở mọi giai đoạn sau, và trùng ID item menu):
    - player: `@id/playerHomeFragment`, `@id/myBookingsFragment`, `@id/playerAccountFragment`
    - owner: `@id/myCourtsFragment`, `@id/todayScheduleFragment`, `@id/statsFragment`, `@id/ownerAccountFragment`
  - `ComingSoonFragment.ARG_TITLE` (String resource id kiểu `int`). Mỗi đích tạm trỏ tới `ComingSoonFragment` với `argument` riêng. Giai đoạn sau thay từng `android:name` bằng Fragment thật.
  - `Insets.applySystemBars(View root, View bottomNav)`: đệm status bar cho `root`, đệm navigation bar cho `bottomNav`.

- [ ] **Step 1: Chuỗi** – thêm vào cả hai `strings.xml`:

| key | vi | en |
|---|---|---|
| nav_home | Trang chủ | Home |
| nav_my_bookings | Lịch của tôi | My bookings |
| nav_account | Tài khoản | Account |
| nav_my_courts | Sân của tôi | My courts |
| nav_today | Hôm nay | Today |
| nav_stats | Thống kê | Statistics |
| coming_soon_body | Đang xây dựng, sẽ có ở các giai đoạn sau. | Under construction, coming in a later phase. |

- [ ] **Step 2: Layout và điều hướng**
  - `activity_player.xml` / `activity_owner.xml`: ConstraintLayout gồm `FragmentContainerView` (`androidx.navigation.fragment.NavHostFragment`, `app:defaultNavHost="true"`, `app:navGraph`) ở trên và `BottomNavigationView` (`style="@style/Widget.SportHub.BottomNav"`, `app:menu`) ở dưới.
  - Menu dùng icon cũ: `ic_home`, `ic_calendar`, `ic_person`; owner dùng `ic_grid`, `ic_schedule`, `ic_bar_chart`, `ic_person`.
  - `fragment_coming_soon.xml` dùng lại bố cục trạng thái rỗng của app cũ (`view_empty_state.xml`): icon, tiêu đề lấy từ `ARG_TITLE`, dòng `coming_soon_body`.

- [ ] **Step 3: Activity**
  - Cả `PlayerActivity` và `OwnerActivity`: `EdgeToEdge.enable(this)`, inflate bằng View Binding, gọi `Insets.applySystemBars`, lấy `NavController` từ `NavHostFragment`, rồi `NavigationUI.setupWithNavController(bottomNav, navController)`.
  - `SplashActivity`: launcher, theme `Theme.SportHub.Splash`, `SplashScreen.installSplashScreen(this)`. **Tạm thời** mở `PlayerActivity` rồi `finish()`. Giai đoạn 1 đổi thành kiểm tra đăng nhập và vai trò.
  - Manifest: `SplashActivity` exported với intent-filter MAIN/LAUNCHER; hai Activity kia `exported=false`, `windowSoftInputMode="adjustResize"`.

- [ ] **Step 4: Build** – `gradlew.bat assembleDebug lintDebug`. Expected: `BUILD SUCCESSFUL`, lint 0 error.

- [ ] **Step 5: Kiểm tra trên máy ảo** `Medium_Phone_API_36`
  1. `gradlew.bat installDebug`, rồi `adb shell am start -n vn.edu.hau.sporthub/.ui.auth.SplashActivity`.
  2. Chụp màn hình (`adb exec-out screencap -p > shot.png`). Expected: splash, rồi màn có 3 tab dưới đáy, tab Trang chủ được chọn. BottomNav không bị thanh điều hướng hệ thống che, tiêu đề không nằm dưới status bar.
  3. Bấm tab Lịch của tôi, xoay ngang (`adb emu rotate` hoặc `adb shell settings put system user_rotation 1`). Expected: vẫn ở tab Lịch của tôi.
  4. `adb shell cmd locale set-app-locales vn.edu.hau.sporthub --locales en`. Expected: chữ trên tab chuyển sang tiếng Anh. Sau đó trả lại bằng `--locales vi`.

- [ ] **Step 6: Commit** – `feat: khung điều hướng người chơi/chủ sân bằng Navigation + BottomNavigation`

---

### Task 4: Tab Tài khoản tạm thời – chọn giao diện sáng/tối

**Files:**
- Create: `app/src/main/java/vn/edu/hau/sporthub/util/ThemeManager.java`, `ui/settings/AccountFragment.java`, `res/layout/fragment_account.xml`
- Modify: `SportHubApp.java` (áp chế độ đã lưu trong `onCreate`), `player_nav_graph.xml` và `owner_nav_graph.xml` (đích `playerAccountFragment`/`ownerAccountFragment` trỏ tới `AccountFragment`), cả hai `strings.xml`
- Test: `app/src/test/java/vn/edu/hau/sporthub/util/ThemeManagerTest.java`

**Interfaces:**
- Produces:
  - `ThemeManager.Mode { SYSTEM, LIGHT, DARK }`.
  - `static int ThemeManager.toNightMode(Mode m)` trả về `AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM` / `MODE_NIGHT_NO` / `MODE_NIGHT_YES`.
  - `static Mode ThemeManager.fromKey(String key)`: key không hợp lệ hoặc `null` thì trả `SYSTEM`.
  - `static void ThemeManager.apply(Context c, Mode m)`: lưu vào SharedPreferences `"settings"`, key `"theme_mode"`, rồi gọi `setDefaultNightMode`.
  - `static void ThemeManager.applySaved(Context c)`.
  - Giai đoạn 5 sẽ dùng lại `AccountFragment` (thêm thông tin tài khoản, ngôn ngữ, đăng xuất).

- [ ] **Step 1: Viết test thất bại**

```java
@Test public void mapsModesToAppCompatConstants() {
    assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, ThemeManager.toNightMode(ThemeManager.Mode.SYSTEM));
    assertEquals(AppCompatDelegate.MODE_NIGHT_NO, ThemeManager.toNightMode(ThemeManager.Mode.LIGHT));
    assertEquals(AppCompatDelegate.MODE_NIGHT_YES, ThemeManager.toNightMode(ThemeManager.Mode.DARK));
}
@Test public void unknownOrMissingKeyFallsBackToSystem() {
    assertEquals(ThemeManager.Mode.SYSTEM, ThemeManager.fromKey(null));
    assertEquals(ThemeManager.Mode.SYSTEM, ThemeManager.fromKey("purple"));
    assertEquals(ThemeManager.Mode.DARK, ThemeManager.fromKey("DARK"));
}
```

- [ ] **Step 2: Chạy, phải FAIL** – `gradlew.bat testDebugUnitTest --tests "*ThemeManagerTest"`. Expected: `cannot find symbol ThemeManager`.
- [ ] **Step 3: Viết `ThemeManager`**, lấy từ `util/ThemeManager.java` của app cũ và sửa theo Interfaces ở trên. Gọi `ThemeManager.applySaved(this)` trong `SportHubApp.onCreate` để áp chế độ trước khi Activity đầu tiên vẽ.
- [ ] **Step 4: Chạy, phải PASS** – cùng lệnh. Expected: 2 test pass.
- [ ] **Step 5: `AccountFragment`**
  - Tiêu đề `nav_account`, mục "Giao diện" dùng `TabLayout` style `Widget.SportHub.SegmentTabs` trong khung `Widget.SportHub.SegmentBox` với 3 tab: Theo hệ thống / Sáng / Tối. Tab được chọn lúc đầu là chế độ đang lưu.
  - Chọn tab nào thì gọi `ThemeManager.apply`.
  - **Chỉ ở bản debug** (`BuildConfig.DEBUG`) và chỉ khi Fragment nằm trong `PlayerActivity`: có nút viền "Mở giao diện chủ sân (tạm)" để mở `OwnerActivity`. Giai đoạn 1 sẽ xóa nút này khi có điều hướng theo vai trò.
  - Chuỗi mới (vi / en):

| key | vi | en |
|---|---|---|
| account_appearance | Giao diện | Appearance |
| theme_system | Theo hệ thống | System |
| theme_light | Sáng | Light |
| theme_dark | Tối | Dark |
| debug_open_owner | Mở giao diện chủ sân (tạm) | Open owner screens (temporary) |

- [ ] **Step 6: Kiểm tra trên máy ảo**
  1. `adb shell cmd uimode night yes`, rồi mở app. Expected: ngay từ splash đã là màu tối (`sh_bg` = `#0E1113`).
  2. Vào tab Tài khoản, chọn **Sáng**. Expected: chuyển sang màu sáng, vẫn ở tab Tài khoản.
  3. Đóng hẳn app (`adb shell am force-stop vn.edu.hau.sporthub`), mở lại. Expected: vẫn sáng.
  4. Bấm nút debug. Expected: mở giao diện chủ sân với 4 tab, đổi tab được.
  5. Trả lại chế độ máy: `adb shell cmd uimode night no`.
- [ ] **Step 7: Chạy toàn bộ** `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 8: Commit** – `feat: chọn giao diện sáng/tối/theo hệ thống ở tab Tài khoản`

---

### Task 5: Nối Firebase

**Cần Chính làm trước:** tải `google-services.json` của app Android `vn.edu.hau.sporthub` trong project Firebase `SportHub`. Nếu chưa có file thì **dừng task này và hỏi**, không tự tạo file giả.

**Files:**
- Create: `app/google-services.json` (chép từ đường dẫn Chính đưa)
- Modify: `app/build.gradle.kts` (áp plugin `google.services`, thêm `platform(libs.firebase.bom)`, `libs.firebase.auth`, `libs.firebase.firestore`), `SportHubApp.java`

**Interfaces:**
- Produces: Firebase sẵn sàng. Giai đoạn 1 gọi `FirebaseAuth.getInstance()` và `FirebaseFirestore.getInstance()`.

- [ ] **Step 1: Kiểm tra file trước khi chép** – đọc file JSON. Expected: `client[].client_info.android_client_info.package_name` có `vn.edu.hau.sporthub`, và `project_info.project_id` là project SportHub. Sai package thì dừng và báo Chính.
- [ ] **Step 2: Áp plugin và thêm thư viện**, rồi chạy `gradlew.bat assembleDebug`. Expected: `BUILD SUCCESSFUL`, có task `processDebugGoogleServices`.
  - Nếu plugin 4.6.0 không chạy với AGP 9.5 thì thử các bản 4.x mới nhất lùi dần.
  - Ghi bản dùng được và lý do vào commit message.
- [ ] **Step 3: Kiểm tra khởi tạo** – trong `SportHubApp.onCreate`, chỉ khi `BuildConfig.DEBUG`, ghi log `Log.d("SportHub", "Firebase project: " + FirebaseApp.getInstance().getOptions().getProjectId())`. Cài app lên máy ảo, mở app, rồi chạy `adb logcat -d -s SportHub`. Expected: dòng `Firebase project: <project_id của SportHub>`.
- [ ] **Step 4: Chạy toàn bộ** `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 5: Commit** – `feat: nối Firebase (Auth, Firestore) qua google-services`

---

### Task 6: Dọn repo và giao giai đoạn 0

**Files:**
- Modify: `README.md` (viết lại ngắn: SportHub là gì, đang ở giai đoạn 0/6, cách chạy, link Kế hoạch và bản thiết kế, bản cũ ở tag `ban-offline-sqlite`; bỏ phần tài khoản demo và ảnh của app cũ). README đầy đủ để giai đoạn 6.
- Modify: `docs/HUONG_DAN_GIT.md` (thay ví dụ nhánh gắn với app cũ như `feature/loc-theo-gia`, nếu có, bằng ví dụ trung tính)
- Delete: `docs/screenshots/` (ảnh app cũ; vẫn còn trong tag)

- [ ] **Step 1: Sửa README và hướng dẫn Git**, rồi kiểm tra không còn link hỏng: mọi đường dẫn tương đối trong `README.md` phải trỏ tới file có thật (`ls` từng đường dẫn).
- [ ] **Step 2: Commit** – `docs: README cho SportHub giai đoạn 0`
- [ ] **Step 3: Đóng Issue #4, #5, #6**, mỗi issue một bình luận: "Đóng vì nhóm chuyển sang làm lại app thành SportHub (Firebase + ML Kit) theo docs/SportHub_KeHoach.md. Bản cũ được giữ ở tag `ban-offline-sqlite`." Dùng `gh issue close <n> --comment "…"`.
- [ ] **Step 4: Đẩy nhánh và mở PR** – đổi tên nhánh `sporthub/thiet-ke` thành `sporthub/giai-doan-0`, push, rồi `gh pr create --base main`.
  - Tiêu đề: `SportHub giai đoạn 0: khởi tạo project`.
  - Mô tả theo mục 12 Kế hoạch: file tạo/sửa chính, cách kiểm tra trên máy ảo, bản plugin google-services đã dùng.
  - Không có dòng attribution của Claude.
- [ ] **Step 5: Merge** – khi build, test, lint và kiểm tra máy ảo đều đã qua: `gh pr merge --squash --delete-branch`, rồi `git switch main && git pull`.
