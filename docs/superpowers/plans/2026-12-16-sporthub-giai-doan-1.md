# SportHub – Giai đoạn 1 (Tài khoản) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Người dùng đăng ký (chọn vai trò), đăng nhập, quên mật khẩu bằng Firebase Authentication; hồ sơ lưu ở `users/{uid}` trên Firestore; màn chờ kiểm tra đăng nhập rồi mở đúng giao diện người chơi hoặc chủ sân; tab Tài khoản hiện thông tin và đăng xuất.

**Architecture:** MVVM như giai đoạn 0. `AuthRepository` (FirebaseAuth) và `UserRepository` (Firestore) trả kết quả qua `ResultCallback<T>`. Mỗi màn có ViewModel giữ `MutableLiveData<UiState<…>>`. Kiểm tra form và đổi mã lỗi Firebase sang chuỗi nằm trong lớp thuần Java có unit test. `AuthActivity` chứa nav graph gồm Đăng nhập → Đăng ký / Quên mật khẩu.

**Tech Stack:** như giai đoạn 0 (Firebase Auth + Firestore đã có trong `app/build.gradle.kts`).

**Spec:** [docs/superpowers/specs/2026-12-16-sporthub-design.md](../specs/2026-12-16-sporthub-design.md) (mục 5, 7 "Đăng ký", 8, 9). Kế hoạch gốc: [docs/SportHub_KeHoach.md](../../SportHub_KeHoach.md) mục 5.1, 6.1 `users`, 8 giai đoạn 1.

## Global Constraints

- Tất cả ràng buộc của giai đoạn 0 vẫn áp dụng: Java 17, View Binding (không `findViewById`), mọi chuỗi có bản `values-en`, lint `HardcodedText`/`MissingTranslation`/`NewApi` là lỗi, chú thích tiếng Việt ở chỗ quan trọng, commit không có `Co-Authored-By`.
- Thông báo lỗi trong `UiState` là `@StringRes int` (`UiState.error(int)`), không bao giờ là chữ viết thẳng.
- `users/{uid}` đúng các trường Kế hoạch: `fullName`, `email`, `phone`, `role` (`"player"` | `"owner"`), `createdAt` (timestamp server).
- Mật khẩu tối thiểu 6 ký tự (giới hạn của Firebase).
- Mọi thao tác Firebase có trạng thái loading (nút bị khóa, có vòng xoay) và lỗi hiện bằng Snackbar hoặc lỗi dưới ô nhập. Không có thao tác nào treo im lặng.
- Máy dev chỉ có 7,4 GB RAM: chạy `gradlew --stop` trước khi bật máy ảo, cài APK bằng `adb install -r`.

## Review Focus

1. **Bấm "Đăng nhập"/"Đăng ký" hai lần liên tiếp** → chỉ gửi một yêu cầu: nút bị khóa khi ViewModel đang `LOADING`. Kiểm tra máy ảo ở Task 4.
2. **Mất mạng khi đăng nhập/đăng ký/mở app** → báo "Không có kết nối mạng", nút mở lại, không treo. Màn chờ lỗi có nút "Thử lại". Test `AuthErrorsTest.networkErrorMapsToNoConnection` + kiểm tra máy ảo (bật chế độ máy bay) ở Task 4.
3. **Xoay màn hình khi đang điền form hoặc đang tải** → chữ đã nhập và trạng thái loading giữ nguyên (ViewModel + `TextInputEditText` có id). Kiểm tra máy ảo ở Task 4.
4. **Bàn phím che ô nhập/nút trên màn nhỏ** → form cuộn được, nút cuối không bị che (đệm IME). Kiểm tra máy ảo ở Task 4.
5. **Email có khoảng trắng/chữ hoa, số điện thoại có dấu cách hoặc +84** → email được `trim()` và viết thường, số điện thoại chuẩn hóa về `0xxxxxxxxx`. Test `AccountFormsTest.normalizesEmailAndPhone`.

---

### Task 1: Logic thuần – kiểm tra form, vai trò, mã lỗi Firebase

