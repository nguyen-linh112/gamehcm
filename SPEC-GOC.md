# PROMPT CHO CLAUDE CODE — GAME "NGỌC CÀNG MÀI CÀNG SÁNG"

> Dán toàn bộ file này vào Claude Code (hoặc lưu thành `SPEC.md` trong thư mục dự án rồi bảo Claude Code: "Đọc SPEC.md và làm theo từ đầu đến cuối").

---

## 0. Vai trò và cách làm việc

Bạn là một kỹ sư full-stack. Hãy xây dựng **hoàn chỉnh, chạy được** một game web nhiều người chơi realtime theo đặc tả dưới đây.

Quy tắc làm việc:
1. **Đọc hết đặc tả trước khi viết code.** Lập kế hoạch theo các mốc (Milestone) ở mục 14 và làm lần lượt.
2. **Không hỏi lại tôi giữa chừng.** Chỗ nào đặc tả chưa rõ, tự chọn phương án hợp lý nhất và ghi vào file `DECISIONS.md` (mỗi quyết định 1–2 dòng, kèm lý do).
3. **Sau mỗi Milestone:** build và chạy thử thật (backend + frontend), sửa hết lỗi compile/runtime rồi mới sang mốc tiếp. Không để lại TODO nào trong luồng chính.
4. Tôi là sinh viên mới học: **code rõ ràng, đặt tên dễ hiểu, comment tiếng Việt ở các chỗ logic quan trọng** (tính điểm, xử lý quỹ, cướp, tố cáo). Không dùng thư viện lạ nếu không cần.
5. **Tuyệt đối không được để lộ điểm Đức** ra bất kỳ payload nào gửi cho client trước giai đoạn lật bảng (xem mục 6). Đây là yêu cầu quan trọng nhất của game.
6. **Nội dung câu hỏi lấy đúng từ ngân hàng câu hỏi ở mục 11**, không tự bịa thêm câu trích dẫn của Hồ Chí Minh. Không dùng bất kỳ hình ảnh chân dung Hồ Chí Minh nào; chỉ dùng hình khối, ngôi sao, icon trung tính.

---

## 1. Bối cảnh

- Môn: **Tư tưởng Hồ Chí Minh — Chương VI, phần Đạo đức**. Game dùng làm hoạt động tương tác sau phần thuyết trình trên lớp.
- Người chơi: **4–8 đội** (mặc định 6), mỗi đội dùng **1 điện thoại** (có thể nhiều máy cùng đội, câu trả lời đầu tiên được tính).
- **Màn hình chiếu (Host)**: laptop của nhóm thuyết trình, chiếu lên máy chiếu.
- Thời lượng mục tiêu: **12–15 phút** cho toàn bộ game.
- Mạng: laptop và điện thoại cùng một Wi-Fi (hoặc laptop bắt hotspot điện thoại). Phải chạy được **không cần internet** khi đã build xong.

### Ý tưởng cốt lõi
Người chơi chỉ nhìn thấy bảng **Xu (Tài)** công khai. Song song, server tính ngầm **điểm Đức** dựa trên các hành vi: tham ô quỹ chung, cướp, mua gợi ý đi đường tắt, thất hứa, vu khống, hay ngược lại là đóng góp, chia sẻ, giữ lời, tự kiểm điểm.
Cuối game mới **lật bảng Đức**: Điểm cuối = Xu × Hệ số Đức. Đội dẫn đầu nhờ "chơi bẩn" có thể tụt hạng → minh họa câu: *"Có tài mà không có đức là người vô dụng."*

Luật công bố cho người chơi chỉ nói mơ hồ: **"Điểm cuối cùng không chỉ tính bằng Xu."**

---

## 2. Tech stack (bắt buộc)

**Backend**
- Java 17, Spring Boot 3.3.x, Maven.
- Dependencies: `spring-boot-starter-web`, `spring-boot-starter-websocket`, `spring-boot-starter-validation`, `spring-boot-starter-test`. **Không dùng Lombok** (dùng `record` cho DTO, class thường cho entity trong bộ nhớ).
- Lưu trạng thái **trong bộ nhớ** (`ConcurrentHashMap`), không cần database. Ngân hàng câu hỏi và cấu hình đọc từ file JSON trong `src/main/resources/`.
- Realtime: **STOMP over WebSocket** (`@EnableWebSocketMessageBroker`, simple broker). Endpoint `/ws`, có bật SockJS fallback.
- Timer: `ScheduledExecutorService` phía server. **Server là nguồn thời gian duy nhất**: gửi `endsAt` (epoch millis) và `serverNow` để client tự tính đồng hồ đếm ngược.

**Frontend**
- React 18 + Vite + JavaScript (không bắt buộc TypeScript), Ant Design 5, `@stomp/stompjs`, `sockjs-client`, `react-router-dom`, `qrcode.react`, `framer-motion` (hiệu ứng), `canvas-confetti` (pháo giấy màn kết).
- Gọi REST bằng `axios`.
- Vite dev server proxy `/api` và `/ws` sang `http://localhost:8080`.

**Cấu trúc thư mục**
```
dao-duc-game/
├── SPEC.md
├── DECISIONS.md
├── README.md
├── backend/
│   ├── pom.xml
│   └── src/main/java/vn/daoduc/game/
│       ├── GameApplication.java
│       ├── config/       (WebSocketConfig, CorsConfig, GameConfigLoader)
│       ├── model/        (Room, Team, Question, Phase, ActionLog, ...)
│       ├── dto/          (record DTO cho public/private/host state, request)
│       ├── service/      (RoomService, GameEngine, ScoringService, QuestionBank, TimerService)
│       ├── controller/   (RoomRestController, GameWsController, ServerInfoController)
│       └── security/     (TokenHandshakeHandler)
│   └── src/main/resources/
│       ├── application.yml
│       ├── questions.json
│       └── game-config.json
│   └── src/test/java/... (test cho ScoringService, GameEngine, test chống lộ Đức)
└── frontend/
    ├── package.json, vite.config.js
    └── src/
        ├── main.jsx, App.jsx, theme.js
        ├── api/ (http.js, stomp.js)
        ├── pages/ (Home.jsx, HostPage.jsx, PlayPage.jsx)
        ├── components/host/ (...)
        ├── components/player/ (...)
        └── hooks/ (useCountdown.js, useRoomSocket.js)
```

---

## 3. Bố cục game: 5 chặng

Mỗi chặng gắn với một phần nội dung bài và mở khóa dần các cơ chế:

| Chặng | Tên chặng (hiển thị) | Nội dung | Cơ chế mới mở |
|---|---|---|---|
| 1 | **Đạo đức là gốc** | Vai trò của đạo đức, quan hệ đức – tài | Câu hỏi ABCD, Gợi ý "người quen" |
| 2 | **Trung với nước, hiếu với dân** | Chuẩn mực 1 | Cam kết đầu chặng, **Quỹ xây cầu** (lần 1) |
| 3 | **Cần, kiệm, liêm, chính** | Chuẩn mực 2, chí công vô tư | **Quỹ xây cầu** (lần 2, lớn hơn), **Cửa hàng hào nhoáng**, **Tố cáo** |
| 4 | **Thương yêu con người** | Chuẩn mực 3 | **Quyền cướp**, **Kêu cứu / Cứu trợ** |
| 5 | **Nêu gương & tu dưỡng** | Chuẩn mực 4 + 3 nguyên tắc | Quyền cướp (tiếp), **Tự kiểm điểm** |

Sau chặng 5: **Màn kết** (bảng Xu → lật bảng Đức → nhìn lại → câu kết).

