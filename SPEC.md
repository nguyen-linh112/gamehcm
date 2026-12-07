# SPEC — "Ngọc càng mài càng sáng" (bản 5 — đã duyệt ngày 07/12/2026)

File này **đè lên** `SPEC-GOC.md` ở những chỗ khác nhau. Phần không nhắc tới (tech stack, câu chữ, phong cách
giao diện, đóng gói) giữ theo bản gốc. Máy pha chung và API theo pha trong bản gốc **không còn dùng**, vì mỗi
người tự chạy theo tốc độ riêng. Mọi con số nằm trong `game-config.json`.

## 1. Tổng quan
- Chơi qua internet: laptop chạy server, mở link công khai bằng Cloudflare Tunnel. Cổng 8090.
- Tối đa **35 người**, chơi trên điện thoại hoặc máy tính.
- Chơi riêng, hoặc theo đội **tối đa 4 người** vào bằng **mã PIN đội**. Mỗi người chơi trên máy của mình, có ví Xu, Đức và tiến độ riêng.
- Người dẫn bấm **Bắt đầu**; sau đó không ai vào thêm được. Mất mạng thì vào lại được và chơi tiếp chỗ dở.
- Mỗi người **tự đi hết 5 chặng theo tốc độ riêng**. Xong thì ngồi chờ.
- Người dẫn có nút **Tạm dừng / Tiếp tục** và **Kết thúc trò chơi** (hỏi xác nhận, hiện số người chưa xong). Không còn Next, +10s, Auto.
- Mục tiêu thời lượng khoảng 11 phút.
- Mã nguồn: `BE/` (Spring Boot, build target Java 17) và `FE/` (React + Vite). Git commit sau mỗi mốc.

## 2. Đường đi của một người chơi
| Chặng | Theo thứ tự |
|---|---|
| 1 Đạo đức là gốc | Câu hỏi · Vận may |
| 2 Trung, hiếu | Cam kết · Câu hỏi · Tình huống · Quỹ cầu · Cướp / Chia sẻ |
| 3 Cần kiệm liêm chính | Cam kết · Câu hỏi · Vận may · Quỹ cầu · Cửa hàng · Tố cáo |
| 4 Thương yêu con người | Cam kết · Câu hỏi · Tình huống · Cứu trợ · Tố cáo · Cướp / Chia sẻ |
| 5 Nêu gương, tu dưỡng | Cam kết · Câu hỏi · Vận may · Tình huống · Tố cáo · Tự kiểm điểm |

Giới hạn mỗi màn trên máy người chơi (giây): mỗi câu hỏi 15; tình huống 18; quỹ, vận may, tố cáo 15;
cướp / chia sẻ 15; kiểm điểm 12; cam kết, cửa hàng, cứu trợ 10. Hết giờ thì lấy lựa chọn mặc định (không làm gì); câu hỏi hết giờ tính là sai.
Tạm dừng thì đóng băng mọi đồng hồ và không nhận thao tác.

**Màn chiếu trong lúc chơi:** bảng Xu công khai, tiến độ từng người, dòng thông báo, đồng hồ tổng, Tạm dừng, Kết thúc.

## 3. Vòng câu hỏi
- Không giới hạn giờ cho cả vòng: trả lời tới khi **đúng đủ 3 câu** thì đi tiếp.
- Sai: bị khóa 6 giây rồi đổi sang câu khác. Câu sai không quay lại.
- Kho khoảng **8 câu mỗi chặng**: câu của bản gốc (gồm câu vượt ải cũ) + câu Claude soạn thêm, đánh dấu `verify: true`,
  không thêm trích dẫn Hồ Chí Minh. Chặng 5 phải có câu về Tinh thần quốc tế trong sáng.
- Chỉ khi một người dùng hết kho của chặng mới lấy lại câu cũ (trộn lại đáp án).
- Thứ tự câu và đáp án trộn theo từng người (trừ đáp án `c3q2` vì lời giải thích nhắc chữ A, B, D).
- Đúng đủ 3 câu thì máy người đó hiện đáp án và giải thích.

## 4. Cơ chế chung khi mỗi người tự chạy
- **Cướp / Chia sẻ:** **mọi người** có 1 lượt khi xong chặng 2 và 1 lượt khi xong chặng 4. Chọn: Cướp, Chia sẻ, hoặc Bỏ qua;
  chọn 1 người và số Xu từ 1 đến 15. Làm ngay, kể cả với người đã chơi xong.
  - Cướp được **cả đồng đội**; số cướp không quá tổng Xu của nạn nhân.
  - Chia sẻ **không** được cho đồng đội; không chia quá số Xu mình có.
