import { Shield, Plane, Headset } from 'lucide-react';
import type { Role } from '../../../types';
import { cn } from '../ui/utils';

const CONFIG: Record<Role, { label: string; icon: typeof Shield; className: string }> = {
  PASSENGER: { label: 'Passenger', icon: Plane, className: 'bg-brand-sky/12 text-brand-sky ring-brand-sky/25' },
  AIRLINE_STAFF: { label: 'Airline Staff', icon: Headset, className: 'bg-brand-gold/15 text-brand-gold ring-brand-gold/30' },
  ADMIN: { label: 'Administrator', icon: Shield, className: 'bg-success/12 text-success ring-success/25' },
};

export function RoleBadge({ role, className }: { role: Role; className?: string }) {
  const cfg = CONFIG[role];
  const Icon = cfg.icon;
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-medium ring-1 ring-inset',
        cfg.className,
        className,
      )}
    >
      <Icon className="size-3.5" aria-hidden />
      {cfg.label}
    </span>
  );
}