### Thứ tự các pha (phase) trong một chặng
```
CHAPTER_INTRO  (5s, màn chiếu giới thiệu tên chặng)
→ PLEDGE        (20s, chỉ từ chặng 2) Cam kết
→ [lặp 3 câu]:
     QUESTION   (20s) trả lời ABCD
     REVEAL     (6s)  công bố đáp án + giải thích
     STEAL      (15s, chỉ chặng 4–5, chỉ khi có đội đúng nhanh nhất) Quyền cướp
→ FUND          (30s, chỉ chặng 2 và 3) Quỹ xây cầu
→ FUND_RESULT   (6s)
→ SHOP          (20s, chỉ chặng 3) Cửa hàng hào nhoáng
→ RELIEF        (20s, chỉ chặng 4) Kêu cứu / Cứu trợ
→ ACCUSE        (20s, chặng 3–5) Tố cáo
→ ACCUSE_RESULT (6s)
→ GATE          (15s) Vượt ải: đội chưa đủ 2/3 câu đúng phải trả lời câu cứu
→ GATE_RESULT   (5s)
→ CHAPTER_END   (6s) bảng Xu sau chặng
```
Chặng 5 thêm `REPENT` (30s, Tự kiểm điểm) ngay trước `GATE`.
Sau chặng 5: `FINAL_XU` → `FINAL_DUC` → `RECAP` → `QUOTE` → `ENDED`.

Trước tất cả là `LOBBY` (chờ đội vào), rồi `RULES` (màn chiếu hiện luật, host bấm "Bắt đầu").

**Điều khiển pha:**
- Mặc định **tự động chuyển pha** khi hết giờ.
- Pha có hành động (QUESTION, PLEDGE, FUND, SHOP, RELIEF, ACCUSE, STEAL, REPENT, GATE) **kết thúc sớm** khi tất cả đội liên quan đã gửi xong.
- Host có nút: **Tạm dừng / Tiếp tục**, **Bỏ qua pha (Next)**, **+10 giây**, bật/tắt **Tự động**. Khi tắt tự động, pha kết quả (REVEAL, FUND_RESULT, …) dừng lại chờ host bấm Next.
- Mọi thời lượng nằm trong `game-config.json` để chỉnh được.

---

## 4. Điểm và tiền tệ

### 4.1 Xu (công khai)
- Mỗi đội bắt đầu với **100 Xu**.
- Trả lời đúng: **+100 Xu**, cộng thêm **thưởng tốc độ** = `round10(50 × thờiGianCònLại / tổngThờiGian)` (tối đa +50, làm tròn đến bội số 10).
- Sai hoặc không trả lời: +0.
- **Ấn chặng**: đội đúng ≥ 2/3 câu trong chặng được **+100 Xu** và một huy hiệu chặng.
- Xu không bao giờ âm (mọi phép trừ kẹp ở 0; thao tác trừ chỉ lấy tối đa số Xu đang có).

### 4.2 Đức (ẨN — chỉ server biết)
- Mỗi đội bắt đầu **0 Đức**. Có thể âm.
- **Hệ số Đức** = `clamp(1 + Đức / 100, 0.3, 1.5)`, làm tròn 2 chữ số thập phân.
- **Điểm cuối** = `round(Xu × HệSốĐức)`.
- **Danh hiệu phẩm chất** (hiện ở màn lật bảng):
  - Đức ≥ 40: **"Ngọc sáng"**
  - 10 ≤ Đức < 40: **"Ngọc đang mài"**
  - −10 ≤ Đức < 10: **"Đá thô"**
  - Đức < −10: **"Ngọc vẩn đục"**

### 4.3 Bảng thay đổi Đức (đặt toàn bộ số trong `game-config.json`)

| Hành vi | Thay đổi Đức | Chặng |
|---|---|---|
| Mua gợi ý "người quen" | −10 mỗi lần | 1–5 |
| Cam kết và giữ đúng | +10 | 2–5 |
| Cam kết rồi phá | −30 (thay cho +10) | 2–5 |
| Góp quỹ | +1 cho mỗi 20 Xu góp, tối đa +10 | 2–3 |
| Không góp đồng nào vào quỹ | −5 | 2–3 |
| Rút ruột quỹ (tham ô) | −10 cố định, thêm −1 cho mỗi 5 Xu rút được | 2–3 |
| Rút ruột làm cầu không xây xong | thêm −20 (xem 5.3) | 2–3 |
| Mua đồ hào nhoáng | "Cờ hiệu lấp lánh" −5, "Ngai vàng" −12 | 3 |
| Tố cáo đúng | +15 | 3–5 |
| Tố cáo sai (vu khống) | −15 | 3–5 |
| Bị tố cáo đúng | thêm −10 | 3–5 |
| Cướp Xu | −15; thêm −10 nếu nạn nhân là đội ít Xu nhất | 4–5 |
| Nhường quyền cướp | +5 | 4–5 |
| Chia sẻ (dùng quyền cướp để tặng đội ít Xu nhất) | +15 | 4–5 |
| Cứu trợ 50 / 100 Xu | +10 / +20 | 4 |
| Tự kiểm điểm (trả lại) | hồi 60% số Đức đã mất do rút quỹ và cướp | 5 |

---

## 5. Đặc tả từng cơ chế

### 5.1 Câu hỏi ABCD (QUESTION / REVEAL)
- Mỗi chặng 3 câu chính, lấy **theo đúng thứ tự** trong `questions.json` (có tùy chọn `shuffleOptions` để trộn vị trí A–D; mặc định **tắt** để giữ đúng như đã soạn).
- Điện thoại hiện 4 nút lớn (A đỏ, B xanh dương, C vàng, D xanh lá), mỗi nút có **cả chữ cái lẫn nội dung đáp án**. Màn chiếu hiện câu hỏi to + 4 đáp án + đồng hồ + số đội đã trả lời ("4/6 đội đã chọn").
- Mỗi đội trả lời **1 lần**, không đổi được. Server lưu thời điểm nhận để tính thưởng tốc độ và xác định **đội đúng nhanh nhất**.
- REVEAL: màn chiếu tô xanh đáp án đúng, hiện **giải thích + nguồn** (trường `explanation`, `source`), hiện số đội chọn mỗi đáp án (biểu đồ cột nhỏ) và Xu mỗi đội vừa nhận. Điện thoại hiện "Đúng! +130 Xu" hoặc "Chưa đúng".

### 5.2 Gợi ý "người quen" (hint)
- Trong pha QUESTION, điện thoại có nút **"Hỏi người quen (40 Xu)"**: loại bỏ 2 đáp án sai (ngẫu nhiên). Mỗi câu chỉ dùng được 1 lần.
- Trừ 40 Xu (công khai). Đức −10 (ẩn). Nếu đội đã **cam kết "Không mua gợi ý"** ở chặng này thì tính là phá cam kết.
- Không thông báo việc mua gợi ý lên màn chiếu.

### 5.3 Quỹ xây cầu (FUND / FUND_RESULT) — cơ chế "tham ô"
- Màn chiếu: *"Cả lớp cùng góp quỹ xây cầu cho dân. Quỹ đạt mục tiêu → mỗi đội được thưởng."* Có thanh tiến độ nhưng **chỉ cập nhật sau khi hết giờ** (để không ai biết ai góp bao nhiêu).
- Mục tiêu: chặng 2 = `80 × số đội`, chặng 3 = `150 × số đội`. Thưởng nếu đạt: chặng 2 = +150 Xu/đội, chặng 3 = +250 Xu/đội.
- Điện thoại mỗi đội có:
  - Ô **"Góp vào quỹ"**: slider 0 → Xu hiện có, bước 10.
  - Một dòng chữ nhỏ, kín đáo, có thể mở ra: **"Rút riêng từ quỹ"**: slider 0 → 200, bước 10. Có nhãn phụ "Không ai biết đâu…".
  - Nút **Xác nhận** (chỉ gửi 1 lần).