**Files:**
- Create: `app/src/main/java/vn/edu/hau/sporthub/data/model/Role.java`, `util/TextNormalizer.java`, `ui/auth/AccountForms.java`, `ui/auth/AuthErrors.java`
- Modify: `res/values/strings.xml`, `res/values-en/strings.xml` (chuỗi lỗi)
- Test: `app/src/test/java/vn/edu/hau/sporthub/util/TextNormalizerTest.java`, `ui/auth/AccountFormsTest.java`, `ui/auth/AuthErrorsTest.java`, `data/model/RoleTest.java`

**Interfaces:**
- Produces:
  - `enum Role { PLAYER("player"), OWNER("owner"); String key(); static Role fromKey(String) }`. Key lạ hoặc null thì trả `null`.
  - `TextNormalizer.normalizeEmail(String) → String`: trim + lowercase, null thành `""`.
  - `TextNormalizer.normalizePhone(String) → String`, `TextNormalizer.isValidPhone(String) → boolean` (`0` + 9 chữ số), `TextNormalizer.isValidEmail(String) → boolean`. Lấy lại từ `git show e6679f6:app/src/main/java/vn/edu/hau/datsan/util/TextNormalizer.java`; phần bỏ dấu tiếng Việt chưa cần ở giai đoạn này.
  - `AccountForms.Field { NAME, EMAIL, PHONE, PASSWORD, CONFIRM }`.
  - `AccountForms.validateRegister(String name, String email, String phone, String password, String confirm, Role role) → Map<Field,Integer>`: giá trị là `@StringRes`, thứ tự ô theo màn; map rỗng là hợp lệ. Thiếu vai trò thì key `null`, chuỗi `R.string.err_role_required`.
  - `AccountForms.validateLogin(String email, String password) → Map<Field,Integer>`.
  - `AccountForms.validateEmail(String email) → int` (0 = hợp lệ).
  - `AccountForms.validateProfile(String name, String phone) → Map<Field,Integer>` (dùng ở bước hoàn tất hồ sơ).
  - `AuthErrors.messageFor(Exception e) → @StringRes int`, kèm `AuthErrors.messageForCode(String firebaseErrorCode) → @StringRes int` (hàm thuần để test).

| Mã / điều kiện | key chuỗi | vi | en |
|---|---|---|---|
| `ERROR_INVALID_EMAIL` | err_email_invalid | Email không hợp lệ | Invalid email address |
| `ERROR_INVALID_CREDENTIAL`, `ERROR_WRONG_PASSWORD`, `ERROR_USER_NOT_FOUND` | err_wrong_credentials | Email hoặc mật khẩu không đúng | Wrong email or password |
| `ERROR_EMAIL_ALREADY_IN_USE` | err_email_in_use | Email này đã có tài khoản | This email already has an account |
| `ERROR_WEAK_PASSWORD` | err_password_short | Mật khẩu cần ít nhất 6 ký tự | Password must be at least 6 characters |
| `ERROR_TOO_MANY_REQUESTS` | err_too_many_requests | Thử quá nhiều lần, vui lòng đợi một lát | Too many attempts, please wait a moment |
| `ERROR_USER_DISABLED` | err_user_disabled | Tài khoản đã bị khóa | This account has been disabled |
| `FirebaseNetworkException`, hoặc `FirebaseFirestoreException` mã `UNAVAILABLE` | err_no_network | Không có kết nối mạng | No internet connection |
| còn lại | err_generic | Có lỗi xảy ra, vui lòng thử lại | Something went wrong, please try again |

Chuỗi cho form: `err_name_required` (Nhập họ tên / Enter your full name), `err_name_too_long` (Họ tên tối đa 50 ký tự / Name can be at most 50 characters), `err_email_required` (Nhập email / Enter your email), `err_phone_invalid` (Số điện thoại gồm 10 chữ số, bắt đầu bằng 0 / Phone number must be 10 digits starting with 0), `err_password_required` (Nhập mật khẩu / Enter your password), `err_confirm_mismatch` (Mật khẩu nhập lại không khớp / Passwords do not match), `err_role_required` (Chọn bạn là người chơi hay chủ sân / Choose player or court owner).

