"use client";

import { PanelLeftOpen, SquarePen } from "lucide-react";
import { useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { Drawer } from "@/components/ui/Drawer";
import { iconButton } from "@/components/ui/styles";
import { errorMessage } from "@/lib/api/http";
import { askLaw, sourcesOf } from "@/lib/api/law";
import {
  addEntry,
  conversations,
  titleOf,
  updateEntry,
} from "@/lib/conversation";
import { useMedia } from "@/lib/media";
import { Composer } from "./Composer";
import { EmptyState } from "./EmptyState";
import { EntryView } from "./EntryView";
import { Sidebar } from "./Sidebar";
import { SourcePanel } from "./SourcePanel";

export function ChatScreen({ username }: { username: string }) {
  const all = conversations.use();
  // Hội thoại đang mở nằm trên địa chỉ, để tải lại trang và nút quay lại vẫn đúng chỗ.
  const activeId = useSearchParams().get("c");
  const [pendingId, setPendingId] = useState<string>();
  const [source, setSource] = useState<{ entryId: string; citation: string }>();
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const roomForSidebar = useMedia("(min-width: 768px)");
  const roomForSources = useMedia("(min-width: 1280px)");
  const last = useRef<HTMLLIElement>(null);
  const sourceTrigger = useRef<HTMLElement | null>(null);

  const active = all?.find(({ id }) => id === activeId);
  const lastEntryId = active?.entries.at(-1)?.id;

  useEffect(() => {
    last.current?.scrollIntoView({ block: "start" });
  }, [lastEntryId]);

  if (all === undefined) return null;

  const busy = Boolean(pendingId);
  const sourceEntry = active?.entries.find(({ id }) => id === source?.entryId);

  function select(id?: string) {
    setDrawerOpen(false);
    setSource(undefined);
    window.history.pushState(null, "", id ? `/?c=${id}` : "/");
  }

  async function send(entryId: string, question: string) {
    setPendingId(entryId);
    try {
      updateEntry(entryId, { answer: await askLaw(question) });
    } catch (error) {
      updateEntry(entryId, { error: errorMessage(error) });
    } finally {
      setPendingId(undefined);
    }
  }

  function ask(question: string) {
    const { conversationId, entryId } = addEntry(question, active?.id);
    if (conversationId !== active?.id) select(conversationId);
    void send(entryId, question);
  }

  function retry(entryId: string, question: string) {
    updateEntry(entryId, { error: undefined });
    void send(entryId, question);
  }

  function openSource(entryId: string, citation: string) {
    sourceTrigger.current = document.activeElement as HTMLElement | null;
    setSource({ entryId, citation });
  }

  function closeSource() {
    setSource(undefined);
    sourceTrigger.current?.focus({ preventScroll: true });
  }

  const sidebar = (
    <Sidebar
      username={username}
      conversations={all}
      activeId={active?.id}
      busy={busy}
      onSelect={select}
      onClose={() =>
        roomForSidebar ? setSidebarOpen(false) : setDrawerOpen(false)
      }
    />
  );
  const sources = source && sourceEntry?.answer && (
    <SourcePanel
      sources={sourcesOf(sourceEntry.answer)}
      selected={source.citation}
      onClose={closeSource}
    />
  );
  const composer = <Composer busy={busy} onSubmit={ask} />;
  const sidebarShown = roomForSidebar && sidebarOpen;

  return (
    <div className="flex h-dvh bg-surface">
      {sidebarShown && (
        <aside className="w-64 shrink-0 border-r border-line">{sidebar}</aside>
      )}
      {!roomForSidebar && drawerOpen && (
        <Drawer
          side="left"
          label="Danh sách hội thoại"
          onClose={() => setDrawerOpen(false)}
        >
          {sidebar}
        </Drawer>
      )}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex min-h-14 items-center gap-1 px-2">
          {!sidebarShown && (
            <button
              type="button"
              className={iconButton}
              aria-label="Mở danh sách hội thoại"
              title="Mở danh sách hội thoại"
              onClick={() =>
                roomForSidebar ? setSidebarOpen(true) : setDrawerOpen(true)
              }
            >
              <PanelLeftOpen size={18} aria-hidden="true" />
            </button>
          )}
          <h1 className="min-w-0 flex-1 truncate px-2 text-sm font-medium">
            {active ? (
              titleOf(active)
            ) : (
              <span className="sr-only">Tra mức phạt giao thông</span>
            )}
          </h1>
          {!sidebarShown && active && (
            <button
              type="button"
              className={iconButton}
              aria-label="Hội thoại mới"
              title="Hội thoại mới"
              onClick={() => select()}
            >
              <SquarePen size={18} aria-hidden="true" />
            </button>
          )}
        </header>

        {active ? (
          <>
            <main className="@container-size min-h-0 flex-1 overflow-y-auto">
              <ol className="mx-auto max-w-3xl px-4">
                {active.entries.map((entry, index) => {
                  const isLast = index === active.entries.length - 1;
                  return (
                    <li
                      key={entry.id}
                      ref={isLast ? last : undefined}
                      // Chừa chỗ để câu vừa hỏi cuộn được lên đầu màn hình.
                      className={`py-5 ${isLast ? "min-h-[100cqh]" : ""}`}
                    >
                      <EntryView
                        entry={entry}
                        pending={entry.id === pendingId}
                        busy={busy}
                        openCitation={
                          entry.id === source?.entryId
                            ? source.citation
                            : undefined
                        }
                        onOpenSource={(citation) =>
                          openSource(entry.id, citation)
                        }
                        onRetry={() => retry(entry.id, entry.question)}
                      />
                    </li>
                  );
                })}
              </ol>
            </main>
            <footer className="mx-auto w-full max-w-3xl px-4 pb-2">
              {composer}
              <p className="mt-1.5 text-center text-xs text-muted">
                Mỗi câu được trả lời riêng, hãy hỏi đủ ý. Thông tin để tham
                khảo, không thay cho tư vấn pháp lý.
              </p>
            </footer>
          </>
        ) : (
          <main className="min-h-0 flex-1 overflow-y-auto">
            <EmptyState composer={composer} busy={busy} onAsk={ask} />
          </main>
        )}
      </div>

      {sources &&
        (roomForSources ? (
          <aside
            aria-label="Nguyên văn điều luật"
            className="w-[26rem] shrink-0 border-l border-line"
            onKeyDown={(event) => event.key === "Escape" && closeSource()}
          >
            {sources}
          </aside>
        ) : (
          <Drawer
            side="right"
            label="Nguyên văn điều luật"
            onClose={closeSource}
          >
            {sources}
          </Drawer>
        ))}
    </div>
  );
}
