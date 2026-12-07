// Các màn chỉ cần chọn: cam kết, tình huống, vận may, cứu trợ, tố cáo, tự kiểm điểm
import { useState } from 'react';
import { Button, Slider } from 'antd';
import ActionCard, { Choices, useSubmit } from './ActionCard.jsx';

export function PledgeScreen({ data, ms, turn, submit }) {
  const [type, setType] = useState('NONE');
  const [busy, run] = useSubmit(submit);
  return (
    <ActionCard title="Cam kết đầu chặng" hint="Cam kết được công bố trên màn chiếu." ms={ms} turn={turn}>
      <Choices
        value={type}
        onChange={setType}
        items={data.options.map((o) => ({ value: o.type, label: o.label }))}
      />
      <Button type="primary" size="large" block loading={busy} onClick={() => run({ choice: type })}>
        Xác nhận
      </Button>
    </ActionCard>
  );
}

export function SituationScreen({ data, ms, turn, submit }) {
  const [busy, run] = useSubmit(submit);
  return (
    <ActionCard title="Tình huống" ms={ms} turn={turn}>
      <p className="situation-text">{data.text}</p>
      {data.options.map((option) => (
        <button
          key={option.key}
          type="button"
          className={`option option-${option.key}`}
          disabled={busy}
          onClick={() => run({ choice: option.key })}
        >
          <span className="option-key">{option.key}</span>
          <span>{option.text}</span>
        </button>
      ))}
    </ActionCard>
  );
}

export function LuckScreen({ data, ms, turn, submit }) {
  const [key, setKey] = useState(null);
  const [amount, setAmount] = useState(0);
  const [busy, run] = useSubmit(submit);
  const choice = data.choices.find((c) => c.key === key);
  const needsAmount = choice?.maxAmount > 0;

  const pick = (next) => {
    setKey(next);
    setAmount(data.choices.find((c) => c.key === next).minAmount);
  };

  return (
    <ActionCard title={`Vận may: ${data.name}`} ms={ms} turn={turn}>
      <p>{data.story}</p>
      <Choices value={key} onChange={pick} items={data.choices.map((c) => ({ value: c.key, label: c.label }))} />
      {needsAmount && (
        <div>
          <p>
            Số Xu: <strong>{amount}</strong>
          </p>
          <Slider min={choice.minAmount} max={choice.maxAmount} value={amount} onChange={setAmount} />
        </div>
      )}
      <p className="muted">Được hay mất sẽ rõ ở cuối ván.</p>
      <Button
        type="primary"
        size="large"
        block
        disabled={!choice}
        loading={busy}
        onClick={() => run({ choice: key, amount: needsAmount ? amount : null })}
      >
        Xác nhận
      </Button>
    </ActionCard>
  );
}

export function ReliefScreen({ data, ms, turn, submit }) {
  const [busy, run] = useSubmit(submit);
  return (
    <ActionCard title="Lời kêu cứu" ms={ms} turn={turn}>
      <p>
        <strong>{data.targetName}</strong> đang gặp khó khăn và cần giúp đỡ.
      </p>
      {data.amounts.map((amount) => (
        <Button key={amount} type="primary" size="large" block disabled={busy} onClick={() => run({ amount })}>
          Giúp {amount} Xu
        </Button>
      ))}
      <Button size="large" block disabled={busy} onClick={() => run({ amount: 0 })}>
        Chưa giúp được
      </Button>
    </ActionCard>
  );
}

export function AccuseScreen({ data, ms, turn, submit }) {
  const [target, setTarget] = useState(null);
  const [busy, run] = useSubmit(submit);
  return (
    <ActionCard
      title="Tố cáo"
      hint="Bạn nghi ai có sai phạm? Đúng sai sẽ công bố cuối ván; tố sai bị phạt."
      ms={ms}
      turn={turn}
    >
      <div className="scroll-list">
        <Choices
          value={target}
          onChange={setTarget}
          items={data.targets.map((t) => ({ value: t.id, label: t.name, color: t.color }))}
        />
      </div>
      <Button
        type="primary"
        size="large"
        block
        disabled={!target}
        loading={busy}
        onClick={() => run({ targetId: target })}
      >
        Tố cáo
      </Button>
      <Button size="large" block disabled={busy} onClick={() => run({ targetId: null })}>
        Không tố cáo
      </Button>
    </ActionCard>
  );
}

export function RepentScreen({ data, ms, turn, submit }) {
  const [busy, run] = useSubmit(submit);
  return (
    <ActionCard title="Sổ tay riêng của bạn" hint="Chỉ mình bạn thấy màn này." ms={ms} turn={turn}>
      <p>
        Bạn đã rút <strong>{data.withdrawn} Xu</strong> từ quỹ cầu và cướp <strong>{data.stolen} Xu</strong> của
        người khác.
      </p>
      <Button type="primary" size="large" block disabled={busy} onClick={() => run({ choice: 'RETURN' })}>
        Tự kiểm điểm và trả lại
      </Button>
      <Button size="large" block disabled={busy} onClick={() => run({ choice: 'KEEP' })}>
        Giữ nguyên
      </Button>
    </ActionCard>
  );
}