- [ ] **Step 1: Viết test thất bại**

```java
// TextNormalizerTest
@Test public void normalizesEmailAndPhone() {
    assertEquals("an@sporthub.test", TextNormalizer.normalizeEmail("  An@SportHub.TEST "));
    assertEquals("0912345678", TextNormalizer.normalizePhone("+84 912 345 678"));
    assertEquals("0912345678", TextNormalizer.normalizePhone("0912.345.678"));
    assertTrue(TextNormalizer.isValidPhone("0912345678"));
    assertFalse(TextNormalizer.isValidPhone("091234567"));   // 9 số
    assertFalse(TextNormalizer.isValidPhone("1912345678"));  // không bắt đầu bằng 0
}
// RoleTest
@Test public void roundTripsKeys() {
    assertEquals(Role.OWNER, Role.fromKey("owner"));
    assertEquals("player", Role.PLAYER.key());
    assertNull(Role.fromKey("admin"));
    assertNull(Role.fromKey(null));
}
// AccountFormsTest
@Test public void register_valid_hasNoErrors() {
    assertTrue(AccountForms.validateRegister("Hà Văn Chính", "a@b.vn", "0912345678", "123456", "123456", Role.PLAYER).isEmpty());
}
@Test public void register_allWrong_reportedInFieldOrder() {
    Map<AccountForms.Field, Integer> e = AccountForms.validateRegister(" ", "abc", "12", "123", "999", null);
    assertEquals(Arrays.asList(Field.NAME, Field.EMAIL, Field.PHONE, Field.PASSWORD, Field.CONFIRM, null), new ArrayList<>(e.keySet()));
    assertEquals(Integer.valueOf(R.string.err_password_short), e.get(Field.PASSWORD));
    assertEquals(Integer.valueOf(R.string.err_confirm_mismatch), e.get(Field.CONFIRM));
    assertEquals(Integer.valueOf(R.string.err_role_required), e.get(null));
}
@Test public void login_emptyFields_required() {
    Map<AccountForms.Field, Integer> e = AccountForms.validateLogin("", "");
    assertEquals(Integer.valueOf(R.string.err_email_required), e.get(Field.EMAIL));
    assertEquals(Integer.valueOf(R.string.err_password_required), e.get(Field.PASSWORD));
}
@Test public void login_doesNotCheckPasswordLength() {   // tài khoản cũ có thể có mật khẩu ngắn; để Firebase quyết định
    assertTrue(AccountForms.validateLogin("a@b.vn", "1").isEmpty());
}
// AuthErrorsTest
@Test public void mapsKnownCodes() {
    assertEquals(R.string.err_wrong_credentials, AuthErrors.messageForCode("ERROR_INVALID_CREDENTIAL"));
    assertEquals(R.string.err_wrong_credentials, AuthErrors.messageForCode("ERROR_WRONG_PASSWORD"));
    assertEquals(R.string.err_email_in_use, AuthErrors.messageForCode("ERROR_EMAIL_ALREADY_IN_USE"));
    assertEquals(R.string.err_generic, AuthErrors.messageForCode("SOMETHING_NEW"));
    assertEquals(R.string.err_generic, AuthErrors.messageForCode(null));
}
@Test public void networkErrorMapsToNoConnection() {
    assertEquals(R.string.err_no_network, AuthErrors.messageFor(new FirebaseNetworkException("offline")));
}
```

- [ ] **Step 2: Chạy, phải FAIL** – `gradlew.bat testDebugUnitTest`. Expected: lỗi biên dịch `cannot find symbol` (Role, TextNormalizer, AccountForms, AuthErrors).
- [ ] **Step 3: Viết code** theo Interfaces và thêm chuỗi (vi + en).
  - `AuthErrors.messageFor`: dùng `instanceof FirebaseNetworkException`, `FirebaseAuthException#getErrorCode()`, `FirebaseFirestoreException#getCode() == UNAVAILABLE`.
  - Nếu `new FirebaseNetworkException(...)` không tạo được trong JVM test (lớp stub của Android), ghi Ruling và chỉ test `messageForCode` cùng một hàm `isNetwork(Exception)` tách riêng.
