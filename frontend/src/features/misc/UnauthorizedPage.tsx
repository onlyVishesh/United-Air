import { Link, useLocation, useNavigate } from 'react-router';
import { ShieldAlert, ArrowLeft, LogIn } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import { Button } from '../../app/components/ui/button';
import { RoleBadge } from '../../app/components/common/RoleBadge';
import { Brand } from '../../app/components/layout/Brand';
import type { Role } from '../../types';

export function UnauthorizedPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const user = useAuthStore((s) => s.user);
  const state = location.state as { required?: Role[]; actual?: Role } | null;

  return (
    <div className="relative grid min-h-screen place-items-center overflow-hidden bg-background px-5">
      <div className="pointer-events-none absolute inset-0 bg-app-canvas" />
      <div className="pointer-events-none absolute left-1/2 top-1/3 h-64 w-64 -translate-x-1/2 -translate-y-1/2 rounded-full bg-destructive/8 blur-3xl" />
      <div className="relative z-10 w-full max-w-lg text-center">
        <div className="mb-4 flex justify-center">
          <Brand />
        </div>
        <div className="mx-auto mb-5 grid size-16 place-items-center rounded-2xl border border-destructive/20 bg-destructive/10 text-destructive shadow-sm">
          <ShieldAlert className="size-8" />
        </div>
        <h1 className="font-display text-2xl font-bold">Access restricted</h1>
        <p className="mt-2 text-sm text-muted-foreground">
          You don't have permission to view this page. This area is limited to specific roles.
        </p>

        <div className="mx-auto mt-6 max-w-sm space-y-2 rounded-xl border border-border bg-card p-4 text-left text-sm panel-glow">
          {user && (
            <div className="flex items-center justify-between">
              <span className="text-muted-foreground">Your role</span>
              <RoleBadge role={user.role} />
            </div>
          )}
          {state?.required && (
            <div className="flex items-center justify-between">
              <span className="text-muted-foreground">Required</span>
              <span className="font-medium">{state.required.join(' or ')}</span>
            </div>
          )}
        </div>

        <div className="mt-7 flex items-center justify-center gap-3">
          <Button variant="outline" onClick={() => navigate(-1)}>
            <ArrowLeft className="size-4" /> Go back
          </Button>
          {user ? (
            <Button asChild>
              <Link to="/app/chat">Go to assistant</Link>
            </Button>
          ) : (
            <Button asChild>
              <Link to="/login">
                <LogIn className="size-4" /> Sign in
              </Link>
            </Button>
          )}
        </div>
      </div>
    </div>
  );
}
