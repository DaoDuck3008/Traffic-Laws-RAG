import type { Metadata } from "next";
import type { ReactNode } from "react";
import { Be_Vietnam_Pro } from "next/font/google";
import { ToastProvider } from "@/components/providers/ToastProvider";
import { ConfirmProvider } from "@/components/ui/ConfirmDialog";
import "./globals.css";

const beVietnam = Be_Vietnam_Pro({
  subsets: ["vietnamese", "latin"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-be-vietnam",
});

export const metadata: Metadata = {
  title: "Tra mức phạt giao thông",
  description:
    "Hỏi mức phạt vi phạm giao thông của xe máy và ô tô, có trích dẫn điều luật.",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    // Tiện ích trình duyệt có thể sửa thuộc tính của html trước khi hydrate.
    <html lang="vi" className={beVietnam.variable} suppressHydrationWarning>
      <body>
        <ConfirmProvider>{children}</ConfirmProvider>
        <ToastProvider />
      </body>
    </html>
  );
}
