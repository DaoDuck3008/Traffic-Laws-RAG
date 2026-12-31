import type { NextConfig } from "next";

const backendOrigin = process.env.BACKEND_ORIGIN ?? "http://127.0.0.1:8080";

const config: NextConfig = {
  // Trình duyệt chỉ gọi cùng địa chỉ với trang, nên backend không cần mở CORS.
  async rewrites() {
    return [
      { source: "/api/:path*", destination: `${backendOrigin}/api/:path*` },
    ];
  },
  // Câu hỏi đầu tiên phải chờ Ollama nạp model, lâu hơn mức chờ mặc định 30 giây.
  experimental: { proxyTimeout: 120_000 },
};

export default config;
