import { useEffect, useState } from 'react';
import { motion } from 'motion/react';
import { Plane, User, Copy, Check, RotateCw, Wrench, AlertTriangle } from 'lucide-react';
import type { ChatMessage as ChatMessageType } from '../../types';
import { MarkdownRenderer } from '../../app/components/common/MarkdownRenderer';
import { CitationList } from '../../app/components/common/CitationList';
import { PromptChips } from '../../app/components/common/PromptChips';
import { cn } from '../../app/components/ui/utils';

const PENDING_STATUS_LINES = [
  'Checking flights',
  'Loading seats',
  'Reviewing fares',
  'Scanning policies',
] as const;

function TypingIndicator({ statusText }: { statusText: string }) {
  return (
    <div className="py-1">
      <div className="mb-1.5 flex items-center gap-1">
        {[0, 1, 2].map((i) => (
          <span
            key={i}
            className="typing-dot size-2 rounded-full bg-brand-sky"
            style={{ animationDelay: `${i * 0.18}s` }}
          />
        ))}
      </div>
      <p className="text-xs text-muted-foreground">{statusText}...</p>
    </div>
  );
}

export function ChatMessage({
  message,
  isLast,
  onFollowUp,
  onRegenerate,
}: {
  message: ChatMessageType;
  isLast: boolean;
  onFollowUp: (prompt: string) => void;
  onRegenerate: () => void;
}) {
  const [copied, setCopied] = useState(false);
  const [pendingLineIdx, setPendingLineIdx] = useState(0);
  const isUser = message.role === 'user';
  const showThinking =
    !isUser && (message.pending || (message.streaming && !message.content.trim()));

  useEffect(() => {
    if (!showThinking) return;

    const timer = window.setInterval(() => {
      setPendingLineIdx((idx) => (idx + 1) % PENDING_STATUS_LINES.length);
    }, 1300);

    return () => window.clearInterval(timer);
  }, [showThinking]);

  useEffect(() => {
    if (!showThinking) {
      setPendingLineIdx(0);
    }
  }, [showThinking]);

  const copy = async () => {
    await navigator.clipboard.writeText(message.content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 10 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.25 }}
      className={cn('group flex gap-3', isUser ? 'flex-row-reverse' : 'flex-row')}
    >
      <div
        className={cn(
          'mt-0.5 grid size-8 shrink-0 place-items-center rounded-lg shadow-sm',
          isUser ? 'bg-brand-blue text-white' : 'bg-gradient-to-br from-brand-sky to-brand-blue text-white',
        )}
      >
        {isUser ? <User className="size-4" /> : <Plane className="size-4 -rotate-45" />}
      </div>

      <div className={cn('min-w-0 max-w-[min(46rem,85%)]', isUser && 'flex flex-col items-end')}>
        <div
          className={cn(
            'rounded-2xl px-4 py-3 shadow-sm',
            isUser
              ? 'rounded-tr-sm bg-brand-blue text-white'
              : 'rounded-tl-sm border border-border bg-card',
            message.error && 'border-destructive/40 bg-destructive/5',
          )}
        >
          {showThinking ? (
            <TypingIndicator statusText={PENDING_STATUS_LINES[pendingLineIdx]} />
          ) : isUser ? (
            <p className="whitespace-pre-wrap text-sm leading-relaxed">{message.content}</p>
          ) : (
            <>
              <MarkdownRenderer content={message.content} />
              {message.streaming && (
                <span className="ml-0.5 inline-block h-4 w-0.5 animate-pulse rounded-sm bg-brand-sky align-middle" aria-label="streaming" />
              )}
            </>
          )}

          {message.escalated && (
            <div className="mt-3 flex items-center gap-2 rounded-lg bg-warning/10 px-3 py-2 text-xs font-medium text-warning ring-1 ring-warning/20">
              <AlertTriangle className="size-3.5" /> This conversation has been escalated to a human specialist.
            </div>
          )}

          {!isUser && !message.pending && message.citations && <CitationList citations={message.citations} />}
        </div>

        {/* Tools + actions row (assistant only) */}
        {!isUser && !message.pending && (
          <div className="mt-1.5 flex flex-wrap items-center gap-2 px-1">
            {message.toolsUsed && message.toolsUsed.length > 0 && (
              <div className="flex flex-wrap items-center gap-1">
                {message.toolsUsed.map((t) => (
                  <span
                    key={t}
                    className="inline-flex items-center gap-1 rounded-md bg-secondary px-1.5 py-0.5 text-[11px] font-medium text-brand-blue"
                  >
                    <Wrench className="size-2.5" /> {t}
                  </span>
                ))}
              </div>
            )}
            <div className="ml-auto flex items-center gap-0.5">
              <button
                onClick={copy}
                className="rounded-md p-1.5 text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
                aria-label="Copy message"
              >
                {copied ? <Check className="size-3.5 text-success" /> : <Copy className="size-3.5" />}
              </button>
              {isLast && (
                <button
                  onClick={onRegenerate}
                  className="rounded-md p-1.5 text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
                  aria-label="Regenerate response"
                >
                  <RotateCw className="size-3.5" />
                </button>
              )}
            </div>
          </div>
        )}

        {/* Follow-up chips (assistant only, last message) */}
        {!isUser && !message.pending && isLast && message.followUpQuestions && message.followUpQuestions.length > 0 && (
          <div className="mt-3 px-1">
            <p className="mb-1.5 text-xs font-medium text-muted-foreground">Suggested follow-ups</p>
            <PromptChips prompts={message.followUpQuestions} onSelect={onFollowUp} />
          </div>
        )}

        <span className={cn('mt-1 px-1 text-[11px] text-muted-foreground/70', isUser && 'text-right')}>
          {new Date(message.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
        </span>
      </div>
    </motion.div>
  );
}
