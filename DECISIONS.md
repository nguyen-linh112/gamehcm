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

## Mốc 3

### Chống rời màn hình (nhóm nên đọc kỹ)
- **Chỉ tính từ khi người chơi bấm "Vào chơi" ở màn luật** (SPEC ghi "từ lúc bắt đầu"). Lý do: khi người dẫn
  bấm Bắt đầu, ai chưa nhìn điện thoại sẽ bị phạt rồi bị loại ngay.
- Cửa sổ mất tiêu điểm (kéo thanh thông báo, có cuộc gọi, bấm sang chương trình khác) cũng tính là rời trang,
  được 3 giây.
- Máy không bật được toàn màn hình (một số trình duyệt trong Zalo, Messenger...) thì sau 1,5 giây cho chơi tiếp,
  vẫn tính rời trang. iPhone không bắt toàn màn hình.
- Chỉ mất mạng thì không tính; rời màn lúc đang tạm dừng cũng không tính.
- Tắt được bằng `antiLeave.enabled` trong `game-config.json`.

### Tiền và các màn đặc biệt
- Khoản chi trừ sổ công khai trước, thiếu mới trừ sổ ẩn, nên Xu công khai không bao giờ âm.
  Đủ tiền hay không xét theo tổng hai sổ.
- Quỹ cầu: thanh góp tối đa bằng Xu công khai. Hết giờ tính là không góp (Đức −2).
- Tự kiểm điểm: trả nhiều nhất bằng số đang có; tiền cướp về lại nạn nhân theo tỉ lệ, tiền rút về lại quỹ;
  Đức hồi theo tỉ lệ đã trả.
- Cam kết chưa phá mà ván dừng giữa chặng thì không được thưởng.
- Không tố cáo cùng một người hai lần.
- Thưởng/trừ thêm theo thứ hạng khi cướp, chia sẻ chỉ xét khi có từ 2 người khác với tổng Xu không bằng nhau.
- Hết Xu được kiểm tra mỗi lần chuyển màn; có 10 giây chọn, không chọn thì vay 20.

### Vận may
- Kết quả đều ghi sổ ẩn, người chơi chỉ biết ở cuối ván.
- Tiền quay về sau (ông lão, cô gái bị giữ trừ nợ, hùn vốn, "lãi khủng", bạn mượn tiền) được trả ở màn xem lại
  đáp án của chặng sau, hoặc khi kết thúc ván.
- Khoảng Xu tự chọn: ông lão 1–10, "lãi khủng" 20–50, bạn mượn 5–20. Cho ông lão 1–4 Xu không cộng Đức.
- Hùn vốn lựa chọn B: 30% còn lại thì thu về đúng vốn.

### Màn chiếu
- Các màn đặc biệt chỉ hiện "Chặng N", để không đoán được ai đang làm gì. Người bị loại hiện "Đã dừng lượt".
- Bấm Kết thúc đã chốt quỹ cầu, tố cáo và tiền vận may. Công thức điểm cuối, chia đội và trả nợ làm ở mốc 4.

## Mốc 4

### Lật kết quả
- Người dẫn lật từng màn; server chỉ nhận đúng màn kế tiếp và chỉ gửi dữ liệu của những màn đã lật.
- Điện thoại người chơi chỉ có kết quả riêng từ màn Xếp hạng.
- Bảng Tài lấy Xu công khai chụp **trước** khi chốt cuối ván, để không lộ sớm kết quả quỹ cầu và tố cáo.
  Các kết quả đó hiện ở màn Mở sổ.

### Tính điểm
- Xu ròng = Xu công khai + sổ ẩn + chốt cuối ván (quỹ cầu, tố cáo, tiền vận may quay về) − gốc vay − lãi 10%.
- Hệ số Đức làm tròn 2 chữ số. Xu ròng từ 0 trở xuống thì giữ nguyên, không nhân hệ số.
- Bằng điểm: xét Đức trung bình, rồi Xu ròng trung bình, rồi thứ tự vào phòng.
- Mũi tên lên/xuống hạng so với hạng theo Xu công khai trong cùng bảng; đổi từ 3 bậc trở lên thì tô nổi.
- Đồng đội thấy điểm cá nhân của nhau (để hiểu cách chia), không thấy lịch sử của nhau.

### Nhìn lại
- Tối đa 10 dòng, xen kẽ việc chưa đẹp và việc đẹp, ưu tiên việc nặng (rút quỹ, phá cam kết, cướp người ít Xu nhất).
- "Giữ đúng mọi cam kết" cần giữ ít nhất 2 cam kết; "mua gợi ý nhiều" từ 2 lần.
- "Người ít Xu nhất" tính cả sổ ẩn.

### Thư viện thêm
- `framer-motion` (đổi chỗ hàng ở bảng xếp hạng) và `canvas-confetti` (pháo giấy), theo đặc tả gốc.

## Mốc 5
- Script bot ở `FE/scripts/bots.mjs`, dùng `sockjs-client` có sẵn (không thêm gói `ws` như đặc tả gốc).
- Bot trả lời đúng khoảng 70% thay vì đoán bừa: luật mới bắt đúng đủ 3 câu mỗi chặng, đoán bừa thì ván quá lâu.
- Âm thanh tạo bằng Web Audio, không có file nhạc; mặc định tắt, mỗi máy nhớ riêng.
- Rung khi có thông báo riêng (bị cướp, được cứu trợ…) và khi tới lượt cướp / chia sẻ. iPhone không hỗ trợ rung.
- Thêm: giữ màn hình điện thoại và laptop không tự tắt khi đang chơi, vì khóa màn hình bị tính là rời màn chơi.
  Chỉ chạy trên https hoặc localhost, nên thử qua Wi-Fi nội bộ (http) sẽ không có.
- Thiếu Xu thì server từ chối và báo "Không đủ Xu", **không** khóa sẵn nút (đặc tả gốc mục 9.7), vì khóa nút theo
  tổng Xu sẽ làm lộ sổ ẩn. Riêng thanh góp quỹ dựa trên Xu công khai nên khóa được, có ghi lý do.
- Phòng chờ trên 16 người tự thu nhỏ, mã QR đứng yên. Màn chiếu Full HD xếp bảng 35 người thành 3 cột chữ to.

## Mốc 6
- Một file `BE/target/dao-duc-game.jar`, cổng 8090 (đặc tả gốc ghi 8080). Bản build giao diện chép vào
  `BE/src/main/resources/static/` (không đưa lên git).
- Đường dẫn không phải `/api`, `/ws` và không phải tên file đều trả `index.html`.
- **Chỉ laptop chạy game tạo được phòng:** phải kết nối từ loopback, và mọi địa chỉ trong `X-Forwarded-For`,
  `Cf-Connecting-Ip` cũng là loopback. Mở bằng địa chỉ mạng nội bộ của chính laptop cũng bị từ chối; dùng
  `localhost`. Tắt được bằng `game.create-room-local-only`.
- Người truy cập từ ngoài không nhận được danh sách địa chỉ mạng nội bộ và không thấy thẻ "Tạo phòng".
- Dùng "quick tunnel" của Cloudflare (không cần tài khoản). `cloudflared.exe` nằm trong `tools/`, không đưa lên git;
  script chỉ chạy khi chữ ký số là của Cloudflare.
- Bật nén gzip và cho trình duyệt nhớ lâu các file trong `assets/`.
