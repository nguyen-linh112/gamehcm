import { useCallback, useEffect } from 'react';
import { App } from 'antd';
import useCountdown from '../../../hooks/useCountdown.js';
import useAntiLeave from '../../../hooks/useAntiLeave.js';
import useOnChange from '../../../hooks/useOnChange.js';
import { playSound } from '../../../sound/sound.js';
import SoundButton from '../../SoundButton.jsx';
import Rules from './Rules.jsx';
import ChapterIntro from './ChapterIntro.jsx';
import QuestionScreen from './QuestionScreen.jsx';
import Review from './Review.jsx';
import LeaveGate from './LeaveGate.jsx';
import MyResult from './MyResult.jsx';
import {
  AccuseScreen,
  LuckScreen,
  PledgeScreen,
  ReliefScreen,
  RepentScreen,
  SituationScreen,
} from './actions/ChoiceScreens.jsx';
import { FundScreen, LoanScreen, ShopScreen, StealScreen } from './actions/MoneyScreens.jsx';

const ACTION_SCREENS = {
  PLEDGE: PledgeScreen,
  SITUATION: SituationScreen,
  LUCK: LuckScreen,
  FUND: FundScreen,
  SHOP: ShopScreen,
  RELIEF: ReliefScreen,
  ACCUSE: AccuseScreen,
  STEAL: StealScreen,
  REPENT: RepentScreen,
  LOAN: LoanScreen,
};

/** Chọn màn theo bước hiện tại của người chơi. */
export default function PlayScreen({ me, status, send }) {
  const { play } = me;
  const { message } = App.useApp();
  const ms = useCountdown(play, me.receivedAt);
  const next = () => send('/next', { stepIndex: play.stepIndex });
  const answer = (seq, key) => send('/answer', { seq, key });
  const hint = (seq) => send('/hint', { seq });
  const act = useCallback(
    (payload) => send('/act', { stepIndex: play.stepIndex, step: play.step, ...payload }),
    [send, play.stepIndex, play.step],
  );

  const mustStay = play.away.enabled && !play.ejected && play.step !== 'FINISHED';
  const { needFullscreen, enter } = useAntiLeave({
    active: mustStay && status === 'PLAYING',
    violating: play.away.violating,
    send,
  });

  // Thông báo riêng: bị cướp, được cứu trợ...
  const noticeSeq = play.notice?.seq;
  useEffect(() => {
    // Ván đã kết thúc thì không bật lại thông báo cũ khi mở lại trang
    if (!noticeSeq || status === 'ENDED') return;
    message.info(play.notice.text, 5);
    navigator.vibrate?.(200);
    playSound('alert');
  }, [noticeSeq]); // eslint-disable-line react-hooks/exhaustive-deps

  // Tiếng đúng / sai sau mỗi câu
  useOnChange(play.lastResult?.seq ?? 0, () => playSound(play.lastResult?.correct ? 'correct' : 'wrong'));

  // Tới lượt cướp / chia sẻ: rung nhẹ để người chơi nhìn máy
  const stealTurn = status === 'PLAYING' && play.step === 'STEAL';
  useEffect(() => {
    if (!stealTurn) return;
    navigator.vibrate?.([100, 80, 100]);
    playSound('alert');
  }, [stealTurn]);

  const turn = `${play.stepIndex}-${play.step}`;
  const ActionScreen = ACTION_SCREENS[play.step];

  let body;
  if (status === 'ENDED' && me.result) {
    body = <MyResult result={me.result} />;
  } else if (status === 'ENDED') {
    body = (
      <section className="stamp center">
        <h2>Trò chơi đã kết thúc</h2>
        <p>{play.step === 'FINISHED' ? 'Bạn đã đi hết 5 chặng.' : `Bạn dừng ở chặng ${Math.max(play.chapter, 1)}.`}</p>
        <p>Nhìn lên màn chiếu để xem lật kết quả. Kết quả của riêng bạn sẽ hiện ở đây sau đó.</p>
      </section>
    );
  } else if (play.ejected) {
    body = (
      <section className="stamp center">
        <h2>Lượt chơi của bạn đã kết thúc</h2>
        <p>Bạn đã rời màn chơi quá lâu. Hãy chờ người dẫn bấm Kết thúc.</p>
      </section>
    );
  } else if (play.step === 'RULES') {
    body = <Rules onNext={next} />;
  } else if (play.step === 'CHAPTER_INTRO') {
    body = <ChapterIntro play={play} ms={ms} onNext={next} />;
  } else if (play.step === 'QUESTIONS') {
    body = <QuestionScreen play={play} ms={ms} onAnswer={answer} onHint={hint} />;
  } else if (play.step === 'REVIEW') {
    body = <Review play={play} ms={ms} onNext={next} />;
  } else if (ActionScreen && play.action) {
    body = <ActionScreen key={turn} data={play.action} ms={ms} turn={turn} submit={act} />;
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
          {play.pledge && <small>Đã cam kết: {play.pledge.toLowerCase()}</small>}
        </span>
        <span className="player-chapter">{play.chapter > 0 && `Chặng ${play.chapter}`}</span>
        {/* đã có kết quả cuối thì bỏ số Xu công khai, tránh nhầm với điểm cuối */}
        {!me.result && (
          <span className="xu" key={play.xu}>
            {play.xu} Xu
          </span>
        )}
        <SoundButton />
      </header>
      {body}
      {status === 'PLAYING' && mustStay && (
        <LeaveGate
          away={play.away}
          serverNow={play.serverNow}
          receivedAt={me.receivedAt}
          needFullscreen={needFullscreen}
          onEnter={enter}
        />
      )}
      {status === 'PAUSED' && (
        <div className="paused" role="alertdialog" aria-label="Tạm dừng">
          <h2>Tạm dừng</h2>
          <p>Chờ người dẫn bấm Tiếp tục.</p>
        </div>
      )}
    </>
  );
}
