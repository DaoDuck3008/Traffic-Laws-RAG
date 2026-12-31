import { useSyncExternalStore } from "react";

export type Session =
  /** Vừa mở trang, đang thử lấy phiên cũ bằng refresh token. */
  | { status: "loading" }
  /** Không liên lạc được máy chủ nên chưa biết còn phiên hay không. */
  | { status: "offline" }
  | { status: "guest" }
  | { status: "user"; username: string; accessToken: string };

const loading: Session = { status: "loading" };
const listeners = new Set<() => void>();
// Access token chỉ nằm trong bộ nhớ: tải lại trang là mất và được xin lại qua refresh.
let current: Session = loading;

export const session = {
  get: () => current,
  set(next: Session) {
    current = next;
    listeners.forEach((listener) => listener());
  },
};

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useSession() {
  return useSyncExternalStore(subscribe, session.get, () => loading);
}
