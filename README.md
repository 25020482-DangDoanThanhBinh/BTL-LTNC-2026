<div align="center">

# 🔨 BTL-LTNC-2026
### Hệ thống đấu giá trực tuyến Client–Server

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21-blue)
![Maven](https://img.shields.io/badge/Maven-3.9+-C71A36?logo=apachemaven&logoColor=white)
![Tests](https://img.shields.io/badge/JUnit-126%20ca-brightgreen)

Bài tập lớn **Lập trình Nâng cao** · **Nhóm 3**

### ▶️ [Xem video demo](https://drive.google.com/file/d/143YfIRdSkOtwvxZLEBeVIoKL_6ITPY__/view?usp=drive_link)

</div>

---

## 1. Bài toán và phạm vi

Nhiều người cùng đấu giá trên **một máy chủ**, mỗi người dùng một client JavaFX. Giá mới được server kiểm tra rồi **gửi ngay cho mọi client**. Phiên hết giờ được server tự đóng và xác định người thắng.

| Vai trò | Chức năng chính |
|---|---|
| 🛒 Người mua | Xem phiên, đặt giá, đấu giá tự động |
| 🏷️ Người bán | Tạo, sửa, xóa sản phẩm; bắt đầu, kết thúc, hủy phiên |
| 🛡️ Quản trị | Quản lý mọi phiên; khóa và mở khóa tài khoản |

## 2. Công nghệ và yêu cầu

| Thành phần | Chi tiết |
|---|---|
| Ngôn ngữ | **JDK 21** |
| Giao diện | **JavaFX 21** (FXML, MVC) |
| Xây dựng | **Maven 3.9+** |
| Mạng | Java Socket, cổng **8888** |
| Kiểm thử | JUnit 5, JaCoCo, Checkstyle, GitHub Actions |

Kiểm tra: `java -version` và `mvn -version`.

## 3. Kiến trúc và cấu trúc

```mermaid
flowchart LR
    GUI["🖥️ ui<br/>JavaFX"] --> GW["client<br/>Gateway"]
    GW -- Socket --> SV["🌐 server<br/>CommandRouter"]
    SV --> SVC["⚙️ service<br/>luật + khóa"]
    SVC --> DM["📦 domain"]
    SVC --> ST["💾 dao + storage"]
    SVC -. Observer .-> SV
    SV -. đẩy giá mới .-> GW
```

```text
src/main/java/com/btl/ltnc
├── domain/    User, Item, Auction, Bid, AutoBid
├── factory/   Factory Method tạo Item
├── service/   Luật đặt giá, scheduler, Observer
├── server/    Socket server, Command
├── client/    Session (Singleton), Gateway
├── ui/        JavaFX + 6 controller
├── dao/ storage/ common/
src/main/resources/fxml/   6 màn hình
src/test/                  126 ca JUnit
docs/                      Slide, kiểm thử, ảnh
```

**Design pattern:** Singleton (`Session`), Factory Method (`ItemCreator`), Observer (`AuctionObserver`), Command (`server.command`).

## 4. Chạy chương trình

> ⚠️ **Chạy Server trước, rồi mới chạy Client.**

| Bước | Terminal | Lệnh |
|:---:|---|---|
| ① | Tải code | `git clone https://github.com/25020482-DangDoanThanhBinh/BTL-LTNC-2026.git`<br>`cd BTL-LTNC-2026` |
| ② | **Terminal 1: Server** (giữ mở) | `mvn compile exec:java` |
| ③ | **Terminal 2: Client** | `mvn javafx:run` |
| ④ | Thêm client | Mở thêm terminal, chạy lại lệnh ③ |

**Tài khoản mẫu** (mật khẩu `1234`): `nguoiban` · `nguoimua1` · `nguoimua2` · `admin`

Chạy test: `mvn clean verify`

<details>
<summary>Console Windows hiện <code>?</code> thay chữ có dấu</summary>

```powershell
chcp 65001
$env:MAVEN_OPTS = "-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
mvn compile exec:java
```
</details>

## 5. Chức năng đã hoàn thành

**Bắt buộc**

- [x] OOP: `User` → Bidder/Seller/Admin; `Item` → Electronics/Art/Vehicle; `Auction`, `Bid`
- [x] 4 design pattern: Singleton, Factory Method, Observer, Command
- [x] Quản lý người dùng (đăng ký, khóa/mở khóa) và sản phẩm (tạo, sửa, xóa, đổi trạng thái)
- [x] Đặt giá hợp lệ, tự đóng phiên khi hết giờ, xác định người thắng
- [x] Đấu giá đồng thời an toàn (`ReentrantLock` riêng từng phiên)
- [x] Realtime tới mọi client qua Socket
- [x] Exception riêng, MVC, lưu dữ liệu (Serialization)
- [x] JUnit 126 ca, JaCoCo, Checkstyle, CI GitHub Actions

**Nâng cao**

- [x] 📈 **Biểu đồ giá realtime** (`LineChart`)
- [x] 🤖 **Auto-Bidding:** đặt mức tối đa, server tự đặt giá thay
- [x] ⏱️ **Anti-sniping:** đặt giá khi còn ≤ 2 phút thì cộng thêm 2 phút (tối đa 5 lần)

## 6. Giao diện

| Đăng nhập | Danh sách phiên và biểu đồ giá |
|:---:|:---:|
| ![Đăng nhập](docs/anh/01_dang_nhap.png) | ![Danh sách](docs/anh/03_danh_sach_bieu_do_gia.png) |
| **Quản lý sản phẩm** | **Quản lý người dùng** |
| ![Sản phẩm](docs/anh/04_quan_ly_san_pham.png) | ![Người dùng](docs/anh/05_quan_ly_nguoi_dung.png) |

## 7. Kịch bản demo

| Bước | Ai | Việc làm |
|:---:|---|---|
| 1 | Bạn | Chạy server và 3 client: `nguoiban`, `nguoimua1`, `nguoimua2` |
| 2 | `nguoiban` | Tạo phiên, bấm **Bắt đầu** |
| 3 | `nguoimua1` | Đặt giá → giá đổi |
| 4 | `nguoimua2` | Thấy giá mới ngay, đặt cao hơn |
| 5 | `nguoiban` | Bấm **Kết thúc** → hiện người thắng |
| 6 | Bạn | Tắt rồi chạy lại server → phiên và giá vẫn còn |

## 8. Giới hạn đã biết

- Số dư chỉ giới hạn từng lần đặt giá, không trừ tiền; PAID là xác nhận thủ công.
- Socket chưa dùng TLS, mật khẩu truyền chữ thường nên chỉ chạy trong mạng tin cậy.
- Mất kết nối thì cần đăng nhập lại; biểu đồ giá chỉ vẽ từ lúc đăng nhập.

📄 Thêm: [docs/KIEM_THU.md](docs/KIEM_THU.md) · [docs/TRINH_BAY.md](docs/TRINH_BAY.md)
