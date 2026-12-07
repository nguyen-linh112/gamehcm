import { useSyncExternalStore } from 'react';
import { Button } from 'antd';
import { MutedOutlined, SoundOutlined } from '@ant-design/icons';
import { isSoundOn, setSound, subscribeSound } from '../sound/sound.js';

/** Nút bật / tắt âm thanh của máy này. labelled: hiện cả chữ. */
export default function SoundButton({ labelled = false, className }) {
  const on = useSyncExternalStore(subscribeSound, isSoundOn);
  const label = on ? 'Tắt âm thanh' : 'Bật âm thanh';

  return (
    <Button
      type="text"
      className={className}
      icon={on ? <SoundOutlined /> : <MutedOutlined />}
      aria-label={label}
      title={label}
      // không giữ tiêu điểm, để phím cách trên màn chiếu vẫn lật sang màn sau
      onMouseDown={(event) => event.preventDefault()}
      onClick={() => setSound(!on)}
    >
      {labelled ? label : null}
    </Button>
  );
}
