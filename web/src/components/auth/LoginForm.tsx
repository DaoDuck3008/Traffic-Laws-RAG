"use client";

import { Eye, EyeOff, LoaderCircle } from "lucide-react";
import { useState, type FormEvent } from "react";
import { field, iconButton, panel, primary } from "@/components/ui/styles";
import { login } from "@/lib/api/auth";
import { errorMessage } from "@/lib/api/http";

export function LoginForm() {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [visible, setVisible] = useState(false);
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(undefined);
    try {
      await login(username, password);
    } catch (failure) {
      setError(errorMessage(failure));
      setBusy(false);
    }
  }

  return (
    <main className="grid min-h-dvh place-items-center p-4">
      <form
        onSubmit={(event) => void submit(event)}
        className={`${panel} grid w-full max-w-sm gap-4 p-6`}
      >
        <div>
          <h1 className="text-xl font-semibold">Tra mức phạt giao thông</h1>
          <p className="mt-1 text-sm text-muted">
            Trang đang chạy thử. Đăng nhập bằng tài khoản bạn được cấp.
          </p>
        </div>
        <div className="grid gap-1.5">
          <label htmlFor="username" className="text-sm font-medium">
            Tên đăng nhập
          </label>
          <input
            id="username"
            name="username"
            className={`${field} min-h-11`}
            value={username}
            onChange={(event) => setUsername(event.target.value)}
            autoComplete="username"
            autoCapitalize="none"
            spellCheck={false}
            maxLength={50}
            required
            autoFocus
          />
        </div>
        <div className="grid gap-1.5">
          <label htmlFor="password" className="text-sm font-medium">
            Mật khẩu
          </label>
          <div className="relative">
            <input
              id="password"
              name="password"
              type={visible ? "text" : "password"}
              className={`${field} min-h-11 pr-12`}
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              autoComplete="current-password"
              maxLength={100}
              required
            />
            <button
              type="button"
              className={`${iconButton} absolute top-0.5 right-0.5`}
              aria-label={visible ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
              title={visible ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
              onClick={() => setVisible((shown) => !shown)}
            >
              {visible ? (
                <EyeOff size={18} aria-hidden="true" />
              ) : (
                <Eye size={18} aria-hidden="true" />
              )}
            </button>
          </div>
        </div>
        {error && (
          <p role="alert" className="text-sm text-danger">
            {error}
          </p>
        )}
        <button className={primary} disabled={busy || !username || !password}>
          {busy && (
            <LoaderCircle
              size={16}
              className="animate-spin motion-reduce:animate-none"
              aria-hidden="true"
            />
          )}
          Đăng nhập
        </button>
        <p className="text-xs text-muted">
          Câu hỏi của bạn được lưu lại để cải thiện hệ thống. Đừng nhập họ tên,
          biển số hay số giấy tờ.
        </p>
      </form>
    </main>
  );
}
