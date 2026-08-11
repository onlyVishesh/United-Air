import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { ChatMessage, Conversation } from "../types";

const uid = () => Math.random().toString(36).slice(2, 10);

function newSessionId() {
  if (
    typeof crypto !== "undefined" &&
    typeof crypto.randomUUID === "function"
  ) {
    return crypto.randomUUID();
  }
  const hex = (len: number) =>
    Array.from({ length: len }, () =>
      Math.floor(Math.random() * 16).toString(16),
    ).join("");
  return `${hex(8)}-${hex(4)}-4${hex(3)}-${(8 + Math.floor(Math.random() * 4)).toString(16)}${hex(3)}-${hex(12)}`;
}

function createConversation(title = "New conversation"): Conversation {
  const now = new Date().toISOString();
  return {
    id: uid(),
    title,
    sessionId: newSessionId(),
    createdAt: now,
    updatedAt: now,
    messages: [],
  };
}

interface ChatState {
  conversations: Conversation[];
  activeId: string | null;
  draft: string;
  ensureActive: () => string;
  ensureSessionId: (conversationId: string) => string;
  newConversation: () => string;
  selectConversation: (id: string) => void;
  deleteConversation: (id: string) => void;
  clearActiveMessages: () => void;
  resetChat: () => void;
  setDraft: (v: string | ((prev: string) => string)) => void;
  addMessage: (conversationId: string, message: ChatMessage) => void;
  updateMessage: (
    conversationId: string,
    messageId: string,
    patch: Partial<ChatMessage>,
  ) => void;
  removeMessage: (conversationId: string, messageId: string) => void;
  getActive: () => Conversation | null;
}

export const useChatStore = create<ChatState>()(
  persist(
    (set, get) => ({
      conversations: [],
      activeId: null,
      draft: "",
      ensureActive: () => {
        const { activeId, conversations } = get();
        if (activeId && conversations.some((c) => c.id === activeId))
          return activeId;
        const conv = createConversation();
        set({ conversations: [conv, ...conversations], activeId: conv.id });
        return conv.id;
      },
      ensureSessionId: (conversationId) => {
        const conv = get().conversations.find((c) => c.id === conversationId);
        if (!conv) return newSessionId();
        // Preserve older/non-UUID session formats so existing sessions remain usable
        // after re-login.
        if (
          typeof conv.sessionId === "string" &&
          conv.sessionId.trim().length > 0
        ) {
          return conv.sessionId.trim();
        }
        const next = newSessionId();
        set((s) => ({
          conversations: s.conversations.map((c) =>
            c.id === conversationId ? { ...c, sessionId: next } : c,
          ),
        }));
        return next;
      },
      newConversation: () => {
        const conv = createConversation();
        set((s) => ({
          conversations: [conv, ...s.conversations],
          activeId: conv.id,
          draft: "",
        }));
        return conv.id;
      },
      selectConversation: (id) => set({ activeId: id }),
      deleteConversation: (id) =>
        set((s) => {
          const conversations = s.conversations.filter((c) => c.id !== id);
          const activeId =
            s.activeId === id ? (conversations[0]?.id ?? null) : s.activeId;
          return { conversations, activeId };
        }),
      clearActiveMessages: () =>
        set((s) => ({
          conversations: s.conversations.map((c) =>
            c.id === s.activeId
              ? {
                  ...c,
                  messages: [],
                  sessionId: newSessionId(),
                  title: "New conversation",
                }
              : c,
          ),
        })),
      resetChat: () => set({ conversations: [], activeId: null, draft: "" }),
      setDraft: (v) =>
        set((s) => ({
          draft: typeof v === "function" ? v(s.draft) : v,
        })),
      addMessage: (conversationId, message) =>
        set((s) => ({
          conversations: s.conversations.map((c) => {
            if (c.id !== conversationId) return c;
            const isFirstUser =
              message.role === "user" && c.messages.length === 0;
            return {
              ...c,
              title: isFirstUser ? message.content.slice(0, 42) : c.title,
              messages: [...c.messages, message],
              updatedAt: new Date().toISOString(),
            };
          }),
        })),
      updateMessage: (conversationId, messageId, patch) =>
        set((s) => ({
          conversations: s.conversations.map((c) =>
            c.id === conversationId
              ? {
                  ...c,
                  messages: c.messages.map((m) =>
                    m.id === messageId ? { ...m, ...patch } : m,
                  ),
                }
              : c,
          ),
        })),
      removeMessage: (conversationId, messageId) =>
        set((s) => ({
          conversations: s.conversations.map((c) =>
            c.id === conversationId
              ? { ...c, messages: c.messages.filter((m) => m.id !== messageId) }
              : c,
          ),
        })),
      getActive: () => {
        const { conversations, activeId } = get();
        return conversations.find((c) => c.id === activeId) ?? null;
      },
    }),
    {
      name: "unitedair.chat",
      partialize: (state) => ({
        conversations: state.conversations,
        activeId: state.activeId,
        draft: state.draft,
      }),
    },
  ),
);
