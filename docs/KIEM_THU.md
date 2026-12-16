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
| Người mua | Xem biểu đồ giá khi client khác đặt giá liên tiếp; đổi sang phiên khác; bỏ chọn | Có thêm điểm mỗi lần đặt giá; đổi phiên thì biểu đồ đổi theo; bỏ chọn thì trống | |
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
| E2 | Phiên hết giờ khi đang đặt giá | `Week10ScenarioTest` (scheduler đóng phiên đúng giờ); bấm thử chỉ cần xem nút Đặt giá mờ và người thắng hiện khi phiên bị đóng | |
| E3 | Tắt server khi client đang mở | `EndToEndTest` | |
| E4 | Khởi động lại server | `Week10ScenarioTest`, `SocketIntegrationTest` | |
| E5 | Một tài khoản đăng nhập hai nơi (cho phép) | `EndToEndTest` | |
| E6 | Người mua gửi lệnh của người bán | `EndToEndTest` | |
| E7 | Dữ liệu sai | `EndToEndTest`, `ValidationTest`; chữ trong ô giá phải bấm thử | |
| E8 | Bị khóa khi đang đăng nhập | `EndToEndTest` | |
| E9 | Đăng xuất rồi đăng nhập tài khoản khác | `EndToEndTest` (chỉ tầng mạng: kết nối cũ đóng và không nhận sự kiện); phải bấm thử trên giao diện: đăng xuất, đăng nhập tài khoản khác, không còn dữ liệu của tài khoản cũ | |
| E10 | Nhiều client cùng nhận sự kiện | `EndToEndTest` (6 client) | |

Kịch bản E2: phiên tạo từ giao diện ngắn nhất là 1 giờ, nên không cần chờ: việc tự đóng phiên đúng giờ đã được test tự động. Khi bấm thử chỉ cần để Seller bấm "Kết thúc" và xem các client cập nhật.

## Mục sửa sau rà soát (bấm thử)

Điền Đạt / Không đạt sau khi chạy ứng dụng thật.