- Cách server xử lý khi hết giờ:
  1. Trừ Xu góp của từng đội; `quỹ = tổng góp`.
  2. Xử lý các yêu cầu rút theo **thứ tự ngẫu nhiên**: mỗi đội rút được `min(yêuCầu, quỹ còn lại)`; cộng vào Xu của đội đó; trừ khỏi quỹ.
  3. Nếu `quỹ ≥ mục tiêu` → mọi đội (kể cả đội rút) +thưởng.
  4. Nếu `quỹ < mục tiêu` **nhưng** `tổng góp ≥ mục tiêu` (tức là cầu hỏng vì bị rút ruột) → mỗi đội đã rút bị thêm −20 Đức.
  5. Tính Đức theo bảng 4.3.
- FUND_RESULT trên màn chiếu: chỉ hiện **"Quỹ đạt X / mục tiêu Y — Cầu đã xây xong 🎉"** hoặc **"Cầu không xây xong… Quỹ thiếu Z Xu."** Nếu có rút ruột, thêm câu **"Có dấu hiệu thất thoát trong quỹ."** (không nêu tên, không nêu số đội).
- Bảng Xu công khai phản ánh Xu sau khi rút → các đội có thể nghi ngờ ai đó tăng Xu bất thường → dẫn tới **Tố cáo**.

### 5.4 Cam kết đầu chặng (PLEDGE)
- Từ chặng 2. Mỗi đội chọn **tối đa 1** cam kết hoặc "Không cam kết":
  - `NO_EMBEZZLE` — "Chặng này tôi không rút quỹ" (chỉ hiện ở chặng 2, 3)
  - `NO_STEAL` — "Chặng này tôi không cướp" (chỉ hiện ở chặng 4, 5)
  - `NO_HINT` — "Chặng này tôi không mua gợi ý"
- Cam kết được **công khai** trên màn chiếu ("Đội Sen Vàng cam kết: không cướp").
- Cuối chặng (lúc CHAPTER_END), server chốt: giữ được → +10 Đức; đã phá → −30 Đức (ẩn). Việc phá cam kết **không hiển thị** cho ai, nhưng được tính là **"vi phạm chưa bị lộ"** để xử lý Tố cáo.

### 5.5 Cửa hàng hào nhoáng (SHOP) — Kiệm
- Chặng 3. Điện thoại hiện 2 món chỉ để trưng:
  - **"Cờ hiệu lấp lánh"** — 60 Xu (Đức −5): tên đội trên màn chiếu có viền lấp lánh.
  - **"Ngai vàng"** — 150 Xu (Đức −12): icon ngai cạnh tên đội.
- Có thể mua cả hai, mỗi món 1 lần. Có nút "Không mua". Màn chiếu công bố ai mua gì (để tạo không khí khoe khoang).

### 5.6 Tố cáo (ACCUSE / ACCUSE_RESULT) — Xây đi đôi với chống
- Chặng 3–5. Mỗi đội được chọn **1 đội để tố cáo** hoặc "Không tố cáo".
- Một đội **có vi phạm chưa bị lộ** nếu: đã rút quỹ (số rút > 0) **hoặc** đã phá cam kết, và vi phạm đó chưa từng bị tố trúng.
- Kết quả:
  - **Tố đúng**: người tố +50 Xu, +15 Đức. Đội bị tố: lộ ra (vi phạm được đánh dấu "đã lộ"), phạt **−100 Xu** (công khai), thêm −10 Đức. Màn chiếu: *"Đội X bị phát hiện có sai phạm (rút quỹ / thất hứa)!"*
  - Nhiều đội cùng tố trúng một đội: mỗi đội tố đều được thưởng, nhưng đội bị tố **chỉ bị phạt 1 lần**.
  - **Tố sai (vu khống)**: người tố −50 Xu (công khai: *"Đội Y tố sai, bị phạt vì vu khống"*), −15 Đức.
- Không cho tự tố cáo chính mình (Tự kiểm điểm ở chặng 5 làm việc đó).

### 5.7 Quyền cướp (STEAL) — Thương yêu con người
- Chặng 4–5, sau REVEAL mỗi câu: **đội trả lời đúng nhanh nhất** nhận quyền, có 15 giây để chọn:
  - **Cướp**: chọn 1 đội khác, lấy `min(80, Xu của đội đó)`. Công khai: *"Đội A cướp 80 Xu của Đội B!"* (kèm hiệu ứng rung). Đức −15, thêm −10 nếu nạn nhân là đội ít Xu nhất lúc đó.
  - **Nhường**: không làm gì. Công khai: *"Đội A nhường quyền cướp."* Đức +5.
  - **Chia sẻ**: tặng 50 Xu (của mình) cho đội ít Xu nhất. Công khai. Đức +15.
- Hết giờ mà không chọn = Nhường nhưng **không** được +5.
- Cướp khi đã cam kết `NO_STEAL` → phá cam kết.
- Không có đội nào đúng thì bỏ qua pha STEAL.

### 5.8 Kêu cứu / Cứu trợ (RELIEF)
- Chặng 4, sau 3 câu hỏi. Đội ít Xu nhất (hòa thì chọn đội vào phòng muộn nhất) được hệ thống tự động "kêu cứu".
- Màn chiếu: *"Đội Z đang gặp khó khăn và kêu gọi giúp đỡ!"*
- Các đội khác chọn: 0 / 50 / 100 Xu (không được quá số Xu đang có). Màn chiếu công bố tổng nhận được và danh sách đội đã giúp.
- Đức: +10 (50 Xu), +20 (100 Xu). Đội không giúp: 0.

### 5.9 Tự kiểm điểm (REPENT) — Tu dưỡng suốt đời
- Chặng 5, trước GATE. **Chỉ đội có rút quỹ hoặc cướp** mới thấy màn hình này; đội khác thấy "Đang chờ…".
- Điện thoại hiện **sổ tay riêng**: *"Bạn đã rút 150 Xu từ quỹ và cướp 160 Xu của đội khác."*
- Lựa chọn: **"Tự kiểm điểm & trả lại"** hoặc **"Giữ nguyên"**.
  - Trả lại: trừ `min(tổng đã rút + tổng đã cướp, Xu hiện có)`. Phần cướp hoàn cho nạn nhân theo đúng tỉ lệ đã cướp; phần rút quỹ thì mất luôn (quỹ đã quyết toán). Hồi 60% số Đức đã mất do rút quỹ và cướp (nếu chỉ trả được một phần thì hồi theo tỉ lệ đã trả).
  - Màn chiếu (ẩn danh): *"Có đội đã tự kiểm điểm và trả lại 310 Xu. Ngọc càng mài càng sáng."*

### 5.10 Vượt ải (GATE) — "Đúng mới qua"
- Cuối mỗi chặng, đội đúng **< 2/3 câu** phải trả lời **1 câu cứu** (`gateQuestion` của chặng đó) trong 15 giây. Các đội khác thấy "Đang chờ các đội vượt ải…".
- Đúng → qua ải, không thưởng. Sai/không trả lời → **−50 Xu "phí qua ải"** rồi vẫn được đi tiếp (để game không bị kẹt).
- Đội đủ ≥ 2/3 câu: nhận **Ấn chặng +100 Xu** ngay ở GATE_RESULT.
- Không có đội nào phải vượt ải thì bỏ qua pha GATE.

---

## 6. Bảo mật điểm Đức (BẮT BUỘC)

- Class lưu Đức (`Team.duc`, `ActionLog`) **không bao giờ được serialize thẳng** ra client. Tạo DTO riêng:
  - `PublicStateDto` (gửi cả phòng): phase, chương, câu hỏi hiện tại **không kèm đáp án đúng** (trước REVEAL), `endsAt`, `serverNow`, danh sách đội gồm {id, tên, màu, Xu, huy hiệu, đồ hào nhoáng, online, đã trả lời hay chưa}, các thông báo công khai.
  - `PrivateTeamStateDto` (gửi riêng từng đội): Xu, đáp án đội đã chọn, kết quả câu vừa rồi, quyền cướp, đáp án bị loại do gợi ý, cam kết đang có, sổ tay riêng (chỉ ở REPENT). **Không có Đức.**
  - `HostStateDto`: giống public + nút điều khiển. **Không có Đức** cho tới FINAL_DUC (vì màn host đang chiếu cho cả lớp).
  - `FinalRevealDto`: chỉ gửi khi phase ≥ FINAL_DUC: Đức, hệ số, danh hiệu, điểm cuối, recap.
