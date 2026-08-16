import { ArrowUpRight } from 'lucide-react';
import { cn } from '../ui/utils';

export function PromptChips({
  prompts,
  onSelect,
  className,
}: {
  prompts: string[];
  onSelect: (prompt: string) => void;
  className?: string;
}) {
  if (!prompts.length) return null;
  return (
    <div className={cn('flex flex-wrap gap-2', className)}>
      {prompts.map((p) => (
        <button
          key={p}
          type="button"
          onClick={() => onSelect(p)}
          className="group inline-flex items-center gap-1.5 rounded-full border border-border bg-card px-3 py-1.5 text-sm text-foreground/90 shadow-sm transition-all hover:border-brand-sky/50 hover:bg-brand-sky/5 hover:text-brand-blue focus:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          {p}
          <ArrowUpRight className="size-3.5 text-muted-foreground transition-colors group-hover:text-brand-sky" />
        </button>
      ))}
    </div>
  );
}
