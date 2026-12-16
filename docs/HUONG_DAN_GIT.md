# Hướng dẫn làm việc với Git cho Nhóm 8

Tài liệu này giúp 4 người cùng sửa một dự án mà không ghi đè code của nhau. Đọc hết một lần (khoảng 10 phút), sau đó chỉ cần mở lại [Bảng lệnh nhanh](#bảng-lệnh-nhanh) và [Khi gặp sự cố](#khi-gặp-sự-cố).

Repo: https://github.com/havanchinh20055-dot/DatSanTheThao

## 5 quy tắc

1. **Không ai sửa thẳng trên `main`.** `main` luôn phải build và chạy được. Mọi thay đổi vào `main` đều qua Pull Request (PR).
2. **Mỗi việc một nhánh**, tạo từ `main` mới nhất. Nhánh nên sống 1–3 ngày. Nhánh để càng lâu thì càng dễ xung đột.
3. **Kéo `main` về trước khi bắt đầu việc mới.**
4. **Test phải qua và app phải chạy được** trước khi mở PR.
5. **Commit nhỏ, lời nhắn rõ ràng.** Mỗi commit làm một việc, đọc lời nhắn là biết commit đó làm gì.

Nhánh `dev` là nhánh dựng bản đầu, nhóm không dùng nữa. Mọi nhánh mới đều tạo từ `main`.

## Chuẩn bị (làm một lần)

### 1. Cài đặt và nhận quyền

- Cài **Git for Windows**: https://git-scm.com/download/win. Cứ để các lựa chọn mặc định, trong đó có *Git Credential Manager* để đăng nhập GitHub qua trình duyệt.
- Gửi username GitHub cho Chính để được mời vào repo. Sau đó mở email mời, hoặc vào https://github.com/havanchinh20055-dot/DatSanTheThao/invitations, rồi bấm **Accept invitation**.

### 2. Khai báo tên và email

Mở **Git Bash** (hoặc Terminal trong Android Studio) và chạy:

```bash
git config --global user.name "Họ Và Tên"
git config --global user.email "email-cua-ban@example.com"
```

Email này hiện công khai trong lịch sử commit. Nếu không muốn lộ email thật:

- Vào GitHub → **Settings → Emails**, tick **Keep my email addresses private**.
- Dùng địa chỉ dạng `12345678+username@users.noreply.github.com` hiện ngay dưới ô đó.

Email phải là email đã gắn với tài khoản GitHub thì commit mới hiện avatar của bạn.

### 3. Tải dự án về máy

Chọn thư mục **không có dấu tiếng Việt và không có khoảng trắng**, ví dụ `D:\AndroidProjects`, vì Gradle trên Windows hay lỗi với đường dẫn có dấu.

- **Bằng Android Studio:** *File → New → Project from Version Control*, dán `https://github.com/havanchinh20055-dot/DatSanTheThao.git`, rồi bấm **Clone**.
- **Bằng dòng lệnh:**

  ```bash
  cd /d/AndroidProjects
  git clone https://github.com/havanchinh20055-dot/DatSanTheThao.git
  ```

  Sau đó mở thư mục bằng Android Studio (*File → Open*).

Chờ Gradle sync xong rồi bấm **Run ▶** để chắc chắn app chạy được trên máy bạn. File `local.properties` (đường dẫn SDK) sẽ do Android Studio tự tạo. File này không đưa lên Git.

## Quy trình hằng ngày

Ví dụ: bạn phụ trách việc "lọc sân theo môn".

### Bước 1: Cập nhật `main`

```bash
git switch main
git pull
```

Trong Android Studio: bấm vào tên nhánh ở góc trên bên trái, chọn `main` → **Checkout**. Sau đó vào *Git → Pull*.

### Bước 2: Tạo nhánh mới

```bash
git switch -c feature/loc-theo-mon
```

Trong Android Studio: bấm tên nhánh, chọn **New Branch…**, gõ tên rồi tick *Checkout branch*.

**Cách đặt tên nhánh:** `loai/mo-ta-ngan`, viết không dấu, các từ nối bằng dấu gạch ngang.

| Tiền tố | Dùng khi | Ví dụ |
|---|---|---|
| `feature/` | thêm chức năng | `feature/nhac-gio-choi` |
| `fix/` | sửa lỗi | `fix/xoay-man-mat-anh` |
| `ui/` | chỉnh giao diện | `ui/mau-the-san-toi` |
| `test/` | viết thêm test | `test/kiem-tra-trung-gio` |
| `docs/` | tài liệu, báo cáo | `docs/bao-cao-chuong-3` |

### Bước 3: Code và commit

Làm xong mỗi phần nhỏ chạy được thì commit một lần, đừng dồn cả ngày vào một commit.

```bash
git status                 # xem đã sửa những file nào
git add -A                 # chọn tất cả thay đổi để commit
git commit -m "feat: thêm chip lọc sân theo môn"
```

Trong Android Studio: bấm **Ctrl+K**, tick các file cần commit, gõ lời nhắn rồi bấm **Commit**.

Xem lại danh sách file trước khi commit. Không được có: `build/`, `.idea/`, `local.properties`, file `.jks`/keystore, file chứa mật khẩu hay API key. `.gitignore` đã chặn sẵn phần lớn các file này.

**Cách viết lời nhắn commit:** `loai: việc đã làm`, viết tiếng Việt có dấu.

| Loại | Nghĩa |
|---|---|
| `feat` | chức năng mới |
| `fix` | sửa lỗi |
| `ui` | chỉnh giao diện, không đổi logic |
| `test` | thêm/sửa test |
| `refactor` | sắp xếp lại code, không đổi hành vi |
| `docs` | tài liệu |

Tốt: `fix: giữ ảnh sân khi xoay màn hình`. Không nên: `update`, `sửa`, `abc`.

### Bước 4: Kiểm tra trước khi đẩy lên

```bash
gradlew.bat testDebugUnitTest
```

Lệnh này phải báo **BUILD SUCCESSFUL**. Sau đó bấm Run để thử app trên máy ảo, cả giao diện sáng và tối nếu bạn có sửa UI.

### Bước 5: Đẩy nhánh lên GitHub

```bash
git push -u origin feature/loc-theo-mon
```

Lần đầu Git sẽ mở trình duyệt để bạn đăng nhập GitHub. Những lần push sau trên cùng nhánh chỉ cần `git push`.

Trong Android Studio: **Ctrl+Shift+K**, rồi bấm **Push**.

### Bước 6: Mở Pull Request

Vào trang repo, GitHub sẽ hiện nút **Compare & pull request** màu vàng. Bấm nút đó, kiểm tra *base* là `main`, rồi điền:

- **Tiêu đề:** giống lời nhắn commit chính, ví dụ `feat: lọc sân theo môn`.
- **Mô tả:** làm gì, vì sao, đã thử những gì. Nếu có đổi giao diện thì kéo thả ảnh chụp màn hình vào.
- **Reviewers:** nên chọn một bạn trong nhóm, nhất là khi PR sửa code của phần người khác đang làm. Không bắt buộc.

### Bước 7: Review và merge

**Người review:**

1. Vào tab **Files changed** đọc code. Bấm dấu **+** cạnh dòng code để góp ý.
2. Nếu cần thử thật, chạy:

   ```bash
   git fetch
   git switch feature/loc-theo-mon
   ```

   rồi bấm Run.
3. Thấy ổn thì bấm **Review changes → Approve**. Chưa ổn thì chọn **Request changes** và ghi rõ cần sửa gì.

**Người viết** sửa theo góp ý ngay trên nhánh đó, commit rồi `git push`. PR sẽ tự cập nhật.

GitHub không bắt phải có Approve mới được merge. Nếu đã nhờ người review thì đợi họ Approve hoặc sửa xong theo góp ý rồi mới merge. Nếu không nhờ ai thì tự đọc lại tab **Files changed** một lượt. Sau đó người viết bấm **Squash and merge**: cả nhánh gộp thành một commit gọn trên `main`. Sau đó bấm **Delete branch**.

### Bước 8: Dọn dẹp trên máy

```bash
git switch main
git pull
git branch -D feature/loc-theo-mon
```

Phải dùng `-D` (chữ hoa) vì sau khi squash, Git không nhận ra nhánh đã được gộp.

Quay lại Bước 1 cho việc tiếp theo.

## Cập nhật nhánh khi `main` đã thay đổi

Nếu bạn đang làm dở mà bạn khác vừa merge vào `main`, hãy đưa phần mới đó vào nhánh của mình (làm trước khi mở PR, hoặc khi GitHub báo có xung đột):

```bash
git switch main
git pull
git switch feature/loc-theo-mon
git merge main
```

## Xử lý xung đột (conflict)

Xung đột xảy ra khi hai người sửa cùng một chỗ trong cùng một file. Git không tự chọn được nên dừng lại hỏi bạn. Đây là chuyện bình thường, không phải lỗi.

1. Sau `git merge main`, Git báo `CONFLICT (content): Merge conflict in ...`.
2. Trong Android Studio, mở *Git → Resolve Conflicts…*. Màn hình chia 3 cột: bên trái là code của bạn, bên phải là code từ `main`, ở giữa là kết quả. Chọn giữ bên nào (thường là **giữ cả hai** rồi chỉnh tay) và bấm **Apply**.
3. Nếu sửa bằng tay, file sẽ có các đoạn đánh dấu như sau:

   ```
   <<<<<<< HEAD
   code của bạn
   =======
   code từ main
   >>>>>>> main
   ```

   Sửa thành nội dung đúng, rồi **xóa cả ba dòng đánh dấu**.
4. Chạy lại test và app, sau đó:

   ```bash
   git add -A
   git commit -m "merge main vào feature/loc-theo-mon"
   git push
   ```

Rối quá thì chạy `git merge --abort` để quay về như trước khi merge, rồi nhờ người viết đoạn code kia ngồi xử lý cùng.

## Những file dễ đụng nhau

Đây là các file cả nhóm cùng sửa, nên cẩn thận hơn:

| File | Lưu ý |
|---|---|
| `res/values/strings.xml`, `res/values-en/strings.xml` | Thêm chuỗi mới **vào cuối nhóm của màn mình** (có chú thích theo màn), và thêm bản tiếng Anh cùng lúc: thiếu bản tiếng Anh thì lint báo lỗi, build không qua. Không sắp xếp lại hay đổi tên chuỗi của người khác. |
| `res/values/colors.xml`, `themes.xml` | Hỏi nhóm trước khi đổi màu chung. Mọi màu mới phải có đủ bản sáng và bản tối (`values-night/`). |
| `data/model/`, `firestore.rules` | Đổi tên trường hay cấu trúc dữ liệu trên Firestore thì báo nhóm trước: dữ liệu cũ trên cloud không tự đổi theo, và luật bảo mật phải sửa cùng lúc. |
| `AndroidManifest.xml`, `app/build.gradle.kts` | Thêm Activity, quyền hoặc thư viện mới thì ghi rõ trong mô tả PR. Merge PR loại này sớm để người khác sync Gradle. |
| `res/navigation/*.xml`, `res/menu/*_bottom_nav.xml` | Thêm tab hay đổi điều hướng thì báo nhóm trước. |

Cách tránh xung đột tốt nhất là chia việc theo màn hình hoặc theo chức năng (xem *Gợi ý chia việc* trong README), và merge thường xuyên thay vì để nhánh vài tuần.

## Khi gặp sự cố

**Lỡ commit trên `main` (chưa push).** Chuyển các commit đó sang một nhánh mới, rồi đưa `main` về như trên GitHub:

```bash
git switch -c feature/ten-viec      # nhánh mới mang theo các commit vừa làm
git switch main
git reset --hard origin/main
git switch feature/ten-viec
```

**`git push` bị từ chối (`rejected … fetch first`).** Trên GitHub có commit mà máy bạn chưa có. Chạy `git pull`, xử lý xung đột nếu có, rồi `git push` lại. **Không dùng `--force`**, nhất là trên `main`.

**Muốn bỏ thay đổi chưa commit ở một file:**

```bash
git restore duong/dan/file.java
```

Lưu ý: thay đổi đã bỏ là mất hẳn.

**Viết sai lời nhắn commit cuối cùng (chưa push):**

```bash
git commit --amend -m "lời nhắn đúng"
```

**Quên chưa commit mà cần chuyển nhánh:**

```bash
git stash          # cất tạm các thay đổi
git switch nhanh-khac
# ... làm việc khác, quay về nhánh cũ ...
git stash pop      # lấy lại các thay đổi đã cất
```

**Pull xong Android Studio báo lỗi Gradle.** Thử theo thứ tự: *File → Sync Project with Gradle Files*, rồi *Build → Clean Project*, cuối cùng là *File → Invalidate Caches → Restart*.

**Pull xong app crash ngay khi mở.** Xem lỗi trong *Logcat* của Android Studio. Nếu lỗi nhắc tới một trường dữ liệu, có thể cấu trúc dữ liệu trên Firestore vừa đổi: hỏi người đã đổi. Nếu vẫn không rõ, gỡ app trên máy ảo (hoặc *Settings → Apps → SportHub → Storage → Clear storage*) rồi chạy lại.

**Lỡ đẩy file chứa mật khẩu hay khóa lên GitHub.** Báo ngay cho cả nhóm và đổi mật khẩu/khóa đó. Xóa file trong commit sau **không** đủ, vì nó vẫn còn trong lịch sử.

## Bảng lệnh nhanh

| Việc | Lệnh |
|---|---|
| Xem đang ở nhánh nào, đã sửa gì | `git status` |
| Cập nhật `main` | `git switch main` rồi `git pull` |
| Tạo nhánh mới | `git switch -c feature/ten-viec` |
| Commit | `git add -A` rồi `git commit -m "feat: ..."` |
| Đẩy nhánh lần đầu | `git push -u origin feature/ten-viec` |
| Đẩy các lần sau | `git push` |
| Đưa `main` mới vào nhánh mình | `git merge main` (đứng ở nhánh mình, sau khi pull `main`) |
| Xem lịch sử gọn | `git log --oneline --graph -15` |
| Xem đã sửa gì chưa commit | `git diff` |
| Thử nhánh của bạn khác | `git fetch` rồi `git switch ten-nhanh` |
| Chạy test | `gradlew.bat testDebugUnitTest` |

## Dành cho chủ repo

Các thiết lập trên GitHub để quy tắc được áp dụng tự động:

- **Settings → Collaborators → Add people:** mời 3 bạn với quyền *Write*.
- **Settings → Branches → Add branch ruleset** (hoặc *Add classic branch protection rule*) cho `main`:
  - Bật *Require a pull request before merging*, số approval cần có là 0. Chủ repo không tự Approve được PR của mình, nên đặt 1 thì PR của chủ repo sẽ bị chặn khi chưa có bạn nào duyệt.
  - Bật *Block force pushes*.
- **Settings → General → Pull Requests:** chỉ bật *Allow squash merging* và bật *Automatically delete head branches*.
