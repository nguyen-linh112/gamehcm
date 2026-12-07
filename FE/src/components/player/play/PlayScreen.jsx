import useCountdown from '../../../hooks/useCountdown.js';
import Rules from './Rules.jsx';
import ChapterIntro from './ChapterIntro.jsx';
import QuestionScreen from './QuestionScreen.jsx';
import Review from './Review.jsx';

/** Chọn màn theo bước hiện tại của người chơi. */
export default function PlayScreen({ me, status, send }) {
  const { play } = me;
  const ms = useCountdown(play, me.receivedAt);
  const next = () => send('/next', { stepIndex: play.stepIndex });
  const answer = (seq, key) => send('/answer', { seq, key });

  let body;
  if (status === 'ENDED') {
    body = (
      <section className="stamp center">
        <h2>Trò chơi đã kết thúc</h2>
        <p>{play.step === 'FINISHED' ? 'Bạn đã đi hết 5 chặng.' : `Bạn dừng ở chặng ${Math.max(play.chapter, 1)}.`}</p>
        <p>Xem bảng xếp hạng trên màn chiếu.</p>
      </section>
    );
  } else if (play.step === 'RULES') {
    body = <Rules onNext={next} />;
  } else if (play.step === 'CHAPTER_INTRO') {
    body = <ChapterIntro play={play} ms={ms} onNext={next} />;
  } else if (play.step === 'QUESTIONS') {
    body = <QuestionScreen play={play} ms={ms} onAnswer={answer} />;
  } else if (play.step === 'REVIEW') {
    body = <Review play={play} ms={ms} onNext={next} />;
  } else {
    body = (
      <section className="stamp center">
        <h2>Bạn đã đi hết 5 chặng!</h2>
        <p>Ngồi chờ các bạn khác, người dẫn sẽ bấm Kết thúc.</p>
      </section>
    );
  }

  return (
    <>
      <header className="player-bar">
        <span className="dot" style={{ background: me.color }} />
        <span className="player-name">
          {me.name}
          {me.teamName && <small>Đội {me.teamName}</small>}
        </span>
        <span className="player-chapter">{play.chapter > 0 && `Chặng ${play.chapter}`}</span>
        <span className="xu" key={play.xu}>
          {play.xu} Xu
        </span>
      </header>
      {body}
      {status === 'PAUSED' && (
        <div className="paused" role="alertdialog" aria-label="Tạm dừng">
          <h2>Tạm dừng</h2>
          <p>Chờ người dẫn bấm Tiếp tục.</p>
        </div>
      )}
    </>
  );
}
