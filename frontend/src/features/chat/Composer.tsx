import { Paperclip, SendHorizonal, Sparkles, Square } from "lucide-react";
import { useEffect, useRef } from "react";
import { Button } from "../../app/components/ui/button";
import { cn } from "../../app/components/ui/utils";

export function Composer({
  value,
  onChange,
  onSend,
  onStop,
  isStreaming,
  disabled,
}: {
  value: string;
  onChange: (v: string) => void;
  onSend: () => void;
  onStop: () => void;
  isStreaming: boolean;
  disabled?: boolean;
}) {
  const ref = useRef<HTMLTextAreaElement>(null);
  const safeValue = typeof value === "string" ? value : String(value ?? "");

  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    el.style.height = "auto";
    el.style.height = `${Math.min(el.scrollHeight, 180)}px`;
  }, [safeValue]);

  const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      if (!isStreaming && safeValue.trim()) onSend();
    }
  };

  return (
    <div className="border-t border-border bg-background/80 px-4 py-3 backdrop-blur lg:px-6">
      <div className="mx-auto max-w-3xl">
        <div
          className={cn(
            "panel-glow flex items-end gap-2 rounded-2xl border border-border bg-card p-2 transition-shadow focus-within:border-brand-sky/50 focus-within:shadow-md",
          )}
        >
          <Button
            variant="ghost"
            size="icon"
            className="shrink-0 text-muted-foreground"
            aria-label="Attach"
            disabled
          >
            <Paperclip className="size-5" />
          </Button>
          <textarea
            ref={ref}
            value={safeValue}
            onChange={(e) => onChange(e.target.value)}
            onKeyDown={handleKeyDown}
            rows={1}
            disabled={disabled}
            placeholder="Ask about flights, baggage, check-in, refunds…"
            aria-label="Message"
            className="max-h-44 flex-1 resize-none bg-transparent px-1 py-2 text-sm outline-none placeholder:text-muted-foreground"
          />
          {isStreaming ? (
            <Button
              variant="outline"
              size="icon"
              onClick={onStop}
              className="shrink-0"
              aria-label="Stop generating"
            >
              <Square className="size-4 fill-current" />
            </Button>
          ) : (
            <Button
              size="icon"
              onClick={onSend}
              disabled={!safeValue.trim() || disabled}
              className="shrink-0"
              aria-label="Send"
            >
              <SendHorizonal className="size-5" />
            </Button>
          )}
        </div>
        <p className="mt-2 flex items-center justify-center gap-1.5 text-center text-[11px] text-muted-foreground">
          <Sparkles className="size-3" /> UnitedAir assistant can make mistakes.
          Verify important travel details.
        </p>
      </div>
    </div>
  );
}
