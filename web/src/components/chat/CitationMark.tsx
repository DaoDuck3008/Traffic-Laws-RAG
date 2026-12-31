/** Căn cứ vẽ như cột cây số: phần đỏ ghi điều, phần trắng ghi khoản và điểm. */
export function CitationMark({ citation }: { citation: string }) {
  const { article, place } = split(citation);
  return (
    <span className="inline-flex overflow-hidden rounded-md border border-stone bg-surface text-xs leading-6 font-medium whitespace-nowrap">
      <span className="bg-stone px-2 text-white">{article}</span>
      <span className="px-2 text-foreground">{place}</span>
    </span>
  );
}

/** "Điểm b khoản 9 Điều 6" thành "Điều 6" và "Điểm b khoản 9". */
function split(citation: string) {
  const at = citation.lastIndexOf("Điều ");
  return at < 0
    ? { article: "Căn cứ", place: citation }
    : { article: citation.slice(at), place: citation.slice(0, at).trim() };
}
