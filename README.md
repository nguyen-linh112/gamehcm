# Ngọc càng mài càng sáng

Game web nhiều người chơi cho môn Tư tưởng Hồ Chí Minh, chương VI (đạo đức). Tối đa 35 người, chơi trên điện thoại
hoặc máy tính, chơi riêng hoặc theo đội tối đa 4 người. Luật chơi đầy đủ: [SPEC.md](SPEC.md).

## Cần cài sẵn trên laptop
- JDK 17 trở lên.
- Node 18 trở lên (chỉ cần để build).
- Không cần cài Maven, dự án có sẵn `mvnw`.

## Đóng gói thành một file
Bấm đúp `build-all.bat`, hoặc gõ trong PowerShell tại thư mục dự án:

```powershell
.\build-all.bat
```

Kết quả: `BE\target\dao-duc-game.jar` (đã gồm giao diện, font, câu hỏi). Lần đầu cần internet để tải thư viện.
Trên macOS / Linux dùng `sh build-all.sh`. **Sửa code hoặc câu hỏi xong phải build lại.**

## Chạy trên lớp
Chọn một trong hai cách. Cả hai đều mở màn chiếu bằng **`http://localhost:8090`** trên chính laptop chạy game.

### Cách 1: link công khai (khuyên dùng, điện thoại dùng 4G hay Wi-Fi nào cũng được)
```powershell
.\run-online.bat
```

- Cửa sổ sẽ in ra link dạng `https://....trycloudflare.com`. Mã QR trên màn chiếu tự dùng link đó.
- Link mới có thể cần khoảng 1 phút mới vào được. Mỗi lần chạy là một link khác.
- Lần đầu, nếu chưa có `tools\cloudflared.exe`, cửa sổ sẽ hỏi trước khi tải (khoảng 55 MB, từ GitHub của Cloudflare).
  Script chỉ chạy file có chữ ký số của Cloudflare.
- Trong lúc chạy, ai có link đều vào được trang game, nhưng **không tạo được phòng**. Tắt bằng Ctrl+C là link đóng.
- Đây là dịch vụ miễn phí, không cam kết ổn định. Nên chuẩn bị sẵn cách 2 để dự phòng.

### Cách 2: chung mạng Wi-Fi hoặc hotspot (không cần link công khai)
```powershell
.\run-game.bat
```

- Laptop và điện thoại phải chung một mạng. Nếu Wi-Fi trường không cho các máy thấy nhau, dùng hotspot điện thoại.
- Điện thoại không mở được thì chọn địa chỉ khác ở ô dưới mã QR, và mở tường lửa cổng 8090.
  Chạy PowerShell bằng quyền Administrator:

```powershell
netsh advfirewall firewall add rule name="DaoDucGame" dir=in action=allow protocol=TCP localport=8090
```

  Học xong thì gỡ quy tắc đó:

```powershell
netsh advfirewall firewall delete rule name="DaoDucGame"
```

- Chơi qua `http` thì điện thoại không tự giữ sáng màn hình: nhắc mọi người tăng thời gian khóa màn hình.

### Nhớ trước khi bắt đầu
- Cắm sạc laptop, tắt chế độ ngủ. **Đừng đóng cửa sổ đen** đang chạy game: đóng là mất phòng và điểm.
- Nhắc người chơi mở link bằng Chrome hoặc Safari, không mở bên trong Zalo / Messenger.
- Nhắc bật chế độ "Không làm phiền": cuộc gọi đến bị tính là rời màn chơi.

## Điều khiển trên màn chiếu
1. Bấm **Tạo phòng**, chiếu mã QR, đợi mọi người vào, bấm **Bắt đầu** (sau đó không ai vào thêm được).
2. Trong lúc chơi: phím **P** tạm dừng / tiếp tục. Nút **Kết thúc trò chơi** chốt ván (không chơi tiếp được).
3. Sau khi kết thúc, người dẫn bấm lật từng màn:
   Bảng Tài → Mở sổ ẩn → Lật bảng Đức → Xếp hạng (bấm một dòng để xem chi tiết) → Nhìn lại → Câu kết.
   Dùng nút ở góc phải, phím **cách** hoặc **→** để đi tiếp; **←** để xem lại.
   Điện thoại người chơi hiện kết quả riêng từ màn Xếp hạng.

Ở màn Nhìn lại, tên người chơi **mặc định hiện**; tắt công tắc **Hiện tên** nếu không muốn nêu tên.
Âm thanh **mặc định tắt**, bật bằng nút loa (góc trên bên trái màn chiếu; trên điện thoại ở phòng chờ và thanh trên).

