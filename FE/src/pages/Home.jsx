import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { App, Button, Input } from 'antd';
import { createRoom, errorMessage, getRoom, getServerInfo } from '../api/http.js';
import { saveToken } from '../api/session.js';

export default function Home() {
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [code, setCode] = useState('');
  const [busy, setBusy] = useState(null);
  const [canCreate, setCanCreate] = useState(false);

  // Người vào từ máy khác chỉ thấy ô "Vào chơi". Server vẫn tự chặn, đây chỉ là ẩn cho gọn.
  useEffect(() => {
    getServerInfo()
      .then((info) => setCanCreate(info.canCreateRoom))
      .catch(() => setCanCreate(true));
  }, []);

  const handleCreate = async () => {
    setBusy('create');
    try {
      const room = await createRoom();
      saveToken('host', room.code, room.hostToken);
      navigate(`/host/${room.code}`);
    } catch (error) {
      message.error(errorMessage(error));
    } finally {
      setBusy(null);
    }
  };

  const handleJoin = async (event) => {
    event.preventDefault();
    if (code.length !== 5) {
      message.warning('Mã phòng gồm 5 ký tự.');
      return;
    }
    setBusy('join');
    try {
      await getRoom(code);
      navigate(`/play/${code}`);
    } catch (error) {
      message.error(errorMessage(error));
    } finally {
      setBusy(null);
    }
  };

  return (
    <main className="page home">
      <header className="hero">
        <p className="hero-kicker">Tư tưởng Hồ Chí Minh · Chương VI</p>
        <h1 className="game-title">Ngọc càng mài càng sáng</h1>
      </header>
      <div className="home-choices">
        <section className="stamp">
          <h2>Vào chơi</h2>
          <p>Nhập mã phòng đang hiện trên màn chiếu.</p>
          <form onSubmit={handleJoin} className="stack">
            <Input
              size="large"
              className="code-input"
              aria-label="Mã phòng"
              placeholder="MÃ PHÒNG"
              maxLength={5}
              value={code}
              onChange={(e) => setCode(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, ''))}
            />
            <Button type="primary" size="large" htmlType="submit" loading={busy === 'join'} block>
              Vào chơi
            </Button>
          </form>
        </section>
        {canCreate && (
          <section className="stamp">
            <h2>Màn chiếu</h2>
            <p>Dành cho người dẫn: tạo phòng và chiếu lên cho cả lớp.</p>
            <Button size="large" onClick={handleCreate} loading={busy === 'create'} block>
              Tạo phòng
            </Button>
          </section>
        )}
      </div>
    </main>
  );
}
