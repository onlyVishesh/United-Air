import { NavLink } from 'react-router';
import { PanelLeftClose, PanelLeftOpen } from 'lucide-react';
import { useAuthStore } from '../../../store/authStore';
import { useUiStore } from '../../../store/uiStore';
import { navItemsForRole, type NavItem } from './nav-config';
import { Brand } from './Brand';
import { RoleBadge } from '../common/RoleBadge';
import { cn } from '../ui/utils';

function groupBy(items: NavItem[]) {
  const map = new Map<string, NavItem[]>();
  for (const item of items) {
    const arr = map.get(item.group) ?? [];
    arr.push(item);
    map.set(item.group, arr);
  }
  return [...map.entries()];
}

export function SidebarNav({ onNavigate }: { onNavigate?: () => void }) {
  const user = useAuthStore((s) => s.user);
  const collapsed = useUiStore((s) => s.sidebarCollapsed);
  const toggleSidebar = useUiStore((s) => s.toggleSidebar);
  if (!user) return null;

  const groups = groupBy(navItemsForRole(user.role));

  return (
    <aside
      className={cn(
        'relative z-20 flex h-full flex-col border-r border-sidebar-border/80 bg-sidebar text-sidebar-foreground transition-[width] duration-200',
        collapsed ? 'w-[76px]' : 'w-64',
      )}
    >
      <div className={cn('flex h-16 items-center border-b border-sidebar-border px-4', collapsed && 'justify-center px-2')}>
        <Brand compact={collapsed} className="[&_span]:text-white" />
      </div>

      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-5">
        <div className="mb-4 rounded-xl border border-sidebar-border/70 bg-sidebar-accent/40 p-3">
          <p className="text-xs font-medium text-white">Ops Overview</p>
          <p className="mt-0.5 text-[11px] text-sidebar-foreground/70">Unified assistance for passengers and airline staff.</p>
        </div>
        {groups.map(([group, items]) => (
          <div key={group}>
            {!collapsed && (
              <p className="mb-1.5 px-3 text-[10px] font-semibold uppercase tracking-[0.14em] text-sidebar-foreground/45">
                {group}
              </p>
            )}
            <ul className="space-y-1">
              {items.map((item) => {
                const Icon = item.icon;
                return (
                  <li key={item.to}>
                    <NavLink
                      to={item.to}
                      onClick={onNavigate}
                      title={collapsed ? item.label : undefined}
                      className={({ isActive }) =>
                        cn(
                          'group flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                          collapsed && 'justify-center px-2',
                          isActive
                            ? 'bg-sidebar-primary text-sidebar-primary-foreground shadow-sm ring-1 ring-white/12'
                            : 'text-sidebar-foreground/80 hover:bg-sidebar-accent hover:text-white',
                        )
                      }
                    >
                      <Icon className="size-[18px] shrink-0" />
                      {!collapsed && <span className="truncate">{item.label}</span>}
                    </NavLink>
                  </li>
                );
              })}
            </ul>
          </div>
        ))}
      </nav>

      <div className={cn('border-t border-sidebar-border p-3', collapsed && 'px-2')}>
        {!collapsed && (
          <div className="mb-2 rounded-lg bg-sidebar-accent/60 p-3">
            <p className="truncate text-sm font-medium text-white">{user.username}</p>
            <p className="mb-2 truncate text-xs text-sidebar-foreground/60">{user.userId}</p>
            <RoleBadge role={user.role} />
          </div>
        )}
        <button
          type="button"
          onClick={toggleSidebar}
          className={cn(
            'flex w-full items-center gap-2 rounded-lg px-3 py-2 text-sm text-sidebar-foreground/70 transition-colors hover:bg-sidebar-accent hover:text-white',
            collapsed && 'justify-center px-2',
          )}
          aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
        >
          {collapsed ? <PanelLeftOpen className="size-[18px]" /> : <PanelLeftClose className="size-[18px]" />}
          {!collapsed && <span>Collapse</span>}
        </button>
      </div>
    </aside>
  );
}
