# BTL-LTNC-2026

Hệ thống đấu giá trực tuyến (Client–Server, Java 21, JavaFX), Lập trình Nâng cao, Nhóm 3.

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