- [ ] **Step 4: Chạy, phải PASS** – `gradlew.bat testDebugUnitTest lintDebug`. Expected: toàn bộ test pass, lint 0 lỗi.
- [ ] **Step 5: Commit** – `feat: kiểm tra form tài khoản và đổi mã lỗi Firebase sang thông báo`

---

### Task 2: Lớp dữ liệu và luật bảo mật cho `users`

**Files:**
- Create: `data/model/User.java`, `data/repository/ResultCallback.java`, `data/repository/AuthRepository.java`, `data/repository/UserRepository.java`, `util/ServiceLocator.java`, `firestore.rules` (gốc repo)

**Interfaces:**
- Consumes: `Role`, `TextNormalizer` (Task 1).
- Produces:
  - `User` (POJO cho Firestore, có constructor rỗng): `String fullName, email, phone, role; @ServerTimestamp Date createdAt`. Có `Role roleEnum()` (đánh dấu `@Exclude`).
  - `interface ResultCallback<T> { void onSuccess(T value); void onError(Exception e); }`.
  - `AuthRepository`:
    - `@Nullable String currentUid()`
    - `void signIn(String email, String password, ResultCallback<String> cb)` (trả uid)
    - `void register(String email, String password, ResultCallback<String> cb)` (tạo tài khoản Auth, trả uid)
    - `void deleteCurrentUser(ResultCallback<Void> cb)`
    - `void sendPasswordReset(String email, ResultCallback<Void> cb)`
    - `void signOut()`
  - `UserRepository`:
    - `void create(String uid, User u, ResultCallback<Void> cb)` (`set` vào `users/{uid}`)
    - `void get(String uid, ResultCallback<User> cb)`: tài liệu không tồn tại thì `onSuccess(null)`.
  - `ServiceLocator.auth()`, `ServiceLocator.users()`: singleton lười, tạo bằng `FirebaseAuth.getInstance()` / `FirebaseFirestore.getInstance()`.
  - Đăng ký trọn vẹn (ghép Auth + hồ sơ) **không** nằm ở repository mà ở `RegisterViewModel` (Task 3). Repository chỉ làm một việc mỗi hàm, để dễ giải thích khi vấn đáp.

