import { session } from "../session";
import { http, isUnauthorized } from "./http";

type AuthResponse = {
  username: string;
  accessToken: string;
  expiresInSeconds: number;
};

// Các tab báo cho nhau khi đăng xuất, vì mỗi tab giữ access token riêng.
const channel =
  typeof BroadcastChannel === "undefined"
    ? null
    : new BroadcastChannel("tlrag.auth");
channel?.addEventListener("message", () => session.set({ status: "guest" }));

let refreshing: Promise<string> | null = null;

function accept({ username, accessToken }: AuthResponse) {
  session.set({ status: "user", username, accessToken });
  return accessToken;
}

export async function login(username: string, password: string) {
  const { data } = await http.post<AuthResponse>("/auth/login", {
    username,
    password,
  });
  accept(data);
}

/**
 * Xin access token mới. Refresh token chỉ dùng được một lần, nên mọi nơi gọi cùng lúc phải
 * chờ chung một request; gửi hai request thì request sau bị coi là dùng token đã hủy.
 */
export function refreshSession() {
  refreshing ??= acrossTabs(async () =>
    accept((await http.post<AuthResponse>("/auth/refresh")).data),
  )
    .catch((error: unknown) => {
      // Chỉ coi là hết phiên khi máy chủ nói vậy. Mất mạng thì phiên vẫn còn.
      if (isUnauthorized(error)) session.set({ status: "guest" });
      throw error;
    })
    .finally(() => {
      refreshing = null;
    });
  return refreshing;
}

/** Hai tab dùng chung cookie: tab sau chờ tab trước đổi xong rồi mới gửi cookie mới. */
async function acrossTabs(work: () => Promise<string>) {
  // Trang không chạy qua HTTPS hoặc localhost thì trình duyệt không có navigator.locks.
  if (!navigator.locks) return work();
  return await navigator.locks.request("tlrag.refresh", work);
}

/** Mở trang: còn refresh token thì vào thẳng, không thì về màn đăng nhập. */
export async function restoreSession() {
  session.set({ status: "loading" });
  try {
    await refreshSession();
  } catch (error) {
    if (!isUnauthorized(error)) session.set({ status: "offline" });
  }
}

export async function logout() {
  // Lỗi thì để nơi gọi báo: xóa ở trình duyệt mà phiên trên máy chủ còn thì chưa phải đăng xuất.
  await http.post("/auth/logout");
  session.set({ status: "guest" });
  channel?.postMessage("logout");
}
