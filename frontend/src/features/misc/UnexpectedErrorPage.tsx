import { isRouteErrorResponse, Link, useRouteError } from 'react-router';
import { AlertTriangle, Plane } from 'lucide-react';
import { Brand } from '../../app/components/layout/Brand';
import { Button } from '../../app/components/ui/button';

export function UnexpectedErrorPage() {
  const error = useRouteError();

  let title = 'Unexpected Application Error!';
  let detail = 'Something went wrong while loading this screen. Please try again.';

  if (isRouteErrorResponse(error)) {
    title = `${error.status} ${error.statusText || 'Unexpected Application Error!'}`;
    detail = typeof error.data === 'string' ? error.data : detail;
  } else if (error instanceof Error) {
    detail = error.message || detail;
  }

  return (
    <div className="relative grid min-h-screen place-items-center overflow-hidden bg-background px-5">
      <div className="pointer-events-none absolute inset-0 bg-app-canvas" />
      <div className="pointer-events-none absolute left-1/2 top-1/3 h-72 w-72 -translate-x-1/2 -translate-y-1/2 rounded-full bg-warning/10 blur-3xl" />

      <div className="relative z-10 w-full max-w-xl text-center">
        <div className="mb-4 flex justify-center">
          <Brand />
        </div>

        <div className="mx-auto mb-5 grid size-16 place-items-center rounded-2xl border border-warning/25 bg-warning/10 text-warning shadow-sm">
          <AlertTriangle className="size-8" />
        </div>

        <h1 className="font-display text-2xl font-bold">{title}</h1>
        <p className="mx-auto mt-2 max-w-md text-sm text-muted-foreground">{detail}</p>

        <div className="mx-auto mt-6 rounded-xl border border-border bg-card p-4 text-left text-sm panel-glow">
          <p className="font-medium">What you can do</p>
          <ul className="mt-2 list-disc space-y-1 pl-5 text-muted-foreground">
            <li>Refresh the page and try again</li>
            <li>Go back to the assistant dashboard</li>
            <li>If the issue persists, contact an administrator</li>
          </ul>
        </div>

        <div className="mt-7 flex items-center justify-center gap-3">
          <Button variant="outline" onClick={() => window.location.reload()}>
            Reload page
          </Button>
          <Button asChild>
            <Link to="/app/chat">
              <Plane className="size-4 -rotate-45" /> Go to assistant
            </Link>
          </Button>
        </div>
      </div>
    </div>
  );
}
