import { Bug, PanelLeft, Plane, Trash2, Zap, ZapOff } from "lucide-react";
import { motion } from "motion/react";
import { useCallback, useEffect, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router";
import { toast } from "sonner";
import { ConfirmModal } from "../../app/components/common/ConfirmModal";
import { PromptChips } from "../../app/components/common/PromptChips";
import { RoleBadge } from "../../app/components/common/RoleBadge";
import { Button } from "../../app/components/ui/button";
import { Sheet, SheetContent } from "../../app/components/ui/sheet";
import { api, chatStream } from "../../services/api";
import { extractErrorMessage } from "../../services/apiClient";
import { useAuthStore } from "../../store/authStore";
import { useChatStore } from "../../store/chatStore";
import { useUiStore } from "../../store/uiStore";
import type { ChatMessage as ChatMessageType } from "../../types";
import { ChatMessage } from "./ChatMessage";
import { Composer } from "./Composer";
import { ConversationList } from "./ConversationList";
import { promptsForRole } from "./prompts";

const uid = () => Math.random().toString(36).slice(2, 10);
const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

export function ChatPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user)!;
  const devMode = useUiStore((s) => s.devMode);
  const streamingMode = useUiStore((s) => s.streamingMode);
  const toggleStreamingMode = useUiStore((s) => s.toggleStreamingMode);
  const {
    ensureActive,
    ensureSessionId,
    getActive,
    addMessage,
    updateMessage,
    removeMessage,
    clearActiveMessages,
    draft,
    setDraft,
  } = useChatStore();

  const [listOpen, setListOpen] = useState(false);
  const [confirmClear, setConfirmClear] = useState(false);
  const [isStreaming, setIsStreaming] = useState(false);
  const cancelRef = useRef(false);
  const bookingPrefillKeyRef = useRef<string | null>(null);
  const scrollRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    ensureActive();
  }, [ensureActive]);

  const active = getActive();
  const messages = active?.messages ?? [];
  const presets = promptsForRole(user.role);

  const scrollToBottom = useCallback(() => {
    requestAnimationFrame(() => {
      scrollRef.current?.scrollTo({
        top: scrollRef.current.scrollHeight,
        behavior: "smooth",
      });
    });
  }, []);

  useEffect(() => {
    scrollToBottom();
  }, [messages.length, scrollToBottom]);

  // ── Regular (non-streaming) send ──────────────────────────────────────────
  const sendRegular = useCallback(
    async (
      content: string,
      convId: string,
      sessionId: string,
      pendingId: string,
    ) => {
      try {
        const res = await api.chat({ sessionId, message: content });
        if (cancelRef.current) {
          removeMessage(convId, pendingId);
          return;
        }
        updateMessage(convId, pendingId, {
          content: res.answer,
          citations: res.citations,
          followUpQuestions: res.followUpQuestions,
          toolsUsed: res.toolsUsed,
          escalated: res.escalated,
          timestamp: res.timestamp,
          pending: false,
        });
        if (res.escalated)
          toast.warning("This conversation was escalated to a specialist.");
      } catch (e) {
        updateMessage(convId, pendingId, {
          content: `⚠️ ${extractErrorMessage(e, "The assistant is unavailable right now. Please try again.")}`,
          pending: false,
          error: true,
        });
      }
    },
    [removeMessage, updateMessage],
  );

  // ── Streaming send ────────────────────────────────────────────────────────
  const sendStreamed = useCallback(
    async (
      content: string,
      convId: string,
      sessionId: string,
      pendingId: string,
    ) => {
      // Switch pending bubble out of "pending" state — show live text instead
      updateMessage(convId, pendingId, {
        content: "",
        pending: false,
        streaming: true,
      });

      try {
        const tokenQueue: string[] = [];
        let accumulated = "";
        let sourceCompleted = false;
        let completionPayload: Awaited<ReturnType<typeof api.chat>> | null =
          null;
        let streamError: string | null = null;

        const typingDelayMs = 28;
        const punctuationDelayMs = 72;

        const drainQueue = async () => {
          while (!cancelRef.current && (!sourceCompleted || tokenQueue.length)) {
            const next = tokenQueue.shift();
            if (!next) {
              await wait(typingDelayMs);
              continue;
            }

            accumulated += (accumulated ? " " : "") + next;
            updateMessage(convId, pendingId, {
              content: accumulated,
              streaming: true,
            });
            scrollToBottom();

            const delay = /[.!?]$/.test(next)
              ? punctuationDelayMs
              : typingDelayMs;
            await wait(delay);
          }
        };

        const drainPromise = drainQueue();

        for await (const event of chatStream({ sessionId, message: content })) {
          if (cancelRef.current) {
            sourceCompleted = true;
            break;
          }

          if (event.type === "token") {
            tokenQueue.push(event.data);
          } else if (event.type === "done") {
            completionPayload = event.data;
            sourceCompleted = true;
            break;
          } else if (event.type === "error") {
            streamError = event.data;
            sourceCompleted = true;
            break;
          }
        }
        sourceCompleted = true;
        await drainPromise;

        if (streamError) {
          updateMessage(convId, pendingId, {
            content: `⚠️ ${streamError}`,
            streaming: false,
            error: true,
          });
          return;
        }

        if (completionPayload) {
          // Replace with the authoritative final payload and metadata.
          updateMessage(convId, pendingId, {
            content: completionPayload.answer,
            citations: completionPayload.citations,
            followUpQuestions: completionPayload.followUpQuestions,
            toolsUsed: completionPayload.toolsUsed,
            escalated: completionPayload.escalated,
            timestamp: completionPayload.timestamp,
            streaming: false,
          });
          if (completionPayload.escalated) {
            toast.warning("This conversation was escalated to a specialist.");
          }
        }

        // If cancelled mid-stream keep whatever was accumulated
        if (cancelRef.current) {
          updateMessage(convId, pendingId, { streaming: false });
        }
      } catch (e) {
        updateMessage(convId, pendingId, {
          content: `⚠️ ${extractErrorMessage(e, "Stream interrupted. Please try again.")}`,
          streaming: false,
          error: true,
        });
      }
    },
    [scrollToBottom, updateMessage],
  );

  // ── Unified send entry-point ──────────────────────────────────────────────
  const send = useCallback(
    async (text: string) => {
      const content = text.trim();
      if (!content || isStreaming) return;
      const convId = ensureActive();
      const sessionId = ensureSessionId(convId);

      const userMsg: ChatMessageType = {
        id: uid(),
        role: "user",
        content,
        timestamp: new Date().toISOString(),
      };
      addMessage(convId, userMsg);
      setDraft("");

      const pendingId = uid();
      addMessage(convId, {
        id: pendingId,
        role: "assistant",
        content: "",
        timestamp: new Date().toISOString(),
        pending: true,
      });
      setIsStreaming(true);
      cancelRef.current = false;
      scrollToBottom();

      if (streamingMode) {
        await sendStreamed(content, convId, sessionId, pendingId);
      } else {
        await sendRegular(content, convId, sessionId, pendingId);
      }

      setIsStreaming(false);
    },
    [
      addMessage,
      ensureActive,
      ensureSessionId,
      isStreaming,
      scrollToBottom,
      sendRegular,
      sendStreamed,
      setDraft,
      streamingMode,
    ],
  );

  useEffect(() => {
    const state = location.state as { bookingPrompt?: string } | null;
    const bookingPrompt = state?.bookingPrompt?.trim();
    if (!bookingPrompt) return;

    const prefillKey = `${location.key}:${bookingPrompt}`;
    if (bookingPrefillKeyRef.current === prefillKey) return;
    bookingPrefillKeyRef.current = prefillKey;

    ensureActive();
    setDraft((prev) =>
      prev.trim().length > 0
        ? `${bookingPrompt}\n\n${prev}`
        : `${bookingPrompt} `,
    );
    navigate(location.pathname, { replace: true, state: null });
  }, [
    ensureActive,
    location.key,
    location.pathname,
    location.state,
    navigate,
    setDraft,
  ]);

  const handleRegenerate = useCallback(() => {
    const lastUser = [...messages].reverse().find((m) => m.role === "user");
    if (lastUser) send(lastUser.content);
  }, [messages, send]);

  const stop = () => {
    cancelRef.current = true;
    setIsStreaming(false);
  };

  const hasMessages = messages.length > 0;

  return (
    <div className="flex h-[calc(100vh-4rem)] lg:m-4 lg:mb-5 lg:h-[calc(100vh-6.5rem)] lg:overflow-hidden lg:rounded-2xl lg:border lg:border-border lg:bg-card/70 lg:shadow-sm">
      {/* Desktop conversation list */}
      <div className="hidden lg:block">
        <ConversationList />
      </div>

      {/* Mobile conversation list */}
      <Sheet open={listOpen} onOpenChange={setListOpen}>
        <SheetContent side="left" className="w-72 p-0">
          <ConversationList
            onSelect={() => setListOpen(false)}
            onClose={() => setListOpen(false)}
          />
        </SheetContent>
      </Sheet>

      <div className="flex min-w-0 flex-1 flex-col">
        {/* Chat header */}
        <div className="flex h-14 items-center gap-2 border-b border-border bg-background/60 px-4 backdrop-blur lg:px-6">
          <Button
            variant="ghost"
            size="icon"
            className="lg:hidden"
            onClick={() => setListOpen(true)}
            aria-label="Conversations"
          >
            <PanelLeft className="size-5" />
          </Button>
          <div className="min-w-0">
            <p className="truncate font-medium">
              {active?.title ?? "New conversation"}
            </p>
            <p className="text-[11px] text-muted-foreground">
              UnitedAir Assistant
            </p>
          </div>
          <div className="ml-auto flex items-center gap-2">
            {/* Streaming mode toggle */}
            <button
              type="button"
              onClick={toggleStreamingMode}
              title={
                streamingMode
                  ? "Streaming mode ON — click to switch to standard"
                  : "Standard mode — click to enable streaming"
              }
              className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[11px] font-medium transition-colors ${
                streamingMode
                  ? "border-brand-sky/40 bg-brand-sky/10 text-brand-sky hover:bg-brand-sky/20"
                  : "border-border bg-muted/50 text-muted-foreground hover:text-foreground"
              }`}
            >
              {streamingMode ? (
                <Zap className="size-3 fill-current" />
              ) : (
                <ZapOff className="size-3" />
              )}
              <span className="hidden sm:inline">
                {streamingMode ? "Stream" : "Standard"}
              </span>
            </button>
            <RoleBadge role={user.role} className="hidden sm:inline-flex" />
            <Button
              variant="ghost"
              size="sm"
              onClick={() => setConfirmClear(true)}
              disabled={!hasMessages}
              className="text-muted-foreground"
            >
              <Trash2 className="size-4" />{" "}
              <span className="hidden sm:inline">Clear</span>
            </Button>
          </div>
        </div>

        {/* Messages */}
        <div ref={scrollRef} className="flex-1 overflow-y-auto">
          {!hasMessages ? (
            <div className="mx-auto flex h-full max-w-2xl flex-col items-center justify-center px-4 py-10 text-center">
              <div className="mb-3 inline-flex items-center rounded-full border border-brand-sky/20 bg-brand-sky/8 px-2.5 py-1 text-[11px] font-medium uppercase tracking-wide text-brand-blue">
                Passenger + Staff Copilot
              </div>
              <motion.div
                initial={{ opacity: 0, scale: 0.9 }}
                animate={{ opacity: 1, scale: 1 }}
                className="mb-5 grid size-16 place-items-center rounded-2xl bg-gradient-to-br from-brand-sky to-brand-blue text-white shadow-lg"
              >
                <Plane className="size-8 -rotate-45" />
              </motion.div>
              <h2 className="font-display text-xl font-bold">
                How can I help you today?
              </h2>
              <p className="mt-1.5 text-sm text-muted-foreground">
                Ask anything about your travel — I have access to bookings,
                policies and live flight data.
              </p>
              {streamingMode && (
                <p className="mt-2 flex items-center justify-center gap-1 text-xs text-brand-sky">
                  <Zap className="size-3 fill-current" /> Streaming mode active
                  — responses appear word by word
                </p>
              )}
              <div className="mt-8 grid w-full gap-2.5 sm:grid-cols-2">
                {presets.map((p) => {
                  const Icon = p.icon;
                  return (
                    <button
                      key={p.title}
                      onClick={() => send(p.prompt)}
                      className="group flex items-start gap-3 rounded-xl border border-border bg-card p-3.5 text-left shadow-sm transition-all hover:-translate-y-0.5 hover:border-brand-sky/40 hover:shadow-[0_6px_18px_-8px_rgba(47,111,237,0.35)]"
                    >
                      <span className="grid size-9 shrink-0 place-items-center rounded-lg bg-brand-sky/12 text-brand-sky transition-colors group-hover:bg-brand-sky group-hover:text-white">
                        <Icon className="size-[18px]" />
                      </span>
                      <span className="min-w-0">
                        <span className="block text-sm font-medium">
                          {p.title}
                        </span>
                        <span className="line-clamp-2 text-xs text-muted-foreground">
                          {p.prompt}
                        </span>
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          ) : (
            <div className="mx-auto max-w-3xl space-y-6 px-4 py-6 lg:px-6">
              {messages.map((m, i) => (
                <ChatMessage
                  key={m.id}
                  message={m}
                  isLast={i === messages.length - 1 && m.role === "assistant"}
                  onFollowUp={send}
                  onRegenerate={handleRegenerate}
                />
              ))}

              {devMode && active && (
                <div className="rounded-lg border border-dashed border-border bg-muted/40 p-3 font-mono text-[11px] text-muted-foreground">
                  <p className="mb-1 flex items-center gap-1 font-sans font-medium text-foreground">
                    <Bug className="size-3.5" /> Dev debug
                  </p>
                  sessionId: {active.sessionId}
                  <br />
                  messages: {messages.length} · role: {user.role} · mode:{" "}
                  {streamingMode ? "stream (SSE)" : "standard (REST)"}
                </div>
              )}
            </div>
          )}
        </div>

        {/* Quick prompts above composer when conversation active */}
        {hasMessages && !isStreaming && (
          <div className="mx-auto w-full max-w-3xl px-4 lg:px-6">
            <PromptChips
              prompts={presets.slice(0, 3).map((p) => p.title)}
              onSelect={(title) => {
                const preset = presets.find((p) => p.title === title);
                if (preset) send(preset.prompt);
              }}
              className="pb-1"
            />
          </div>
        )}

        <Composer
          value={draft}
          onChange={setDraft}
          onSend={() => send(draft)}
          onStop={stop}
          isStreaming={isStreaming}
        />
      </div>

      <ConfirmModal
        open={confirmClear}
        onOpenChange={setConfirmClear}
        title="Clear this conversation?"
        description="All messages in the current conversation will be removed and a new session will start. This cannot be undone."
        confirmLabel="Clear conversation"
        destructive
        onConfirm={() => {
          clearActiveMessages();
          setConfirmClear(false);
          toast.success("Conversation cleared");
        }}
      />
    </div>
  );
}
