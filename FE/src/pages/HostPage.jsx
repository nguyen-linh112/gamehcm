import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { App, Button, Result, Spin } from 'antd';
import { clearToken, loadToken } from '../api/session.js';
import useRoomSocket from '../hooks/useRoomSocket.js';
import useHostSounds from '../hooks/useHostSounds.js';
import useWakeLock from '../hooks/useWakeLock.js';
import SoundButton from '../components/SoundButton.jsx';
import ConnectionBanner from '../components/ConnectionBanner.jsx';
import HostLobby from '../components/host/HostLobby.jsx';
import HostPlaying from '../components/host/HostPlaying.jsx';
import HostFinal from '../components/host/final/HostFinal.jsx';

export default function HostPage() {
  const code = useParams().code.toUpperCase();
  const { message } = App.useApp();
  const [token, setToken] = useState(() => loadToken('host', code));

  const { publicState, hostState, connected, send } = useRoomSocket(code, token, {
    onError: (text) => message.error(text),
    onInvalid: () => {
      clearToken('host', code);
      setToken(null);
    },
  });

  useHostSounds(publicState, hostState);
  useWakeLock(Boolean(token));

  if (!token) {
    return (
      <main className="page">
        <Result
          status="warning"
          title="Máy này không điều khiển phòng đó"
          subTitle="Phòng đã đóng, hoặc được tạo từ máy khác."
          extra={
            <Link to="/">
              <Button type="primary">Về trang chủ</Button>
            </Link>
          }
        />
      </main>
    );
  }

  return (
    <main className="page host">
      <ConnectionBanner connected={connected} />
      <SoundButton className="sound-corner" />
      <h1 className="game-title">Ngọc càng mài càng sáng</h1>
      {!publicState && <Spin size="large" />}
      {publicState?.status === 'LOBBY' && (
        <HostLobby
          room={publicState}
          onStart={() => send('/host/start')}
          onKick={(playerId) => send('/host/kick', { playerId })}
        />
      )}
      {(publicState?.status === 'PLAYING' || publicState?.status === 'PAUSED') && hostState && (
        <HostPlaying room={publicState} game={hostState} send={send} />
      )}
      {publicState?.status === 'ENDED' && hostState?.finale && (
        <HostFinal room={publicState} finale={hostState.finale} send={send} />
      )}
    </main>
  );
}
