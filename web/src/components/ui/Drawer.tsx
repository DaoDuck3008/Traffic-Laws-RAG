"use client";

import { useLayoutEffect, useRef, type ReactNode } from "react";

/** Ngăn kéo cho màn hẹp. Dùng dialog để trình duyệt tự giữ focus bên trong và trả lại khi đóng. */
export function Drawer({
  side,
  label,
  onClose,
  children,
}: {
  side: "left" | "right";
  label: string;
  onClose: () => void;
  children: ReactNode;
}) {
  const dialog = useRef<HTMLDialogElement>(null);

  // Phải đóng trước khi bị gỡ khỏi trang thì trình duyệt mới trả focus về nút đã mở.
  useLayoutEffect(() => {
    const element = dialog.current;
    element?.showModal();
    return () => element?.close();
  }, []);

  return (
    <dialog
      ref={dialog}
      aria-label={label}
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
      className={`h-dvh max-h-none bg-surface text-foreground shadow-xl backdrop:bg-slate-900/45 ${
        side === "left"
          ? "mr-auto ml-0 w-72 max-w-[85vw]"
          : "mr-0 ml-auto w-full max-w-md"
      }`}
    >
      {children}
    </dialog>
  );
}
