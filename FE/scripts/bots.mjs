// Người chơi giả lập, để thử màn chiếu khi không có đủ điện thoại thật.
//
//   node scripts/bots.mjs <MÃ_PHÒNG> [số_bot]   cho bot vào phòng bạn vừa tạo, rồi bạn tự bấm Bắt đầu
//   node scripts/bots.mjs --auto [số_bot]       bot tự tạo phòng, chơi hết ván, lật kết quả và báo lỗi
//
// Tùy chọn: --fast (bot trả lời gần như ngay)   --url http://localhost:8090 (địa chỉ backend)
import { readFileSync } from 'node:fs';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const args = process.argv.slice(2);
const flag = (name) => args.includes(name);
const urlAt = args.indexOf('--url');
const BASE = (urlAt >= 0 ? args[urlAt + 1] : 'http://localhost:8090').replace(/\/+$/, '');
const AUTO = flag('--auto');
const FAST = flag('--fast');
const plain = args.filter((a, i) => !a.startsWith('--') && (urlAt < 0 || i !== urlAt + 1));
const roomArg = AUTO ? null : plain.shift()?.toUpperCase();
const COUNT = Number(plain.shift() ?? 6);

if ((!AUTO && !roomArg) || !(COUNT >= 1)) {
  console.log('Cách dùng: node scripts/bots.mjs <MÃ_PHÒNG> [số_bot]   hoặc   node scripts/bots.mjs --auto [số_bot]');
  process.exit(1);
}

// Bot đọc đáp án trong ngân hàng câu hỏi để trả lời đúng khoảng 70% (đoán bừa thì ván kéo quá lâu)
const bank = JSON.parse(readFileSync(new URL('../../BE/src/main/resources/questions.json', import.meta.url), 'utf8'));
const answers = new Map(bank.chapters.flatMap((c) => c.questions.map((q) => [q.text, q.options[q.correctKey]])));
const CORRECT_RATE = 0.7;

const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const between = (min, max) => min + Math.random() * (max - min);
const whole = (min, max) => Math.floor(between(min, max + 1));
const pick = (list) => list[Math.floor(Math.random() * list.length)];
const chance = (p) => Math.random() < p;

const errors = new Map(); // câu lỗi server trả về -> số lần
const finished = new Set();
let status = 'LOBBY';

