import { useNavigate } from 'react-router';
import { useState } from 'react';
import { LogOut, ShieldCheck, User, Bug, Monitor, Check, Zap } from 'lucide-react';
import { toast } from 'sonner';
import { useAuthStore } from '../../store/authStore';
import { useUiStore, THEMES } from '../../store/uiStore';
import { API_BASE_URL, getAuthToken } from '../../services/apiClient';
import { PageContainer } from '../../app/components/layout/PageContainer';
import { PageHeader } from '../../app/components/common/PageHeader';
import { RoleBadge } from '../../app/components/common/RoleBadge';
import { ConfirmModal } from '../../app/components/common/ConfirmModal';
import { Button } from '../../app/components/ui/button';
import { Switch } from '../../app/components/ui/switch';
import { Avatar, AvatarFallback } from '../../app/components/ui/avatar';
import { cn } from '../../app/components/ui/utils';
import type { Theme } from '../../store/uiStore';

function Section({ title, description, children }: { title: string; description?: string; children: React.ReactNode }) {
  return (
    <section className="panel-glow rounded-2xl border border-border bg-card p-5">
      <h3 className="font-display">{title}</h3>
      {description && <p className="mt-0.5 text-sm text-muted-foreground">{description}</p>}
      <div className="mt-4">{children}</div>
    </section>
  );
}

function Row({ icon: Icon, title, description, children }: { icon: typeof User; title: string; description?: string; children: React.ReactNode }) {
  return (
    <div className="flex items-center justify-between gap-4 py-3 first:pt-0 last:pb-0">
      <div className="flex items-center gap-3">
        <span className="grid size-9 place-items-center rounded-lg bg-secondary text-brand-blue"><Icon className="size-4" /></span>
        <div>
          <p className="text-sm font-medium">{title}</p>
          {description && <p className="text-xs text-muted-foreground">{description}</p>}
        </div>
      </div>
      {children}
    </div>
  );
}

