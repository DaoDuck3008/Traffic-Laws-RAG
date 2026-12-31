import { CircleAlert, LoaderCircle, RotateCcw } from "lucide-react";
import { secondary } from "@/components/ui/styles";
import type { Entry } from "@/lib/conversation";
import { AnswerView } from "./AnswerView";

export function EntryView({
  entry,
  pending,
  busy,
  openCitation,
  onOpenSource,
  onRetry,
}: {
  entry: Entry;
  pending: boolean;
  busy: boolean;
  openCitation?: string;
  onOpenSource: (citation: string) => void;
  onRetry: () => void;
}) {
  // Tải lại trang giữa chừng thì câu hỏi còn mà không có trả lời lẫn lỗi.
  const error =
    entry.error ??
    (!entry.answer && !pending
      ? "Câu hỏi bị gián đoạn trước khi có trả lời."
      : undefined);

  return (
    <article className="grid gap-6">
      <h2 className="ml-auto max-w-[85%] rounded-panel bg-primary-soft px-4 py-2.5 whitespace-pre-wrap [overflow-wrap:anywhere]">
        {entry.question}
      </h2>
      <div aria-live="polite">
        {pending && (
          <p className="flex items-center gap-2 text-muted">
            <LoaderCircle
              size={18}
              className="animate-spin text-primary motion-reduce:animate-none"
              aria-hidden="true"
            />
            Đang tra luật, thường mất vài giây…
          </p>
        )}
        {!pending && entry.answer && (
          <AnswerView
            answer={entry.answer}
            openCitation={openCitation}
            onOpenSource={onOpenSource}
          />
        )}
        {error && !pending && (
          <div className="flex flex-wrap items-center gap-3 text-danger">
            <p className="flex items-center gap-2">
              <CircleAlert size={18} aria-hidden="true" className="shrink-0" />
              {error}
            </p>
            <button
              type="button"
              className={secondary}
              disabled={busy}
              onClick={onRetry}
            >
              <RotateCcw size={16} aria-hidden="true" />
              Hỏi lại
            </button>
          </div>
        )}
      </div>
    </article>
  );
}
