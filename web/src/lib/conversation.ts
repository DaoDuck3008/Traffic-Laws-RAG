import type { LawAnswer } from "./api/law";
import { session } from "./session";
import { createStorage } from "./storage";

export type Entry = {
  id: string;
  question: string;
  answer?: LawAnswer;
  error?: string;
};

export type Conversation = { id: string; entries: Entry[] };

// localStorage chỉ chứa khoảng 5 MB, mà mỗi trả lời kèm cả nguyên văn điều luật.
const maxEntries = 200;
const empty: Conversation[] = [];

/**
 * Mới dùng gần nhất đứng đầu. Giữ riêng theo tài khoản, để hai người dùng chung máy không
 * thấy câu hỏi của nhau.
 */
export const conversations = createStorage<Conversation[]>(
  () => {
    const current = session.get();
    return `tlrag.conversation.${current.status === "user" ? current.username : "guest"}`;
  },
  empty,
  (data) => {
    if (!Array.isArray(data) || data.length === 0) return empty;
    // Bản trước chỉ có một hội thoại, lưu thẳng danh sách câu hỏi.
    return "question" in data[0]
      ? [{ id: data[0].id, entries: data as Entry[] }]
      : (data as Conversation[]);
  },
);

export function titleOf(conversation: Conversation) {
  return conversation.entries[0].question;
}

/** Thêm câu hỏi vào hội thoại, hoặc mở hội thoại mới nếu không tìm thấy hội thoại đó. */
export function addEntry(question: string, conversationId?: string) {
  const entry: Entry = { id: crypto.randomUUID(), question };
  const all = conversations.get();
  const current = all.find(({ id }) => id === conversationId);
  const updated: Conversation = {
    id: current?.id ?? crypto.randomUUID(),
    entries: [...(current?.entries ?? []), entry].slice(-maxEntries),
  };
  conversations.set(
    dropOldest([updated, ...all.filter((item) => item !== current)]),
  );
  return { conversationId: updated.id, entryId: entry.id };
}

export function updateEntry(id: string, change: Partial<Entry>) {
  conversations.set(
    conversations.get().map((conversation) =>
      conversation.entries.some((entry) => entry.id === id)
        ? {
            ...conversation,
            entries: conversation.entries.map((entry) =>
              entry.id === id ? { ...entry, ...change } : entry,
            ),
          }
        : conversation,
    ),
  );
}

export function removeConversation(id: string) {
  conversations.set(conversations.get().filter((item) => item.id !== id));
}

function dropOldest(all: Conversation[]) {
  let total = 0;
  return all.filter(({ entries }) => (total += entries.length) <= maxEntries);
}
