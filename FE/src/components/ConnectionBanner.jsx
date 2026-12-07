export default function ConnectionBanner({ connected }) {
  if (connected) return null;
  return (
    <div className="connection-banner" role="status">
      Đang kết nối lại…
    </div>
  );
}
