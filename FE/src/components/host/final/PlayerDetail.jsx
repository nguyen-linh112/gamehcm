import { Modal, Tabs } from 'antd';
import HistoryList from '../../HistoryList.jsx';
import { signed } from '../../format.js';

function Detail({ person, startingXu }) {
  const debt = person.loan + person.interest;
  return (
    <>
      <p className="detail-sum">
        Công khai {person.publicXu} · Sổ ẩn {signed(person.hiddenXu)} · Chốt ván {signed(person.closingXu)}
        {debt > 0 && ` · Trả nợ ${signed(-debt)}`} = <strong>{person.net} Xu ròng</strong>
      </p>
      <p className="detail-sum">
        Đức {signed(person.duc)} ({person.title}) → hệ số ×{person.coefficient.toFixed(2)} ={' '}
        <strong>{person.personalScore} điểm cá nhân</strong>
      </p>
      <HistoryList history={person.history} startingXu={startingXu} />
    </>
  );
}

/** Người dẫn bấm vào một dòng xếp hạng để xem chi tiết người đó (hoặc từng người trong đội). */
export default function PlayerDetail({ entry, byId, finale, onClose }) {
  const members = entry?.playerIds.map((id) => byId.get(id)).filter(Boolean) ?? [];
  const name = entry?.teamName ? `Đội ${entry.teamName}: mỗi người` : `${members[0]?.name}:`;
  return (
    <Modal
      open={Boolean(entry)}
      onCancel={onClose}
      footer={null}
      width={720}
      centered
      destroyOnHidden
      title={entry && `${name} ${entry.finalXu} Xu`}
    >
      <div className="detail-body">
        {members.length === 1 && <Detail person={members[0]} startingXu={finale.startingXu} />}
        {members.length > 1 && (
          <>
            <p className="muted">
              Gộp điểm cá nhân, chia đều cho {members.length} người rồi trừ {finale.teamFee} Xu phí quỹ đội.
            </p>
            <Tabs
              items={members.map((m) => ({
                key: m.id,
                label: `${m.name} (${m.personalScore})`,
                children: <Detail person={m} startingXu={finale.startingXu} />,
              }))}
            />
          </>
        )}
      </div>
    </Modal>
  );
}