| Mã | Việc cần bấm thử | Kết quả đúng | Bấm thử |
|---|---|---|---|
| R1 | Người mua: Ctrl+nhấp vào dòng đang chọn | Khung chi tiết về "Chưa chọn phiên đấu giá", ô giá mờ; có cập nhật từ client khác cũng không tự chọn lại | |
| R2 | Người bán: chọn phiên rồi Ctrl+nhấp bỏ chọn | Các nút Sửa/Xóa/Bắt đầu mờ | |
| R3 | Người bán: xóa một phiên OPEN | Form về trạng thái tạo mới, không còn dữ liệu phiên đã xóa | |
| R4 | Người bán: nhập sản phẩm Điện tử rồi đổi sang Nghệ thuật | Hai ô thuộc tính được xóa | |
| R5 | Người bán: bấm "Tạo mới" liên tiếp nhanh | Chỉ tạo một phiên; trong lúc xử lý mọi ô nhập, bảng và nút đều mờ | |
| R6 | Người bán: nhập mô tả "Máy đẹp 99%" rồi tạo | Người mua thấy dòng "Mô tả: Máy đẹp 99%" ở chi tiết | |
| R7 | Người bán: nút "Làm mới biểu mẫu", "Xác nhận thanh toán" | Làm mới đưa form về trống; thanh toán có hộp xác nhận | |
| R8 | Người mua: xem phiên chưa bắt đầu hoặc đã kết thúc | Ô số tiền và nút Đặt giá đều mờ, có lý do | |
| R9 | Người mua: đặt giá phiên A rồi chuyển ngay sang phiên B | Thông báo có ghi "tại phiên A", ô số tiền của B không bị ghi đè | |
| R10 | Đăng nhập/Đăng ký: bấm gửi | Ô nhập và mọi nút (kể cả Quay lại) mờ trong lúc chờ | |
| R11 | Nhật ký: xem phiên A trong khi phiên B có nhiều sự kiện | Nhật ký phiên A không mất dòng cũ | |
| R12 | Ngày giờ kết thúc ở chi tiết | Có năm, dạng dd/MM/yyyy HH:mm | |
| R13 | Admin khóa tài khoản đang đăng nhập | Tài khoản đó không còn nhận cập nhật giá | |
| R14 | Người bán: chọn một phiên có sẵn | "Tạo mới" mờ, chỉ "Sửa" bấm được; muốn tạo mới phải bấm "Làm mới biểu mẫu" | |
| R15 | Người bán: Ctrl+nhấp bỏ chọn dòng | Các ô nhập được xóa sạch, về trạng thái tạo mới | |
| R16 | Hai client cùng tài khoản Seller: client 1 đang gõ dở mô tả, client 2 sửa và lưu phiên đó | Client 1 không mất chữ đang gõ, hiện cảnh báo, "Sửa" mờ; bấm "Tải dữ liệu mới" thì lấy bản mới | |
| R17 | Người bán: sửa và lưu một phiên chính mình | Không hiện cảnh báo xung đột giả | |
| R18 | Admin: bấm Khóa rồi nhấp sang dòng khác ngay | Bảng mờ trong lúc chờ, không bị nhảy dòng | |
| R19 | Người bán: nhập mô tả nhiều dòng | Ô mô tả cao 3 dòng, xuống dòng được, người mua thấy nội dung | |
| R20 | Người bán: chọn phiên A, sửa mô tả (chưa lưu), chọn phiên B | Hiện hộp thoại "Bạn đang có thay đổi chưa lưu"; "Tiếp tục chỉnh sửa" giữ nguyên phiên A và chữ đang gõ, "Bỏ thay đổi" chuyển sang B | |
| R21 | Người bán: gõ dở rồi bấm Làm mới biểu mẫu, Bắt đầu, Kết thúc hoặc Hủy phiên | Có hỏi trước khi bỏ chữ chưa lưu; chọn tiếp tục chỉnh sửa thì không có gì thay đổi | |
| R22 | Người bán: chọn phiên đang diễn ra (RUNNING); Admin: chưa chọn phiên nào | Các ô nhập đều mờ; chỉ chọn phiên chưa bắt đầu (hoặc Người bán đang ở chế độ tạo mới) mới nhập được | |
| A1 | Chạy server với `-Dauction.demoMinutes=3`; người mua đặt giá khi còn trên 2 phút | Giờ kết thúc không đổi | |
| A2 | Đặt giá khi đồng hồ chỉ còn dưới 2 phút | Đồng hồ nhảy thêm khoảng 2 phút trên mọi client; nhật ký có dòng gia hạn | |
| A3 | Ngay sau đó đặt thêm một giá nữa | Không gia hạn lần hai (còn hơn 2 phút) | |
| A4 | Lặp lại cho tới khi gia hạn đủ 5 lần | Lần thứ 6 không còn gia hạn; hết giờ phiên đóng và hiện người thắng | |
| B1 | Người mua 1 bật tự động tối đa 40.000.000 trên phiên đang chạy | Người mua 1 dẫn đầu ở giá tối thiểu; dòng trạng thái ghi mức tối đa | |
| B2 | Người mua 2 đặt tay một mức thấp hơn | Người mua 1 tự được đặt lại cao hơn một bước; cả hai màn hình cập nhật | |
| B3 | Người mua 2 đặt tay cao hơn 40.000.000 | Người mua 2 dẫn đầu; màn hình người mua 1 báo mức tối đa đã bị vượt | |
| B4 | Bấm "Tắt tự động" rồi để người khác đặt giá | Giá hiện tại không bị đổi khi tắt; không còn đặt lại tự động | |
| B5 | Nhập mức tối đa thấp hơn giá tối thiểu, hoặc lớn hơn số dư | Báo đỏ tiếng Việt, không có lệnh nào được tạo | |
| B6 | Đăng nhập Seller hoặc Admin mở chi tiết phiên | Ô và nút đấu giá tự động mờ, có lý do | |
| B7 | Tắt rồi bật lại server | Lệnh tự động vẫn còn tác dụng | |
| B8 | Hai người mua cùng bật tối đa 30.000.000 (người này bật trước) | Người bật trước dẫn đầu ở 30.000.000 | |
