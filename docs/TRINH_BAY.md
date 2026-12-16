# Chuẩn bị trình bày và vấn đáp

Slide: [trinh_bay.pptx](trinh_bay.pptx) (7 slide, có ghi chú người nói). Slide cuối còn ô `[điền]` tên và phần việc của
từng thành viên; điền trước khi trình bày.

Đề yêu cầu ai cũng giải thích được mọi phần code. Mỗi người tự đọc theo bảng dưới rồi nói lại bằng lời của mình,
không đọc thuộc. Nếu thầy hỏi về phần đã dùng trợ lý lập trình thì nói thật.

## Câu hỏi thầy có thể hỏi

| Câu hỏi | Chỉ vào đâu trong code |
|---|---|
| Hai người đặt giá cùng lúc thì sao? | `AuctionService.placeBid` (ReentrantLock riêng từng phiên), `Auction.placeBid`; `Week10ScenarioTest` |
| Vì sao có `revision` và `expectedStatus`? | `StaleDataException`, `UpdateAuctionCommand`, `DeleteAuctionCommand`, `ChangeStatusCommand`; `StaleUpdateTest` |
| Giá mới tới các client khác bằng cách nào? | `AuctionObserver` → `AuctionServer` → socket → `AuctionStore` |
| Mỗi pattern dùng ở đâu và vì sao? | `Session`, `ItemCreator`, `AuctionObserver`, `server.command` |
| Phiên hết giờ thì ai đóng? | `AuctionScheduler` (server quyết định, client chỉ đếm ngược) |
| Dữ liệu lưu thế nào, hỏng file thì sao? | `DataStorage`, `Snapshot`, bộ lọc deserialization, đổi tên `.bak` |
| Vì sao coverage không tính giao diện? | `pom.xml` loại gói `ui`; nói thẳng như README |
| Mật khẩu có an toàn không? | Băm PBKDF2 có salt; nhưng truyền chữ thường vì chưa có TLS |
| Biểu đồ giá lấy dữ liệu ở đâu? | `BidHistory` trong `AuctionStore`, chỉ từ sự kiện client đã nhận (từ lúc đăng nhập); không đổi server |
| Anti-sniping chạy ở đâu và có an toàn đồng thời không? | `AuctionService.placeBid` gọi `Auction.extendIfNearEnd` trong cùng khóa phiên; `SnipePolicy` giữ 2 phút / 2 phút / 5 lần; client chỉ nhận `AuctionChanged` kèm giờ mới |
| Auto-bidding tính giá thế nào, sao không lặp từng bước giá? | `Auction.resolveAutoBids`: min(tối đa người thắng, tối đa người thứ hai + bước giá); lặp sẽ chạy hàng triệu lần khi bước giá 1 đồng và treo server |
| Em làm phần nào và chạy nó ra sao? | Mỗi người tự chọn một luồng và demo được từ đầu đến cuối |

## Kịch bản demo (5 bước)

1. Chạy server và 3 client: `nguoiban`, `nguoimua1`, `nguoimua2`.
2. Seller tạo phiên rồi bấm "Bắt đầu".
3. `nguoimua1` đặt giá; `nguoimua2` thấy giá mới và biểu đồ cập nhật ngay, rồi đặt cao hơn.
4. Seller bấm "Kết thúc"; màn hình chi tiết hiện người thắng.
5. Tắt server, chạy lại, đăng nhập lại: phiên và giá vẫn còn.

Trước buổi demo: mở sẵn server và 3 client đã đăng nhập, bật `chcp 65001` ở console Windows, nên quay sẵn một video dự phòng.
