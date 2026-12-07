import { Button } from 'antd';

export default function ChapterIntro({ play, ms, onNext }) {
  return (
    <section className="stamp center">
      <p className="chapter-number">
        Chặng {play.chapter}/{play.chapterCount}
      </p>
      <h2 className="chapter-title">{play.chapterTitle}</h2>
      <p className="motto">“{play.chapterIntro}”</p>
      <Button type="primary" size="large" onClick={onNext} block>
        Bắt đầu chặng{ms != null && ` (${Math.ceil(ms / 1000)})`}
      </Button>
    </section>
  );
}
