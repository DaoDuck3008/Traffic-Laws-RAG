import { api } from "./client";

export type Vehicle = "O_TO" | "XE_MAY";

export type Penalty = {
  fineMin: number | null;
  fineMax: number | null;
  pointsDeducted: number | null;
  suspendMinMonths: number | null;
  suspendMaxMonths: number | null;
  extraPenalty: string | null;
};

export type Citation = {
  citation: string;
  context: string;
  content: string;
  amendedBy: string | null;
  penalty: Penalty | null;
};

export type AnswerSection = {
  vehicle: Vehicle | null;
  text: string;
  citations: Citation[];
};

export type LawAnswer = {
  status: "ANSWERED" | "NOT_FOUND" | "UNVERIFIED";
  understood: string | null;
  answer: string;
  sections: AnswerSection[];
};

export async function askLaw(question: string) {
  const { data } = await api.post<LawAnswer>("/law/ask", { question });
  return data;
}

/** Các điều luật câu trả lời đã dẫn, mỗi căn cứ một lần. */
export function sourcesOf(answer: LawAnswer) {
  const all = answer.sections.flatMap(({ citations }) => citations);
  return [...new Map(all.map((source) => [source.citation, source])).values()];
}
