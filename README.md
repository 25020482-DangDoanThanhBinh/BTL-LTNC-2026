# BTL-LTNC-2026

Hệ thống đấu giá trực tuyến (Client–Server, Java 21, JavaFX), Lập trình Nâng cao, Nhóm 3.

## Phạm vi

Bản này làm đến hết tuần 12. Các màn hình: đăng nhập, đăng ký, danh sách phiên, chi tiết và đặt giá, quản lý sản phẩm (Seller/Admin), quản lý người dùng (Admin).

## Kiến trúc

`JavaFX Controller → AuctionGateway → Socket → ClientHandler → CommandRouter → Command → Service → Domain`,
chiều về: `Service → AuctionObserver → AuctionServer → Socket → AuctionStore → GUI`.

Thao tác mạng từ GUI chạy ở luồng nền (`ui/Async`). Mỗi phiên có một `ReentrantLock` riêng.

## Chạy

Cần JDK 21 và Maven. Chạy server trước, giao diện bắt buộc phải có server.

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

- **Bidder:** chọn phiên RUNNING, nhập giá, bấm "Đặt giá". Giá và người dẫn đầu cập nhật trên mọi client.
- **Seller:** mở "Quản lý sản phẩm" để tạo, sửa, xóa (khi phiên OPEN), bắt đầu, kết thúc, xác nhận thanh toán, hủy phiên của mình.
- **Admin:** quản lý mọi phiên (không tạo mới); khóa và mở khóa tài khoản, trừ tài khoản quản trị.
- Một tài khoản **được phép** đăng nhập ở nhiều nơi cùng lúc; luật đặt giá vẫn được kiểm ở server.
- Ô số tiền tự cập nhật theo giá tối thiểu mới, trừ khi bạn đang gõ số khác.

## Test

`mvn clean verify` chạy JUnit và JaCoCo (ngưỡng 60% dòng). Coverage **không tính** gói `ui`, nên con số 60% chỉ áp dụng cho lõi nghiệp vụ và mạng, không phải toàn bộ source. Muốn đo toàn bộ cần thêm test cho giao diện.
Báo cáo nằm ở `target/site/jacoco/index.html`. `mvn checkstyle:check` kiểm tra quy ước code.

## Kiểm thử tay và ảnh chụp

Bảng kiểm theo vai trò và kịch bản E1–E10 nằm ở [docs/KIEM_THU.md](docs/KIEM_THU.md).
Ảnh chụp màn hình chưa có; nhóm chụp khi bấm thử và lưu vào `docs/anh/`.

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
- Chưa làm Auto-bidding, Anti-sniping, biểu đồ giá (phần tùy chọn).
- Đếm ngược tính theo đồng hồ máy client; server mới là nơi quyết định phiên đã hết giờ.
- Menu chuột phải trong ô nhập do JavaFX cung cấp nên có thể hiện tiếng Anh.
- Tiền dùng kiểu `double` (đủ cho phạm vi môn học); nếu làm thật nên dùng `long` hoặc `BigDecimal`.
- Nhật ký "cập nhật trực tiếp" chỉ có từ lúc đăng nhập và chỉ hiện của phiên đang xem; không phải toàn bộ lịch sử đấu giá.
- Mất kết nối thì chưa tự kết nối lại; nút "Tải lại danh sách" chỉ giúp khi lần tải đầu bị lỗi, mất kết nối thì cần đăng nhập lại.
- Giới hạn thuộc tính sản phẩm: bảo hành 0–120 tháng, năm sáng tác từ 1000 đến năm hiện tại, số km 0–2.000.000.
- Chưa có bộ lọc trạng thái trên danh sách phiên (mục làm đẹp, đã cắt).
