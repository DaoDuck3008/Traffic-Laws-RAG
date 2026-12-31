import { BookOpenText, Copy } from "lucide-react";
import { toast } from "react-toastify";
import { sourcesOf, type AnswerSection, type LawAnswer } from "@/lib/api/law";
import { describePenalty } from "@/lib/penalty";
import { CitationMark } from "./CitationMark";
import { vehicleInfo } from "./vehicles";

const action =
  "inline-flex min-h-9 items-center gap-1.5 rounded-control px-2.5 text-sm text-muted hover:bg-canvas hover:text-foreground";

export function AnswerView({
  answer,
  openCitation,
  onOpenSource,
}: {
  answer: LawAnswer;
  /** Căn cứ đang mở ở khung nguyên văn, nếu nó thuộc câu trả lời này. */
  openCitation?: string;
  onOpenSource: (citation: string) => void;
}) {
  const sources = sourcesOf(answer);

  async function copy() {
    try {
      await navigator.clipboard.writeText(answer.answer);
      toast.success("Đã sao chép câu trả lời kèm căn cứ.");
    } catch {
      toast.error("Trình duyệt không cho sao chép.");
    }
  }

  return (
    <div className="grid gap-5">
      {answer.understood && (
        <p className="text-sm text-muted">
          Tôi hiểu câu hỏi là: {answer.understood}
        </p>
      )}
      {answer.status === "ANSWERED" ? (
        <>
          {byVehicle(answer.sections).map((sections) => (
            <VehicleAnswer
              key={sections[0].vehicle ?? "khac"}
              sections={sections}
              openCitation={openCitation}
              onOpenSource={onOpenSource}
            />
          ))}
          <div className="-ml-2.5 flex flex-wrap">
            <button
              type="button"
              className={action}
              onClick={() => void copy()}
            >
              <Copy size={16} aria-hidden="true" />
              Sao chép
            </button>
            {sources.length > 0 && (
              <button
                type="button"
                className={action}
                onClick={() => onOpenSource(sources[0].citation)}
              >
                <BookOpenText size={16} aria-hidden="true" />
                Đọc nguyên văn ({sources.length})
              </button>
            )}
          </div>
        </>
      ) : (
        <div>
          <p>{answer.answer}</p>
          <p className="mt-1 text-sm text-muted">
            {answer.status === "NOT_FOUND"
              ? "Hiện mới có mức phạt cho người lái xe máy và ô tô. Nếu đúng phần này, thử nói rõ hành vi hơn."
              : "Thử hỏi cụ thể hơn, mỗi lần một lỗi và nêu rõ loại xe."}
          </p>
        </div>
      )}
    </div>
  );
}

function VehicleAnswer({
  sections,
  openCitation,
  onOpenSource,
}: {
  sections: AnswerSection[];
  openCitation?: string;
  onOpenSource: (citation: string) => void;
}) {
  const { label, Icon } = vehicleInfo(sections[0].vehicle);
  return (
    <section className="grid gap-3">
      <h3 className="flex items-center gap-2 font-semibold">
        <Icon size={20} aria-hidden="true" className="text-primary" />
        {label}
      </h3>
      <ul className="grid gap-5">
        {sections.map((section, index) => (
          <li key={index} className="grid gap-1.5">
            {section.citations.map(({ citation, penalty }) => {
              if (!penalty) return null;
              const { fine, extras } = describePenalty(penalty);
              return (
                <div key={citation}>
                  {fine && (
                    <p className="text-lg font-semibold tabular-nums">{fine}</p>
                  )}
                  {extras.length > 0 && (
                    <p className="text-sm font-medium text-danger">
                      {extras.join(", ")}
                    </p>
                  )}
                </div>
              );
            })}
            <p>{section.text}.</p>
            <div className="flex flex-wrap gap-2">
              {section.citations.map(({ citation }) => (
                <button
                  key={citation}
                  type="button"
                  className={`inline-flex rounded-md py-1 hover:opacity-80 ${
                    citation === openCitation
                      ? "outline-2 outline-offset-0 outline-primary"
                      : ""
                  }`}
                  aria-label={`Đọc nguyên văn ${citation}`}
                  aria-pressed={citation === openCitation}
                  title="Đọc nguyên văn"
                  onClick={() => onOpenSource(citation)}
                >
                  <CitationMark citation={citation} />
                </button>
              ))}
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}

/** Gom các mức phạt của cùng một loại xe, giữ thứ tự xuất hiện. */
function byVehicle(sections: AnswerSection[]) {
  return [...Map.groupBy(sections, ({ vehicle }) => vehicle).values()];
}
