import { Plane } from 'lucide-react';
import { cn } from '../ui/utils';

export function Brand({ compact = false, className }: { compact?: boolean; className?: string }) {
  return (
    <div className={cn('flex items-center gap-2.5', className)}>
      <div className="relative grid size-9 place-items-center rounded-xl bg-gradient-to-br from-brand-sky to-brand-blue text-white shadow-md">
        <Plane className="size-5 -rotate-45" strokeWidth={2.4} />
        <span className="absolute -bottom-0.5 -right-0.5 size-2.5 rounded-full border-2 border-sidebar bg-brand-gold" />
      </div>
      {!compact && (
        <div className="leading-tight">
          <span className="block font-display text-base font-bold tracking-tight">
            United<span className="text-brand-sky">Air</span>
          </span>
          <span className="block text-[10px] uppercase tracking-[0.18em] text-muted-foreground">AI Assistant</span>
        </div>
      )}
    </div>
  );
}
