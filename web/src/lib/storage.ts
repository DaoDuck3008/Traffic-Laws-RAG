import { useSyncExternalStore } from "react";

/**
 * Giá trị giữ trong localStorage và đồng bộ với React, kể cả giữa các tab. Trả về
 * undefined khi trang chưa chạy trên trình duyệt, để phân biệt với "chưa có dữ liệu".
 * parse đổi dữ liệu đã lưu, có thể theo mẫu cũ, sang mẫu đang dùng.
 */
export function createStorage<T>(
  key: () => string,
  fallback: T,
  parse: (data: unknown) => T,
) {
  const listeners = new Set<() => void>();
  let raw: string | null | undefined;
  let value = fallback;

  function get() {
    const next = window.localStorage.getItem(key());
    // Giữ nguyên tham chiếu khi dữ liệu không đổi, nếu không React sẽ vẽ lại mãi.
    if (next !== raw) {
      raw = next;
      try {
        value = next === null ? fallback : parse(JSON.parse(next));
      } catch {
        value = fallback;
      }
    }
    return value;
  }

  function set(next: T) {
    window.localStorage.setItem(key(), JSON.stringify(next));
    listeners.forEach((listener) => listener());
  }

  function subscribe(listener: () => void) {
    listeners.add(listener);
    window.addEventListener("storage", listener);
    return () => {
      listeners.delete(listener);
      window.removeEventListener("storage", listener);
    };
  }

  return {
    get,
    set,
    use: () =>
      useSyncExternalStore<T | undefined>(subscribe, get, () => undefined),
  };
}
