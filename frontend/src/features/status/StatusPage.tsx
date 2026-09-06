import { Link } from 'react-router';
import { Activity, ArrowLeft, CheckCircle2, RotateCw, Server, Database, Cpu } from 'lucide-react';
import { useHealth } from '../../hooks/queries';
import { useAuthStore } from '../../store/authStore';
import { Brand } from '../../app/components/layout/Brand';
import { Button } from '../../app/components/ui/button';
import { StatusPill } from '../../app/components/common/StatusPill';
import { ErrorState } from '../../app/components/common/ErrorState';
import { Skeleton } from '../../app/components/ui/skeleton';

type CompStatus = 'UP' | 'DEGRADED' | 'DOWN';

function toneFor(status: CompStatus) {
  return status === 'UP' ? 'success' : status === 'DEGRADED' ? 'warning' : 'danger';
}

export function StatusPage() {
  const { data, isLoading, isError, refetch, isFetching } = useHealth();
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);

  const overall = data?.status ?? 'UP';
  const vectorUp = (data?.vectorStore ?? '').toUpperCase() === 'CONNECTED';
  const llmUp = data?.llm ? data.llm.toUpperCase() === 'REACHABLE' : true;

  const components: { name: string; status: CompStatus; detail?: string; icon: typeof Server }[] = data
    ? [
        { name: 'API Service', status: overall as CompStatus, icon: Server },
        { name: 'Vector Store (MariaDB)', status: vectorUp ? 'UP' : 'DOWN', detail: data.vectorStore, icon: Database },
        { name: 'Assistant / LLM', status: llmUp ? 'UP' : 'DOWN', detail: data.llm, icon: Cpu },
      ]
    : [];

  return (
    <div className="min-h-screen bg-background">
      <header className="border-b border-border bg-card/80 backdrop-blur">
        <div className="mx-auto flex max-w-4xl items-center justify-between px-5 py-4">
          <Brand />
          <Button asChild variant="ghost" size="sm">
            <Link to={isAuthenticated ? '/app/chat' : '/login'}>
              <ArrowLeft className="size-4" /> {isAuthenticated ? 'Back to app' : 'Sign in'}
            </Link>
          </Button>
        </div>
      </header>

      <div className="mx-auto max-w-4xl px-5 py-10">
        <div className="mb-3 text-center">
          <h1 className="font-display text-2xl font-bold">System Status</h1>
          <p className="mt-1 text-sm text-muted-foreground">Live health of the UnitedAir AI platform services.</p>
        </div>

        <div className="mb-8 flex flex-col gap-4 rounded-2xl border border-border bg-card p-6 panel-glow sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <div className={`grid size-12 place-items-center rounded-xl ${overall === 'UP' ? 'bg-success/10 text-success' : 'bg-warning/10 text-warning'}`}>
              {overall === 'UP' ? <CheckCircle2 className="size-6" /> : <Activity className="size-6" />}
            </div>
            <div>
              <h1 className="font-display">
                {overall === 'UP' ? 'All systems operational' : overall === 'DEGRADED' ? 'Partial degradation' : 'Major outage'}
              </h1>
              {data && (
                <p className="text-sm text-muted-foreground">
                  Updated {new Date(data.timestamp).toLocaleTimeString()}
                </p>
              )}
            </div>
          </div>
          <Button variant="outline" size="sm" onClick={() => refetch()} disabled={isFetching}>
            <RotateCw className={`size-4 ${isFetching ? 'animate-spin' : ''}`} /> Refresh
          </Button>
        </div>

        <h2 className="mb-3 font-display">Service components</h2>

        {isError ? (
          <ErrorState title="Unable to load system status" onRetry={() => refetch()} />
        ) : isLoading ? (
          <div className="space-y-2">
            {Array.from({ length: 3 }).map((_, i) => (
              <Skeleton key={i} className="h-16 w-full rounded-xl" />
            ))}
          </div>
        ) : (
          <ul className="space-y-2">
            {components.map((c) => {
              const Icon = c.icon;
              return (
                <li key={c.name} className="flex items-center justify-between rounded-xl border border-border bg-card px-4 py-3.5 panel-glow transition-colors hover:bg-muted/30">
                  <div className="flex items-center gap-3">
                    <span className="grid size-9 place-items-center rounded-lg bg-secondary text-brand-blue"><Icon className="size-4" /></span>
                    <div>
                      <p className="font-medium">{c.name}</p>
                      {c.detail && <p className="text-xs text-muted-foreground">{c.detail}</p>}
                    </div>
                  </div>
                  <StatusPill tone={toneFor(c.status)}>{c.status}</StatusPill>
                </li>
              );
            })}
          </ul>
        )}
      </div>
    </div>
  );
}