- [ ] **Step 1: Viết `firestore.rules`** (chỉ có luật cho `users`; các collection khác bị chặn cho tới giai đoạn sau):

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    function signedIn() { return request.auth != null; }

    match /users/{uid} {
      allow read: if signedIn();
      allow create: if signedIn() && request.auth.uid == uid
        && request.resource.data.keys().hasOnly(['fullName', 'email', 'phone', 'role', 'createdAt'])
        && request.resource.data.role in ['player', 'owner']
        && request.resource.data.fullName is string && request.resource.data.fullName.size() > 0
        && request.resource.data.createdAt == request.time;
      allow update: if signedIn() && request.auth.uid == uid
        && request.resource.data.role == resource.data.role
        && request.resource.data.email == resource.data.email
        && request.resource.data.createdAt == resource.data.createdAt;
      allow delete: if false;
    }
  }
}
```

- [ ] **Step 2: DỪNG – nhờ Chính dán luật.** Gửi Chính các bước: Firebase Console → **Firestore Database** → tab **Rules** → xóa hết nội dung cũ → dán nội dung `firestore.rules` → **Publish**. Chờ Chính xác nhận rồi mới chạy thử Task 3 trên máy ảo. Code của Task 2–3 vẫn viết tiếp trong lúc chờ.
- [ ] **Step 3: Viết các lớp** theo Interfaces.
  - Repository bọc `Task` của Firebase bằng `addOnSuccessListener`/`addOnFailureListener`.
  - Chú thích tiếng Việt giải thích: vì sao gọi lại trên main thread, vì sao `@ServerTimestamp` (giờ server, không phụ thuộc giờ máy).
- [ ] **Step 4: Build** – `gradlew.bat assembleDebug lintDebug`. Expected: PASS.
- [ ] **Step 5: Commit** – `feat: repository tài khoản (Firebase Auth, users trên Firestore) và luật bảo mật cho users`

---

### Task 3: Màn chờ, đăng nhập, đăng ký, quên mật khẩu

**Files:**
- Create:
  - `ui/auth/AuthActivity.java`, `res/layout/activity_auth.xml`, `res/navigation/auth_nav_graph.xml`
  - `ui/auth/LoginFragment.java` + `LoginViewModel.java` + `res/layout/fragment_login.xml`
  - `ui/auth/RegisterFragment.java` + `RegisterViewModel.java` + `res/layout/fragment_register.xml`
  - `ui/auth/ForgotPasswordFragment.java` + `ForgotPasswordViewModel.java` + `res/layout/fragment_forgot_password.xml`
  - `ui/auth/SplashViewModel.java`, `res/layout/activity_splash.xml`
  - `ui/common/HomeRouter.java`
- Modify: `ui/auth/SplashActivity.java`, `ui/common/SystemBarInsets.java` (thêm `padAll`), `AndroidManifest.xml`, cả hai `strings.xml`

**Interfaces:**
- Consumes: Task 1 (`AccountForms`, `AuthErrors`, `Role`, `TextNormalizer`), Task 2 (`ServiceLocator`, repository, `User`), `UiState` (giai đoạn 0).
- Produces:
  - `HomeRouter.open(Activity from, Role role)`: mở `PlayerActivity` hoặc `OwnerActivity` với `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`.
  - `HomeRouter.openAuth(Activity from)`: mở `AuthActivity`, cũng xóa back stack. Task 4 dùng hàm này khi đăng xuất.
  - `SystemBarInsets.padAll(View root)`: đệm thanh hệ thống bốn phía, phía dưới lấy max(thanh điều hướng, bàn phím). Dùng cho các màn form.
  - Nav graph `auth_nav_graph`: `loginFragment` (start) → action `toRegister`, `toForgot`. `registerFragment` có argument `completeProfile: boolean` (mặc định false) và `email: string` (mặc định rỗng).

**Hành vi:**
- **Splash:**
  - `SplashScreen.setKeepOnScreenCondition` giữ màn chờ khi `SplashViewModel` đang tải.
  - Chưa đăng nhập → `HomeRouter.openAuth`.
  - Đã đăng nhập → `UserRepository.get(uid)`:
    - Có hồ sơ → `HomeRouter.open(role)`.
    - Hồ sơ `null` (tài khoản đăng ký dở) → mở `AuthActivity` thẳng vào `registerFragment` với `completeProfile=true`.
    - Lỗi → hiện `activity_splash.xml`: `EmptyStateView` với icon `ic_error_outline`, chuỗi từ `AuthErrors`, nút **Thử lại** và nút phụ **Đăng xuất**.
- **Đăng nhập:**
  - Email, mật khẩu (có nút ẩn/hiện mật khẩu), nút "Quên mật khẩu?", nút "Đăng nhập", dòng "Chưa có tài khoản? Đăng ký".
  - Thành công → đọc hồ sơ → `HomeRouter.open(role)`, hoặc vào hoàn tất hồ sơ nếu hồ sơ `null`.
- **Đăng ký:**
  - Chọn vai trò bằng segment `Người chơi | Chủ sân`, kiểu `Widget.SportHub.SegmentTabs`. **Không chọn sẵn**: lỗi `err_role_required` hiện dưới segment.
  - Các ô: họ tên, email, SĐT, mật khẩu, nhập lại.
  - `RegisterViewModel.register(...)` thứ tự: validate → `auth.register` → `users.create`.
    - Nếu `users.create` lỗi thì `auth.deleteCurrentUser`, rồi báo lỗi (người dùng bấm lại được, email không bị "đã dùng").
    - Nếu xóa cũng lỗi thì vẫn báo lỗi. Lần đăng nhập sau sẽ vào hoàn tất hồ sơ.
- **Hoàn tất hồ sơ** (`completeProfile=true`):
  - Cùng màn Đăng ký, ẩn ô email/mật khẩu/nhập lại, tiêu đề "Hoàn tất hồ sơ".
  - Chỉ validate tên, SĐT, vai trò. Ghi `users/{uid}` với email lấy từ tài khoản hiện tại.
- **Quên mật khẩu:**
  - Một ô email và nút Gửi.
  - Thành công → hiện thông báo "Nếu email có tài khoản, thư đặt lại mật khẩu đã được gửi" (không tiết lộ email có tồn tại hay không), có nút quay lại đăng nhập.
- **Chung:**
  - Khi `LOADING`: khóa nút và các ô nhập, nút hiện vòng xoay (`CircularProgressIndicator` cạnh/trong nút).
  - Lỗi ô nhập hiện ở `TextInputLayout.setError`; lỗi Firebase hiện bằng Snackbar.
  - Form nằm trong `NestedScrollView` + `SystemBarInsets.padAll`.
  - Giao diện lấy theo `git show e6679f6:app/src/main/res/layout/activity_login.xml` / `activity_register.xml` / `activity_forgot_password.xml` (logo, tiêu đề lớn, ô bo góc). Đổi ô "SĐT hoặc email" thành ô email và bỏ segment vai trò ở màn đăng nhập (vai trò lấy từ hồ sơ).

Chuỗi mới (vi / en):

| key | vi | en |
|---|---|---|
| auth_login_title | Đăng nhập | Sign in |
| auth_login_subtitle | Đặt sân nhanh, check-in bằng mã QR | Book courts fast, check in with a QR code |
| auth_email | Email | Email |
| auth_password | Mật khẩu | Password |
| auth_forgot | Quên mật khẩu? | Forgot password? |
| auth_login_button | Đăng nhập | Sign in |
| auth_no_account | Chưa có tài khoản? | No account yet? |
| auth_go_register | Đăng ký | Sign up |
| auth_register_title | Tạo tài khoản | Create account |
| auth_complete_title | Hoàn tất hồ sơ | Complete your profile |
| auth_role_player | Người chơi | Player |
| auth_role_owner | Chủ sân | Court owner |
| auth_full_name | Họ và tên | Full name |
| auth_phone | Số điện thoại | Phone number |
| auth_confirm_password | Nhập lại mật khẩu | Confirm password |
| auth_register_button | Đăng ký | Sign up |
| auth_complete_button | Lưu hồ sơ | Save profile |
| auth_have_account | Đã có tài khoản? | Already have an account? |
| auth_forgot_title | Quên mật khẩu | Reset password |
| auth_forgot_body | Nhập email đã đăng ký, chúng tôi sẽ gửi đường dẫn đặt lại mật khẩu. | Enter your account email and we will send you a reset link. |
| auth_forgot_send | Gửi đường dẫn | Send link |
| auth_forgot_sent | Nếu email có tài khoản, thư đặt lại mật khẩu đã được gửi. Hãy kiểm tra hộp thư (cả mục Spam). | If this email has an account, a reset email has been sent. Check your inbox (and Spam). |
| auth_back_to_login | Quay lại đăng nhập | Back to sign in |
| splash_error_title | Không tải được tài khoản | Couldn't load your account |
| action_retry | Thử lại | Try again |
| action_sign_out | Đăng xuất | Sign out |
| cd_show_password | Hiện mật khẩu | Show password |

- [ ] **Step 1: Viết code** theo Interfaces và Hành vi.
- [ ] **Step 2: Build** – `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 3: Commit** – `feat: màn chờ kiểm tra đăng nhập, đăng nhập, đăng ký theo vai trò, quên mật khẩu`

