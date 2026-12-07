import useNow from './useNow.js';

/**
 * Số mili giây còn lại của màn hiện tại. Server là nguồn giờ duy nhất:
 * còn lại = endsAt - (giờ máy + độ lệch), độ lệch = serverNow - lúc nhận.
 */
export default function useCountdown(play, receivedAt) {
  const running = play?.endsAt != null;
  const now = useNow(running);
  if (!play) return null;
  if (!running) return play.remainingMs ?? null;
  const offset = play.serverNow - receivedAt;
  return Math.max(0, play.endsAt - (Math.max(now, receivedAt) + offset));
}
