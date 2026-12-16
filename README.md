# BTL-LTNC-2026

Hệ thống đấu giá trực tuyến (Client–Server, Java 21, JavaFX), Lập trình Nâng cao, Nhóm 3.

## Mô tả bài toán

Hệ thống cho phép nhiều người cùng tham gia đấu giá trực tuyến trên một máy chủ. Có ba vai trò: **Người mua**
(Bidder) xem phiên và đặt giá, **Người bán** (Seller) tạo và quản lý sản phẩm đấu giá, **Quản trị** (Admin) quản lý
mọi phiên và khóa hoặc mở khóa tài khoản. Giá mới được máy chủ kiểm tra rồi gửi ngay cho mọi client đang kết nối.
Nhiều người đặt giá cùng lúc vẫn cho kết quả đúng nhờ khóa riêng cho từng phiên, và phiên hết giờ được máy chủ tự
đóng để xác định người thắng.

## Công nghệ và môi trường

| Thành phần | Yêu cầu |
|---|---|
| Ngôn ngữ | Java, JDK 21 |
| Giao diện | JavaFX 21 (FXML) |
| Xây dựng | Maven 3.9 trở lên |
| Kiểm thử | JUnit 5, JaCoCo (ngưỡng 60% dòng) |
| Quy ước code | Checkstyle (`config/checkstyle.xml`) |
| CI | GitHub Actions (`.github/workflows/ci.yml`) |

## Cấu trúc thư mục

```text
.
├── pom.xml                      # Maven: phụ thuộc, JaCoCo, Checkstyle, exec/javafx plugin
├── config/checkstyle.xml        # Quy ước code
├── .github/workflows/ci.yml     # CI: Checkstyle rồi mvn clean verify
├── docs/KIEM_THU.md             # Bảng kiểm thử tay theo vai trò và kịch bản E1–E10
├── docs/anh/                    # Ảnh chụp màn hình
├── docs/TRINH_BAY.md            # Khung slide, câu hỏi vấn đáp, kịch bản demo
└── src
    ├── main
    │   ├── java/com/btl/ltnc
    │   │   ├── domain/          # User (Bidder, Seller, Admin), Item (Electronics, Art, Vehicle), Auction, Bid, AutoBid, SnipePolicy
    │   │   ├── factory/         # Factory Method tạo Item theo loại (ItemCreator và 3 creator)
    │   │   ├── service/         # AuctionService (khóa, luật đặt giá), AuctionScheduler, AuthService, Observer
    │   │   ├── dao/             # Lưu trữ trong bộ nhớ: AuctionDao, UserDao
    │   │   ├── storage/         # Ghi và đọc file dữ liệu (Serialization) có bộ lọc deserialization
    │   │   ├── server/          # Socket server: AuctionServer, ClientHandler, CommandRouter, Persistence
    │   │   │   └── command/     # Mỗi lệnh của client là một Command (đặt giá, tạo, sửa, xóa, đổi trạng thái)
    │   │   ├── common/          # Dùng chung hai phía: Request, Response, Event, DTO, WireGuard
    │   │   │   └── exception/   # InvalidBid, AuctionClosed, Authentication, StaleData, RequestFailed
    │   │   ├── client/          # Session (Singleton), AuctionGateway, RemoteGateway, AuctionClient (socket)
    │   │   └── ui/              # JavaFX: App, AuctionStore (model client), BidHistory (dữ liệu biểu đồ), Async
    │   │       └── controller/  # Controller của 6 màn hình
    │   └── resources/fxml/      # 6 màn hình: login, register, auction_list, auction_detail, seller_items, admin_users
    └── test/java/com/btl/ltnc   # 126 ca JUnit (server, service, domain, factory, storage, client, ui không cần JavaFX)
```

## Phạm vi

Đã làm các chức năng bắt buộc và biểu đồ giá realtime (vẽ từ lúc client đăng nhập); Anti-sniping và Auto-Bidding đã làm. Các màn hình: đăng nhập, đăng ký, danh sách phiên, chi tiết và đặt giá, quản lý sản phẩm (Seller/Admin), quản lý người dùng (Admin).

## Kiến trúc

`JavaFX Controller → AuctionGateway → Socket → ClientHandler → CommandRouter → Command → Service → Domain`,
chiều về: `Service → AuctionObserver → AuctionServer → Socket → AuctionStore → GUI`.

Thao tác mạng từ GUI chạy ở luồng nền (`ui/Async`). Mỗi phiên có một `ReentrantLock` riêng.

## Chạy

Cần JDK 21 và Maven. **Thứ tự bắt buộc: chạy server trước, rồi mới chạy client**; giao diện không dùng được
nếu chưa có server.

