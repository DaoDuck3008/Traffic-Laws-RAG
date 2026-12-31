import type { ReactNode } from "react";

const suggestions = [
  "Vượt đèn đỏ phạt bao nhiêu?",
  "Uống rượu bia rồi lái xe máy bị gì?",
  "Ô tô chạy quá tốc độ 30 km/h",
  "Không thắt dây an toàn có bị trừ điểm không?",
];

/** Màn đầu: ô nhập nằm giữa trang, có câu hỏi rồi mới xuống đáy. */
export function EmptyState({
  composer,
  busy,
  onAsk,
}: {
  composer: ReactNode;
  busy: boolean;
  onAsk: (question: string) => void;
}) {
  return (
    <div className="mx-auto flex min-h-full max-w-3xl flex-col justify-center px-4 pt-6 pb-[12vh]">
      <h2 className="text-center text-3xl font-semibold tracking-tight text-balance">
        Lỗi này phạt bao nhiêu?
      </h2>
      <p className="mx-auto mt-2 mb-7 max-w-lg text-center text-muted">
        Mức phạt cho xe máy và ô tô theo Nghị định 168/2024 và 238/2026, kèm
        nguyên văn điều luật để bạn tự đối chiếu.
      </p>
      {composer}
      <ul className="mt-4 flex flex-wrap justify-center gap-2">
        {suggestions.map((question) => (
          <li key={question}>
            <button
              type="button"
              className="min-h-10 rounded-control border border-line px-3 py-1.5 text-left text-sm text-muted hover:bg-canvas hover:text-foreground disabled:cursor-not-allowed disabled:opacity-50"
              disabled={busy}
              onClick={() => onAsk(question)}
            >
              {question}
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}
