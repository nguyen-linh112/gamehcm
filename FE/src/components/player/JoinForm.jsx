import { useState } from 'react';
import { App, Button, Form, Input, Segmented } from 'antd';
import { errorMessage, joinRoom } from '../../api/http.js';

const MODES = [
  { label: 'Một mình', value: 'SOLO' },
  { label: 'Tạo đội', value: 'CREATE_TEAM' },
  { label: 'Vào đội', value: 'JOIN_TEAM' },
];

export default function JoinForm({ code, invitedPin, onJoined }) {
  const { message } = App.useApp();
  const [mode, setMode] = useState(invitedPin ? 'JOIN_TEAM' : 'SOLO');
  const [busy, setBusy] = useState(false);

  const submit = async (values) => {
    setBusy(true);
    try {
      const result = await joinRoom(code, { ...values, mode });
      onJoined(result.token);
    } catch (error) {
      message.error(errorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="stamp">
      <h2>Phòng {code}</h2>
      <Form layout="vertical" size="large" onFinish={submit} initialValues={{ pin: invitedPin }}>
        <Form.Item
          label="Tên của bạn"
          name="name"
          rules={[{ required: true, min: 2, max: 20, whitespace: true, message: 'Tên từ 2 đến 20 ký tự.' }]}
        >
          <Input maxLength={20} autoComplete="nickname" />
        </Form.Item>
        <Form.Item label="Cách chơi">
          <Segmented block options={MODES} value={mode} onChange={setMode} />
        </Form.Item>
        {mode === 'CREATE_TEAM' && (
          <Form.Item
            label="Tên đội"
            name="teamName"
            rules={[{ required: true, min: 2, max: 20, whitespace: true, message: 'Tên đội từ 2 đến 20 ký tự.' }]}
          >
            <Input maxLength={20} />
          </Form.Item>
        )}
        {mode === 'JOIN_TEAM' && (
          <Form.Item
            label="Mã PIN đội (4 số)"
            name="pin"
            rules={[{ required: true, pattern: /^\d{4}$/, message: 'PIN gồm 4 chữ số.' }]}
          >
            <Input maxLength={4} inputMode="numeric" className="code-input" />
          </Form.Item>
        )}
        <Button type="primary" htmlType="submit" loading={busy} block>
          Vào phòng
        </Button>
      </Form>
    </section>
  );
}
