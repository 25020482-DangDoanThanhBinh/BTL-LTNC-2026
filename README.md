<div align="center">

# 🔨 BTL-LTNC-2026
### Hệ thống đấu giá trực tuyến Client–Server

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21-blue)
![Maven](https://img.shields.io/badge/Maven-3.9+-C71A36?logo=apachemaven&logoColor=white)
![Socket](https://img.shields.io/badge/Java%20Socket-8888-lightgrey)
![Tests](https://img.shields.io/badge/JUnit-126%20ca-brightgreen)
![CI](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)

Bài tập lớn **Lập trình Nâng cao** · **Nhóm 3**

### ▶️ [Xem video demo](https://drive.google.com/file/d/143YfIRdSkOtwvxZLEBeVIoKL_6ITPY__/view?usp=drive_link)

</div>

---

## 📑 Mục lục

1. [Bài toán và phạm vi](#1-bài-toán-và-phạm-vi)
2. [Công nghệ và yêu cầu cài đặt](#2-công-nghệ-và-yêu-cầu-cài-đặt)
3. [Kiến trúc và cấu trúc thư mục](#3-kiến-trúc-và-cấu-trúc-thư-mục)
4. [Chạy chương trình (Server → Client)](#4-chạy-chương-trình-server--client)
5. [Chức năng đã hoàn thành](#5-chức-năng-đã-hoàn-thành)
6. [Giao diện](#6-giao-diện)
7. [Kịch bản demo](#7-kịch-bản-demo)
8. [Kiểm thử](#8-kiểm-thử)
9. [Giới hạn đã biết](#9-giới-hạn-đã-biết)

---

## 1. Bài toán và phạm vi

Nhiều người cùng đấu giá một sản phẩm trên **một máy chủ**. Mỗi người mở một client (JavaFX) kết nối qua Socket. Khi có giá mới, server kiểm tra rồi **gửi ngay cho mọi client**, nên ai cũng thấy giá hiện tại và người dẫn đầu mà không cần tải lại.

| Vai trò | Làm được gì |
|---|---|
| 🛒 **Người mua** (Bidder) | Xem phiên đang chạy, đặt giá, bật đấu giá tự động, xem biểu đồ giá |
| 🏷️ **Người bán** (Seller) | Tạo, sửa, xóa sản phẩm; bắt đầu, kết thúc, hủy phiên; xác nhận thanh toán |
| 🛡️ **Quản trị** (Admin) | Quản lý mọi phiên; khóa và mở khóa tài khoản |

**Điểm chính của hệ thống**

- ⚡ **Realtime:** giá mới tới mọi client ngay lập tức (mẫu Observer).
- 🔒 **Đúng khi đặt giá cùng lúc:** mỗi phiên có một khóa riêng, server kiểm tra luật trong khóa.
- ⏰ **Tự đóng phiên khi hết giờ** và xác định người thắng.
- 💾 **Lưu dữ liệu:** tắt rồi mở lại server vẫn còn phiên và giá.

---

## 2. Công nghệ và yêu cầu cài đặt

| Thành phần | Phiên bản / công cụ |
|---|---|
| Ngôn ngữ | **JDK 21** |
| Giao diện | **JavaFX 21** (FXML, mô hình MVC) |
| Xây dựng | **Maven 3.9+** |
| Mạng | Java Socket, cổng **8888** |
| Lưu trữ | Serialization (có bộ lọc deserialization) |
| Kiểm thử | JUnit 5, JaCoCo (ngưỡng 60% dòng lõi) |
| Chất lượng | Checkstyle, GitHub Actions |

Kiểm tra môi trường trước khi chạy:

```bash
java -version     # phải là 21
mvn -version      # phải từ 3.9 trở lên
```

---

## 3. Kiến trúc và cấu trúc thư mục

### Luồng dữ liệu

```mermaid
flowchart LR
    GUI["🖥️ ui<br/>JavaFX + Controller"] --> GW["client<br/>AuctionGateway"]
    GW -- "Socket" --> SV["🌐 server<br/>ClientHandler → CommandRouter"]
    SV --> CMD["Command<br/>(mỗi lệnh một lớp)"]
    CMD --> SVC["⚙️ service<br/>luật đặt giá, khóa, scheduler"]
    SVC --> DM["📦 domain<br/>User, Item, Auction, Bid"]
    SVC --> ST["💾 dao + storage"]
    SVC -. "Observer: sự kiện giá mới" .-> SV
    SV -. "đẩy tới mọi client" .-> GW
```

### Một lần đặt giá diễn ra thế nào

```mermaid
sequenceDiagram
    actor A as Người mua 1
    actor B as Người mua 2
    participant S as Server
    A->>S: Đặt giá 12.000.000
    S->>S: Khóa phiên, kiểm tra luật, ghi giá
    S-->>A: Thành công
    S-->>B: Sự kiện: giá mới 12.000.000 (A dẫn đầu)
    Note over B: Màn hình cập nhật ngay,<br/>biểu đồ thêm điểm mới
```

### Trạng thái của một phiên

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> RUNNING : Người bán bấm Bắt đầu
    OPEN --> CANCELED
    RUNNING --> FINISHED : Bấm kết thúc hoặc hết giờ
    RUNNING --> CANCELED
    FINISHED --> PAID : Có người thắng, xác nhận thanh toán
```

### Cấu trúc thư mục

```text
.
├── pom.xml                         # Maven: phụ thuộc, JaCoCo, Checkstyle
├── config/checkstyle.xml           # Quy ước code
├── .github/workflows/ci.yml        # CI: Checkstyle + mvn clean verify
├── docs/                           # Slide, bảng kiểm thử, ảnh chụp màn hình
└── src
    ├── main
    │   ├── java/com/btl/ltnc
    │   │   ├── domain/             # User (Bidder, Seller, Admin), Item (Electronics, Art, Vehicle),
    │   │   │                       #   Auction, Bid, AutoBid, SnipePolicy
    │   │   ├── factory/            # Factory Method tạo Item theo loại
    │   │   ├── service/            # AuctionService, AuctionScheduler, AuthService, Observer
    │   │   ├── dao/                # Kho dữ liệu trong bộ nhớ
    │   │   ├── storage/            # Ghi/đọc file dữ liệu
    │   │   ├── server/             # AuctionServer, ClientHandler, CommandRouter, command/
    │   │   ├── common/             # Request, Response, Event, DTO, exception dùng chung
    │   │   ├── client/             # Session (Singleton), AuctionGateway, AuctionClient
    │   │   └── ui/                 # App, AuctionStore, controller/ (6 màn hình)
    │   └── resources/fxml/         # login, register, auction_list, auction_detail,
    │                               #   seller_items, admin_users
    └── test/java                   # 126 ca JUnit
```

### Design pattern đã dùng

| Mẫu | Nơi dùng | Vai trò |
|---|---|---|
| **Singleton** | `client.Session` | Giữ phiên đăng nhập duy nhất của client |
| **Factory Method** | `factory.ItemCreator` | Tạo Electronics / Art / Vehicle theo loại |
| **Observer** | `service.AuctionObserver`, `AuctionServer` | Đẩy giá mới tới mọi client |
| **Command** | `server.command` | Mỗi yêu cầu của client là một lệnh riêng |

---

## 4. Chạy chương trình (Server → Client)

> ⚠️ **Thứ tự bắt buộc: chạy Server trước, rồi mới chạy Client.** Client không dùng được nếu chưa có server.

```mermaid
flowchart LR
    A["① Tải code<br/>git clone"] --> B["② Terminal 1<br/>chạy Server"]
    B --> C["③ Terminal 2<br/>chạy Client"]
    C --> D["④ Đăng nhập<br/>tài khoản mẫu"]
    C -. "muốn thêm người dùng" .-> E["Mở thêm terminal<br/>chạy lại Client"]
```

**① Tải mã nguồn**

```bash
git clone https://github.com/25020482-DangDoanThanhBinh/BTL-LTNC-2026.git
cd BTL-LTNC-2026
```

**② Terminal 1: chạy Server** (cổng 8888, để cửa sổ này mở)

```bash
mvn compile exec:java
```

**③ Terminal 2: chạy Client**

```bash
mvn javafx:run
```

Muốn thêm client thì mở thêm một terminal và chạy lại lệnh trên.

**④ Đăng nhập** bằng tài khoản mẫu (mật khẩu đều là `1234`):

| Tài khoản | Vai trò |
|---|---|
| `nguoiban` | 🏷️ Người bán |
| `nguoimua1`, `nguoimua2` | 🛒 Người mua |
| `admin` | 🛡️ Quản trị |

**Các lệnh khác**

| Mục đích | Lệnh |
|---|---|
| Chạy test và kiểm tra coverage | `mvn clean verify` |
| Kiểm tra quy ước code | `mvn checkstyle:check` |
| Server kèm 1 phiên demo kết thúc sau 3 phút | `mvn compile exec:java -Dauction.demoMinutes=3` |
| Client trên máy khác | thêm `-Dauction.host=<địa chỉ máy chủ>` vào tùy chọn JVM của client |

<details>
<summary>🪟 Console Windows hiện dấu <code>?</code> thay chữ có dấu</summary>

Chạy trong cùng cửa sổ, trước khi khởi động server (PowerShell):

```powershell
chcp 65001
$env:MAVEN_OPTS = "-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
mvn compile exec:java
```

Với `cmd`, thay dòng thứ hai bằng `set MAVEN_OPTS=-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8`.
</details>

---

## 5. Chức năng đã hoàn thành

### Bắt buộc

| | Chức năng | Chi tiết |
|---|---|---|
| ✅ | Cây lớp OOP | `User` → `Bidder`/`Seller`/`Admin`; `Item` → `Electronics`/`Art`/`Vehicle`; `Auction`, `Bid` |
| ✅ | Design pattern | Singleton, Factory Method, Observer, Command |
| ✅ | Quản lý người dùng | Đăng ký, 3 vai trò, khóa và mở khóa tài khoản |
| ✅ | Quản lý sản phẩm | Tạo, sửa, xóa (khi phiên OPEN), bắt đầu, kết thúc, hủy, xác nhận thanh toán |
| ✅ | Đặt giá | Kiểm tra giá hợp lệ, xác định người thắng khi kết thúc |
| ✅ | Tự đóng phiên | `AuctionScheduler` đóng phiên khi hết giờ |
| ✅ | Đấu giá đồng thời | `ReentrantLock` riêng từng phiên, kiểm tra phiên bản dữ liệu trong khóa |
| ✅ | Realtime | Observer đẩy sự kiện qua Socket tới mọi client |
| ✅ | Client–Server nhiều client | Java Socket, nhiều client cùng lúc |
| ✅ | Xử lý lỗi | `InvalidBidException`, `AuctionClosedException`, `AuthenticationException`, `StaleDataException` |
| ✅ | MVC | FXML + Controller + `AuctionGateway` + DAO |
| ✅ | Lưu dữ liệu | Serialization, khởi động lại vẫn còn dữ liệu |
| ✅ | Test và CI | JUnit 126 ca, JaCoCo, Checkstyle, GitHub Actions |

### Nâng cao

#### 📈 Biểu đồ giá realtime
Dưới bảng phiên có biểu đồ `LineChart` của phiên đang chọn, thêm một điểm mỗi khi có người đặt giá.

#### 🤖 Auto-Bidding (đấu giá tự động)
Người mua nhập **mức tối đa**, server tự đặt giá thay, mỗi lần chỉ tăng vừa đủ để dẫn đầu và không vượt mức tối đa.

Ví dụ (khởi điểm 10.000.000, bước giá 500.000):

| Bước | Hành động | Giá hiện tại | Dẫn đầu |
|---|---|---|---|
| 1 | A bật tự động, tối đa 15.000.000 | 10.500.000 | A |
| 2 | B bật tự động, tối đa 12.000.000 | 12.500.000 | A |
| 3 | C đặt tay 13.000.000 | 13.500.000 | A |
| 4 | C đặt tay 16.000.000 (vượt mức của A) | 16.000.000 | **C** |

#### ⏱️ Anti-sniping (chống đặt giá phút chót)
Nếu có giá hợp lệ được đặt khi phiên còn **từ 2 phút trở xuống**, giờ kết thúc được cộng thêm **2 phút**, tối đa 5 lần mỗi phiên. Đồng hồ đếm ngược trên mọi client tự đổi theo.

---

## 6. Giao diện

| 🔐 Đăng nhập | 📝 Đăng ký |
|:---:|:---:|
| ![Đăng nhập](docs/anh/01_dang_nhap.png) | ![Đăng ký](docs/anh/02_dang_ky.png) |

| 📈 Danh sách phiên và biểu đồ giá realtime |
|:---:|
| ![Danh sách và biểu đồ giá](docs/anh/03_danh_sach_bieu_do_gia.png) |

| 🏷️ Quản lý sản phẩm (Seller/Admin) | 👥 Quản lý người dùng (Admin) |
|:---:|:---:|
| ![Quản lý sản phẩm](docs/anh/04_quan_ly_san_pham.png) | ![Quản lý người dùng](docs/anh/05_quan_ly_nguoi_dung.png) |

---

## 7. Kịch bản demo

Làm theo khi xem video hoặc tự chạy thử:

| Bước | Ai làm | Việc cần làm | Kết quả mong đợi |
|:---:|---|---|---|
| 1 | Bạn | Chạy 1 server và 3 client, đăng nhập `nguoiban`, `nguoimua1`, `nguoimua2` | Cả 3 vào được danh sách phiên |
| 2 | `nguoiban` | Tạo phiên mới, bấm **Bắt đầu** | Phiên chuyển sang RUNNING |
| 3 | `nguoimua1` | Chọn phiên, nhập giá, bấm **Đặt giá** | Giá đổi, `nguoimua1` dẫn đầu |
| 4 | `nguoimua2` | Quan sát rồi đặt giá cao hơn | Mọi client thấy giá mới ngay, biểu đồ thêm điểm |
| 5 | `nguoiban` | Bấm **Kết thúc** | Màn hình chi tiết hiện người thắng |
| 6 | Bạn | Tắt server, chạy lại, đăng nhập lại | Phiên và giá vẫn còn |

---

## 8. Kiểm thử

```bash
mvn clean verify
```

- **126 ca JUnit** cho server, service, domain, factory, storage, client.
- **JaCoCo** yêu cầu tối thiểu 60% dòng. Con số này **không tính gói `ui`**. Báo cáo ở `target/site/jacoco/index.html`.
- **CI:** mỗi lần push, GitHub Actions chạy Checkstyle rồi `mvn clean verify`.
- Bảng kiểm thử tay theo vai trò: [docs/KIEM_THU.md](docs/KIEM_THU.md). Khung slide và câu hỏi vấn đáp: [docs/TRINH_BAY.md](docs/TRINH_BAY.md).

---

## 9. Giới hạn đã biết

- Số dư chỉ giới hạn từng lần đặt giá, không trừ tiền; trạng thái PAID là xác nhận thủ công.
- Mật khẩu lưu dạng băm PBKDF2 có salt, nhưng **truyền chữ thường** khi đăng nhập vì socket chưa dùng TLS. Chỉ chạy trong máy hoặc mạng tin cậy.
- Mất kết nối thì chưa tự kết nối lại, cần đăng nhập lại.
- Server lưu file mỗi 2 giây, nên tắt đột ngột có thể mất thay đổi vài giây cuối.
- Biểu đồ giá chỉ vẽ từ lúc đăng nhập, chưa có lịch sử trước đó.
- Tiền dùng kiểu `double` (đủ cho phạm vi môn học).