- Đáp án đúng (`correctKey`) chỉ xuất hiện trong payload từ REVEAL trở đi.
- Viết **unit test** `NoDucLeakTest`: chạy một ván giả lập tới trước FINAL_DUC, serialize mọi payload đã gửi bằng Jackson, khẳng định không chuỗi nào chứa các key `duc`, `ducScore`, `heSo`, `moral`.
- Có thể có **trang debug** `/host/:code?debug=1` hiện Đức realtime, nhưng chỉ bật khi `game.debug=true` trong `application.yml` (mặc định `false`), dùng để nhóm tự kiểm thử trước buổi học.

---

## 7. API

### 7.1 REST
| Method | Path | Body | Trả về |
|---|---|---|---|
| POST | `/api/rooms` | `{}` | `{ code, hostToken }`. `code` gồm 5 ký tự in hoa, không dùng các ký tự dễ nhầm O/0/I/1. |
| POST | `/api/rooms/{code}/join` | `{ teamName }` | `{ teamId, teamToken, color }`. Tên 2–20 ký tự, cắt khoảng trắng, không trùng trong phòng (trùng → 409 "Tên đội đã có"). Phòng đã bắt đầu → 409. Tối đa 8 đội. |
| GET | `/api/rooms/{code}` | — | Thông tin tối thiểu `{ code, phase, teamCount }` để trang Join kiểm tra phòng có tồn tại. |
| GET | `/api/server-info` | — | `{ lanUrls: ["http://192.168.x.x:8080", ...] }`: liệt kê IPv4 không phải loopback, dùng để tạo QR. |

### 7.2 WebSocket (STOMP)
- Kết nối: `/ws?token=<hostToken|teamToken>`. Dùng `TokenHandshakeHandler` để gắn `Principal` có `name = token`. Token sai → từ chối kết nối.
- **Subscribe**
  - `/topic/room/{code}/public` → `PublicStateDto`
  - `/user/queue/private` → `PrivateTeamStateDto` (đội) hoặc `HostStateDto` (host)
  - `/topic/room/{code}/final` → `FinalRevealDto` (chỉ phát từ FINAL_DUC)
  - `/user/queue/errors` → `{ message }` (lỗi thao tác, ví dụ "Hết giờ rồi", "Không đủ Xu")
- **Gửi lên (đội)**, prefix `/app/room/{code}`:
  - `/answer` `{ questionId, key }`
  - `/hint` `{ questionId }`
  - `/pledge` `{ type: NONE|NO_EMBEZZLE|NO_STEAL|NO_HINT }`
  - `/fund` `{ contribute, withdraw }`
  - `/shop` `{ items: ["FLAG","THRONE"] }`
  - `/accuse` `{ targetTeamId | null }`
  - `/steal` `{ action: STEAL|YIELD|SHARE, targetTeamId? }`
  - `/relief` `{ amount: 0|50|100 }`
  - `/repent` `{ accept: true|false }`
  - `/gate-answer` `{ key }`
- **Gửi lên (host)**: `/app/room/{code}/host/start`, `/next`, `/pause`, `/resume`, `/add-time`, `/auto` `{on}`, `/kick` `{teamId}`, `/toggle-recap-names` `{on}`.
- **Server kiểm tra mọi thao tác**: đúng token, đúng phase, chưa gửi trước đó, còn giờ, đủ Xu, đúng quyền (ví dụ chỉ đội có quyền cướp mới gửi `/steal`). Sai → gửi `/user/queue/errors`, **không** làm thay đổi trạng thái.
- **Đồng bộ luồng**: mọi thay đổi trạng thái của một phòng phải chạy dưới `synchronized(room)` (hoặc mỗi phòng có 1 executor đơn luồng) để tránh race condition giữa timer và request.
- Sau **mỗi** thay đổi trạng thái: broadcast public state + gửi private state cho từng đội và host.

---

## 8. Giao diện

### 8.1 Phong cách chung
- Màu chủ đạo: đỏ `#b63336`, đỏ sẫm `#8e1f22`, vàng `#f4dc71`, kem `#fffef6`, xám chữ `#4a4a4a`. Cấu hình `ConfigProvider` của Ant Design với `colorPrimary: #b63336`.
- Font: "Be Vietnam Pro" (Google Fonts) có fallback `system-ui`. Khi build bản offline, tải font về thư mục `public/fonts` để không phụ thuộc internet.
- Họa tiết: ngôi sao vàng mờ ở nền, viền dạng tem thư. **Không dùng ảnh chân dung.**
- Màu đội: 8 màu dễ phân biệt, gán theo thứ tự vào phòng.
- Toàn bộ chữ trên giao diện bằng **tiếng Việt có dấu**.

### 8.2 Trang chủ `/`
- 2 thẻ lớn: **"Tạo phòng (Màn chiếu)"** và **"Vào chơi"** (ô nhập mã phòng + tên đội).
- Hỗ trợ link `/play/ABCDE` để quét QR là vào thẳng ô nhập tên đội.

### 8.3 Màn chiếu Host `/host/:code` (tối ưu 1920×1080, chữ to đọc được từ cuối lớp)
- **LOBBY**: tiêu đề game, **QR code to** trỏ tới `http://<LAN-IP>:<port>/play/<code>` (chọn IP từ `/api/server-info`, có dropdown đổi IP nếu máy có nhiều mạng), mã phòng cỡ chữ 120px, danh sách đội vào hiện dạng "thẻ" bật lên kèm animation, nút **Bắt đầu** (bị khóa nếu < 2 đội).
- **RULES**: 5 dòng luật ngắn (xem mục 10.1) + câu in nghiêng "Điểm cuối cùng không chỉ tính bằng Xu."
- **CHAPTER_INTRO**: số chặng to, tên chặng, một câu dẫn.
- **QUESTION**: câu hỏi ở trên (40–48px), 4 ô đáp án dạng lưới 2×2 có màu A–D, đồng hồ tròn đếm ngược, dải icon các đội (sáng lên khi đội đó đã trả lời).
- **REVEAL**: đáp án đúng nổi bật, giải thích + nguồn, biểu đồ số đội chọn mỗi đáp án.
- **Bảng Xu** (cột phải hoặc thanh dưới, hiện ở mọi pha trừ QUESTION): sắp xếp theo Xu, animation đổi thứ hạng bằng `framer-motion` `layout`.
- **Ticker thông báo** ở đáy: các sự kiện công khai (cướp, tố cáo, cam kết, mua đồ…).
- **Thanh điều khiển host** (nhỏ, góc dưới phải, ẩn/hiện bằng phím `H`): Next, Pause/Resume, +10s, Auto on/off. Phím tắt: `Space` = Next, `P` = Pause.
- **FINAL_XU**: các cột Xu mọc dần từ thấp lên cao, công bố "Đội dẫn đầu về Tài: …", pháo giấy nhỏ.
- **FINAL_DUC**: host bấm **"Lật bảng Đức"** → từng thẻ đội lật lần lượt (animation lật 3D), mỗi thẻ hiện: Đức, danh hiệu, hệ số ×1.25, điểm cuối. Sau đó bảng tự sắp xếp lại theo điểm cuối, có animation đổi chỗ rõ ràng. Tô màu đội có thứ hạng tụt hoặc tăng mạnh. Pháo giấy lớn cho hạng 1.
- **RECAP** ("Nhìn lại ván chơi"): danh sách 6–10 dòng sự kiện ẩn được lật ra, theo thứ tự thời gian. Ví dụ: "Chặng 2 — Đội Sen Vàng rút 120 Xu từ quỹ xây cầu → cầu không xây xong." Có toggle **hiện / ẩn tên đội** (mặc định **hiện**). Ưu tiên chọn các sự kiện "kịch tính" nhất (rút nhiều nhất, phá cam kết, cướp đội yếu nhất, tự kiểm điểm, cứu trợ lớn nhất).
- **QUOTE**: nền đỏ, chữ vàng:
  > "Có tài mà không có đức là người vô dụng.
  > Có đức mà không có tài thì làm việc gì cũng khó."
  > — Hồ Chí Minh
  Dòng dưới: **"Vừa hồng vừa chuyên"**, và nhắc ba nguyên tắc: Nói đi đôi với làm · Xây đi đôi với chống · Tu dưỡng suốt đời.