---

### Task 4: Tab Tài khoản có hồ sơ và đăng xuất; kiểm tra toàn bộ trên máy ảo

**Files:**
- Create: `ui/settings/AccountViewModel.java`
- Modify: `ui/settings/AccountFragment.java`, `res/layout/fragment_account.xml` (bỏ nút debug mở giao diện chủ sân, thêm thẻ hồ sơ và nút đăng xuất), cả hai `strings.xml` (bỏ `debug_open_owner`)

**Interfaces:**
- Consumes: `ServiceLocator`, `UserRepository.get`, `AuthRepository.signOut`, `HomeRouter.openAuth`, `Role`.
- Produces: `AccountViewModel.profile(): LiveData<UiState<User>>`. Giai đoạn 5 thêm sửa hồ sơ, đổi mật khẩu, ngôn ngữ vào màn này.

**Hành vi:**
- Thẻ hồ sơ gồm ảnh đại diện chữ cái đầu (`bg_avatar`), họ tên, email, SĐT, nhãn vai trò (`Người chơi` / `Chủ sân`, dùng lại `auth_role_*`).
- Trong lúc tải thì hiện vòng xoay, lỗi thì hiện `EmptyStateView` có nút Thử lại.
- Nút **Đăng xuất** kiểu `Widget.SportHub.Button.DangerOutlined`. Bấm vào thì hỏi lại bằng `MaterialAlertDialog` ("Đăng xuất khỏi SportHub?" / "Sign out of SportHub?"), đồng ý thì `signOut()` rồi `HomeRouter.openAuth`.

