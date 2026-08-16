import { cn } from '../ui/utils';

export function PageContainer({ children, className }: { children: React.ReactNode; className?: string }) {
  return (
    <div className={cn('relative mx-auto w-full max-w-7xl px-4 py-6 lg:px-8 lg:py-8', className)}>
      {children}
    </div>
  );
}
