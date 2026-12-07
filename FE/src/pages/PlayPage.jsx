import { useCallback, useEffect, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { App, Button, Result, Spin } from 'antd';
import { errorMessage, getRole, getRoom } from '../api/http.js';
import { clearToken, loadToken, saveToken } from '../api/session.js';
import useRoomSocket from '../hooks/useRoomSocket.js';
import ConnectionBanner from '../components/ConnectionBanner.jsx';
import JoinForm from '../components/player/JoinForm.jsx';
import WaitingRoom from '../components/player/WaitingRoom.jsx';

export default function PlayPage() {
  const code = useParams().code.toUpperCase();
  const [params] = useSearchParams();
  const { message } = App.useApp();
  const [view, setView] = useState({ step: 'checking' });
  const [token, setToken] = useState(null);

  // Mở trang: nếu còn token cũ thì vào lại đúng người, không thì hiện form tham gia
  const check = useCallback(async () => {
    setView({ step: 'checking' });
    const saved = loadToken('player', code);
    if (saved) {
      try {
        if ((await getRole(code, saved)) === 'PLAYER') {
          setToken(saved);
          setView({ step: 'inRoom' });
          return;
        }
      } catch (error) {
        const status = error?.response?.status;
        if (status !== 401 && status !== 404) {
          setView({ step: 'error', text: errorMessage(error) });
          return;
        }
      }
      clearToken('player', code);
    }
    setToken(null);
    try {
      const room = await getRoom(code);
      setView(room.status === 'LOBBY' ? { step: 'join' } : { step: 'error', text: 'Ván đã bắt đầu.' });
    } catch (error) {
      setView({ step: 'error', text: errorMessage(error) });
    }
  }, [code]);

  useEffect(() => {
    check();
  }, [check]);

  const forget = useCallback(() => {
    clearToken('player', code);
    check();
  }, [code, check]);

  const { publicState, privateState, connected, send } = useRoomSocket(code, token, {
    onError: (text) => message.error(text),
    onInvalid: forget,
  });

  useEffect(() => {
    if (privateState?.removed) {
      message.info('Bạn đã ra khỏi phòng.');
      forget();
    }
  }, [privateState, forget, message]);

  const joined = (newToken) => {
    saveToken('player', code, newToken);
    setToken(newToken);
    setView({ step: 'inRoom' });
  };

  let content;
  if (view.step === 'join') {
    content = <JoinForm code={code} invitedPin={params.get('pin') ?? undefined} onJoined={joined} />;
  } else if (view.step === 'error') {
    content = (
      <Result
        status="warning"
        title={view.text}
        extra={[
          <Button key="retry" type="primary" onClick={check}>
            Thử lại
          </Button>,
          <Link key="home" to="/">
            Về trang chủ
          </Link>,
        ]}
      />
    );
  } else if (view.step === 'inRoom' && publicState && privateState && !privateState.removed) {
    content =
      publicState.status === 'LOBBY' ? (
        <WaitingRoom code={code} me={privateState} room={publicState} onLeave={() => send('/leave')} />
      ) : (
        <section className="stamp center">
          <h2>Ván đã bắt đầu</h2>
          <p>Phần chơi đang được làm ở mốc 2.</p>
        </section>
      );
  } else {
    content = <Spin size="large" />;
  }

  return (
    <main className="page player">
      {view.step === 'inRoom' && <ConnectionBanner connected={connected} />}
      {content}
    </main>
  );
}