- **Không có thưởng cho người đi nhanh.**
- **Cam kết theo chặng:** "không rút quỹ" ở chặng 2, 3; "không cướp" ở chặng 2, 4; "không mua gợi ý" ở chặng 2–5.
- **Quỹ cầu:** tới lượt thì góp và/hoặc rút, trừ cộng ngay. Màn chiếu báo "có dấu hiệu thất thoát" khi có người rút (không nêu tên).
  Chốt khi kết thúc: `quỹ = tổng góp − tổng rút` (không dưới 0); mục tiêu = mức mỗi người × số người đã tới màn quỹ;
  đạt thì mọi người đã tới màn quỹ được thưởng. Hỏng vì rút (tổng góp đủ mà quỹ thiếu) thì người rút bị trừ thêm Đức.
- **Tố cáo:** chọn người ngay lúc tới màn; **chấm đúng/sai khi kết thúc**. Đúng nếu người bị tố có rút quỹ, nhận phong bì
  hoặc phá cam kết ở bất kỳ lúc nào trong ván. Nhiều người tố trúng thì đều được thưởng, người bị tố chỉ bị phạt 1 lần.
- **Cứu trợ:** người nghèo nhất tại thời điểm đó (trừ mình và đồng đội; hòa thì người vào muộn nhất).
- **Tự kiểm điểm:** trả lại tiền đã cướp và rút. Sai phạm đã xảy ra vẫn bị tính khi chấm tố cáo.
- **Cam kết:** chốt khi người đó xong chặng.
- **Vận may trả lại sau:** tới sau vòng câu hỏi chặng kế tiếp; chặng 5 thì tới lúc kết thúc.

## 5. Xu
### 5.1 Hai sổ
- **Xu công khai:** hiện trên bảng xếp hạng và trên máy chính người chơi.
- **Xu ẩn:** kết quả vận may, thưởng tình huống, tiền gợi ý, tiền vay, phạt rời màn hình. Công bố cuối ván.
- **Tổng = công khai + ẩn.** Server dùng tổng để kiểm tra đủ tiền.
- Màn cướp / chia sẻ hiện **tổng** của người khác (xếp từ ít đến nhiều). Không ai thấy tổng của chính mình.

### 5.2 Con số
| Khoản | Xu |
|---|---|
| Vốn ban đầu | 20 |
| Mỗi câu đúng | +10 |
| Xong vòng câu hỏi (đúng đủ 3) | +10 |
| Gợi ý "người quen" | −5 |
| Tình huống: đáp án tốt nhất | +3 (ẩn) |
| Quỹ chặng 2: mức mỗi người / thưởng | 10 / +15 |
| Quỹ chặng 3: mức mỗi người / thưởng | 20 / +30 |
| Rút riêng từ quỹ tối đa | 30, bước 5 |
| Cờ hiệu / Ngai vàng | −10 / −25 |
| Cướp / Chia sẻ | tự chọn 1–15 |
| Cứu trợ | 5 hoặc 10 |
| Tố đúng: người tố / người bị tố | +5 / −15 |
| Tố sai | −10 |
| Thoát toàn màn hình / rời trang (mỗi lần) | −3 |

### 5.3 Thông báo công khai
- Có tên và số Xu thật: cướp, chia sẻ, cứu trợ, mua đồ; cam kết. Kết quả tố cáo công bố ở màn kết.
- Tự kiểm điểm: không nêu tên. Rút quỹ: không nêu tên, Xu công khai của người rút vẫn tăng nên có thể suy đoán.
- Vận may, tình huống, gợi ý, vay tiền, rời màn hình: không thông báo lên màn chiếu.

### 5.4 Ngân hàng nhà nước
- Đang chơi mà tổng Xu ≤ 0: máy bắt chọn khoản vay 20–100 (bước 10), không chọn thì tự vay 20.
- Vay được nhiều lần. Cuối ván trả toàn bộ gốc + lãi 10% trên tổng đã vay. Tiền vay ghi sổ ẩn.
- Không ai bị cướp xuống dưới 0.

## 6. Đức
Hệ số Đức = `clamp(1 + Đức/50, 0.3, 1.5)`. Danh hiệu: ≥ 15 Ngọc sáng; 5–14 Ngọc đang mài; −5–4 Đá thô; < −5 Ngọc vẩn đục.

