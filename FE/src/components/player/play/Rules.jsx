import { Button } from 'antd';

export default function Rules({ onNext }) {
  return (
    <section className="stamp">
      <h2>Luật chơi</h2>
      <ol className="rules">
        <li>Có 5 chặng. Mỗi người tự đi theo tốc độ của mình.</li>
        <li>
          Mỗi chặng phải <strong>đúng đủ 3 câu</strong> mới được đi tiếp. Mỗi câu 15 giây.
        </li>
        <li>Trả lời sai hoặc hết giờ: chờ 6 giây rồi nhận câu khác.</li>
        <li>Trong game có quỹ chung, cửa hàng, cướp, chia sẻ, tố cáo… Bạn được tự do lựa chọn.</li>
        <li>Bảng Xu luôn hiện công khai trên màn chiếu.</li>
        <li>
          <strong>Không rời màn chơi:</strong> thoát toàn màn hình hoặc rời trang quá 3 giây bị phạt, và phải quay
          lại trong 7 giây. Cuộc gọi đến hay khóa màn hình cũng bị tính.
        </li>
        <li>
          Khi người dẫn bấm Kết thúc, ai có <strong>điểm cuối cùng</strong> cao nhất sẽ thắng.
        </li>
      </ol>
      <p className="motto">“Điểm cuối cùng không chỉ tính bằng Xu.”</p>
      <Button type="primary" size="large" onClick={onNext} block>
        Vào chơi
      </Button>
    </section>
  );
}
