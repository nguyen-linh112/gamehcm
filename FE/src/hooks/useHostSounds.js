import useOnChange from './useOnChange.js';
import { playSound } from '../sound/sound.js';

/** Tiếng trên màn chiếu: có người vào, bắt đầu, có thông báo mới, lật sang màn kết mới. */
export default function useHostSounds(room, game) {
  useOnChange(room?.players.length, (now, before) => {
    if (room.status === 'LOBBY' && now > before) playSound('join');
  });
  useOnChange(room?.status, (now, before) => {
    if (before === 'LOBBY' && now === 'PLAYING') playSound('start');
  });
  useOnChange(game ? (game.news?.at(-1)?.seq ?? 0) : undefined, () => playSound('news'));
  useOnChange(game ? (game.finale?.stage ?? '') : undefined, (stage) => {
    // màn xếp hạng có tiếng riêng, phát đúng lúc đổi chỗ xong
    if (stage && stage !== 'RANKING') playSound('reveal');
  });
}
