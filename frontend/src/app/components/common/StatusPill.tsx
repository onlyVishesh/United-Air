import { cn } from '../ui/utils';

type Tone = 'success' | 'warning' | 'danger' | 'info' | 'neutral';

const TONES: Record<Tone, string> = {
  success: 'bg-success/12 text-success ring-success/25',
  warning: 'bg-warning/12 text-warning ring-warning/25',
  danger: 'bg-destructive/12 text-destructive ring-destructive/25',
  info: 'bg-brand-sky/12 text-brand-sky ring-brand-sky/25',
  neutral: 'bg-muted text-muted-foreground ring-border',
};

export function StatusPill({
  children,
  tone = 'neutral',
  dot = true,
  className,
}: {
  children: React.ReactNode;
  tone?: Tone;
  dot?: boolean;
  className?: string;
}) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset whitespace-nowrap',
        TONES[tone],
        className,
      )}
    >
      {dot && <span className={cn('size-1.5 rounded-full', {
        'bg-success': tone === 'success',
        'bg-warning': tone === 'warning',
        'bg-destructive': tone === 'danger',
        'bg-brand-sky': tone === 'info',
        'bg-muted-foreground': tone === 'neutral',
      })} />}
      {children}
    </span>
  );
}
