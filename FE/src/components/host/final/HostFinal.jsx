import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Button } from 'antd';
import XuStage from './XuStage.jsx';
import LedgerStage from './LedgerStage.jsx';
import VirtueStage from './VirtueStage.jsx';
import RankingStage from './RankingStage.jsx';
import RecapStage from './RecapStage.jsx';
import QuoteStage from './QuoteStage.jsx';

const STAGES = ['XU', 'LEDGER', 'VIRTUE', 'RANKING', 'RECAP', 'QUOTE'];
const TITLES = {
  XU: 'Bảng Tài: Xu công khai',
  LEDGER: 'Mở sổ và chốt nợ',
  VIRTUE: 'Lật bảng Đức',
  RANKING: 'Kết quả cuối cùng',
  RECAP: 'Nhìn lại ván chơi',
  QUOTE: '',
};
const NEXT_LABEL = {
  XU: 'Mở sổ ẩn',
  LEDGER: 'Lật bảng Đức',
  VIRTUE: 'Xếp hạng',
  RANKING: 'Nhìn lại',
  RECAP: 'Câu kết',
};

/** Màn kết trên máy chiếu: người dẫn bấm để lật từng màn, xem lại màn cũ được. */
export default function HostFinal({ room, finale, send }) {
  const reached = STAGES.indexOf(finale.stage);
  const [viewing, setViewing] = useState(reached);
  useEffect(() => setViewing(reached), [reached]);
  const stage = STAGES[viewing];

  const next = useCallback(() => {
    if (viewing < reached) setViewing(viewing + 1);
    else if (reached < STAGES.length - 1) send('/host/reveal', { stage: STAGES[reached + 1] });
  }, [viewing, reached, send]);
  const back = useCallback(() => setViewing((v) => Math.max(0, v - 1)), []);

  // Phím cách hoặc mũi tên phải: tiếp; mũi tên trái: xem lại
  useEffect(() => {
    const onKey = (event) => {
      // đang đứng trên nút, hoặc đang mở bảng chi tiết, thì để phím làm việc của nó
      if (event.repeat || event.target.closest?.('button, input, [role="dialog"]')) return;
      if (event.key === ' ' || event.key === 'ArrowRight') {
        event.preventDefault();
        next();
      } else if (event.key === 'ArrowLeft') {
        back();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [next, back]);

  // Ghép kết quả với tên, màu từ danh sách phòng
  const players = new Map(room.players.map((p) => [p.id, p]));
  const people = finale.players.filter((p) => players.has(p.id)).map((p) => ({ ...players.get(p.id), ...p }));
  const byId = new Map(people.map((p) => [p.id, p]));

  return (
    <div className="final">
      <div className="host-bar">
        <h2>{TITLES[stage]}</h2>
        <span className="host-actions">
          {viewing > 0 && (
            <Button size="large" onClick={back}>
              Quay lại
            </Button>
          )}
          {stage !== 'QUOTE' ? (
            // key: đổi nút mới mỗi màn, để bấm phím cách tiếp không dính vào nút cũ
            <Button key={stage} size="large" type="primary" onClick={next}>
              {NEXT_LABEL[stage]}
            </Button>
          ) : (
            <Link to="/">
              <Button size="large">Về trang chủ</Button>
            </Link>
          )}
        </span>
      </div>

      {stage === 'XU' && <XuStage people={people} />}
      {stage === 'LEDGER' && <LedgerStage people={people} notes={finale.notes} />}
      {stage === 'VIRTUE' && <VirtueStage people={people} />}
      {stage === 'RANKING' && <RankingStage finale={finale} byId={byId} />}
      {stage === 'RECAP' && <RecapStage recap={finale.recap} />}
      {stage === 'QUOTE' && <QuoteStage />}
    </div>
  );
}
