"use client";

import { CircleAlert, CircleCheck, CircleX } from "lucide-react";
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { danger, primary, secondary } from "./styles";

const variants = {
  success: { Icon: CircleCheck, color: "bg-success-soft text-success" },
  alert: { Icon: CircleAlert, color: "bg-warning-soft text-warning" },
  error: { Icon: CircleX, color: "bg-danger-soft text-danger" },
};

type ConfirmOptions = {
  status: keyof typeof variants;
  title: string;
  message: string;
  confirmLabel: string;
  cancelLabel?: string;
};
type Request = ConfirmOptions & { resolve: (accepted: boolean) => void };

const ConfirmContext = createContext<
  ((options: ConfirmOptions) => Promise<boolean>) | null
>(null);

/** Thay cho confirm() của trình duyệt: `if (await confirm({...})) ...` */
export function useConfirm() {
  const confirm = useContext(ConfirmContext);
  if (!confirm) throw new Error("Thiếu ConfirmProvider.");
  return confirm;
}

export function ConfirmProvider({ children }: { children: ReactNode }) {
  const current = useRef<Request | null>(null);
  const [request, setRequest] = useState<Request | null>(null);

  const confirm = useCallback((options: ConfirmOptions) => {
    // Đang có một câu hỏi mở thì coi như từ chối, tránh hai hộp thoại chồng nhau.
    if (current.current) return Promise.resolve(false);
    return new Promise<boolean>((resolve) => {
      current.current = { ...options, resolve };
      setRequest(current.current);
    });
  }, []);

  function settle(accepted: boolean) {
    current.current?.resolve(accepted);
    current.current = null;
    setRequest(null);
  }

  return (
    <ConfirmContext value={confirm}>
      {children}
      {request && <ConfirmDialog {...request} onSettle={settle} />}
    </ConfirmContext>
  );
}

function ConfirmDialog({
  status,
  title,
  message,
  confirmLabel,
  cancelLabel = "Hủy",
  onSettle,
}: ConfirmOptions & { onSettle: (accepted: boolean) => void }) {
  const dialog = useRef<HTMLDialogElement>(null);
  const { Icon, color } = variants[status];

  useEffect(() => {
    const element = dialog.current;
    element?.showModal();
    return () => element?.close();
  }, []);

  return (
    <dialog
      ref={dialog}
      aria-labelledby="confirm-title"
      aria-describedby="confirm-message"
      onCancel={(event) => {
        event.preventDefault();
        onSettle(false);
      }}
      onClick={(event) => {
        if (event.target === event.currentTarget) onSettle(false);
      }}
      className="m-auto w-[calc(100%-2rem)] max-w-sm rounded-panel border border-line bg-surface text-foreground shadow-xl backdrop:bg-slate-900/45"
    >
      <div className="grid justify-items-center gap-3 p-6 text-center">
        <span
          className={`grid size-14 place-items-center rounded-full ${color}`}
        >
          <Icon size={30} aria-hidden="true" />
        </span>
        <h2 id="confirm-title" className="text-lg font-semibold">
          {title}
        </h2>
        <p id="confirm-message" className="text-sm text-muted">
          {message}
        </p>
        <div className="mt-2 flex flex-wrap justify-center gap-2">
          <button
            type="button"
            autoFocus
            className={secondary}
            onClick={() => onSettle(false)}
          >
            {cancelLabel}
          </button>
          <button
            type="button"
            className={status === "error" ? danger : primary}
            onClick={() => onSettle(true)}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </dialog>
  );
}
