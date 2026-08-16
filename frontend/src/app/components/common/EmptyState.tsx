import type { LucideIcon } from 'lucide-react';
import { cn } from '../ui/utils';

export function EmptyState({
  icon: Icon,
  title,
  description,
  action,
  className,
}: {
  icon: LucideIcon;
  title: string;
  description?: string;
  action?: React.ReactNode;
  className?: string;
}) {
  return (
    <div className={cn('flex flex-col items-center justify-center rounded-xl border border-dashed border-border/80 px-6 py-14 text-center', className)}>
      <div className="mb-4 grid size-14 place-items-center rounded-full bg-secondary text-brand-blue">
        <Icon className="size-6" aria-hidden />
      </div>
      <h3 className="font-display">{title}</h3>
      {description && <p className="mt-1.5 max-w-sm text-sm text-muted-foreground">{description}</p>}
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}
