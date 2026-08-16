import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, useNavigate, useLocation } from 'react-router';
import { useState } from 'react';
import { Eye, EyeOff, Loader2, LogIn } from 'lucide-react';
import { toast } from 'sonner';
import { AuthLayout } from './AuthLayout';
import { loginSchema, type LoginValues } from './schemas';
import { useLogin, extractErrorMessage } from './useAuthMutations';
import { Button } from '../../app/components/ui/button';
import { Label } from '../../app/components/ui/label';
import { api } from '../../services/api';

export function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const login = useLogin();
  const [showPassword, setShowPassword] = useState(false);
  const from = (location.state as { from?: string })?.from ?? '/app/chat';
  const demoCredentials = api.getDemoCredentials();

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm<LoginValues>({ resolver: zodResolver(loginSchema), defaultValues: { username: '', password: '' } });

  const onSubmit = (values: LoginValues) => {
    login.mutate(values, {
      onSuccess: (res) => {
        toast.success(`Welcome back, ${res.username}`);
        navigate(from, { replace: true });
      },
      onError: (e) => toast.error(extractErrorMessage(e, 'Sign in failed')),
    });
  };

  const quickFill = (username: string, password: string) => {
    setValue('username', username);
    setValue('password', password);
  };

  return (
    <AuthLayout>
      <div className="mb-8">
        <span className="inline-flex rounded-full border border-brand-sky/25 bg-brand-sky/8 px-2.5 py-1 text-[11px] font-medium uppercase tracking-wide text-brand-blue">
          Secure Workspace Access
        </span>
        <h1 className="mt-3 font-display text-2xl font-bold">Sign in to UnitedAir</h1>
        <p className="mt-1 text-sm text-muted-foreground">Welcome back. Access your assistant and operations.</p>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <div className="space-y-1.5">
          <Label htmlFor="username">Username</Label>
          <input
            id="username"
            autoComplete="username"
            {...register('username')}
            className="h-10 w-full rounded-lg border border-input bg-input-background px-3 text-sm outline-none transition-colors focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
            aria-invalid={!!errors.username}
          />
          {errors.username && <p className="text-xs text-destructive">{errors.username.message}</p>}
        </div>

        <div className="space-y-1.5">
          <div className="flex items-center justify-between">
            <Label htmlFor="password">Password</Label>
            <Link to="/forgot-password" className="text-xs text-brand-sky hover:underline">
              Forgot password?
            </Link>
          </div>
          <div className="relative">
            <input
              id="password"
              type={showPassword ? 'text' : 'password'}
              autoComplete="current-password"
              {...register('password')}
              className="h-10 w-full rounded-lg border border-input bg-input-background px-3 pr-10 text-sm outline-none transition-colors focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
              aria-invalid={!!errors.password}
            />
            <button
              type="button"
              onClick={() => setShowPassword((s) => !s)}
              className="absolute right-2.5 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
              aria-label={showPassword ? 'Hide password' : 'Show password'}
            >
              {showPassword ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
            </button>
          </div>
          {errors.password && <p className="text-xs text-destructive">{errors.password.message}</p>}
        </div>

        <Button type="submit" className="w-full" disabled={login.isPending}>
          {login.isPending ? <Loader2 className="size-4 animate-spin" /> : <LogIn className="size-4" />}
          Sign in
        </Button>
      </form>

      {demoCredentials.length > 0 && (
        <div className="mt-6 rounded-xl border border-border bg-muted/40 p-4">
          <p className="mb-2 text-xs font-medium uppercase tracking-wide text-muted-foreground">Demo accounts</p>
          <div className="grid gap-2 sm:grid-cols-3">
            {demoCredentials.map((c) => (
              <button
                key={c.username}
                type="button"
                onClick={() => quickFill(c.username, c.password)}
                className="rounded-lg border border-border bg-card px-3 py-2 text-left text-xs transition-colors hover:border-brand-sky/50 hover:bg-brand-sky/5"
              >
                <span className="block font-medium text-foreground">{c.label}</span>
                <span className="block text-muted-foreground">{c.username}</span>
              </button>
            ))}
          </div>
          <p className="mt-2 text-[11px] text-muted-foreground">
            Seeded by the Postman regression run. If sign-in fails, register the account first.
          </p>
        </div>
      )}

      <p className="mt-6 text-center text-sm text-muted-foreground">
        New to UnitedAir?{' '}
        <Link to="/register" className="font-medium text-brand-sky hover:underline">
          Create an account
        </Link>
      </p>
    </AuthLayout>
  );
}
