# Bảng kiểm thử tuần 11–12

Cột **Bấm thử** để trống cho tới khi có người làm thật trên giao diện (Đạt / Không đạt, ghi chú).
Chạy 1 server và 3 client. Cột **Test tự động** chỉ kiểm phần server và client mạng, không kiểm giao diện.

## Theo vai trò

| Vai trò | Việc cần làm | Kết quả đúng | Bấm thử |
|---|---|---|---|
| Người mua | Đăng ký, đăng nhập (thử phím Enter) | Ô nào cũng có nhãn; vào được danh sách | |
| Người mua | Chọn phiên đang diễn ra, đặt giá | Báo xanh, có đếm ngược, lịch sử tự cuộn | |
| Người mua | Đặt giá thấp hơn mức tối thiểu | Báo đỏ, nêu giá tối thiểu | |
| Người mua | Đang gõ số khác thì client khác đặt giá | Số đang gõ được giữ, có dòng báo giá mới | |
| Người bán | Tạo cả 3 loại sản phẩm | Nhãn thuộc tính đổi theo loại; dòng mới được chọn | |
| Người bán | Sửa, bắt đầu, kết thúc, thanh toán, hủy, xóa | Nút mờ có lý do; Xóa và Hủy có hỏi lại | |
| Người bán | Đang gõ form thì có người đặt giá | Form không bị ghi đè | |
| Quản trị | Khóa rồi mở khóa một tài khoản | Khóa có hỏi lại; không khóa được quản trị | |
| Chung | Tắt server rồi bấm đăng nhập | Câu tiếng Việt màu đỏ | |
| Chung | Đăng ký, chọn Người bán | Ô số dư biến mất; cửa sổ không bị cắt | |
| Chung | Rà chữ tiếng Anh, thanh cuộn, cửa sổ bị cắt | Không còn | |

## Kịch bản end-to-end

| Mã | Kịch bản | Test tự động | Bấm thử |
|---|---|---|---|
| E1 | Hai người mua đặt giá cùng lúc | `Week10ScenarioTest` | |
| E2 | Phiên hết giờ khi đang đặt giá | `Week10ScenarioTest` (server); nút và người thắng phải bấm thử | |
| E3 | Tắt server khi client đang mở | `EndToEndTest` | |
| E4 | Khởi động lại server | `Week10ScenarioTest`, `SocketIntegrationTest` | |
| E5 | Một tài khoản đăng nhập hai nơi (cho phép) | `EndToEndTest` | |
| E6 | Người mua gửi lệnh của người bán | `EndToEndTest` | |
| E7 | Dữ liệu sai | `EndToEndTest`, `ValidationTest`; chữ trong ô giá phải bấm thử | |
| E8 | Bị khóa khi đang đăng nhập | `EndToEndTest` | |
| E9 | Đăng xuất rồi đăng nhập tài khoản khác | `EndToEndTest` (tầng mạng) | |
| E10 | Nhiều client cùng nhận sự kiện | `EndToEndTest` (6 client) | |

Kịch bản E2: phiên tạo từ giao diện ngắn nhất là 1 giờ, nên muốn xem hết giờ trên màn hình phải chờ hoặc sửa tạm dữ liệu mẫu.