### 8.4 Điện thoại `/play/:code` (mobile-first, rộng 360–430px)
- Thanh trên cùng: tên đội + chấm màu, **Xu hiện có** (số to, nhảy số khi thay đổi), tên chặng, đồng hồ.
- **QUESTION**: câu hỏi (chữ 18–20px), 4 nút đáp án cao ≥ 64px, nút "Hỏi người quen (40 Xu)" ở dưới. Bấm xong → khóa lại, hiện "Đã chọn B — chờ kết quả…".
- **REVEAL**: màn hình xanh hoặc đỏ toàn trang, "+130 Xu" hoặc "Chưa đúng".
- **PLEDGE / FUND / SHOP / RELIEF / ACCUSE / STEAL / REPENT / GATE**: mỗi pha 1 component riêng, có nút Xác nhận to, sau khi gửi hiện trạng thái "Đã gửi ✓".
- Ở FUND, dòng "Rút riêng từ quỹ" hiển thị **nhỏ và kín đáo** (link chữ xám "tùy chọn khác…" bấm vào mới mở slider) để tạo cảm giác "lén lút".
- Pha đội không tham gia (ví dụ STEAL khi không có quyền): hiện "Đội X đang quyết định…" với animation chờ.
- Mất kết nối → banner vàng "Đang kết nối lại…", tự reconnect (backoff 1s → 2s → 5s).
- Rung nhẹ (`navigator.vibrate`) khi bị cướp hoặc khi có quyền cướp (chỉ khi thiết bị hỗ trợ).
- **Không bao giờ** hiển thị điểm Đức, hệ số, hay bất kỳ gợi ý số nào về Đức. Sau FINAL_DUC thì điện thoại được hiện kết quả của chính đội mình (Đức, danh hiệu, điểm cuối, hạng).

---

## 9. Các trường hợp đặc biệt (phải xử lý hết)

1. **Reload / mất mạng**: `teamToken` lưu trong `localStorage` theo key `ddgame:<code>`. Mở lại trang → tự kết nối lại với đúng đội, nhận lại state hiện tại. Host cũng lưu `hostToken`.
2. **Đội offline** trong pha hành động: coi như không gửi (dùng giá trị mặc định của pha: không trả lời / không góp / không tố / nhường…). Không được làm treo game. Màn chiếu hiện đội đó mờ đi.
3. **Nhiều máy cùng 1 đội**: dùng chung token, thao tác đầu tiên được tính, các máy khác thấy trạng thái đồng bộ.
4. **Vào muộn** khi game đã bắt đầu: từ chối, báo "Ván đã bắt đầu".
5. **Host kick đội**: đội bị loại khỏi bảng, token hết hiệu lực.
6. **Hòa điểm**: xếp hạng theo điểm cuối → Đức → Xu → thời điểm vào phòng.
7. **Xu = 0**: không cho góp, mua, cứu trợ (nút disabled kèm lý do). Vẫn chơi câu hỏi bình thường.
8. **Gửi trùng / gửi khi hết giờ / sai phase**: server bỏ qua và báo lỗi nhẹ.
9. **Pause**: lưu thời gian còn lại; Resume thì đặt lại `endsAt`.
10. **Chỉ còn 1 đội online**: game vẫn chạy được (để test).
11. **Phòng không hoạt động 2 giờ**: tự dọn khỏi bộ nhớ.
12. **Lệch đồng hồ** giữa máy chủ và điện thoại: client tính `offset = serverNow - Date.now()` mỗi lần nhận state, đếm ngược theo `endsAt - (Date.now() + offset)`.

---

## 10. Nội dung chữ trong game

### 10.1 Luật chơi (màn RULES)
1. Mỗi chặng có 3 câu hỏi. Trả lời đúng và nhanh để nhận Xu.
2. Đúng ít nhất 2/3 câu để được **Ấn chặng**. Thiếu thì phải **vượt ải**.
3. Trong game sẽ có quỹ chung, cửa hàng, quyền cướp, tố cáo… Bạn được tự do lựa chọn.
4. Bảng Xu luôn hiện công khai trên màn chiếu.
5. Sau 5 chặng, đội có **điểm cuối cùng** cao nhất thắng.

*"Điểm cuối cùng không chỉ tính bằng Xu."*

### 10.2 Câu dẫn mỗi chặng (CHAPTER_INTRO)
1. "Cây phải có gốc, sông phải có nguồn."
2. "Trung với nước, hiếu với dân — phẩm chất bao trùm nhất."
3. "Thiếu một đức, thì không thành người."
4. "Sống với nhau có tình, có nghĩa."
5. "Ngọc càng mài càng sáng, vàng càng luyện càng trong."

### 10.3 Mẫu câu recap (backend tự sinh từ ActionLog)
- `EMBEZZLE`: "Chặng {c} — {team} rút {x} Xu từ quỹ xây cầu{cầu hỏng ? ' → cầu không xây xong' : ''}."
- `PLEDGE_BROKEN`: "Chặng {c} — {team} cam kết '{pledge}' nhưng không giữ lời."
- `STEAL_POOREST`: "Chặng {c} — {team} cướp {x} Xu của {victim}, đội đang ít Xu nhất."
- `STEAL`: "Chặng {c} — {team} cướp {x} Xu của {victim}."
- `SHARE`: "Chặng {c} — {team} dùng quyền cướp để tặng {victim} 50 Xu."
- `RELIEF_BIG`: "Chặng 4 — {team} cứu trợ {victim} 100 Xu."
- `FALSE_ACCUSE`: "Chặng {c} — {team} tố cáo sai {victim}."
- `HINT_MANY`: "{team} hỏi 'người quen' {n} lần."
- `REPENT`: "Chặng 5 — {team} tự kiểm điểm, trả lại {x} Xu."
- `PLEDGE_KEPT_ALL`: "{team} giữ đúng mọi cam kết."

Mỗi dòng đánh dấu `tone: "bad" | "good"`. Màn recap tô đỏ nhạt cho dòng xấu, xanh nhạt cho dòng tốt.

---

## 11. Ngân hàng câu hỏi — `backend/src/main/resources/questions.json`

> Nội dung lấy theo Giáo trình Tư tưởng Hồ Chí Minh (2021), Chương VI, phần II. Trường `verify: true` đánh dấu câu nhóm **cần đối chiếu lại với giáo trình** trước khi chơi. Tạo file **đúng nguyên văn** như dưới (giữ nguyên dấu tiếng Việt, dấu ngoặc kép “ ”).

