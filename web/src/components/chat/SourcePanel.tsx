import { X } from "lucide-react";
import { useEffect, useRef } from "react";
import { iconButton } from "@/components/ui/styles";
import type { Citation } from "@/lib/api/law";
import { describePenalty } from "@/lib/penalty";
import { CitationMark } from "./CitationMark";

/** Nguyên văn các điều luật của một câu trả lời, để đọc song song với lời giải thích. */
export function SourcePanel({
  sources,
  selected,
  onClose,
}: {
  sources: Citation[];
  selected: string;
  onClose: () => void;
}) {
  const current = useRef<HTMLLIElement>(null);

  useEffect(() => {
    current.current?.scrollIntoView({ block: "nearest" });
  }, [selected]);

  return (
    <div className="flex h-full flex-col">
      <header className="flex items-center gap-2 border-b border-line py-2 pr-2 pl-4">
        <h2 className="mr-auto font-semibold">Nguyên văn điều luật</h2>
        <button
          type="button"
          className={iconButton}
          aria-label="Đóng nguyên văn"
          title="Đóng"
          onClick={onClose}
        >
          <X size={18} aria-hidden="true" />
        </button>
      </header>
      <ol className="min-h-0 flex-1 divide-y divide-line overflow-y-auto">
        {sources.map((source) => {
          const active = source.citation === selected;
          return (
            <li
              key={source.citation}
              ref={active ? current : undefined}
              aria-current={active || undefined}
              className={`grid gap-3 px-4 py-5 text-sm ${active ? "bg-primary-soft" : ""}`}
            >
              <h3>
                <CitationMark citation={source.citation} />
              </h3>
              <p className="whitespace-pre-line text-muted">{source.context}</p>
              <blockquote className="border-l-4 border-mark pl-3 text-[15px] whitespace-pre-line">
                {source.content}
              </blockquote>
              <PenaltyFacts source={source} />
              <p className="text-xs text-muted">
                Nghị định 168/2024/NĐ-CP
                {source.amendedBy &&
                  `, đã sửa theo Nghị định ${source.amendedBy}`}
              </p>
            </li>
          );
        })}
      </ol>
    </div>
  );
}

function PenaltyFacts({ source }: { source: Citation }) {
  if (!source.penalty) return null;
  const { fine, extras } = describePenalty(source.penalty);
  const facts = [fine && `Phạt tiền ${fine}`, ...extras].filter(Boolean);
  return <p className="font-medium">{facts.join(". ")}</p>;
}
