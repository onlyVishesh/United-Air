import { useState } from 'react';
import { ResponsiveContainer, AreaChart, Area, XAxis, YAxis, Tooltip, CartesianGrid, PieChart, Pie, Cell, Legend } from 'recharts';
import { Users, Search, RotateCw, UserCheck2, UserX, ShieldCheck } from 'lucide-react';
import { useAdminUsers, useConversationMetrics } from '../../hooks/queries';
import type { UserSummary } from '../../types';
import { PageContainer } from '../../app/components/layout/PageContainer';
import { PageHeader } from '../../app/components/common/PageHeader';
import { DataTable, type Column } from '../../app/components/common/DataTable';
import { RoleBadge } from '../../app/components/common/RoleBadge';
import { EmptyState } from '../../app/components/common/EmptyState';
import { ErrorState } from '../../app/components/common/ErrorState';
import { Button } from '../../app/components/ui/button';
import { Skeleton } from '../../app/components/ui/skeleton';

export function UsersPage() {
  const [query, setQuery] = useState('');
  const { data, isLoading, isError, refetch, isFetching } = useAdminUsers();
  const { data: metricsData, isLoading: metricsLoading } = useConversationMetrics();

  const users = data ?? [];
  const volumeData = metricsData ?? [];
  const filtered = users.filter((u) =>
    `${u.username} ${u.userId}`.toLowerCase().includes(query.toLowerCase()),
  );

  const staffCount = users.filter((u) => u.role === 'AIRLINE_STAFF').length;
  const adminCount = users.filter((u) => u.role === 'ADMIN').length;
  const passengerCount = users.filter((u) => u.role === 'PASSENGER').length;

  const roleDist = [
    { name: 'Passenger', value: passengerCount, color: 'var(--chart-2)' },
    { name: 'Staff', value: staffCount, color: 'var(--chart-1)' },
    { name: 'Admin', value: adminCount, color: 'var(--chart-4)' },
  ].filter((d) => d.value > 0);

  const columns: Column<UserSummary>[] = [
    {
      key: 'username', header: 'User', sortable: true, accessor: (r) => r.username,
      cell: (r) => (
        <div>
          <p className="font-medium">{r.username}</p>
          <p className="font-mono text-xs text-muted-foreground">{r.userId}</p>
        </div>
      ),
    },
    { key: 'role', header: 'Role', sortable: true, accessor: (r) => r.role, cell: (r) => <RoleBadge role={r.role} /> },
    {
      key: 'userId', header: 'User ID', accessor: (r) => r.userId,
      cell: (r) => <span className="font-mono text-xs text-muted-foreground">{r.userId}</span>,
      className: 'hidden lg:table-cell',
    },
  ];

  return (
    <PageContainer>
      <PageHeader
        title="User Management"
        description="All registered platform users — passengers, staff and administrators."
        breadcrumbs={[{ label: 'Administration' }, { label: 'User Management' }]}
        actions={
          <Button variant="outline" size="sm" onClick={() => refetch()} disabled={isFetching}>
            <RotateCw className={`size-4 ${isFetching ? 'animate-spin' : ''}`} /> Refresh
          </Button>
        }
      />

      <div className="mb-5 grid gap-3 sm:grid-cols-3">
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground"><UserCheck2 className="size-4 text-success" /> Total users</p>
          <p className="font-display text-2xl font-bold tabular-nums">{isLoading ? '—' : users.length}</p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground"><UserX className="size-4 text-brand-sky" /> Airline staff</p>
          <p className="font-display text-2xl font-bold tabular-nums">{isLoading ? '—' : staffCount}</p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground"><ShieldCheck className="size-4 text-brand-blue" /> Admins</p>
          <p className="font-display text-2xl font-bold tabular-nums">{isLoading ? '—' : adminCount}</p>
        </div>
      </div>

      <div className="mb-6 grid gap-4 lg:grid-cols-[1.6fr_1fr]">
        <div className="panel-glow rounded-2xl border border-border bg-card p-5">
          <h3 className="mb-4 font-display">Assistant conversations · last 7 days</h3>
          {metricsLoading ? (
            <Skeleton className="h-[220px] w-full rounded-xl" />
          ) : (
            <ResponsiveContainer width="100%" height={220}>
              <AreaChart data={volumeData} margin={{ left: -20, right: 8 }}>
                <defs>
                  <linearGradient id="vol" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="var(--chart-2)" stopOpacity={0.4} />
                    <stop offset="100%" stopColor="var(--chart-2)" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" vertical={false} />
                <XAxis dataKey="day" stroke="var(--muted-foreground)" fontSize={12} tickLine={false} axisLine={false} />
                <YAxis stroke="var(--muted-foreground)" fontSize={12} tickLine={false} axisLine={false} />
                <Tooltip contentStyle={{ borderRadius: 12, border: '1px solid var(--border)', background: 'var(--card)', color: 'var(--foreground)' }} />
                <Area type="monotone" dataKey="conversations" stroke="var(--chart-2)" strokeWidth={2.5} fill="url(#vol)" />
              </AreaChart>
            </ResponsiveContainer>
          )}
        </div>

        <div className="panel-glow rounded-2xl border border-border bg-card p-5">
          <h3 className="mb-4 font-display">Users by role</h3>
          {isLoading ? (
            <Skeleton className="h-[220px] w-full rounded-xl" />
          ) : (
            <ResponsiveContainer width="100%" height={220}>
              <PieChart>
                <Pie data={roleDist} dataKey="value" nameKey="name" innerRadius={50} outerRadius={80} paddingAngle={3}>
                  {roleDist.map((e) => <Cell key={e.name} fill={e.color} />)}
                </Pie>
                <Legend />
                <Tooltip contentStyle={{ borderRadius: 12, border: '1px solid var(--border)', background: 'var(--card)', color: 'var(--foreground)' }} />
              </PieChart>
            </ResponsiveContainer>
          )}
        </div>
      </div>

      <div className="mb-4 relative max-w-sm">
        <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
        <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search by username or user ID…" className="h-9 w-full rounded-lg border border-input bg-input-background pl-9 pr-3 text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20" />
      </div>

      {isError ? (
        <ErrorState title="Couldn't load users" onRetry={() => refetch()} />
      ) : isLoading ? (
        <Skeleton className="h-64 w-full rounded-xl" />
      ) : (
        <DataTable
          data={filtered}
          columns={columns}
          rowKey={(r) => r.userId}
          emptyState={<EmptyState icon={Users} title="No users match your search" />}
        />
      )}
    </PageContainer>
  );
}