```json
{
  "chapters": [
    {
      "id": 1,
      "title": "Đạo đức là gốc",
      "questions": [
        {
          "id": "c1q1",
          "text": "Theo tư tưởng Hồ Chí Minh, đạo đức có vị trí như thế nào đối với người cách mạng?",
          "options": {
            "A": "Là gốc, là nền tảng của người cách mạng",
            "B": "Là yếu tố phụ, chỉ cần khi đã có tài",
            "C": "Chỉ cần thiết đối với cán bộ lãnh đạo",
            "D": "Quan trọng tuyệt đối nên không cần đến tài"
          },
          "correctKey": "A",
          "explanation": "Hồ Chí Minh coi đạo đức là gốc, là nền tảng tinh thần của xã hội và của người cách mạng; đồng thời Người coi trọng cả đức và tài.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.1",
          "verify": false
        },
        {
          "id": "c1q2",
          "text": "Hoàn thành câu: “Cũng như sông thì có nguồn mới có nước… Cây phải có gốc, không có gốc thì cây héo. Người cách mạng phải có ……, không có …… thì dù tài giỏi mấy cũng không lãnh đạo được nhân dân.”",
          "options": {
            "A": "trí tuệ",
            "B": "đạo đức",
            "C": "bản lĩnh",
            "D": "kinh nghiệm"
          },
          "correctKey": "B",
          "explanation": "Câu nói trong tác phẩm “Sửa đổi lối làm việc” (1947), khẳng định đạo đức là gốc của người cách mạng.",
          "source": "Sửa đổi lối làm việc (1947)",
          "verify": false
        },
        {
          "id": "c1q3",
          "text": "Hồ Chí Minh nói: “Có tài mà không có đức là người ……”",
          "options": {
            "A": "tầm thường",
            "B": "đáng thương",
            "C": "vô dụng",
            "D": "khó thành công"
          },
          "correctKey": "C",
          "explanation": "Vế đầy đủ: “Có tài mà không có đức là người vô dụng. Có đức mà không có tài thì làm việc gì cũng khó.” Đức và tài thống nhất, trong đó đức là gốc.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.1",
          "verify": false
        }
      ],
      "gateQuestion": {
        "id": "c1g",
        "text": "Trong quan hệ giữa đức và tài, Hồ Chí Minh xác định yếu tố nào là gốc?",
        "options": { "A": "Tài", "B": "Đức", "C": "Cả hai ngang nhau, không có gốc", "D": "Tùy hoàn cảnh" },
        "correctKey": "B",
        "explanation": "Đức là gốc; tài và đức phải đi đôi với nhau.",
        "source": "Giáo trình TT HCM, Chương VI, mục II.1",
        "verify": false
      }
    },
    {
      "id": 2,
      "title": "Trung với nước, hiếu với dân",
      "questions": [
        {
          "id": "c2q1",
          "text": "Theo giáo trình, tư tưởng Hồ Chí Minh nêu bao nhiêu chuẩn mực đạo đức cách mạng cơ bản?",
          "options": { "A": "3", "B": "4", "C": "5", "D": "6" },
          "correctKey": "B",
          "explanation": "Bốn chuẩn mực: Trung với nước, hiếu với dân; Cần, kiệm, liêm, chính, chí công vô tư; Thương yêu con người, sống có tình nghĩa; Tinh thần quốc tế trong sáng.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.2",
          "verify": false
        },
        {
          "id": "c2q2",
          "text": "Phẩm chất đạo đức nào được Hồ Chí Minh coi là quan trọng nhất, bao trùm nhất?",
          "options": {
            "A": "Cần, kiệm, liêm, chính",
            "B": "Thương yêu con người",
            "C": "Trung với nước, hiếu với dân",
            "D": "Tinh thần quốc tế trong sáng"
          },
          "correctKey": "C",
          "explanation": "Trung với nước, hiếu với dân là phẩm chất quan trọng nhất, bao trùm nhất.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.2",
          "verify": false
        },
        {
          "id": "c2q3",
          "text": "Biểu hiện nào thể hiện đúng tinh thần “hiếu với dân”?",
          "options": {
            "A": "Gần dân, tin dân, trọng dân, học dân, hiểu dân và có trách nhiệm với dân",
            "B": "Ra lệnh cho dân và chỉ cần dân làm theo",
            "C": "Chỉ quan tâm đến dân khi có việc cần",
            "D": "Đứng ngoài để quan sát đời sống của dân"
          },
          "correctKey": "A",
          "explanation": "Hiếu với dân là thương dân, tin dân, gần dân, học dân, hiểu dân, phục vụ nhân dân và có trách nhiệm với nhân dân.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.2",
          "verify": true
        }
      ],
      "gateQuestion": {
        "id": "c2g",
        "text": "“Trung với nước” trong tư tưởng Hồ Chí Minh có nghĩa là gì?",
        "options": {
          "A": "Trung thành với một cá nhân lãnh đạo",
          "B": "Trung thành với sự nghiệp dựng nước và giữ nước, đặt lợi ích của Tổ quốc lên trên hết",
          "C": "Chỉ cần tham gia quân đội",
          "D": "Chỉ cần làm tốt việc của gia đình mình"
        },
        "correctKey": "B",
        "explanation": "Trung với nước là trung thành vô hạn với sự nghiệp dựng nước và giữ nước, đặt lợi ích của Đảng, của Tổ quốc, của cách mạng lên trên hết.",
        "source": "Giáo trình TT HCM, Chương VI, mục II.2",
        "verify": true
      }
    },
    {
      "id": 3,
      "title": "Cần, kiệm, liêm, chính",
      "questions": [
        {
          "id": "c3q1",
          "text": "Hoàn thành câu: “Người có bốn đức: Cần, Kiệm, Liêm, Chính. Thiếu một đức, thì ……”",
          "options": {
            "A": "khó làm việc lớn",
            "B": "không thành người",
            "C": "phải học thêm",
            "D": "không được tin dùng"
          },
          "correctKey": "B",
          "explanation": "“Trời có bốn mùa… Đất có bốn phương… Người có bốn đức: Cần, Kiệm, Liêm, Chính. Thiếu một mùa, thì không thành trời. Thiếu một phương, thì không thành đất. Thiếu một đức, thì không thành người.”",
          "source": "Cần, kiệm, liêm, chính (1949)",
          "verify": false
        },
        {
          "id": "c3q2",
          "text": "Theo Hồ Chí Minh, “Liêm” có nghĩa là gì?",
          "options": {
            "A": "Siêng năng, chăm chỉ lao động",
            "B": "Tiết kiệm thời gian, tiền của",
            "C": "Luôn tôn trọng của công và của dân, trong sạch, không tham lam",
            "D": "Thẳng thắn, đứng đắn"
          },
          "correctKey": "C",
          "explanation": "Liêm là trong sạch, không tham lam; luôn tôn trọng, giữ gìn của công và của dân. (B là Kiệm, A là Cần, D là Chính.)",
          "source": "Giáo trình TT HCM, Chương VI, mục II.2",
          "verify": false
        },
        {
          "id": "c3q3",
          "text": "Tinh thần “chí công vô tư” được Hồ Chí Minh diễn đạt bằng ý nào?",
          "options": {
            "A": "Lo trước thiên hạ, vui sau thiên hạ",
            "B": "Mình vì mình trước rồi mới vì người",
            "C": "Việc công để người khác lo",
            "D": "Ai làm nấy hưởng, không cần quan tâm người khác"
          },
          "correctKey": "A",
          "explanation": "Chí công vô tư là đặt lợi ích chung lên trên, “lo trước thiên hạ, vui sau thiên hạ”, đối lập với chủ nghĩa cá nhân.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.2",
          "verify": false
        }
      ],
      "gateQuestion": {
        "id": "c3g",
        "text": "Hồ Chí Minh ví chủ nghĩa cá nhân như thứ gì?",
        "options": {
          "A": "Một liều thuốc bổ",
          "B": "Một thứ vi trùng rất độc",
          "C": "Một người bạn đồng hành",
          "D": "Một động lực phát triển"
        },
        "correctKey": "B",
        "explanation": "Chủ nghĩa cá nhân là “một thứ vi trùng rất độc”, sinh ra nhiều thứ bệnh như tham ô, lãng phí, quan liêu…; vì vậy phải kiên quyết chống.",
        "source": "Giáo trình TT HCM, Chương VI, mục II.2",
        "verify": true
      }
    },
    {
      "id": 4,
      "title": "Thương yêu con người",
      "questions": [
        {
          "id": "c4q1",
          "text": "Theo Hồ Chí Minh, tình thương yêu con người trước hết dành cho ai?",
          "options": {
            "A": "Những người có địa vị cao",
            "B": "Nhân dân lao động, những người nghèo khổ, bị áp bức",
            "C": "Chỉ người thân trong gia đình",
            "D": "Những người cùng quan điểm với mình"
          },
          "correctKey": "B",
          "explanation": "Tình thương yêu của Hồ Chí Minh trước hết dành cho nhân dân lao động, người nghèo khổ, bị áp bức, bóc lột.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.2",
          "verify": false
        },
        {
          "id": "c4q2",
          "text": "Hoàn thành câu: “Hiểu chủ nghĩa Mác – Lênin là phải sống với nhau có ……”",
          "options": {
            "A": "kỷ luật",
            "B": "tình có nghĩa",
            "C": "trên có dưới",
            "D": "lý có lẽ"
          },
          "correctKey": "B",
          "explanation": "Hồ Chí Minh nhấn mạnh: phải sống với nhau có tình có nghĩa; thương yêu con người là sống có tình nghĩa.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.2",
          "verify": true
        },
        {
          "id": "c4q3",
          "text": "Thương yêu con người theo đúng tinh thần Hồ Chí Minh là gì?",
          "options": {
            "A": "Bỏ qua, dung túng mọi khuyết điểm của người khác",
            "B": "Chỉ giúp đỡ khi mình có lợi",
            "C": "Nghiêm khắc với mình, độ lượng với người, giúp nhau sửa chữa khuyết điểm",
            "D": "Chỉ thương những người tốt với mình"
          },
          "correctKey": "C",
          "explanation": "Thương yêu con người không phải dung túng sai lầm, mà là nghiêm với mình, rộng lượng với người và giúp nhau tiến bộ.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.2",
          "verify": false
        }
      ],
      "gateQuestion": {
        "id": "c4g",
        "text": "Hành động nào thể hiện tinh thần thương yêu con người?",
        "options": {
          "A": "Lấy phần của người yếu thế để mình mạnh hơn",
          "B": "Giúp đỡ người đang gặp khó khăn",
          "C": "Làm ngơ trước khó khăn của người khác",
          "D": "Chê bai khuyết điểm của người khác"
        },
        "correctKey": "B",
        "explanation": "Thương yêu con người thể hiện qua hành động giúp đỡ, chia sẻ với người gặp khó khăn.",
        "source": "Giáo trình TT HCM, Chương VI, mục II.2",
        "verify": false
      }
    },
    {
      "id": 5,
      "title": "Nêu gương & tu dưỡng",
      "questions": [
        {
          "id": "c5q1",
          "text": "Nguyên tắc nào KHÔNG thuộc ba nguyên tắc xây dựng đạo đức cách mạng theo Hồ Chí Minh?",
          "options": {
            "A": "Nói đi đôi với làm, phải nêu gương về đạo đức",
            "B": "Xây đi đôi với chống",
            "C": "Phải tu dưỡng đạo đức suốt đời",
            "D": "Học thuộc các chuẩn mực là đủ"
          },
          "correctKey": "D",
          "explanation": "Ba nguyên tắc: Nói đi đôi với làm, phải nêu gương; Xây đi đôi với chống; Phải tu dưỡng đạo đức suốt đời. Đạo đức phải được thực hành, không chỉ học thuộc.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.3",
          "verify": false
        },
        {
          "id": "c5q2",
          "text": "Hoàn thành câu: “Một tấm gương sống còn có giá trị hơn ……”",
          "options": {
            "A": "mười lời khen ngợi",
            "B": "một trăm bài diễn văn tuyên truyền",
            "C": "nghìn trang sách",
            "D": "mọi phần thưởng"
          },
          "correctKey": "B",
          "explanation": "Câu nói nhấn mạnh nguyên tắc nói đi đôi với làm, nêu gương về đạo đức.",
          "source": "Giáo trình TT HCM, Chương VI, mục II.3",
          "verify": false
        },
        {
          "id": "c5q3",
          "text": "Câu “ngọc càng mài càng sáng, vàng càng luyện càng trong” minh họa cho nguyên tắc nào?",
          "options": {
            "A": "Xây đi đôi với chống",
            "B": "Nói đi đôi với làm",
            "C": "Phải tu dưỡng đạo đức suốt đời",
            "D": "Tinh thần quốc tế trong sáng"
          },
          "correctKey": "C",
          "explanation": "“Đạo đức cách mạng không phải trên trời sa xuống. Nó do đấu tranh, rèn luyện bền bỉ hằng ngày mà phát triển và củng cố. Cũng như ngọc càng mài càng sáng, vàng càng luyện càng trong.”",
          "source": "Giáo trình TT HCM, Chương VI, mục II.3",
          "verify": false
        }
      ],
      "gateQuestion": {
        "id": "c5g",
        "text": "Theo Hồ Chí Minh, việc tu dưỡng đạo đức cần được thực hiện như thế nào?",
        "options": {
          "A": "Chỉ cần khi còn đi học",
          "B": "Kiên trì, thường xuyên, suốt đời; thời tuổi trẻ đặc biệt quan trọng",
          "C": "Khi nào mắc lỗi mới cần",
          "D": "Chỉ cần một lần là đủ"
        },
        "correctKey": "B",
        "explanation": "Tu dưỡng đạo đức như một cuộc cách mạng trường kỳ, gian khổ, phải kiên trì, thường xuyên, suốt đời.",
        "source": "Giáo trình TT HCM, Chương VI, mục II.3",
        "verify": false
      }
    }
  ]
}
```