## Kịch bản người dẫn
- **Mở đầu (khoảng 30 giây):** "Mời các bạn quét mã QR. Các bạn chơi một mình, hoặc lập đội tối đa 4 người bằng mã
  PIN, mỗi người một máy. Có 5 chặng ứng với bài học, mỗi chặng phải đúng đủ 3 câu mới đi tiếp. Trong game có quỹ
  chung, cửa hàng, cướp, chia sẻ, tố cáo… các bạn hoàn toàn tự do lựa chọn. Đừng rời màn hình. Và lưu ý: điểm cuối
  cùng không chỉ tính bằng Xu!"
- **Khi bắt đầu:** "Mỗi người đi theo tốc độ của mình. Ai xong trước thì ngồi chờ."
- **Khi màn chiếu báo có dấu hiệu thất thoát:** "Ồ, quỹ xây cầu đang có dấu hiệu thất thoát… Các bạn sẽ có quyền tố cáo."
- **Khoảng phút thứ 10:** "Còn một phút!" rồi bấm **Kết thúc trò chơi** (người chưa xong vào bảng riêng).
- **Trước khi lật bảng Đức:** "Đây là bảng Tài. Nhưng Bác dạy: có tài mà không có đức là người vô dụng. Bây giờ mời
  các bạn xem bảng Đức…"
- **Kết:** liên hệ ba nguyên tắc: nói đi đôi với làm (giữ cam kết), xây đi đôi với chống (tố cáo đúng, không vu khống),
  tu dưỡng suốt đời (tự kiểm điểm vẫn được ghi nhận). Chốt "Vừa hồng vừa chuyên".

## Thử trước buổi học
- [ ] Mở màn chiếu trên laptop, quét QR bằng 2 điện thoại thật, vào được phòng.
- [ ] Thử bằng 4G với `run-online.bat` ngay tại phòng học.
- [ ] Tải lại trang trên điện thoại giữa câu hỏi: vẫn đúng người, đúng chỗ đang làm.
- [ ] Tắt mạng điện thoại 10 giây rồi bật lại: hiện "Đang kết nối lại…" rồi tự vào lại.
- [ ] Thử một điện thoại Android và một iPhone: toàn màn hình, rời trang, quay lại.
- [ ] Chơi thử trọn một ván với vài người, đo xem có vừa thời lượng không.
- [ ] Mở công cụ nhà phát triển trên trình duyệt, xem khung WebSocket: **không có điểm Đức** trước lúc lật bảng.
- [ ] Chiếu lên màn thật, bấm F11, ngồi cuối lớp đọc thử.
- [ ] Nhóm đã duyệt nội dung câu hỏi (mục dưới).

## Sửa câu hỏi
`BE/src/main/resources/questions.json`. Câu có `"verify": true` **cần nhóm đối chiếu với giáo trình**;
khi game khởi động, cửa sổ đen in ra danh sách mã các câu này. Đối chiếu xong thì đổi thành `false`.

3 câu tình huống nằm ở `situations.json` (cũng đang `"verify": true`), các nhân vật vận may ở `luck.json`,
cùng thư mục. Hai file này **nhóm cần đọc duyệt** nội dung.

## Sửa các con số
`BE/src/main/resources/game-config.json`: số người tối đa, cỡ đội, Xu, điểm Đức, số câu đúng mỗi chặng,
thời gian các màn, mức phạt rời màn hình. Mục `scoring` quyết định điểm cuối: hệ số Đức, phí quỹ đội, danh hiệu,
số dòng "Nhìn lại". Nếu đổi mốc danh hiệu thì sửa cả màu thẻ ở `FE/src/components/host/final/titles.js`.

---

## Dành cho người sửa code

### Chạy khi đang phát triển (2 cửa sổ terminal)
Backend, cổng 8090:

```powershell
.\run-be.bat
```

Frontend, cổng 5180 (mở `http://localhost:5180`):

```powershell
.\run-fe.bat
```

Một trình duyệt chỉ giữ một người chơi cho mỗi phòng. Muốn thử nhiều người trên laptop thì dùng cửa sổ ẩn danh
hoặc trình duyệt khác.

**Khi tự thử trên một máy:** chuyển cửa sổ giữa màn chiếu và người chơi sẽ bị tính là "rời màn chơi"
(trừ Xu, trừ Đức, quá 7 giây thì bị loại). Muốn thử thoải mái, đặt `"antiLeave"` → `"enabled": false` trong
`game-config.json`, khởi động lại backend, và **nhớ bật lại trước khi chơi thật**.

### Chạy test
```powershell
cd BE; .\mvnw.cmd test
```

### Bot giả lập
Cần game đang chạy ở cổng 8090 và đã cài thư viện frontend.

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

### Thư mục
- `BE/` Spring Boot (luật chơi, đồng hồ, tính điểm đều ở server).
- `FE/` React + Vite (giao diện).
- `scripts/run-online.ps1` mở link công khai.
- [DECISIONS.md](DECISIONS.md) ghi các quyết định kỹ thuật.