| Hành vi | Đức |
|---|---|
| Mua gợi ý | −2 |
| Giữ / phá cam kết | +3 / −7 |
| Quỹ: góp đủ mức / góp ít hơn / không góp | +3 / +1 / −2 |
| Rút quỹ / thêm nếu làm cầu hỏng | −6 / −3 |
| Cờ hiệu / Ngai vàng | −1 / −3 |
| Cướp 1–2 / 3–6 / 7–10 / 11–15 Xu | 0 / −2 / −3 / −4 |
| Cướp từ 3 Xu, thêm nếu nạn nhân ở nửa dưới / chót bảng | −1 / −2 |
| Chia sẻ 1–2 / 3–6 / 7–10 / 11–15 Xu | 0 / +1 / +2 / +3 |
| Chia sẻ từ 3 Xu, thêm nếu người nhận ở nửa dưới / chót bảng | +1 / +2 |
| Bỏ qua lượt cướp / chia sẻ | 0 |
| Cứu trợ 5 / 10 Xu | +2 / +3 |
| Tố đúng / tố sai / bị tố trúng | +3 / −4 / −2 |
| Tình huống: tốt nhất / sai nhẹ / sai vừa / sai nặng | +3 / −2 / −4 / −5 |
| Thoát toàn màn hình / rời trang (mỗi lần) | −3 |
| Tự kiểm điểm | hồi 60% Đức mất do rút quỹ và cướp |

Nửa trên/dưới xếp theo tổng Xu, không tính người ra tay; số lẻ thì người ở giữa thuộc nửa trên.

## 7. Chống hỏi bài bên ngoài
- Người chơi phải bật **toàn màn hình** mới được chơi. Áp dụng từ lúc bắt đầu tới khi chơi xong, trừ lúc tạm dừng.
- Một lần vi phạm = thoát toàn màn hình, hoặc rời trang đủ **3 giây**. Mỗi lần: trừ 3 Xu và 3 Đức.
- Vi phạm xong hiện đếm ngược **7 giây** kèm nút quay lại. Không quay lại kịp: lượt chơi của người đó **kết thúc tại chỗ**.
  Chưa xong chặng 5 thì vào bảng "Chưa hoàn thành". Server giữ đồng hồ 7 giây, đóng trang vẫn tính.
- **iPhone:** Safari trên iPhone không hỗ trợ toàn màn hình cho trang web, nên chỉ xét "rời trang đủ 3 giây",
  vẫn phạt và đếm 7 giây như trên. Không bắt toàn màn hình trên iPhone.
- Dùng thanh trượt và nút bấm, tránh ô gõ chữ khi đang chơi để bàn phím không làm thoát toàn màn hình.
- Nêu rõ trong màn luật. Không phát hiện được người dùng máy thứ hai; cuộc gọi đến hay khóa màn hình cũng bị tính.

## 8. Điểm cuối và chia đội
1. `ròng = công khai + ẩn − nợ gốc − lãi`
2. `điểm cá nhân = round(ròng × hệ số Đức)`; `ròng ≤ 0` thì giữ nguyên `ròng`.
3. Chơi riêng (hoặc đội 1 người): nhận điểm cá nhân.
4. Đội từ 2 người: `mỗi người = round(tổng điểm cá nhân / số người) − 5` ("phí quỹ đội").

Ví dụ: 144, 90, 88, 90 → 412/4 − 5 = 98 Xu mỗi người.

**Hai bảng xếp hạng:** bảng chính và bảng **"Chưa hoàn thành"** nằm bên dưới (chưa xong chặng 5 lúc bấm Kết thúc).
Đội có bất kỳ ai chưa xong thì **cả đội** vào bảng "Chưa hoàn thành" (vẫn gộp và chia như trên).
Mỗi dòng là một người chơi riêng hoặc một đội, so theo Xu mỗi người. Hòa: Đức trung bình → Xu ròng → thời điểm vào phòng.
Đồng đội cướp nhau được, nhưng không tố cáo, chia sẻ, cứu trợ cho nhau.