export function SettingsPage() {
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user)!;
  const logout = useAuthStore((s) => s.logout);
  const { theme, setTheme, devMode, toggleDevMode, streamingMode, toggleStreamingMode, enableDemoCredentials, toggleDemoCredentials, showNotifications, toggleNotifications } = useUiStore();
  const [confirmLogout, setConfirmLogout] = useState(false);

  const token = getAuthToken();
  const usingMock = true; // apiClient falls back to mock when backend unreachable

  return (
    <PageContainer className="max-w-3xl">
      <PageHeader title="Settings" description="Manage your profile, appearance and session." breadcrumbs={[{ label: 'Account' }, { label: 'Settings' }]} />

      <div className="space-y-5">
        <Section title="Profile">
          <div className="flex items-center gap-4">
            <div className="relative">
              <Avatar className="size-16">
                <AvatarFallback className="bg-gradient-to-br from-brand-sky to-brand-blue text-lg font-semibold text-white">{user.username.slice(0, 2).toUpperCase()}</AvatarFallback>
              </Avatar>
              <span className="absolute -bottom-0.5 -right-0.5 size-4 rounded-full border-2 border-background bg-success" />
            </div>
            <div>
              <p className="font-semibold text-lg">{user.username}</p>
              <p className="text-sm text-muted-foreground">{user.userId}</p>
              <div className="mt-1.5"><RoleBadge role={user.role} /></div>
            </div>
          </div>
        </Section>

        <Section title="Appearance" description="Choose a visual theme and configure display preferences.">
          <div className="divide-y divide-border">
            {/* Theme picker */}
            <div className="pb-4">
              <p className="mb-3 text-sm font-medium">Color theme</p>
              <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
                {THEMES.map((t) => {
                  const [bg, primary, accent] = t.swatch;
                  const active = theme === t.value;
                  return (
                    <button
                      key={t.value}
                      type="button"
                      onClick={() => setTheme(t.value as Theme)}
                      className={cn(
                        'relative flex flex-col overflow-hidden rounded-xl border-2 text-left transition-all hover:scale-[1.02]',
                        active ? 'border-primary shadow-md' : 'border-border hover:border-muted-foreground/40',
                      )}
                    >
                      {/* Swatch preview */}
                      <div className="flex h-14 w-full shrink-0" style={{ background: bg }}>
                        <div className="flex-1" style={{ background: primary, opacity: 0.85 }} />
                        <div className="w-2/5" style={{ background: accent, opacity: 0.7 }} />
                      </div>
                      {/* Label row */}
                      <div className={cn('flex items-center justify-between px-2.5 py-2', active ? 'bg-primary/8' : 'bg-muted/40')}>
                        <div className="min-w-0">
                          <p className="truncate text-xs font-semibold">{t.label}</p>
                          <p className="truncate text-[10px] text-muted-foreground">{t.description}</p>
                        </div>
                        {active && (
                          <span className="ml-1 shrink-0 grid size-4 place-items-center rounded-full bg-primary text-primary-foreground">
                            <Check className="size-2.5" />
                          </span>
                        )}
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Streaming mode row */}
            <div className="flex items-center justify-between gap-4 py-4">
              <div className="flex items-center gap-3">
                <span className="grid size-9 place-items-center rounded-lg bg-secondary text-brand-blue"><Zap className="size-4" /></span>
                <div>
                  <p className="text-sm font-medium">Streaming mode</p>
                  <p className="text-xs text-muted-foreground">
                    Use the SSE <code className="rounded bg-muted px-1 font-mono text-[11px]">/api/chat/async</code> endpoint — responses appear word by word
                  </p>
                </div>
              </div>
              <Switch checked={streamingMode} onCheckedChange={toggleStreamingMode} aria-label="Toggle streaming mode" />
            </div>

            {/* Dev mode row */}
            <div className="flex items-center justify-between gap-4 pt-4">
              <div className="flex items-center gap-3">
                <span className="grid size-9 place-items-center rounded-lg bg-secondary text-brand-blue"><Bug className="size-4" /></span>
                <div>
                  <p className="text-sm font-medium">Developer mode</p>
                  <p className="text-xs text-muted-foreground">Show session & token debug info in chat</p>
                </div>
              </div>
              <Switch checked={devMode} onCheckedChange={toggleDevMode} aria-label="Toggle developer mode" />
            </div>

            {/* Demo credentials row */}
            <div className="flex items-center justify-between gap-4 py-4">
              <div className="flex items-center gap-3">
                <span className="grid size-9 place-items-center rounded-lg bg-secondary text-brand-blue"><User className="size-4" /></span>
                <div>
                  <p className="text-sm font-medium">Demo accounts</p>
                  <p className="text-xs text-muted-foreground">Show quick-fill test credentials on login page</p>
                </div>
              </div>
              <Switch checked={enableDemoCredentials} onCheckedChange={toggleDemoCredentials} aria-label="Toggle demo credentials" />
            </div>

            {/* Notifications row */}
            <div className="flex items-center justify-between gap-4 py-4">
              <div className="flex items-center gap-3">
                <span className="grid size-9 place-items-center rounded-lg bg-secondary text-brand-blue"><Monitor className="size-4" /></span>
                <div>
                  <p className="text-sm font-medium">Notifications</p>
                  <p className="text-xs text-muted-foreground">Show notification popover in header</p>
                </div>
              </div>
              <Switch checked={showNotifications} onCheckedChange={toggleNotifications} aria-label="Toggle notifications" />
            </div>
          </div>
        </Section>

        <Section title="Session & connection">
          <div className="divide-y divide-border">
            <Row icon={Monitor} title="API endpoint" description={API_BASE_URL}>
              <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${usingMock ? 'bg-warning/12 text-warning' : 'bg-success/12 text-success'}`}>
                {usingMock ? 'Mock fallback' : 'Live'}
              </span>
            </Row>
            <Row icon={ShieldCheck} title="Access token" description="Held in memory + sessionStorage for this session">
              <code className="max-w-[180px] truncate rounded bg-muted px-2 py-1 font-mono text-xs text-muted-foreground">
                {token ? `${token.slice(0, 18)}…` : '—'}
              </code>
            </Row>
            <Row icon={User} title="User ID" description="Your unique identifier">
              <code className="rounded bg-muted px-2 py-1 font-mono text-xs">{user.userId}</code>
            </Row>
          </div>
        </Section>

        <Section title="Danger zone" description="Sign out of the platform on this device.">
          <Button variant="outline" className="text-destructive hover:text-destructive" onClick={() => setConfirmLogout(true)}>
            <LogOut className="size-4" /> Sign out
          </Button>
        </Section>
      </div>

      <ConfirmModal
        open={confirmLogout}
        onOpenChange={setConfirmLogout}
        title="Sign out?"
        description="You'll need to sign in again to access your assistant and operations."
        confirmLabel="Sign out"
        onConfirm={() => {
          logout();
          toast.success('Signed out');
          navigate('/login', { replace: true });
        }}
      />
    </PageContainer>
  );
}
