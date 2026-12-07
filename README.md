# Ngọc càng mài càng sáng

Game web cho môn Tư tưởng Hồ Chí Minh, chương VI (đạo đức). Luật chơi: [SPEC.md](SPEC.md).

## Tiến độ
- [x] Mốc 1: tạo phòng, vào phòng, đội bằng mã PIN, mã QR, danh sách người vào trực tiếp
- [ ] Mốc 2: câu hỏi, đường đi riêng từng người, Tạm dừng / Kết thúc
- [ ] Mốc 3: cơ chế đạo đức · Mốc 4: màn kết · Mốc 5: hoàn thiện, bot · Mốc 6: đóng gói, Cloudflare Tunnel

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

## Chạy test

```powershell
cd BE; .\mvnw.cmd test
```

## Sửa các con số
`BE/src/main/resources/game-config.json` (số người tối đa, cỡ đội, số người tối thiểu). Sửa xong khởi động lại backend.
