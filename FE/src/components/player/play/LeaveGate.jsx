import { Button } from 'antd';
import useNow from '../../../hooks/useNow.js';

/** Che màn chơi khi chưa bật toàn màn hình, hoặc đang bị đếm ngược vì vừa rời đi. */
export default function LeaveGate({ away, serverNow, receivedAt, needFullscreen, onEnter }) {
  const now = useNow(away.violating, 200);
  if (!away.violating && !needFullscreen) return null;
  const left =
    away.endsAt == null ? null : Math.max(0, away.endsAt - (Math.max(now, receivedAt) + serverNow - receivedAt));

  return (
    <div className="paused gate" role="alertdialog" aria-label="Quay lại màn chơi">
      {away.violating ? (
        <>
          <h2>Bạn vừa rời màn chơi</h2>
          <p className="gate-count">{left == null ? '…' : Math.ceil(left / 1000)}</p>
          <p>Quay lại trước khi hết giờ, nếu không lượt chơi của bạn kết thúc.</p>
        </>
      ) : (
        <>
          <h2>Bật toàn màn hình để chơi</h2>
          <p>Trong lúc chơi, thoát toàn màn hình hoặc rời trang sẽ bị phạt.</p>
        </>
      )}
      <Button type="primary" size="large" onClick={onEnter}>
        {needFullscreen ? 'Vào toàn màn hình' : 'Tôi đã quay lại'}
      </Button>
    </div>
  );
}
