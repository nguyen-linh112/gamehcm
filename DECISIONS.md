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

## Mốc 2
- Mỗi chặng có 8 câu: câu gốc (gồm cả câu cổng cũ, gộp chung vào kho) và 4 câu soạn thêm, đánh dấu `verify: true`,
  không thêm câu trích dẫn Hồ Chí Minh mới.
- Thứ tự đáp án trộn riêng cho từng người (trừ câu đặt `"shuffle": false`).
- Câu đã sai chỉ quay lại khi kho câu mới của chặng đã hết.
- Màn luật chờ người chơi bấm; màn vào chặng tự đi tiếp sau 6 giây; màn xem lại đáp án sau 20 giây.
- Người đang mất mạng không bị phát câu mới, nên mất mạng lâu cũng chỉ mất tối đa một câu.
- Tiến độ và Xu của cả lớp chỉ gửi cho máy người dẫn.
- Đáp án và giải thích chỉ gửi xuống máy ở màn xem lại, sau khi đã xong chặng.
- Trên 12 người, bảng tiến độ tự thu nhỏ để 35 người vừa một màn chiếu.
- Bảng cuối tạm xếp theo Xu công khai cho tới mốc 4.

## Việc cần nhớ cho mốc 6
- Khi mở ra internet, chỉ cho tạo phòng từ chính laptop (người ngoài vào qua tunnel không được tạo phòng).