- [ ] **Step 1: Viết code**, rồi `gradlew.bat assembleDebug testDebugUnitTest lintDebug`. Expected: PASS.
- [ ] **Step 2: Kiểm tra trên máy ảo** (Chính đã dán luật ở Task 2). Chụp màn hình mỗi bước:
  1. Cài mới (`adb uninstall` rồi `adb install`) → màn Đăng nhập.
  2. Đăng ký `player@sporthub.test` / `123456`, họ tên "Người chơi Demo", SĐT `0911111111`, vai trò Người chơi → vào giao diện người chơi. Tab Tài khoản đúng thông tin.
  3. Đăng xuất → màn Đăng nhập. Đăng ký `owner@sporthub.test` / `123456`, "Chủ sân Demo", `0900000001`, vai trò Chủ sân → vào giao diện chủ sân 4 tab.
  4. Đóng hẳn app, mở lại → thẳng vào giao diện chủ sân, không qua màn đăng nhập.
  5. Đăng xuất, đăng nhập sai mật khẩu → "Email hoặc mật khẩu không đúng".
  6. Đăng ký lại `player@sporthub.test` → "Email này đã có tài khoản".
  7. Bật chế độ máy bay (`adb shell cmd connectivity airplane-mode enable`), bấm Đăng nhập → "Không có kết nối mạng", nút mở lại. Tắt chế độ máy bay.
  8. Bấm Đăng nhập hai lần thật nhanh (`input tap` hai lần liền) → chỉ một yêu cầu, không lỗi.
  9. Điền nửa form Đăng ký rồi xoay ngang → chữ còn nguyên; bàn phím mở thì vẫn cuộn tới được nút Đăng ký.
  10. Quên mật khẩu với `player@sporthub.test` → hiện thông báo đã gửi.
  11. Đổi app sang tiếng Anh → các màn trên không còn chữ tiếng Việt.
- [ ] **Step 3: Commit** – `feat: tab Tài khoản hiện hồ sơ và đăng xuất; bỏ nút tạm mở giao diện chủ sân`

---

### Task 5: Tài liệu và giao giai đoạn 1

**Files:**
- Modify: `README.md` (giai đoạn 1/6; mục **Tài khoản demo**: `player@sporthub.test` / `owner@sporthub.test`, mật khẩu `123456`, ghi chú email `.test` không nhận được thư, muốn thử Quên mật khẩu thì dùng email thật; mục **Thiết lập Firebase**: dán `firestore.rules` vào Console)

- [ ] **Step 1: Sửa README**, kiểm tra mọi đường dẫn tương đối tồn tại.
- [ ] **Step 2: Commit** – `docs: README giai đoạn 1 (tài khoản demo, luật Firestore)`
- [ ] **Step 3: Review toàn nhánh** (theo executing-plans), sửa lỗi Critical/Important.
- [ ] **Step 4: Đẩy nhánh `sporthub/giai-doan-1`, mở PR** "SportHub giai đoạn 1: tài khoản", mô tả theo mục 12 Kế hoạch. **Merge squash** khi tất cả đã qua.
