import { useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { ConfirmModal } from "@/shared/ui/ConfirmModal";
import { authApi } from "./authApi";
import { loadAuthSession } from "./authStorage";

type AuthMode = "login" | "register" | "reset";

export function AuthPage() {
  const navigate = useNavigate();
  const [mode, setMode] = useState<AuthMode>("login");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [loginIdentifier, setLoginIdentifier] = useState("");
  const [loginPassword, setLoginPassword] = useState("");

  const [regDisplayName, setRegDisplayName] = useState("");
  const [regUsername, setRegUsername] = useState("");
  const [regEmail, setRegEmail] = useState("");
  const [regPassword, setRegPassword] = useState("");

  const [resetEmail, setResetEmail] = useState("");
  const [confirmLoginOpen, setConfirmLoginOpen] = useState(false);
  const [confirmLogoutOpen, setConfirmLogoutOpen] = useState(false);
  const currentSession = loadAuthSession();

  const switchMode = (next: AuthMode) => {
    setMode(next);
    setError(null);
    setNotice(null);
  };

  const handleLoginSubmit = (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    setConfirmLoginOpen(true);
  };

  const executeLogin = async () => {
    setLoading(true);
    setError(null);
    try {
      await authApi.login({
        identifier: loginIdentifier.trim(),
        password: loginPassword,
      });
      setConfirmLoginOpen(false);
      navigate("/dashboard", {
        state: { authMessage: "Đăng nhập thành công!" },
      });
    } catch (err) {
      setConfirmLoginOpen(false);
      setError(err instanceof Error ? err.message : "Đăng nhập thất bại.");
    } finally {
      setLoading(false);
    }
  };

  const handleRegister = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    setLoading(true);
    try {
      await authApi.register({
        email: regEmail.trim(),
        password: regPassword,
        username: regUsername.trim() || undefined,
        displayName: regDisplayName.trim() || undefined,
      });
      navigate("/dashboard", {
        state: { authMessage: "Đăng ký tài khoản thành công!" },
      });
    } catch (err) {
      setError(err instanceof Error ? err.message : "Đăng ký thất bại.");
    } finally {
      setLoading(false);
    }
  };

  const handleReset = (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(
      resetEmail.trim()
        ? "Chức năng gửi liên kết khôi phục mật khẩu (FR-AUTH-004) sẽ được hoàn thiện ở task T06."
        : "Vui lòng nhập email đã xác minh."
    );
  };

  const executeLogout = async () => {
    setLoading(true);
    try {
      await authApi.logout();
      setNotice("Đã đăng xuất khỏi phiên làm việc hiện tại.");
    } finally {
      setLoading(false);
      setConfirmLogoutOpen(false);
    }
  };

  return (
    <div className="min-h-screen flex flex-col justify-between p-gutter-md sm:p-gutter-lg bg-light-surface">
      <header className="max-w-md w-full mx-auto flex items-center justify-between py-2">
        <a href="#landing" className="flex items-center gap-gutter-sm">
          <img
            src="/stitch-assets/logo.jpeg"
            alt="SkillBridge Logo"
            className="w-9 h-9 rounded-md object-cover border border-light-outline-variant shrink-0"
          />
          <span className="font-display text-headline-md text-light-on-surface">
            SkillBridge
          </span>
        </a>
        <a
          href="#landing"
          className="font-label text-label-md text-light-on-surface-variant hover:text-light-on-surface"
        >
          Về trang chủ
        </a>
      </header>

      <main className="max-w-md w-full mx-auto my-auto py-8">
        <div className="bg-light-surface-container-lowest border border-light-outline-variant rounded-md p-gutter-lg sm:p-gutter-xl flex flex-col gap-gutter-lg">
          {currentSession && (
            <div className="flex items-center justify-between gap-2 rounded-md border border-light-outline-variant bg-light-surface-container-low px-3 py-2 text-body-sm">
              <span className="text-light-on-surface truncate">
                Đang đăng nhập: <strong>{currentSession.user.displayName}</strong>
              </span>
              <button
                type="button"
                disabled={loading}
                onClick={() => setConfirmLogoutOpen(true)}
                className="font-label text-label-md text-light-primary hover:underline shrink-0"
              >
                Đăng xuất
              </button>
            </div>
          )}

          {mode !== "reset" && (
            <div
              className="grid grid-cols-2 gap-1 p-1 bg-light-surface-container-low rounded-md border border-light-surface-variant"
              role="tablist"
            >
              <button
                type="button"
                role="tab"
                aria-selected={mode === "login"}
                onClick={() => switchMode("login")}
                className={`py-2 px-3 rounded-sm font-label text-label-lg transition-colors ${
                  mode === "login"
                    ? "bg-light-surface-container-lowest text-light-on-surface border border-light-outline-variant"
                    : "text-light-on-surface-variant hover:text-light-on-surface"
                }`}
              >
                Đăng nhập
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={mode === "register"}
                onClick={() => switchMode("register")}
                className={`py-2 px-3 rounded-sm font-label text-label-lg transition-colors ${
                  mode === "register"
                    ? "bg-light-surface-container-lowest text-light-on-surface border border-light-outline-variant"
                    : "text-light-on-surface-variant hover:text-light-on-surface"
                }`}
              >
                Đăng ký
              </button>
            </div>
          )}

          {error && (
            <div
              role="alert"
              className="rounded-md border border-light-error bg-light-error-container px-3 py-2 font-body text-body-sm text-light-on-error-container"
            >
              {error}
            </div>
          )}

          {notice && (
            <div className="rounded-md border border-light-outline-variant bg-light-surface-container-low px-3 py-2 font-body text-body-sm text-light-on-surface">
              {notice}
            </div>
          )}

          {mode === "login" && (
            <form onSubmit={handleLoginSubmit} className="flex flex-col gap-gutter-md">
              <div className="flex flex-col gap-1">
                <h1 className="font-display text-headline-lg text-light-on-surface">
                  Chào mừng trở lại
                </h1>
                <p className="font-body text-body-sm text-light-on-surface-variant">
                  Đăng nhập để quản lý lịch hẹn, hội thoại và các Skill Exchange của bạn.
                </p>
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="login-identifier"
                  className="font-label text-label-md text-light-on-surface"
                >
                  Email hoặc tên đăng nhập
                </label>
                <input
                  id="login-identifier"
                  type="text"
                  required
                  value={loginIdentifier}
                  onChange={(e) => setLoginIdentifier(e.target.value)}
                  placeholder="ten.ban@email.com"
                  autoComplete="username"
                  className="w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-3 py-2.5 font-body text-body-md text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary"
                />
              </div>

              <div className="flex flex-col gap-1.5">
                <div className="flex items-center justify-between">
                  <label
                    htmlFor="login-password"
                    className="font-label text-label-md text-light-on-surface"
                  >
                    Mật khẩu
                  </label>
                  <button
                    type="button"
                    onClick={() => switchMode("reset")}
                    className="font-label text-label-md text-light-primary hover:underline"
                  >
                    Quên mật khẩu?
                  </button>
                </div>
                <input
                  id="login-password"
                  type="password"
                  required
                  value={loginPassword}
                  onChange={(e) => setLoginPassword(e.target.value)}
                  placeholder="Nhập mật khẩu"
                  autoComplete="current-password"
                  className="w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-3 py-2.5 font-body text-body-md text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary"
                />
              </div>

              <button
                type="submit"
                disabled={loading}
                className="w-full inline-flex items-center justify-center px-4 py-2.5 rounded-md bg-light-primary text-light-on-primary hover:bg-light-primary-container disabled:opacity-60 transition-colors mt-2"
              >
                <span className="font-label text-label-lg">
                  {loading ? "Đang đăng nhập..." : "Đăng nhập vào SkillBridge"}
                </span>
              </button>
            </form>
          )}

          {mode === "register" && (
            <form onSubmit={handleRegister} className="flex flex-col gap-gutter-md">
              <div className="flex flex-col gap-1">
                <h1 className="font-display text-headline-lg text-light-on-surface">
                  Tạo tài khoản mới
                </h1>
                <p className="font-body text-body-sm text-light-on-surface-variant">
                  Bắt đầu hành trình trao đổi kỹ năng song phương cùng cộng đồng.
                </p>
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="reg-display-name"
                  className="font-label text-label-md text-light-on-surface"
                >
                  Tên hiển thị
                </label>
                <input
                  id="reg-display-name"
                  type="text"
                  value={regDisplayName}
                  onChange={(e) => setRegDisplayName(e.target.value)}
                  placeholder="Nhập họ tên của bạn"
                  className="w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-3 py-2.5 font-body text-body-md text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary"
                />
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="reg-username"
                  className="font-label text-label-md text-light-on-surface"
                >
                  Tên đăng nhập (tùy chọn)
                </label>
                <input
                  id="reg-username"
                  type="text"
                  value={regUsername}
                  onChange={(e) => setRegUsername(e.target.value)}
                  placeholder="ten.dang.nhap"
                  autoComplete="username"
                  className="w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-3 py-2.5 font-body text-body-md text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary"
                />
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="reg-email"
                  className="font-label text-label-md text-light-on-surface"
                >
                  Email
                </label>
                <input
                  id="reg-email"
                  type="email"
                  required
                  value={regEmail}
                  onChange={(e) => setRegEmail(e.target.value)}
                  placeholder="ten.ban@email.com"
                  autoComplete="email"
                  className="w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-3 py-2.5 font-body text-body-md text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary"
                />
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="reg-pass"
                  className="font-label text-label-md text-light-on-surface"
                >
                  Mật khẩu
                </label>
                <input
                  id="reg-pass"
                  type="password"
                  required
                  minLength={8}
                  value={regPassword}
                  onChange={(e) => setRegPassword(e.target.value)}
                  placeholder="Tối thiểu 8 ký tự"
                  autoComplete="new-password"
                  className="w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-3 py-2.5 font-body text-body-md text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary"
                />
              </div>

              <button
                type="submit"
                disabled={loading}
                className="w-full inline-flex items-center justify-center px-4 py-2.5 rounded-md bg-light-primary text-light-on-primary hover:bg-light-primary-container disabled:opacity-60 font-label text-label-lg mt-2"
              >
                {loading ? "Đang tạo tài khoản..." : "Đăng ký tài khoản"}
              </button>
            </form>
          )}

          {mode === "reset" && (
            <form onSubmit={handleReset} className="flex flex-col gap-gutter-md">
              <div className="flex flex-col gap-1">
                <h1 className="font-display text-headline-lg text-light-on-surface">
                  Khôi phục mật khẩu
                </h1>
                <p className="font-body text-body-sm text-light-on-surface-variant">
                  Nhập email đã xác minh để nhận liên kết đặt lại mật khẩu.
                </p>
              </div>
              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="reset-email"
                  className="font-label text-label-md text-light-on-surface"
                >
                  Email đã xác minh
                </label>
                <input
                  id="reset-email"
                  type="email"
                  required
                  value={resetEmail}
                  onChange={(e) => setResetEmail(e.target.value)}
                  placeholder="ten.ban@email.com"
                  className="w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-3 py-2.5 font-body text-body-md text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary"
                />
              </div>
              <button
                type="submit"
                className="w-full inline-flex items-center justify-center px-4 py-2.5 rounded-md bg-light-primary text-light-on-primary hover:bg-light-primary-container font-label text-label-lg"
              >
                Gửi hướng dẫn đặt lại
              </button>
              <button
                type="button"
                onClick={() => switchMode("login")}
                className="font-label text-label-md text-light-primary hover:underline text-center"
              >
                Quay lại đăng nhập
              </button>
            </form>
          )}
        </div>
      </main>

      <footer className="max-w-md w-full mx-auto text-center py-2">
        <p className="font-body text-body-sm text-light-on-surface-variant">
          Phiên làm việc được bảo vệ theo tiêu chuẩn xác thực SkillBridge.
        </p>
      </footer>

      <ConfirmModal
        open={confirmLoginOpen}
        title="Xác nhận đăng nhập"
        description={`Bạn muốn đăng nhập vào SkillBridge với tài khoản "${loginIdentifier.trim()}"?`}
        confirmLabel="Đăng nhập"
        loading={loading}
        onConfirm={executeLogin}
        onCancel={() => setConfirmLoginOpen(false)}
      />

      <ConfirmModal
        open={confirmLogoutOpen}
        title="Xác nhận đăng xuất"
        description="Bạn có chắc chắn muốn đăng xuất khỏi phiên làm việc hiện tại không?"
        confirmLabel="Đăng xuất"
        danger
        loading={loading}
        onConfirm={executeLogout}
        onCancel={() => setConfirmLogoutOpen(false)}
      />
    </div>
  );
}