async function api(path, body) {
  const response = await fetch(BASE + path, {
    method: body ? 'POST' : 'GET',
    headers: { 'content-type': 'application/json' },
    body: body && JSON.stringify(body),
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.message ?? `Lỗi ${response.status}`);
  return data;
}

function connect(code, token, queue, onState) {
  return new Promise((resolve, reject) => {
    const client = new Client({
      webSocketFactory: () => new SockJS(`${BASE}/ws?token=${token}`),
      reconnectDelay: 0,
    });
    client.send = (path, body) => {
      if (!client.connected) return;
      client.publish({
        destination: `/app/room/${code}${path}`,
        body: body && JSON.stringify(body),
        headers: { 'content-type': 'application/json' },
      });
    };
    client.onConnect = () => {
      client.subscribe(`/topic/room/${code}/public`, (f) => onState.public?.(JSON.parse(f.body)));
      client.subscribe(queue, (f) => onState.mine(JSON.parse(f.body), f.body));
      client.subscribe('/user/queue/errors', (f) => {
        const text = JSON.parse(f.body).message;
        errors.set(text, (errors.get(text) ?? 0) + 1);
      });
      client.send('/sync');
      resolve(client);
    };
    client.onWebSocketError = () => reject(new Error('Không nối được WebSocket.'));
    client.activate();
  });
}

/** Lựa chọn ở các màn đặc biệt. Bot "xấu" hay rút quỹ, cướp và nhận tiền không sạch. */
function decide(play, bad) {
  const a = play.action;
  switch (play.step) {
    case 'PLEDGE':
      return { choice: pick(a.options).type };
    case 'SITUATION':
      return { choice: pick(a.options).key };
    case 'LUCK': {
      const choice = pick(a.choices);
      return { choice: choice.key, amount: choice.maxAmount ? whole(choice.minAmount, choice.maxAmount) : null };
    }
    case 'FUND': {
      const contribute = bad ? 0 : Math.min(a.maxContribute, a.perPerson);
      return {
        amount: contribute - (contribute % a.step),
        withdraw: bad && chance(0.8) ? a.step * whole(1, a.withdrawMax / a.step) : 0,
      };
    }
    case 'SHOP':
      return { items: bad ? pick([[], ['FLAG'], ['THRONE']]) : [] };
    case 'RELIEF':
      return { amount: bad ? 0 : pick([0, 5, 10]) };
    case 'ACCUSE':
      return { targetId: chance(0.35) && a.targets.length ? pick(a.targets).id : null };
    case 'STEAL': {
      const choice = bad ? 'STEAL' : pick(['SHARE', 'SHARE', 'SKIP']);
      if (choice === 'SKIP') return { choice };
      const targets = a.targets.filter((t) => choice === 'STEAL' || !t.teammate);
      return targets.length
        ? { choice, targetId: pick(targets).id, amount: whole(1, a.maxAmount) }
        : { choice: 'SKIP' };
    }
    case 'REPENT':
      return { choice: chance(bad ? 0.2 : 0.8) ? 'RETURN' : 'KEEP' };
    case 'LOAN':
      return { amount: a.min };
    default:
      return null;
  }
}

/** Lựa chọn không tốn Xu, dùng khi server từ chối lựa chọn đầu (không đủ Xu). */
const FREE = {
  LUCK: { choice: 'C' },
  SHOP: { items: [] },
  FUND: { amount: 0, withdraw: 0 },
  RELIEF: { amount: 0 },
  STEAL: { choice: 'SKIP' },
  REPENT: { choice: 'KEEP' },
};

async function startBot(code, account, bad) {
  let client;
  let play = null;
  let handled = '';
  let timer = null;
  let left = false;

  const keyOf = (p) => `${p.stepIndex}:${p.step}:${p.question?.seq ?? ''}:${p.action?.borrowed ?? ''}`;

  // Làm việc cần làm ở màn hiện tại, sau một lúc "suy nghĩ"
  const act = () => {
    if (!play || status !== 'PLAYING' || left) return;
    if (play.step === 'FINISHED') finished.add(account.playerId);
    const waitingForQuestion = play.step === 'QUESTIONS' && !play.question;
    const key = keyOf(play);
    if (waitingForQuestion || play.step === 'FINISHED' || play.ejected || key === handled) return;
    handled = key;

    const current = play;
    // không nghĩ lâu hơn đồng hồ của màn
    const limit = current.endsAt ? Math.max(100, current.endsAt - current.serverNow - 1500) : Infinity;
    const delay = Math.min(FAST ? between(50, 200) : between(2000, 10000), limit);

    clearTimeout(timer);
    timer = setTimeout(() => {
      if (status !== 'PLAYING') return;
      const { stepIndex, step, question } = current;
      if (['RULES', 'CHAPTER_INTRO', 'REVIEW'].includes(step)) {
        client.send('/next', { stepIndex });
        return;
      }
      if (step === 'QUESTIONS') {
        const right = question.options.find((o) => o.text === answers.get(question.text));
        const wrong = question.options.filter((o) => o !== right);
        const choice = right && chance(CORRECT_RATE) ? right : pick(wrong);
        client.send('/answer', { seq: question.seq, key: choice.key });
        return;
      }
      const choice = decide(current, bad);
      if (!choice) return;
      client.send('/act', { stepIndex, step, ...choice });
      timer = setTimeout(() => {
        // vẫn ở màn cũ nghĩa là bị từ chối
        if (play && keyOf(play) === key && FREE[step] && status === 'PLAYING') {
          client.send('/act', { stepIndex, step, ...FREE[step] });
        }
      }, 800);
    }, delay);
  };

  client = await connect(code, account.token, '/user/queue/private', {
    public: (state) => {
      const before = status;
      status = state.status;
      if (status !== 'PLAYING') {
        clearTimeout(timer);
        handled = '';
      } else if (before !== 'PLAYING') {
        setTimeout(act, 100);
      }
    },
    mine: (state) => {
      if (state.removed) {
        left = true;
        clearTimeout(timer);
        return;
      }
      if (!state.play) return;
      play = state.play;
      act();
    },
  });
  return client;
}

/** Cho bot vào phòng: khoảng một phần ba đi theo đội (tối đa 4 người), còn lại chơi riêng. */
async function joinBots(code) {
  const accounts = [];
  const teamed = COUNT >= 6 ? Math.max(4, Math.floor(COUNT / 3)) : 0;
  const run = Math.random().toString(36).slice(2, 5); // để chạy script hai lần không bị trùng tên
  let pin = null;

  for (let i = 0; i < COUNT; i++) {
    const inTeam = i < teamed;
    const newTeam = inTeam && i % 4 === 0;
    const name = `Bot ${String(i + 1).padStart(2, '0')} ${run}`;
    try {
      const joined = await api(`/api/rooms/${code}/join`, {
        name,
        mode: !inTeam ? 'SOLO' : newTeam ? 'CREATE_TEAM' : 'JOIN_TEAM',
        teamName: newTeam ? `Sen ${i / 4 + 1} ${run}` : null,
        pin: inTeam && !newTeam ? pin : null,
      });
      accounts.push(joined);
      if (newTeam) pin = await teamPin(code, joined.token);
    } catch (error) {
      console.log(`${name} không vào được: ${error.message}`);
      break;
    }
  }
  return accounts;
}

/** Mã PIN đội chỉ có trong kênh riêng của người tạo đội. */
async function teamPin(code, token) {
  let done;
  const result = new Promise((resolve) => (done = resolve));
  const client = await connect(code, token, '/user/queue/private', {
    mine: (state) => state.teamPin && done(state.teamPin),
  });
  const pin = await result;
  await client.deactivate();
  return pin;
}

function report() {
  const list = [...errors].map(([text, times]) => `  ${times} lần: ${text}`);
  console.log(list.length ? `Server đã từ chối:\n${list.join('\n')}` : 'Server không từ chối thao tác nào.');
}

async function until(condition, timeoutMs) {
  const start = Date.now();
  while (!condition()) {
    if (Date.now() - start > timeoutMs) return false;
    await wait(200);
  }
  return true;
}

async function joinExistingRoom() {
  const room = await api(`/api/rooms/${roomArg}`);
  if (room.status !== 'LOBBY') throw new Error('Ván đã bắt đầu, không cho bot vào được.');
  const accounts = await joinBots(roomArg);
  for (let i = 0; i < accounts.length; i++) {
    await startBot(roomArg, accounts[i], i % 10 < 3); // khoảng 30% bot "xấu"
  }
  console.log(`${accounts.length} bot đã vào phòng ${roomArg}. Bấm Bắt đầu trên màn chiếu (Ctrl+C để dừng bot).`);

  let announced = false;
  while (status !== 'ENDED') {
    await wait(500);
    if (!announced && finished.size === accounts.length) {
      announced = true;
      console.log('Mọi bot đã đi hết 5 chặng. Bấm Kết thúc trò chơi trên màn chiếu.');
    }
  }
  console.log(`Ván kết thúc. ${finished.size}/${accounts.length} bot đi hết 5 chặng.`);
  report();
}

async function autoGame() {
  const startedAt = Date.now();
  const room = await api('/api/rooms', {});
  const leaks = new Set();
  let finale = null;
  let publicState = null;

  const host = await connect(room.code, room.hostToken, '/user/queue/host', {
    public: (state) => (publicState = state),
    mine: (state, raw) => {
      finale = state.finale ?? null;
      // Trước khi lật bảng Đức, không gói nào được có điểm Đức
      if ((!finale || finale.stage === 'XU' || finale.stage === 'LEDGER') && /"(duc|moral|coefficient)"/.test(raw)) {
        leaks.add(finale?.stage ?? 'đang chơi');
      }
    },
  });

  const accounts = await joinBots(room.code);
  if (accounts.length < 2) throw new Error('Cần ít nhất 2 bot.');
  for (let i = 0; i < accounts.length; i++) {
    await startBot(room.code, accounts[i], i % 10 < 3);
  }
  console.log(`Phòng ${room.code}: ${accounts.length} bot, bắt đầu chơi...`);
  await until(() => publicState?.players.length === accounts.length, 5000);
  host.send('/host/start');

  const allDone = await until(() => finished.size === accounts.length, FAST ? 180_000 : 900_000);
  const seconds = Math.round((Date.now() - startedAt) / 1000);
  console.log(`${finished.size}/${accounts.length} bot đi hết 5 chặng sau ${seconds} giây.`);

  host.send('/host/end');
  const stages = ['XU', 'LEDGER', 'VIRTUE', 'RANKING', 'RECAP', 'QUOTE'];
  let revealed = await until(() => finale?.stage === 'XU', 5000);
  for (const stage of stages.slice(1)) {
    host.send('/host/reveal', { stage });
    revealed = (await until(() => finale?.stage === stage, 5000)) && revealed;
  }

  report();
  const ranked = finale?.finished?.length ?? 0;
  console.log(`Bảng xếp hạng: ${ranked} dòng, chưa hoàn thành: ${finale?.unfinished?.length ?? 0}.`);
  console.log(`Lộ điểm Đức quá sớm: ${leaks.size ? [...leaks].join(', ') : 'không'}.`);
  const ok = allDone && revealed && leaks.size === 0;
  console.log(ok ? 'ĐẠT' : 'KHÔNG ĐẠT');
  return ok;
}

try {
  const ok = AUTO ? await autoGame() : (await joinExistingRoom(), true);
  process.exit(ok ? 0 : 1);
} catch (error) {
  console.log(error.cause?.code === 'ECONNREFUSED' ? `Không kết nối được ${BASE}. Backend đã chạy chưa?` : error.message);
  process.exit(1);
}