1. Cài JDK 21 và Maven, kiểm tra bằng `java -version` và `mvn -version`.
2. Tải mã nguồn và vào thư mục dự án.
3. (Tùy chọn) Kiểm tra toàn bộ: `mvn clean verify` (test và kiểm tra coverage).
4. Terminal thứ nhất, khởi động **server** (cổng 8888): `mvn compile exec:java`. Để cửa sổ này chạy.
5. Terminal thứ hai, khởi động **client**: `mvn javafx:run`. Muốn thêm client, mở thêm terminal và chạy lại lệnh này.
6. Đăng nhập bằng tài khoản mẫu bên dưới (mật khẩu `1234`).

```bash
mvn clean verify          # test + kiểm tra coverage
mvn compile exec:java     # server, cổng 8888
mvn javafx:run            # client; mở thêm terminal để chạy client thứ hai
```

### Console Windows hiện `?` thay chữ có dấu

Chạy trong cùng cửa sổ trước khi khởi động server (PowerShell):

```powershell
chcp 65001
$env:MAVEN_OPTS = "-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
mvn compile exec:java
```

Với `cmd`, thay dòng thứ hai bằng `set MAVEN_OPTS=-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8`.

Chạy client trên máy khác: thêm thuộc tính `auction.host` là địa chỉ máy chủ vào tùy chọn JVM của client.

Chạy thêm một phiên demo ngắn (đang diễn ra, kết thúc sau 3 phút), tiện để xem gia hạn: thêm cờ
`-Dauction.demoMinutes=3` khi chạy server, ví dụ `mvn compile exec:java -Dauction.demoMinutes=3`. Mỗi lần khởi động
với cờ này sẽ tạo thêm một phiên demo mới (dữ liệu cũ vẫn giữ).

Tài khoản mẫu (mật khẩu `1234`): `nguoiban`, `nguoimua1`, `nguoimua2`, `admin`.

## Sơ đồ lớp

```mermaid
classDiagram
    User <|-- Bidder
    User <|-- Seller
    User <|-- Admin
    Item <|-- Electronics
    Item <|-- Art
    Item <|-- Vehicle
    Auction --> Item
    Auction --> Seller
    Auction "1" *-- "*" Bid
    Auction "1" *-- "*" AutoBid
    Bid --> Bidder
    ItemCreator <|.. ElectronicsCreator
    ItemCreator <|.. ArtCreator
    ItemCreator <|.. VehicleCreator
    AuctionObserver <|.. AuctionServer
    AuctionService --> AuctionObserver
    AuctionGateway <|.. RemoteGateway
    CommandRouter --> Command
```

## Trạng thái phiên

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> RUNNING
    OPEN --> CANCELED
    RUNNING --> FINISHED : bấm kết thúc hoặc hết giờ
    RUNNING --> CANCELED
    FINISHED --> PAID : phải có người thắng
