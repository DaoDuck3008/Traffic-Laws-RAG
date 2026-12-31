"use client";

import { LoaderCircle, RotateCcw } from "lucide-react";
import { useEffect } from "react";
import { ChatScreen } from "@/components/chat/ChatScreen";
import { secondary } from "@/components/ui/styles";
import { restoreSession } from "@/lib/api/auth";
import { useSession } from "@/lib/session";
import { LoginForm } from "./LoginForm";

export function AuthGate() {
  const session = useSession();

  useEffect(() => {
    void restoreSession();
  }, []);

  switch (session.status) {
    case "user":
      // key: đổi tài khoản thì dựng lại màn chat, không giữ trạng thái của người trước.
      return <ChatScreen key={session.username} username={session.username} />;
    case "guest":
      return <LoginForm />;
    case "offline":
      return (
        <main className="grid min-h-dvh place-content-center justify-items-center gap-4 p-4 text-center">
          <p>Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại.</p>
          <button
            type="button"
            className={secondary}
            onClick={() => void restoreSession()}
          >
            <RotateCcw size={16} aria-hidden="true" />
            Thử lại
          </button>
        </main>
      );
    case "loading":
      return (
        <main className="grid min-h-dvh place-content-center" role="status">
          <span className="sr-only">Đang mở trang…</span>
          <LoaderCircle
            size={28}
            className="animate-spin text-primary motion-reduce:animate-none"
            aria-hidden="true"
          />
        </main>
      );
  }
}
