import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { App, Button, Result, Spin } from 'antd';
import { clearToken, loadToken } from '../api/session.js';
import useRoomSocket from '../hooks/useRoomSocket.js';
import ConnectionBanner from '../components/ConnectionBanner.jsx';
import HostLobby from '../components/host/HostLobby.jsx';

export default function HostPage() {
  const code = useParams().code.toUpperCase();
  const { message } = App.useApp();
  const [token, setToken] = useState(() => loadToken('host', code));

  const { publicState, connected, send } = useRoomSocket(code, token, {
    onError: (text) => message.error(text),
    onInvalid: () => {
      clearToken('host', code);
      setToken(null);
    },
  });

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
      <h1 className="game-title">Ngọc càng mài càng sáng</h1>
      {!publicState && <Spin size="large" />}
      {publicState?.status === 'LOBBY' && (
        <HostLobby
          room={publicState}
          onStart={() => send('/host/start')}
          onKick={(playerId) => send('/host/kick', { playerId })}
        />
      )}
      {publicState && publicState.status !== 'LOBBY' && (
        <section className="stamp center">
          <h2>Ván đã bắt đầu với {publicState.players.length} người</h2>
          <p>Phần chơi đang được làm ở mốc 2.</p>
        </section>
      )}
    </main>
  );
}