```

## Design pattern

- Singleton: `client.Session`
- Factory Method: `factory.ItemCreator`
- Observer: `service.AuctionObserver`, `server.AuctionServer`
- Command: `server.command`

## Hướng dẫn chức năng

- **Anti-sniping:** nếu có giá hợp lệ được đặt khi phiên còn từ 2 phút trở xuống, giờ kết thúc được cộng thêm 2 phút.
  Tối đa 5 lần mỗi phiên; giá bị từ chối thì không gia hạn. Giờ mới được server gửi cho mọi client nên đồng hồ đếm
  ngược tự đổi, và nhật ký ghi "Phiên được gia hạn đến ...". Sửa luật ở `domain/SnipePolicy`.

- **Bidder:** chọn phiên RUNNING, nhập giá, bấm "Đặt giá". Giá và người dẫn đầu cập nhật trên mọi client.
- **Seller:** mở "Quản lý sản phẩm" để tạo, sửa, xóa (khi phiên OPEN), bắt đầu, kết thúc, xác nhận thanh toán, hủy phiên của mình.
- **Admin:** quản lý mọi phiên (không tạo mới); khóa và mở khóa tài khoản, trừ tài khoản quản trị.
- Một tài khoản **được phép** đăng nhập ở nhiều nơi cùng lúc; luật đặt giá vẫn được kiểm ở server.
- Ô số tiền tự cập nhật theo giá tối thiểu mới, trừ khi bạn đang gõ số khác.
- Dưới bảng phiên có biểu đồ giá của phiên đang chọn, thêm điểm mới mỗi khi có người đặt giá.

## Chức năng đã hoàn thành

Dấu tích nghĩa là có cài đặt trong mã và có test tự động tương ứng ở tầng không cần giao diện. Kết quả bấm thử
trên giao diện ghi riêng trong [docs/KIEM_THU.md](docs/KIEM_THU.md).

**Bắt buộc**

- [x] Lớp và cây kế thừa: `User` → `Bidder`/`Seller`/`Admin`; `Item` → `Electronics`/`Art`/`Vehicle`; `Auction`, `Bid`
- [x] OOP: đóng gói, kế thừa, đa hình, trừu tượng (gói `domain`, `factory`)
- [x] Design pattern: Singleton (`Session`), Factory Method (`ItemCreator`), Observer (`AuctionObserver`), Command
- [x] Quản lý người dùng (3 vai trò, đăng ký, khóa và mở khóa) và sản phẩm (tạo, sửa, xóa, đổi trạng thái)
- [x] Đấu giá: đặt giá hợp lệ, cập nhật trực tiếp, tự đóng phiên hết giờ (`AuctionScheduler`), xác định người thắng
- [x] Lỗi và ngoại lệ: `InvalidBidException`, `AuctionClosedException`, `AuthenticationException`, `StaleDataException`
- [x] Đấu giá đồng thời: `ReentrantLock` riêng từng phiên, kiểm tra `revision` và `expectedStatus` trong khóa
- [x] Realtime: Observer đẩy sự kiện qua socket tới `AuctionStore` của mọi client
- [x] Kiến trúc Client–Server nhiều client đồng thời (Java Socket)
- [x] MVC: FXML + Controller + `AuctionGateway` + DAO
- [x] Maven và quy ước code (Checkstyle)
- [x] Unit test JUnit (126 ca) và JaCoCo ngưỡng 60% cho phần lõi
- [x] CI/CD: GitHub Actions chạy Checkstyle và `mvn clean verify`
- [x] Lưu dữ liệu bằng Serialization, khởi động lại server vẫn còn phiên và giá

**Tùy chọn**

- [x] Biểu đồ giá realtime (`LineChart` dưới bảng phiên, chỉ ở client, vẽ từ lúc đăng nhập)
- [x] Auto-Bidding: người mua đặt mức tối đa, hệ thống đặt giá thay (`SetAutoBid`/`CancelAutoBid`)
- [x] Anti-sniping: đặt giá khi phiên còn từ 2 phút trở xuống thì cộng thêm 2 phút, tối đa 5 lần (`SnipePolicy`)

## Đấu giá tự động (Auto-Bidding)

Người mua nhập **mức tối đa** ở khung chi tiết rồi bấm "Bật tự động". Khi có người khác đặt giá, server đặt giá thay
người đó, mỗi lần chỉ tăng vừa đủ để dẫn đầu và không vượt mức tối đa.

- **Giá thật** = nhỏ hơn giữa (tối đa của người thắng) và (tối đa của người thứ hai + một bước giá). Hai lệnh tự động
  có cùng mức tối đa thì người đăng ký sớm hơn thắng. Tính bằng công thức một lần, không lặp từng bước giá, nên bước
  giá 1 đồng với số tiền rất lớn vẫn không làm treo server (`Auction.resolveAutoBids`).
- Ví dụ (khởi điểm 10.000.000, bước giá 500.000): A bật tối đa 15.000.000, A dẫn đầu ở 10.500.000. B bật 12.000.000,
  A lên 12.500.000. C đặt tay 13.000.000, A lên 13.500.000. C đặt tay 16.000.000, vượt mức tối đa của A nên C dẫn đầu
  ở 16.000.000.
- Mức tối đa phải từ giá tối thiểu tiếp theo trở lên và không vượt số dư. Chỉ người mua, chỉ phiên đang chạy.
- "Tắt tự động" không hạ giá; giá hiện tại và người dẫn đầu giữ nguyên.
- Người đặt tay đúng bằng mức tối đa của một lệnh tự động thì người đặt tay dẫn đầu, vì lệnh không thể vượt mức tối đa.
- Bật lại với mức mới tính là đăng ký mới, nên mất thứ tự ưu tiên khi hòa.
- Lệnh của tài khoản bị khóa bị bỏ qua. Lệnh nằm trên server và được lưu cùng dữ liệu; file dữ liệu cũ chưa có
  trường này vẫn đọc được.
- Giá do lệnh tự động đặt cũng tính cho anti-sniping, nhưng mỗi lần xử lý chỉ gia hạn tối đa một lần.
- Giao diện chỉ hiển thị lệnh đã bật trong lần đăng nhập này (giao thức `Event` và `AuctionDto` không đổi).

## Test

`mvn clean verify` chạy JUnit và JaCoCo (ngưỡng 60% dòng). Coverage **không tính** gói `ui`, nên con số 60% chỉ áp dụng cho lõi nghiệp vụ và mạng, không phải toàn bộ source. Muốn đo toàn bộ cần thêm test cho giao diện.
Báo cáo nằm ở `target/site/jacoco/index.html`. `mvn checkstyle:check` kiểm tra quy ước code.

## Kiểm thử tay và ảnh chụp

Bảng kiểm theo vai trò và kịch bản E1–E10 nằm ở [docs/KIEM_THU.md](docs/KIEM_THU.md).
Ảnh chụp trong [docs/anh](docs/anh) được chụp tự động từ chương trình đang chạy trên màn hình ảo Linux, nên font và
khung cửa sổ khác Windows. Nhóm có thể thay bằng ảnh chụp trên máy của mình khi bấm thử.

| | |
|---|---|
| ![Đăng nhập](docs/anh/01_dang_nhap.png) | ![Đăng ký](docs/anh/02_dang_ky.png) |
| ![Danh sách và biểu đồ giá](docs/anh/03_danh_sach_bieu_do_gia.png) | ![Quản lý sản phẩm](docs/anh/04_quan_ly_san_pham.png) |
| ![Quản lý người dùng](docs/anh/05_quan_ly_nguoi_dung.png) | |

## Kịch bản demo

1. Chạy server và 3 client: `nguoiban`, `nguoimua1`, `nguoimua2`.
2. Seller tạo phiên rồi bấm "Bắt đầu".
3. `nguoimua1` đặt giá, `nguoimua2` thấy giá mới ngay, rồi đặt cao hơn.
4. Seller bấm "Kết thúc"; màn hình chi tiết hiện người thắng.
5. Tắt server, chạy lại, đăng nhập lại: phiên và giá vẫn còn.

Phiên tạo từ giao diện tính thời lượng theo giờ; việc tự đóng khi hết giờ được chứng minh bằng `Week10ScenarioTest`.

## Giới hạn đã biết

- Số dư chỉ là giới hạn cho từng lần đặt giá, không trừ tiền; PAID là xác nhận thủ công.
- Mật khẩu được lưu dạng băm PBKDF2 có salt, nhưng vẫn **truyền chữ thường** khi đăng nhập/đăng ký vì socket
  chưa dùng TLS. Chỉ chạy trong máy hoặc mạng tin cậy, không mở server ra Internet.
- File sao lưu `.bak` hoặc bản dữ liệu cũ tạo trước đây vẫn có thể chứa mật khẩu chữ thường; nên xóa.
- Server chỉ nhận các lớp của giao thức và giới hạn kích thước mỗi gói tin (`common/WireGuard`), nhưng chưa giới
  hạn số kết nối đồng thời.
- Xung đột khi sửa hoặc xóa phiên được phát hiện bằng `revision`; chuyển trạng thái (bắt đầu, kết thúc, thanh toán,
  hủy) kèm `expectedStatus`, tức trạng thái người dùng đang nhìn thấy. Server kiểm tra trong khóa của phiên và từ
  chối nếu đã lệch. Tác vụ nội bộ của server (tự đóng phiên hết giờ) không cần kiểm.
- File dữ liệu được đọc qua bộ lọc deserialization (`storage/DataStorage`): chỉ nhận lớp của dự án và lớp cơ bản của
  JDK, có giới hạn độ sâu, số tham chiếu, kích thước mảng. File không qua được bộ lọc bị đổi tên thành `.bak`.
- Nếu máy chủ không phản hồi trong 5 giây với một lệnh ghi (tạo, sửa, xóa, đặt giá...), client đóng kết nối để người
  dùng không bấm gửi lại và làm trùng thao tác; cần đăng nhập lại và kiểm tra danh sách. Lệnh chỉ đọc thì được thử lại.
- Server lưu file mỗi 2 giây, nên nếu bị tắt đột ngột có thể mất thay đổi vài giây cuối.
- Biểu đồ giá chỉ vẽ từ lúc đăng nhập (điểm 0 là giá lúc
  bắt đầu theo dõi), không có lịch sử trước đó vì server chưa có lệnh trả danh sách giá đã đặt.
- Đếm ngược tính theo đồng hồ máy client; server mới là nơi quyết định phiên đã hết giờ.
- Menu chuột phải trong ô nhập do JavaFX cung cấp nên có thể hiện tiếng Anh.
- Tiền dùng kiểu `double` (đủ cho phạm vi môn học); nếu làm thật nên dùng `long` hoặc `BigDecimal`.
- Nhật ký "cập nhật trực tiếp" chỉ có từ lúc đăng nhập và chỉ hiện của phiên đang xem; không phải toàn bộ lịch sử đấu giá.
- Mất kết nối thì chưa tự kết nối lại; nút "Tải lại danh sách" chỉ giúp khi lần tải đầu bị lỗi, mất kết nối thì cần đăng nhập lại.
- Giới hạn thuộc tính sản phẩm: bảo hành 0–120 tháng, năm sáng tác từ 1000 đến năm hiện tại, số km 0–2.000.000.
- Chưa có bộ lọc trạng thái trên danh sách phiên (mục làm đẹp, đã cắt).
