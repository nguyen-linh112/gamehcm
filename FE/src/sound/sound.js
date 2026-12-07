// Âm thanh tạo bằng Web Audio nên không cần file nhạc. Mặc định TẮT; mỗi máy tự nhớ lựa chọn của mình.
const KEY = 'ddsound';

// mỗi nốt: [tần số (Hz), bắt đầu sau (giây), kéo dài (giây)]
const TUNES = {
  join: [[740, 0, 0.12]],
  news: [[587, 0, 0.1], [784, 0.1, 0.14]],
  start: [[523, 0, 0.15], [659, 0.15, 0.15], [784, 0.3, 0.3]],
  correct: [[660, 0, 0.1], [990, 0.1, 0.18]],
  wrong: [[220, 0, 0.16], [165, 0.16, 0.26]],
  alert: [[880, 0, 0.1], [880, 0.18, 0.1]],
  reveal: [[392, 0, 0.12], [523, 0.12, 0.22]],
  win: [[523, 0, 0.14], [659, 0.14, 0.14], [784, 0.28, 0.14], [1047, 0.42, 0.5]],
};

const listeners = new Set();
let enabled = localStorage.getItem(KEY) === 'on';
let context = null;

function unlock() {
  const AudioContext = window.AudioContext ?? window.webkitAudioContext;
  if (!AudioContext) return Promise.resolve();
  context ??= new AudioContext();
  return context.state === 'running' ? Promise.resolve() : context.resume();
}

// Trình duyệt chỉ cho phát tiếng sau khi người dùng chạm hoặc bấm phím (kể cả sau khi tải lại trang)
const wake = () => {
  if (enabled) unlock().catch(() => {});
};
window.addEventListener('pointerdown', wake);
window.addEventListener('keydown', wake);

export function playSound(name) {
  if (!enabled || context?.state !== 'running') return;
  const now = context.currentTime;
  for (const [frequency, after, length] of TUNES[name]) {
    const note = context.createOscillator();
    const volume = context.createGain();
    note.type = 'triangle';
    note.frequency.value = frequency;
    // to dần rồi nhỏ dần để không bị tiếng "bụp"
    volume.gain.setValueAtTime(0.0001, now + after);
    volume.gain.exponentialRampToValueAtTime(0.2, now + after + 0.02);
    volume.gain.exponentialRampToValueAtTime(0.0001, now + after + length);
    note.connect(volume).connect(context.destination);
    note.start(now + after);
    note.stop(now + after + length);
  }
}

export const isSoundOn = () => enabled;

export function subscribeSound(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function setSound(on) {
  enabled = on;
  localStorage.setItem(KEY, on ? 'on' : 'off');
  listeners.forEach((listener) => listener());
  // vừa bật thì kêu một tiếng để biết loa đang chạy
  if (on) unlock().then(() => playSound('correct')).catch(() => {});
}
