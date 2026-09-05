import { Plus, MessageSquare, Trash2, X } from 'lucide-react';
import { useChatStore } from '../../store/chatStore';
import { Button } from '../../app/components/ui/button';
import { cn } from '../../app/components/ui/utils';

export function ConversationList({ onSelect, onClose }: { onSelect?: () => void; onClose?: () => void }) {
  const conversations = useChatStore((s) => s.conversations);
  const activeId = useChatStore((s) => s.activeId);
  const newConversation = useChatStore((s) => s.newConversation);
  const selectConversation = useChatStore((s) => s.selectConversation);
  const deleteConversation = useChatStore((s) => s.deleteConversation);

  return (
    <div className="flex h-full w-72 flex-col border-r border-border bg-card/40 lg:bg-transparent">
      <div className="flex items-center gap-2 p-3">
        <Button className="flex-1 justify-start" onClick={() => { newConversation(); onSelect?.(); }}>
          <Plus className="size-4" /> New conversation
        </Button>
        {onClose && (
          <Button variant="ghost" size="icon" onClick={onClose} className="lg:hidden" aria-label="Close">
            <X className="size-5" />
          </Button>
        )}
      </div>

      <div className="flex-1 space-y-1 overflow-y-auto px-2 pb-3">
        {conversations.length === 0 ? (
          <p className="px-3 py-8 text-center text-sm text-muted-foreground">No conversations yet.</p>
        ) : (
          conversations.map((c) => (
            <button
              key={c.id}
              onClick={() => { selectConversation(c.id); onSelect?.(); }}
              className={cn(
                'group flex w-full items-center gap-2.5 rounded-lg px-3 py-2.5 text-left text-sm transition-colors',
                c.id === activeId ? 'bg-secondary text-foreground' : 'text-muted-foreground hover:bg-muted/60 hover:text-foreground',
              )}
            >
              <MessageSquare className={cn('size-4 shrink-0', c.id === activeId && 'text-brand-sky')} />
              <span className="min-w-0 flex-1 truncate">{c.title}</span>
              <span
                role="button"
                tabIndex={0}
                onClick={(e) => { e.stopPropagation(); deleteConversation(c.id); }}
                onKeyDown={(e) => { if (e.key === 'Enter') { e.stopPropagation(); deleteConversation(c.id); } }}
                className="shrink-0 rounded p-1 text-muted-foreground opacity-0 transition-opacity hover:text-destructive group-hover:opacity-100"
                aria-label="Delete conversation"
              >
                <Trash2 className="size-3.5" />
              </span>
            </button>
          ))
        )}
      </div>

      <div className="border-t border-border p-3">
        <p className="text-[11px] leading-relaxed text-muted-foreground">
          Conversations are session-scoped and used to keep context for the assistant.
        </p>
      </div>
    </div>
  );
}
