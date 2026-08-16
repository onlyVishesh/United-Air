import { motion } from 'motion/react';
import { ShieldCheck, Sparkles, Globe2 } from 'lucide-react';
import { Brand } from '../../app/components/layout/Brand';

const HIGHLIGHTS = [
  { icon: Sparkles, title: 'AI-native support', body: 'Resolve baggage, rebooking and refunds in a single conversation.' },
  { icon: Globe2, title: 'Global operations', body: 'One platform for passengers, gate staff and administrators worldwide.' },
  { icon: ShieldCheck, title: 'Enterprise-grade', body: 'Role-based access, full audit trails and governed knowledge.' },
];

export function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-screen w-full lg:grid-cols-2">
      {/* Brand panel */}
      <div className="bg-brand-gradient relative hidden flex-col justify-between overflow-hidden p-12 text-white lg:flex">
        <div className="bg-auth-grid absolute inset-0 opacity-45" />
        <div className="relative z-10">
          <Brand className="[&_span]:text-white" />
        </div>

        <motion.div
          initial={{ opacity: 0, y: 24 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.6, ease: 'easeOut' }}
          className="relative z-10 max-w-md"
        >
          <h2 className="font-display text-3xl font-bold leading-tight">
            The intelligent flight deck for modern air travel.
          </h2>
          <p className="mt-3 text-white/70">
            UnitedAir unifies passenger care, staff operations and knowledge governance into one refined assistant.
          </p>

          <div className="mt-6 inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3 py-1 text-xs text-white/85 backdrop-blur">
            Agentic RAG · Policy-grounded · Tool-integrated
          </div>

          <div className="mt-10 space-y-5">
            {HIGHLIGHTS.map((h, i) => {
              const Icon = h.icon;
              return (
                <motion.div
                  key={h.title}
                  initial={{ opacity: 0, x: -16 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: 0.2 + i * 0.12 }}
                  className="flex items-start gap-3"
                >
                  <div className="grid size-10 shrink-0 place-items-center rounded-xl bg-white/10 ring-1 ring-white/15 backdrop-blur">
                    <Icon className="size-5" />
                  </div>
                  <div>
                    <p className="font-medium">{h.title}</p>
                    <p className="text-sm text-white/60">{h.body}</p>
                  </div>
                </motion.div>
              );
            })}
          </div>
        </motion.div>

        <p className="relative z-10 text-xs text-white/40">© 2026 UnitedAir. A demonstration platform.</p>
      </div>

      {/* Form panel */}
      <div className="flex items-center justify-center bg-background px-5 py-10 sm:px-8">
        <div className="panel-glow w-full max-w-md rounded-2xl border border-border bg-card p-6 sm:p-7">
          <div className="mb-8 lg:hidden">
            <Brand />
          </div>
          {children}
        </div>
      </div>
    </div>
  );
}
