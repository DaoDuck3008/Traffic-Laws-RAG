import { LogOut, PanelLeftClose, SquarePen, Trash2 } from "lucide-react";
import { toast } from "react-toastify";
import { useConfirm } from "@/components/ui/ConfirmDialog";
import { iconButton } from "@/components/ui/styles";
import { logout } from "@/lib/api/auth";
import { errorMessage } from "@/lib/api/http";
import {
  removeConversation,
  titleOf,
  type Conversation,
} from "@/lib/conversation";

export function Sidebar({
  username,
  conversations,
  activeId,
  busy,
  onSelect,
  onClose,
}: {
  username: string;
  conversations: Conversation[];
  activeId?: string;
  busy: boolean;
  /** Không có id nghĩa là mở hội thoại mới. */
  onSelect: (id?: string) => void;
  onClose: () => void;
}) {
  const confirm = useConfirm();

  async function remove(conversation: Conversation) {
    const accepted = await confirm({
      status: "error",
      title: "Xóa hội thoại?",
      message: `“${titleOf(conversation)}” sẽ mất khỏi máy này, không lấy lại được.`,
      confirmLabel: "Xóa hội thoại",
      cancelLabel: "Giữ lại",
    });
    if (!accepted) return;
    removeConversation(conversation.id);
    if (conversation.id === activeId) onSelect();
    toast.success("Đã xóa hội thoại.");
  }

  async function leave() {
    const accepted = await confirm({
      status: "alert",
      title: "Đăng xuất?",
      message: "Hội thoại trên máy này vẫn được giữ cho lần đăng nhập sau.",
      confirmLabel: "Đăng xuất",
      cancelLabel: "Ở lại",
    });
    if (!accepted) return;
    try {
      await logout();
    } catch (error) {
      toast.error(errorMessage(error));
    }
  }

  return (
    <div className="flex h-full flex-col bg-canvas">
      <div className="flex items-center justify-between py-2 pr-2 pl-4">
        <p className="font-semibold">Tra mức phạt</p>
        <button
          type="button"
          className={`${iconButton} hover:bg-line`}
          aria-label="Đóng danh sách hội thoại"
          title="Đóng danh sách hội thoại"
          onClick={onClose}
        >
          <PanelLeftClose size={18} aria-hidden="true" />
        </button>
      </div>
      <div className="px-2">
        <button
          type="button"
          className="flex min-h-10 w-full items-center gap-2.5 rounded-control px-2 text-left text-sm font-medium hover:bg-line"
          onClick={() => onSelect()}
        >
          <SquarePen size={18} aria-hidden="true" className="text-primary" />
          Hội thoại mới
        </button>
      </div>
      <nav
        aria-label="Hội thoại đã có"
        className="min-h-0 flex-1 overflow-y-auto px-2 py-4"
      >
        {conversations.length > 0 && (
          <h2 className="px-2 pb-1 text-xs font-medium text-muted">Gần đây</h2>
        )}
        <ul>
          {conversations.map((conversation) => {
            const active = conversation.id === activeId;
            const title = titleOf(conversation);
            return (
              <li
                key={conversation.id}
                className={`group flex items-center rounded-control ${active ? "bg-line" : "hover:bg-line/60"}`}
              >
                <button
                  type="button"
                  className={`min-h-10 min-w-0 flex-1 truncate px-2 text-left text-sm ${active ? "font-medium" : ""}`}
                  aria-current={active ? "page" : undefined}
                  title={title}
                  onClick={() => onSelect(conversation.id)}
                >
                  {title}
                </button>
                {/* Màn cảm ứng không có hover nên nút xóa luôn hiện. */}
                <button
                  type="button"
                  className="inline-flex size-10 shrink-0 items-center justify-center rounded-control text-muted group-focus-within:opacity-100 group-hover:opacity-100 hover:text-danger pointer-fine:opacity-0"
                  aria-label={`Xóa hội thoại ${title}`}
                  title="Xóa hội thoại"
                  onClick={() => void remove(conversation)}
                >
                  <Trash2 size={16} aria-hidden="true" />
                </button>
              </li>
            );
          })}
        </ul>
      </nav>
      <div className="flex items-center gap-2 border-t border-line py-2 pr-2 pl-4">
        <p className="min-w-0 flex-1 truncate text-sm font-medium">
          {username}
        </p>
        <button
          type="button"
          className={`${iconButton} hover:bg-line`}
          aria-label="Đăng xuất"
          title="Đăng xuất"
          disabled={busy}
          onClick={() => void leave()}
        >
          <LogOut size={18} aria-hidden="true" />
        </button>
      </div>
    </div>
  );
}
