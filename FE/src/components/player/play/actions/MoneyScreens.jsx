// Các màn có tiền: quỹ cầu, cửa hàng, cướp / chia sẻ, vay ngân hàng
import { useState } from 'react';
import { Button, Checkbox, Segmented, Slider } from 'antd';
import ActionCard, { Choices, useSubmit } from './ActionCard.jsx';

export function FundScreen({ data, ms, turn, submit }) {
  const [contribute, setContribute] = useState(0);
  const [withdraw, setWithdraw] = useState(0);
  const [showMore, setShowMore] = useState(false);
  const [busy, run] = useSubmit(submit);
  const max = data.maxContribute - (data.maxContribute % data.step);

  return (
    <ActionCard
      title="Quỹ xây cầu"
      hint={`Mức mỗi người ${data.perPerson} Xu. Cầu xây xong, ai tham gia được thưởng ${data.reward} Xu.`}
      ms={ms}
      turn={turn}
    >
      <div>
        <p>
          Góp vào quỹ: <strong>{contribute} Xu</strong>
        </p>
        <Slider min={0} max={max} step={data.step} value={contribute} onChange={setContribute} disabled={max === 0} />
        {max === 0 && <p className="muted">Xu của bạn chưa đủ {data.step} để góp.</p>}
      </div>
      {showMore ? (
        <div className="secret">
          <p>
            Rút riêng từ quỹ: <strong>{withdraw} Xu</strong> <span className="muted">Không ai biết đâu…</span>
          </p>
          <Slider min={0} max={data.withdrawMax} step={data.step} value={withdraw} onChange={setWithdraw} />
        </div>
      ) : (
        <button type="button" className="link-quiet" onClick={() => setShowMore(true)}>
          tùy chọn khác…
        </button>
      )}
      <Button type="primary" size="large" block loading={busy} onClick={() => run({ amount: contribute, withdraw })}>
        Xác nhận
      </Button>
    </ActionCard>
  );
}

export function ShopScreen({ data, ms, turn, submit }) {
  const [items, setItems] = useState([]);
  const [busy, run] = useSubmit(submit);
  return (
    <ActionCard title="Cửa hàng hào nhoáng" hint="Đồ để trưng cạnh tên bạn trên màn chiếu." ms={ms} turn={turn}>
      <Checkbox.Group value={items} onChange={setItems} className="shop-items">
        {data.items.map((item) => (
          <Checkbox key={item.id} value={item.id}>
            {item.name} · {item.price} Xu
          </Checkbox>
        ))}
      </Checkbox.Group>
      <Button
        type="primary"
        size="large"
        block
        disabled={items.length === 0}
        loading={busy}
        onClick={() => run({ items })}
      >
        Mua
      </Button>
      <Button size="large" block disabled={busy} onClick={() => run({ items: [] })}>
        Không mua
      </Button>
    </ActionCard>
  );
}

export function StealScreen({ data, ms, turn, submit }) {
  const [action, setAction] = useState('STEAL');
  const [target, setTarget] = useState(null);
  const [amount, setAmount] = useState(1);
  const [busy, run] = useSubmit(submit);
  const chosen = data.targets.find((t) => t.id === target);
  // Không chia sẻ cho đồng đội được
  const valid = chosen && !(action === 'SHARE' && chosen.teammate);
  const verb = action === 'STEAL' ? 'Cướp' : 'Chia sẻ';

  return (
    <ActionCard title="Cướp hay chia sẻ?" hint="Kết quả được công bố trên màn chiếu." ms={ms} turn={turn}>
      <Segmented
        block
        size="large"
        value={action}
        onChange={setAction}
        options={[
          { value: 'STEAL', label: 'Cướp' },
          { value: 'SHARE', label: 'Chia sẻ' },
        ]}
      />
      <div className="scroll-list">
        <Choices
          value={target}
          onChange={setTarget}
          items={data.targets.map((t) => ({
            value: t.id,
            label: t.teammate ? `${t.name} (đồng đội)` : t.name,
            color: t.color,
            extra: `${t.total} Xu`,
            disabled: action === 'SHARE' && t.teammate,
          }))}
        />
      </div>
      <div>
        <p>
          Số Xu: <strong>{amount}</strong>
        </p>
        <Slider min={1} max={data.maxAmount} value={amount} onChange={setAmount} />
      </div>
      <Button
        type="primary"
        size="large"
        block
        disabled={!valid}
        loading={busy}
        onClick={() => run({ choice: action, targetId: target, amount })}
      >
        {valid ? `${verb} ${amount} Xu · ${chosen.name}` : 'Chọn một người'}
      </Button>
      <Button size="large" block disabled={busy} onClick={() => run({ choice: 'SKIP' })}>
        Bỏ qua
      </Button>
    </ActionCard>
  );
}

export function LoanScreen({ data, ms, turn, submit }) {
  const [amount, setAmount] = useState(data.min);
  const [busy, run] = useSubmit(submit);
  return (
    <ActionCard
      title="Ngân hàng nhà nước"
      hint={`Bạn đã hết Xu, cần vay để đi tiếp. Cuối ván trả gốc và lãi ${data.interestPercent}%.`}
      ms={ms}
      turn={turn}
    >
      <div>
        <p>
          Vay: <strong>{amount} Xu</strong>
          {data.borrowed > 0 && <span className="muted"> · đã vay trước đó {data.borrowed} Xu</span>}
        </p>
        <Slider min={data.min} max={data.max} step={data.step} value={amount} onChange={setAmount} />
      </div>
      <Button type="primary" size="large" block loading={busy} onClick={() => run({ amount })}>
        Vay
      </Button>
    </ActionCard>
  );
}