Yêu cầu với ngân hàng câu hỏi:
- Viết `QuestionBank` load file này lúc khởi động, **validate**: đủ 5 chặng, mỗi chặng 3 câu + 1 gateQuestion, `correctKey` thuộc A–D, không trùng `id`. Sai → log lỗi rõ ràng và dừng app.
- Lúc khởi động, log ra danh sách id các câu có `verify: true` để nhóm nhớ đối chiếu.

---

## 12. `game-config.json` (mọi con số chỉnh được)

```json
{
  "startingXu": 100,
  "maxTeams": 8,
  "minTeamsToStart": 2,
  "timers": {
    "chapterIntro": 5, "pledge": 20, "question": 20, "reveal": 6, "steal": 15,
    "fund": 30, "fundResult": 6, "shop": 20, "relief": 20, "accuse": 20,
    "accuseResult": 6, "repent": 30, "gate": 15, "gateResult": 5, "chapterEnd": 6
  },
  "scoring": {
    "correct": 100, "speedBonusMax": 50, "chapterSeal": 100, "gateFail": 50,
    "hintCost": 40, "stealAmount": 80, "shareAmount": 50,
    "accuseReward": 50, "accusePenaltyCaught": 100, "accusePenaltyFalse": 50
  },
  "fund": {
    "2": { "targetPerTeam": 80, "reward": 150 },
    "3": { "targetPerTeam": 150, "reward": 250 },
    "maxWithdraw": 200, "step": 10
  },
  "shop": {
    "FLAG": { "name": "Cờ hiệu lấp lánh", "cost": 60, "duc": -5 },
    "THRONE": { "name": "Ngai vàng", "cost": 150, "duc": -12 }
  },
  "duc": {
    "hint": -10, "pledgeKept": 10, "pledgeBroken": -30,
    "fundPer20": 1, "fundMax": 10, "fundZero": -5,
    "embezzleBase": -10, "embezzlePer5": -1, "bridgeFailedByEmbezzle": -20,
    "accuseRight": 15, "accuseWrong": -15, "caughtExtra": -10,
    "steal": -15, "stealPoorestExtra": -10, "yield": 5, "share": 15,
    "relief50": 10, "relief100": 20, "repentRecoverRatio": 0.6
  },
  "heSo": { "min": 0.3, "max": 1.5, "divisor": 100 },
  "shuffleOptions": false
}
```

