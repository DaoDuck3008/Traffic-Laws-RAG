import axios, { type InternalAxiosRequestConfig } from "axios";
import { session } from "../session";
import { refreshSession } from "./auth";
import { isUnauthorized } from "./http";

type Request = InternalAxiosRequestConfig & {
  retried?: boolean;
  sentToken?: string;
};

/** Gọi API cần đăng nhập. Access token hết hạn thì tự refresh rồi gửi lại một lần. */
export const api = axios.create({ baseURL: "/api/v1", timeout: 120_000 });

api.interceptors.request.use((config: Request) => {
  const current = session.get();
  if (current.status === "user") {
    config.sentToken = current.accessToken;
    config.headers.set("Authorization", `Bearer ${current.accessToken}`);
  }
  return config;
});

api.interceptors.response.use(undefined, async (error: unknown) => {
  if (!isUnauthorized(error) || !axios.isAxiosError(error)) throw error;
  const request = error.config as Request | undefined;
  // Đã gửi lại mà vẫn 401 thì dừng, nếu không sẽ lặp mãi.
  if (!request || request.retried) throw error;
  request.retried = true;

  const current = session.get();
  // Request khác vừa refresh xong trong lúc request này đang chạy: dùng luôn token mới.
  const alreadyRenewed =
    current.status === "user" && current.accessToken !== request.sentToken;
  if (!alreadyRenewed) await refreshSession();
  return api(request);
});
