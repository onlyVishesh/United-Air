import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, useNavigate } from 'react-router';
import { Loader2, UserPlus } from 'lucide-react';
import { toast } from 'sonner';
import { AuthLayout } from './AuthLayout';
import { registerSchema, type RegisterValues } from './schemas';
import { useRegister, extractErrorMessage } from './useAuthMutations';
import { Button } from '../../app/components/ui/button';
import { Label } from '../../app/components/ui/label';
import type { Role } from '../../types';

const ROLES: { value: Role; label: string; hint: string }[] = [
  { value: 'PASSENGER', label: 'Passenger', hint: 'Book & manage travel' },
  // { value: 'AIRLINE_STAFF', label: 'Airline Staff', hint: 'Operations & support' },
  // { value: 'ADMIN', label: 'Administrator', hint: 'Governance & KB' },
];

const inputCls =
  'h-10 w-full rounded-lg border border-input bg-input-background px-3 text-sm outline-none transition-colors focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20';

export function RegisterPage() {
  const navigate = useNavigate();
  const registerMutation = useRegister();

  const {
    register,
    handleSubmit,
    watch,
    setValue,
    formState: { errors },
  } = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { username: '', password: '', confirmPassword: '', userId: '', role: 'PASSENGER' },
  });

  const role = watch('role');

  const onSubmit = (values: RegisterValues) => {
    registerMutation.mutate(
      { userId: values.userId || undefined, username: values.username, password: values.password, role: values.role },
      {
        onSuccess: (res) => {
          toast.success(`Account created — welcome, ${res.username}`);
          navigate('/app/chat', { replace: true });
        },
        onError: (e) => toast.error(extractErrorMessage(e, 'Registration failed')),
      },
    );
  };

  return (
    <AuthLayout>
      <div className="mb-7">
        <span className="inline-flex rounded-full border border-brand-sky/25 bg-brand-sky/8 px-2.5 py-1 text-[11px] font-medium uppercase tracking-wide text-brand-blue">
          Onboarding
        </span>
        <h1 className="mt-3 font-display text-2xl font-bold">Create your account</h1>
        <p className="mt-1 text-sm text-muted-foreground">Join the UnitedAir assistant platform.</p>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <div className="space-y-1.5">
          <Label>Account type</Label>
          <div className="grid grid-cols-3 gap-2">
            {ROLES.map((r) => (
              <button
                key={r.value}
                type="button"
                onClick={() => setValue('role', r.value)}
                className={`rounded-xl border px-2.5 py-2.5 text-left transition-colors ${
                  role === r.value
                    ? 'border-brand-sky bg-brand-sky/5 ring-1 ring-brand-sky/30'
                    : 'border-border hover:border-brand-sky/40'
                }`}
              >
                <span className="block text-sm font-medium">{r.label}</span>
                <span className="block text-[11px] text-muted-foreground">{r.hint}</span>
              </button>
            ))}
          </div>
        </div>

        <div className="space-y-1.5">
          <Label htmlFor="username">Username</Label>
          <input id="username" autoComplete="username" {...register('username')} className={inputCls} aria-invalid={!!errors.username} />
          {errors.username && <p className="text-xs text-destructive">{errors.username.message}</p>}
        </div>

        <div className="space-y-1.5">
          <Label htmlFor="userId">
            User ID <span className="text-muted-foreground">(optional)</span>
          </Label>
          <input id="userId" {...register('userId')} placeholder="Auto-generated if left blank" className={inputCls} />
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-1.5">
            <Label htmlFor="password">Password</Label>
            <input id="password" type="password" autoComplete="new-password" {...register('password')} className={inputCls} aria-invalid={!!errors.password} />
            {errors.password && <p className="text-xs text-destructive">{errors.password.message}</p>}
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="confirmPassword">Confirm</Label>
            <input id="confirmPassword" type="password" autoComplete="new-password" {...register('confirmPassword')} className={inputCls} aria-invalid={!!errors.confirmPassword} />
            {errors.confirmPassword && <p className="text-xs text-destructive">{errors.confirmPassword.message}</p>}
          </div>
        </div>

        <Button type="submit" className="w-full" disabled={registerMutation.isPending}>
          {registerMutation.isPending ? <Loader2 className="size-4 animate-spin" /> : <UserPlus className="size-4" />}
          Create account
        </Button>
      </form>

      <p className="mt-6 text-center text-sm text-muted-foreground">
        Already have an account?{' '}
        <Link to="/login" className="font-medium text-brand-sky hover:underline">
          Sign in
        </Link>
      </p>
    </AuthLayout>
  );
}
