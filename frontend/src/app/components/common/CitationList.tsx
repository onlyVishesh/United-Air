import { BookText } from 'lucide-react';
import type { Citation } from '../../../types';

export function CitationList({ citations }: { citations: Citation[] }) {
  if (!citations.length) return null;
  return (
    <div className="mt-3 border-t border-border/60 pt-3">
      <p className="mb-2 flex items-center gap-1.5 text-xs font-medium uppercase tracking-wide text-muted-foreground">
        <BookText className="size-3.5" /> Sources
      </p>
      <ol className="space-y-1.5">
        {citations.map((c, i) => (
          <li key={`${c.fileName}-${c.pageNumber}-${i}`}>
            <div className="group flex items-start gap-2 rounded-lg border border-border bg-card/60 px-3 py-2 text-sm">
              <span className="mt-0.5 grid size-5 shrink-0 place-items-center rounded-md bg-brand-sky/12 text-[11px] font-semibold text-brand-sky">
                {i + 1}
              </span>
              <span className="min-w-0 flex-1">
                <span className="flex items-center gap-2 font-medium text-foreground">
                  <span className="truncate">{c.fileName}</span>
                  {c.pageNumber > 0 && (
                    <span className="shrink-0 rounded bg-muted px-1.5 py-0.5 text-[10px] font-normal text-muted-foreground">
                      p.{c.pageNumber}
                    </span>
                  )}
                  {c.score > 0 && (
                    <span className="ml-auto shrink-0 text-[10px] font-normal tabular-nums text-muted-foreground/80">
                      {(c.score * 100).toFixed(0)}% match
                    </span>
                  )}
                </span>
                {c.excerpt && <span className="mt-0.5 block line-clamp-2 text-xs text-muted-foreground">{c.excerpt}</span>}
              </span>
            </div>
          </li>
        ))}
      </ol>
    </div>
  );
}
