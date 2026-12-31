import { ArrowUp } from "lucide-react";
import {
  useEffect,
  useRef,
  useState,
  type FormEvent,
  type KeyboardEvent,
} from "react";

const maxLength = 500;

export function Composer({
  busy,
  onSubmit,
}: {
  busy: boolean;
  onSubmit: (question: string) => void;
}) {
  const [text, setText] = useState("");
  const input = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    // Trên điện thoại, tự focus sẽ bật bàn phím che mất nội dung.
    if (window.matchMedia("(pointer: fine)").matches) input.current?.focus();
  }, []);

  const question = text.trim();
  const ready = !busy && question.length > 0;

  function submit(event?: FormEvent) {
    event?.preventDefault();
    if (!ready) return;
    onSubmit(question);
    setText("");
  }

  function onKeyDown(event: KeyboardEvent) {
    // Bộ gõ tiếng Việt cũng dùng Enter để chốt chữ, khi đó chưa được gửi.
    if (
      event.key !== "Enter" ||
      event.shiftKey ||
      event.nativeEvent.isComposing
    )
      return;
    event.preventDefault();
    submit();
  }

  return (
    <form
      onSubmit={submit}
      className="flex items-end gap-2 rounded-composer border border-control bg-surface p-2 focus-within:border-primary focus-within:ring-1 focus-within:ring-primary"
    >
      <textarea
        ref={input}
        aria-label="Câu hỏi về mức phạt"
        placeholder="Ví dụ: xe máy chở 3 bị phạt thế nào?"
        className="field-sizing-content max-h-40 min-h-10 flex-1 resize-none bg-transparent px-2.5 py-2 leading-6 outline-none placeholder:text-muted"
        rows={1}
        maxLength={maxLength}
        value={text}
        onChange={(event) => setText(event.target.value)}
        onKeyDown={onKeyDown}
      />
      <button
        className="inline-flex size-10 shrink-0 items-center justify-center rounded-full bg-primary text-white hover:bg-primary-hover disabled:cursor-not-allowed disabled:bg-control"
        aria-label="Gửi câu hỏi"
        title="Gửi câu hỏi"
        disabled={!ready}
      >
        <ArrowUp size={20} aria-hidden="true" />
      </button>
    </form>
  );
}