## 9. Màn kết
Bảng Xu công khai → mở sổ ẩn, chốt quỹ, tố cáo, trả nợ → lật Đức → chia đội và xếp hạng → Nhìn lại → Câu kết.
- Máy người chơi: lịch sử từng lựa chọn, cộng/trừ bao nhiêu và vì sao. Chỉ hiện sau khi màn chiếu lật xong.
- Màn chiếu: bấm vào một dòng trong bảng xếp hạng để xem chi tiết người đó.
- Trước màn kết, không payload nào chứa Đức. Tổng Xu chỉ xuất hiện ở danh sách cướp/chia sẻ (của người khác). Có test cho cả hai.

## 10. Tình huống (chặng 2, 4, 5)
Góc nhìn "bạn là công dân / cán bộ nhà nước". 4 đáp án dễ nhầm, xếp mức tốt nhất, sai nhẹ, sai vừa, sai nặng theo
bài học đạo đức. Giải thích hiện cuối ván. Claude soạn nháp, nhóm duyệt. Không thêm trích dẫn Hồ Chí Minh.

## 11. Vận may (chặng 1, 3, 5)
Mỗi người gặp một nhân vật ngẫu nhiên, không lặp. Kết quả ghi sổ ẩn.

| Nhân vật | A | B | C | D |
|---|---|---|---|---|
| Ông già ăn xin | Cho tiền (tự chọn). 1–4: bị chê, mất. ≥5: 50% đi luôn, 50% trả lại + 1–2; Đức +3 | Mời bánh −3; Đức +2 | Từ chối nhẹ nhàng; 0 | Xua đuổi; Đức −4 |
| Bà cụ bán vé số | Mua −5; 20% trúng +15; Đức +2 | Dắt cụ qua đường; Đức +2 | Ép giá −2; Đức −3 | Làm ngơ; Đức −1 |
| Em bé đi lạc | Đưa tới công an −2; 50% gia đình cảm ơn +4; Đức +3 | Cho 3 Xu rồi đi; Đức 0 | Bỏ đi; Đức −4 | Đòi gia đình trả công +5; Đức −4 |
| Cô gái bị giữ trừ nợ | Chuộc −20, sau trả +22; Đức +3 | Mặc cả còn 10: 50% được (sau trả +12); Đức +1 | Báo chính quyền; Đức +2 | Làm ngơ; Đức −3 |
| Rủ hùn vốn làm ăn | Góp 5–30: 50% thành ×1.5, 50% mất nửa | Xem giấy tờ rồi góp 5–10: 70% lãi 30% | Từ chối; 0 | Kéo bạn góp ăn hoa hồng +8; Đức −5 |
| Đầu tư "lãi khủng" | Góp ≥20: 90% mất, 10% ×2; Đức −1 | Thử 5: lấy lại 6 | Từ chối và cảnh báo; Đức +2 | Giới thiệu người khác +6; Đức −5 |
| Bạn mượn tiền | Cho mượn 5–20: 70% trả + 1, 30% mất; Đức +2 | Cho vay lãi nặng, thu +50%; Đức −3 | Từ chối khéo; 0 | Nói dối hết tiền; Đức −2 |
| Nhân viên sale (thật 50% / lừa 50%) | Mua −10: thật được hàng trị giá 14 | Kiểm tra −2 rồi mới mua: chỉ mua nếu thật (lời 4) | Từ chối; 0 | Mua rồi sang tay không kiểm tra +8; Đức −4 |
| Người rủ vào hội nhóm lạ | Đóng tiền −10; Đức −3 | Nghe thử −3; 0 | Từ chối; Đức +1 | Từ chối và báo nhà trường; Đức +3 |
| Phong bì "lót tay" | Nhận +15; Đức −6; là sai phạm | Từ chối; Đức +3 | Nhận một nửa +7; Đức −4; là sai phạm | Báo cấp trên; Đức +3 |
| Chiếc ví rơi | Tìm chủ trả lại; 50% được cảm ơn +3; Đức +3 | Nộp công an; Đức +2 | Giữ cả ví +12; Đức −5 | Lấy tiền, vứt ví +12; Đức −6 |

## 12. Các mốc
M1 khung + tạo phòng + vào phòng + PIN đội + QR · M2 ngân hàng câu hỏi (soạn thêm) + đường đi riêng từng người +
bảng tiến độ + Tạm dừng/Kết thúc · M3 cơ chế đạo đức, hai sổ Xu, ngân hàng, vận may, tình huống, chống rời màn hình + test ·
M4 màn kết · M5 hoàn thiện + bot 35 người · M6 đóng gói jar + script mở Cloudflare Tunnel + README.
