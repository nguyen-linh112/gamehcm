import { useEffect, useMemo, useState } from 'react';
import { Button, Popconfirm, Select } from 'antd';
import { CloseOutlined } from '@ant-design/icons';
import { QRCodeSVG } from 'qrcode.react';
import { getServerInfo } from '../../api/http.js';

/** Các địa chỉ có thể in vào mã QR: link công khai, địa chỉ đang mở, địa chỉ trong mạng nội bộ. */
function useJoinAddresses() {
  const [info, setInfo] = useState({ publicUrl: '', lanAddresses: [] });

  useEffect(() => {
    getServerInfo().then(setInfo).catch(() => {});
  }, []);

  return useMemo(() => {
    const { hostname, origin, port, protocol } = window.location;
    const isLocal = hostname === 'localhost' || hostname === '127.0.0.1';
    const lan = info.lanAddresses.map((ip) => `${protocol}//${ip}${port ? `:${port}` : ''}`);
    const list = [info.publicUrl, isLocal ? null : origin, ...lan, origin].filter(Boolean);
    return [...new Set(list.map((url) => url.replace(/\/+$/, '')))];
  }, [info]);
}

function PlayerCard({ player, onKick }) {
  return (
    <li className={`player-card${player.online ? '' : ' offline'}`}>
      <span className="dot" style={{ background: player.color }} />
      <span className="player-name">{player.name}</span>
      <Popconfirm title={`Đưa ${player.name} ra khỏi phòng?`} okText="Đưa ra" cancelText="Thôi" onConfirm={() => onKick(player.id)}>
        <Button type="text" size="small" icon={<CloseOutlined />} aria-label={`Đưa ${player.name} ra khỏi phòng`} />
      </Popconfirm>
    </li>
  );
}

export default function HostLobby({ room, onStart, onKick }) {
  const addresses = useJoinAddresses();
  const [chosen, setChosen] = useState(null);
  const base = chosen && addresses.includes(chosen) ? chosen : addresses[0];
  const joinUrl = `${base}/play/${room.code}`;

  const solo = room.players.filter((p) => !p.teamId);
  const enough = room.players.length >= room.minPlayersToStart;

  return (
    // đông người thì thu nhỏ danh sách; mã QR luôn đứng yên để người vào sau vẫn quét được
    <div className={room.players.length > 16 ? 'host-lobby crowded' : 'host-lobby'}>
      <aside className="stamp join-panel">
        <QRCodeSVG value={joinUrl} size={320} marginSize={2} className="qr" />
        <p className="room-code" aria-label="Mã phòng">{room.code}</p>
        <p className="join-url">{joinUrl}</p>
        {addresses.length > 1 && (
          <Select
            aria-label="Địa chỉ dùng cho mã QR"
            value={base}
            onChange={setChosen}
            options={addresses.map((a) => ({ value: a, label: a }))}
            style={{ width: '100%' }}
          />
        )}
      </aside>

      <section className="roster">
        <div className="roster-head">
          <h2>
            {room.players.length}/{room.maxPlayers} người đã vào
          </h2>
          <Button type="primary" size="large" className="start-button" disabled={!enough} onClick={onStart}>
            Bắt đầu
          </Button>
        </div>
        {!enough && <p className="muted">Cần ít nhất {room.minPlayersToStart} người để bắt đầu.</p>}

        {room.teams.map((team) => (
          <div key={team.id} className="team-block" style={{ borderColor: team.color }}>
            <h3>Đội {team.name}</h3>
            <ul className="player-grid">
              {room.players
                .filter((p) => p.teamId === team.id)
                .map((p) => (
                  <PlayerCard key={p.id} player={p} onKick={onKick} />
                ))}
            </ul>
          </div>
        ))}

        {solo.length > 0 && (
          <>
            {room.teams.length > 0 && <h3>Chơi một mình</h3>}
            <ul className="player-grid">
              {solo.map((p) => (
                <PlayerCard key={p.id} player={p} onKick={onKick} />
              ))}
            </ul>
          </>
        )}
      </section>
    </div>
  );
}
