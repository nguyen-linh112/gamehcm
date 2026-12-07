import { App, Button, Popconfirm } from 'antd';
import { QRCodeSVG } from 'qrcode.react';
import SoundButton from '../SoundButton.jsx';

export default function WaitingRoom({ code, me, room, onLeave }) {
  const { message } = App.useApp();
  const mine = room.players.find((p) => p.id === me.playerId);
  const mates = mine?.teamId ? room.players.filter((p) => p.teamId === mine.teamId) : [];
  const inviteLink = me.teamPin ? `${window.location.origin}/play/${code}?pin=${me.teamPin}` : null;

  const copyLink = async () => {
    try {
      await navigator.clipboard.writeText(inviteLink);
      message.success('Đã chép link mời.');
    } catch {
      // Trình duyệt chỉ cho chép khi dùng https
      message.info('Không chép được, hãy cho đồng đội quét mã QR.');
    }
  };

  return (
    <>
      <section className="stamp center">
        <span className="dot dot-large" style={{ background: me.color }} />
        <h2>{me.name}</h2>
        <p>
          Bạn đã vào phòng <strong>{code}</strong>. Chờ người dẫn bấm Bắt đầu.
        </p>
        <p className="muted">{room.players.length} người trong phòng</p>
        <SoundButton labelled />
      </section>

      {me.teamPin && (
        <section className="stamp center">
          <h2>Đội {me.teamName}</h2>
          <p>Mã PIN đội, chỉ đưa cho đồng đội:</p>
          <p className="pin">{me.teamPin}</p>
          <ul className="mates">
            {mates.map((p) => (
              <li key={p.id}>{p.name}</li>
            ))}
          </ul>
          <QRCodeSVG value={inviteLink} size={160} bgColor="transparent" />
          <Button onClick={copyLink} block>
            Chép link mời đồng đội
          </Button>
        </section>
      )}

      <Popconfirm title="Rời phòng để đổi tên hoặc đổi đội?" okText="Rời phòng" cancelText="Ở lại" onConfirm={onLeave}>
        <Button type="text">Rời phòng</Button>
      </Popconfirm>
    </>
  );
}