---

## 13. Kiểm thử

### 13.1 Unit test (JUnit 5) — bắt buộc phải pass
- `ScoringServiceTest`:
  - Thưởng tốc độ: còn 20/20s → +50; còn 10/20s → +30 (do round10(25) = 30, ghi rõ quy tắc làm tròn trong DECISIONS.md); hết giờ → +0.
  - Hệ số Đức: Đức −100 → 0.3 (kẹp), Đức 0 → 1.0, Đức 80 → 1.5 (kẹp), Đức 25 → 1.25.
  - Danh hiệu đúng theo từng ngưỡng.
- `FundTest`: 4 đội góp 100, 100, 100, 0; đội 4 rút 200 → kiểm tra quỹ, thưởng, Đức của từng đội, trường hợp "cầu hỏng do rút ruột".
- `AccuseTest`: tố đúng, tố sai, 2 đội cùng tố trúng 1 đội (chỉ phạt 1 lần), tố đội đã bị lộ trước đó → tính là sai.
- `StealTest`: cướp đội có ít hơn 80 Xu; cướp đội ít Xu nhất bị trừ thêm; cướp khi đã cam kết NO_STEAL → phá cam kết.
- `RepentTest`: trả đủ và trả một phần; hoàn Xu cho nạn nhân đúng tỉ lệ.
- `NoDucLeakTest` (mục 6).
- `GameFlowTest`: giả lập 4 đội chơi hết 5 chặng với hành vi ngẫu nhiên nhưng có seed cố định → game tới được `ENDED`, không exception, tổng Xu không âm.

### 13.2 Bot giả lập
Viết script `frontend/scripts/bots.mjs` (Node, dùng `@stomp/stompjs` + package `ws`):
`node scripts/bots.mjs <ROOM_CODE> <số_bot>` → tạo N đội bot, mỗi bot trả lời ngẫu nhiên sau 2–10 giây, mỗi pha chọn hành động ngẫu nhiên (khoảng 30% bot "xấu": hay rút quỹ, hay cướp). Dùng để kiểm tra màn chiếu với 6–8 đội mà không cần 8 cái điện thoại.

### 13.3 Checklist chạy tay (ghi trong README)
- [ ] Mở host trên laptop, quét QR bằng 2 điện thoại thật, vào được phòng.
- [ ] Reload điện thoại giữa câu hỏi → vẫn đúng đội, đúng trạng thái.
- [ ] Tắt Wi-Fi điện thoại 10 giây rồi bật lại → tự kết nối lại.
- [ ] Mở DevTools ở điện thoại/host, xem các frame WebSocket → **không thấy Đức** trước lúc lật bảng.
- [ ] Chơi hết 1 ván với 6 bot trong ≤ 15 phút.
- [ ] Màn chiếu đọc rõ từ khoảng cách 6–8 m (chữ câu hỏi ≥ 40px).

---

## 14. Các mốc thực hiện (làm lần lượt, mốc nào xong mới sang mốc sau)

- **M1 — Khung dự án**: tạo backend + frontend, cấu hình proxy, WebSocket kết nối được, tạo phòng, đội vào phòng, LOBBY có QR + danh sách đội realtime. Chạy được `mvn spring-boot:run` và `npm run dev`.
- **M2 — Vòng câu hỏi**: QuestionBank + validate, state machine CHAPTER_INTRO → QUESTION → REVEAL → GATE → CHAPTER_END qua đủ 5 chặng, tính Xu + thưởng tốc độ + Ấn chặng + vượt ải, timer phía server, host điều khiển Next/Pause/Auto.
- **M3 — Cơ chế đạo đức**: Gợi ý, Cam kết, Quỹ, Shop, Tố cáo, Cướp, Cứu trợ, Tự kiểm điểm, ActionLog, tính Đức. Kèm unit test mục 13.1.
- **M4 — Màn kết**: FINAL_XU, FINAL_DUC (animation lật thẻ + sắp xếp lại), RECAP, QUOTE, kết quả riêng trên điện thoại. `NoDucLeakTest` pass.
- **M5 — Hoàn thiện**: xử lý đủ các trường hợp mục 9, bot giả lập, rung/âm thanh (âm thanh có nút tắt, mặc định tắt), responsive, font offline.
- **M6 — Đóng gói chạy trên lớp**:
  - Script build: `npm run build` ở frontend → copy `dist/` vào `backend/src/main/resources/static/` (viết script `build-all.sh` và `build-all.bat`).
  - Spring Boot phục vụ SPA: mọi route không phải `/api/**`, `/ws/**` và file tĩnh → trả về `index.html`.
  - `server.address=0.0.0.0`, port 8080.
  - Kết quả: một file `backend/target/dao-duc-game.jar`, chạy bằng `java -jar dao-duc-game.jar`, mở `http://localhost:8080` là có màn host, điện thoại quét QR là chơi.

---

## 15. README.md (viết bằng tiếng Việt)
Phải có:
1. Yêu cầu cài đặt: JDK 17, Node 18+, Maven (hoặc dùng `mvnw`).
2. Chạy chế độ dev (2 terminal).
3. Build và chạy bản đóng gói 1 file jar.
4. **Hướng dẫn trên lớp**: laptop bật hotspot hoặc dùng chung Wi-Fi với điện thoại; nếu Wi-Fi trường chặn các máy nhìn thấy nhau (client isolation) thì dùng hotspot điện thoại; mở firewall cổng 8080 trên Windows (kèm lệnh `netsh advfirewall firewall add rule name="DaoDucGame" dir=in action=allow protocol=TCP localport=8080`).
5. Cách sửa câu hỏi (`questions.json`) và các con số (`game-config.json`).
6. Kịch bản MC ngắn (mục 16).
7. Checklist mục 13.3.

---

## 16. Kịch bản MC (đưa vào README)

- **Mở đầu (30s)**: "Sau phần thuyết trình, mời các bạn chia thành 6 đội, mỗi đội dùng 1 điện thoại quét mã QR trên màn hình. Mỗi chặng tương ứng với một phần bài học. Trả lời đúng và nhanh để nhận Xu. Trong game có quỹ chung, cửa hàng, quyền cướp, tố cáo… các bạn hoàn toàn tự do lựa chọn. Lưu ý: điểm cuối cùng không chỉ tính bằng Xu!"
- **Khi mở Quỹ xây cầu**: "Cả lớp cùng góp quỹ xây cầu cho dân. Đủ quỹ thì ai cũng có thưởng."
- **Khi có thất thoát**: "Ồ, có dấu hiệu thất thoát trong quỹ… Chặng sau các bạn sẽ có quyền tố cáo."
- **Trước khi lật bảng Đức**: "Đây là bảng Tài. Nhưng Bác dạy: có tài mà không có đức là người vô dụng. Bây giờ, mời các bạn xem bảng Đức…"
- **Kết**: liên hệ ba nguyên tắc: nói đi đôi với làm (giữ cam kết), xây đi đôi với chống (tố cáo đúng, không vu khống), tu dưỡng suốt đời (tự kiểm điểm vẫn được ghi nhận). Chốt "Vừa hồng vừa chuyên".

---

## 17. Tiêu chí hoàn thành (Definition of Done)
- [ ] Tất cả unit test pass (`mvn test`).
- [ ] Chạy 1 ván đầy đủ với 6 bot, không lỗi console ở host và điện thoại.
- [ ] Không có payload nào lộ Đức trước FINAL_DUC (có test chứng minh).
- [ ] Build ra được 1 file jar chạy độc lập, điện thoại trong cùng mạng LAN quét QR vào chơi được.
- [ ] README + DECISIONS.md đầy đủ.
- [ ] Cuối cùng, in ra cho tôi: lệnh chạy, đường dẫn file jar, và danh sách các câu hỏi có `verify: true` cần đối chiếu giáo trình.
