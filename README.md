# Ngọc càng mài càng sáng

Game web cho môn Tư tưởng Hồ Chí Minh, chương VI (đạo đức). Luật chơi: [SPEC.md](SPEC.md).

## Tiến độ
- [x] Mốc 1: tạo phòng, vào phòng, đội bằng mã PIN, mã QR, danh sách người vào trực tiếp
- [x] Mốc 2: câu hỏi 5 chặng, mỗi người tự đi, bảng tiến độ trên màn chiếu, Tạm dừng / Kết thúc
- [x] Mốc 3: cam kết, quỹ cầu, cướp/chia sẻ, tố cáo, cứu trợ, cửa hàng, tự kiểm điểm, vận may, tình huống,
  ngân hàng nhà nước, hai sổ Xu, chống rời màn hình
- [x] Mốc 4: màn kết (lật từng bước), tính điểm cuối, chia đội, xếp hạng, kết quả riêng trên máy người chơi
- [x] Mốc 5: bot giả lập, âm thanh và rung, giữ màn hình không tắt, bố cục cho 35 người
- [ ] Mốc 6: đóng gói, Cloudflare Tunnel

## Yêu cầu
JDK 17 trở lên và Node 18 trở lên. Không cần cài Maven (dùng `mvnw` đi kèm).

## Chạy khi đang phát triển (2 cửa sổ terminal)
Backend, cổng 8090:

```powershell
.\run-be.bat
```

Frontend, cổng 5180:

```powershell
.\run-fe.bat
```

Mở `http://localhost:5180`, bấm **Tạo phòng** để ra màn chiếu. Điện thoại cùng Wi-Fi quét mã QR để vào.
Nếu điện thoại không mở được: chọn địa chỉ khác ở ô bên dưới mã QR, và cho phép Node qua tường lửa Windows
(mạng "Private"). Chơi qua 4G sẽ có ở mốc 6.

Một trình duyệt chỉ giữ một người chơi cho mỗi phòng. Muốn thử nhiều người trên laptop thì dùng cửa sổ ẩn danh
hoặc trình duyệt khác.

**Khi tự thử trên một máy:** chuyển cửa sổ giữa màn chiếu và người chơi sẽ bị tính là "rời màn chơi"
(trừ Xu, trừ Đức, quá 7 giây thì bị loại). Muốn thử thoải mái, đặt `"antiLeave"` → `"enabled": false` trong
`game-config.json`, khởi động lại backend, và **nhớ bật lại trước khi chơi thật**.

## Chạy test

```powershell
cd BE; .\mvnw.cmd test
```

## Bot giả lập
Cần backend đang chạy (cổng 8090) và đã cài thư viện frontend.

Thử màn chiếu: tạo phòng trên trình duyệt, rồi cho bot vào (thay `ABCDE` bằng mã phòng, số cuối là số bot).
Sau đó bạn tự bấm **Bắt đầu** và **Kết thúc trò chơi**:

```powershell
node FE\scripts\bots.mjs ABCDE 34
```

Kiểm tra nhanh cả ván, không cần mở trình duyệt (khoảng 2 phút, cuối cùng in `ĐẠT` hoặc `KHÔNG ĐẠT`):

```powershell
node FE\scripts\bots.mjs --auto 35 --fast
```

Bỏ `--fast` thì bot suy nghĩ 2–10 giây mỗi lượt như người thật. Khoảng 30% bot hay rút quỹ và cướp.

## Âm thanh
Mặc định **tắt**. Bật bằng nút loa: góc trên bên trái màn chiếu; trên điện thoại ở phòng chờ và thanh trên cùng.
Mỗi máy tự nhớ lựa chọn. Trên màn chiếu nên bật trước khi bấm Bắt đầu.

## Thử trước buổi học
- [ ] Mở màn chiếu trên laptop, quét QR bằng 2 điện thoại thật, vào được phòng.
- [ ] Tải lại trang trên điện thoại giữa câu hỏi: vẫn đúng người, đúng chỗ đang làm.
- [ ] Tắt mạng điện thoại 10 giây rồi bật lại: hiện "Đang kết nối lại…" rồi tự vào lại.
- [ ] Thử một điện thoại Android và một iPhone: toàn màn hình, rời trang, quay lại.
- [ ] Chiếu lên màn thật, bấm F11, ngồi cuối lớp đọc thử.

## Điều khiển trên màn chiếu
Phím **P**: tạm dừng / tiếp tục. Nút **Kết thúc trò chơi**: chốt ván (không chơi tiếp được).

Sau khi kết thúc, màn chiếu đi qua 6 màn, người dẫn tự bấm từng bước:

1. Bảng Tài (Xu công khai)
2. Mở sổ ẩn, chốt quỹ cầu, tố cáo, trả nợ
3. Lật bảng Đức
4. Xếp hạng cuối (bấm vào một dòng để xem chi tiết từng người)
5. Nhìn lại (công tắc **Hiện tên** để ẩn tên nếu muốn)
6. Câu kết

Bấm nút ở góc phải, phím **cách** hoặc **→** để sang màn sau; **←** hoặc **Quay lại** để xem lại màn trước.
Điện thoại người chơi hiện kết quả riêng từ màn 4.

## Sửa các con số
`BE/src/main/resources/game-config.json` (số người tối đa, cỡ đội, Xu, điểm Đức, số câu đúng mỗi chặng,
thời gian các màn, mức phạt rời màn hình). Sửa xong khởi động lại backend.

Mục `scoring` trong file đó quyết định điểm cuối: hệ số Đức, phí quỹ đội, danh hiệu, số dòng "Nhìn lại".
Nếu đổi mốc danh hiệu thì sửa cả màu thẻ ở `FE/src/components/host/final/titles.js`.

## Sửa câu hỏi
`BE/src/main/resources/questions.json`. Câu có `"verify": true` **cần nhóm đối chiếu với giáo trình**;
khi backend khởi động, nó in ra danh sách mã các câu này. Đối chiếu xong thì đổi thành `false`.

3 câu tình huống nằm ở `situations.json` (cũng đang `"verify": true`), các nhân vật vận may ở `luck.json`,
cùng thư mục. Hai file này **nhóm cần đọc duyệt** nội dung.
