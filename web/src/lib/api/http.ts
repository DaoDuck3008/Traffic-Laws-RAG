import axios from "axios";

/**
 * axios trần, không gắn token và không tự refresh. Chỉ dùng cho API đăng nhập: gắn access
 * token hết hạn vào đây thì backend trả 401 trước cả khi xét refresh token.
 */
export const http = axios.create({ baseURL: "/api/v1", timeout: 120_000 });

const messages: Record<string, string> = {
  LOGIN_FAILED: "Sai tên đăng nhập hoặc mật khẩu.",
  LOGIN_LOCKED: "Đăng nhập sai quá nhiều lần. Thử lại sau 5 phút.",
  QUESTION_LIMIT_REACHED: "Hôm nay đã hết lượt hỏi. Mời bạn quay lại ngày mai.",
  ANSWER_MODEL_UNAVAILABLE:
    "Hệ thống trả lời đang bận. Đợi một lát rồi hỏi lại.",
  ANSWER_MODEL_NOT_CONFIGURED: "Hệ thống chưa được cấu hình để trả lời.",
};

export function isUnauthorized(error: unknown) {
  return axios.isAxiosError(error) && error.response?.status === 401;
}

/** Câu báo lỗi cho người dùng, không lộ chi tiết kỹ thuật. */
export function errorMessage(error: unknown) {
  if (!axios.isAxiosError<{ code?: string }>(error))
    return "Có lỗi xảy ra. Thử lại giúp mình nhé.";
  const { response } = error;
  if (!response)
    return error.code === "ECONNABORTED"
      ? "Chờ quá lâu mà chưa có trả lời. Thử hỏi lại."
      : "Không kết nối được. Kiểm tra mạng rồi thử lại.";
  const known = messages[response.data?.code ?? ""];
  if (known) return known;
  return response.status === 401
    ? "Phiên đã hết hạn. Đăng nhập lại để tiếp tục."
    : "Máy chủ đang gặp sự cố. Thử lại sau ít phút.";
}
