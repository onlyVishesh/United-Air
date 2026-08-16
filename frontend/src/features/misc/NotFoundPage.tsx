import { Link } from 'react-router';
import { Compass, Plane } from 'lucide-react';
import { Button } from '../../app/components/ui/button';
import { Brand } from '../../app/components/layout/Brand';

export function NotFoundPage() {
  return (
    <div className="relative grid min-h-screen place-items-center overflow-hidden bg-background px-5">
      <div className="pointer-events-none absolute inset-0 bg-app-canvas" />
      <div className="pointer-events-none absolute left-1/2 top-1/3 h-80 w-80 -translate-x-1/2 -translate-y-1/2 rounded-full bg-brand-sky/10 blur-3xl" />
      <div className="relative z-10 text-center">
        <div className="absolute right-0 top-0 -mr-20 -mt-14 opacity-10">
          <Plane className="size-48 -rotate-12 text-brand-blue" />
        </div>
        <div className="mb-4 flex justify-center">
          <Brand />
        </div>
        <p className="font-display text-8xl font-bold tabular-nums text-brand-blue/10 select-none">404</p>
        <div className="mx-auto -mt-8 grid size-14 place-items-center rounded-2xl bg-secondary text-brand-blue shadow-md">
          <Compass className="size-7" />
        </div>
        <h1 className="mt-4 font-display text-xl font-semibold">Page not found</h1>
        <p className="mt-1 text-sm text-muted-foreground">This destination has departed from our network.</p>
        <Button asChild className="mt-6">
          <Link to="/app/chat">Return to assistant</Link>
        </Button>
      </div>
    </div>
  );
}
