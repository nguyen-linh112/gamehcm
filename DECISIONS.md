# Quyết định kỹ thuật

Luật chơi đã chốt nằm trong `SPEC.md`. File này ghi những chỗ tự quyết khi code.

## Mốc 1
- Thư mục `BE/`, `FE/` theo thư mục người dùng tạo sẵn (thay cho `backend/`, `frontend/`).
- Cổng 8090 (8080 trên máy này đã có chương trình khác dùng); frontend dev ở 5180.
- Build bằng JDK 21, đích Java 17.
- `react-router-dom` 7 thay vì 6 vì bản 6 đang có cảnh báo bảo mật.
- Không cần `CorsConfig`: dev đi qua proxy Vite, bản đóng gói cùng một địa chỉ.
- Thêm `GET /api/rooms/{code}/me` (token gửi qua header) để trang biết token cũ còn dùng được không.
- Thêm bộ lọc STOMP: client chỉ gửi được vào `/app/**` và chỉ nghe được phòng của mình.
- Người dẫn và người chơi lưu token bằng khóa riêng (`ddhost:`, `ddgame:`).
- Đội có tên do người tạo đặt, để bảng xếp hạng gọi được tên đội. Người chơi rời phòng được khi còn ở sảnh chờ.
- Cần ít nhất 2 người để bắt đầu. Tối đa 50 phòng cùng lúc; phòng không ai kết nối quá 2 giờ thì xóa.
- Địa chỉ trong mạng nội bộ của card mạng đang dùng thật được xếp đầu, để QR không trỏ vào card mạng ảo.

## Việc cần nhớ cho mốc 6
- Khi mở ra internet, chỉ cho tạo phòng từ chính laptop (người ngoài vào qua tunnel không được tạo phòng).
