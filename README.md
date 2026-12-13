# BTL-LTNC-2026

Hệ thống đấu giá trực tuyến (Client–Server, Java 21, JavaFX), Lập trình Nâng cao, Nhóm 3.

## Phạm vi

Bản này dừng ở yêu cầu đến tuần 10. Các màn hình: đăng nhập, đăng ký, danh sách phiên, chi tiết và đặt giá, quản lý sản phẩm (Seller/Admin), quản lý người dùng (Admin).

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
- **Admin:** quản lý mọi phiên; khóa và mở khóa tài khoản.

## Test

`mvn clean verify` chạy JUnit và JaCoCo (ngưỡng 60% dòng). Coverage **không tính** gói `ui`, nên con số 60% chỉ áp dụng cho lõi nghiệp vụ và mạng, không phải toàn bộ source. Muốn đo toàn bộ cần thêm test cho giao diện.
Báo cáo nằm ở `target/site/jacoco/index.html`. `mvn checkstyle:check` kiểm tra quy ước code.

## Kịch bản demo

1. Chạy server và 3 client: `nguoiban`, `nguoimua1`, `nguoimua2`.
2. Seller tạo phiên rồi bấm "Bắt đầu".
3. `nguoimua1` đặt giá, `nguoimua2` thấy giá mới ngay, rồi đặt cao hơn.
4. Seller bấm "Kết thúc"; màn hình chi tiết hiện người thắng.
5. Tắt server, chạy lại, đăng nhập lại: phiên và giá vẫn còn.

Phiên tạo từ giao diện tính thời lượng theo giờ; việc tự đóng khi hết giờ được chứng minh bằng `Week10ScenarioTest`.

## Giới hạn đã biết

- Số dư chỉ là giới hạn cho từng lần đặt giá, không trừ tiền; PAID là xác nhận thủ công.
- Mật khẩu lưu và truyền dạng chữ thường; socket không mã hóa, chỉ dùng cho demo.
- Server lưu file mỗi 2 giây, nên nếu bị tắt đột ngột có thể mất thay đổi vài giây cuối.
- Chưa làm Auto-bidding, Anti-sniping, biểu đồ giá (phần tùy chọn).
