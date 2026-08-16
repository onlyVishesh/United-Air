import { useState } from 'react';
import { useNavigate } from 'react-router';
import { Bell, Menu, Moon, Search, Sun, LogOut, Settings as SettingsIcon, User, Command, Palette } from 'lucide-react';
import { THEMES, useUiStore } from '../../../store/uiStore';
import { useAuthStore } from '../../../store/authStore';
import { Avatar, AvatarFallback } from '../ui/avatar';
import { Button } from '../ui/button';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '../ui/dropdown-menu';
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from '../ui/popover';
import { RoleBadge } from '../common/RoleBadge';

const NOTIFICATIONS = [
  { id: 1, title: 'Flight UA 512 delayed', body: 'ORD → DEN now departing 07:48.', time: '2m ago', unread: true },
  { id: 2, title: 'Escalation ESC-1004 assigned', body: 'Baggage claim routed to you.', time: '1h ago', unread: true },
  { id: 3, title: 'KB document indexed', body: 'Baggage_Policy_Passenger.pdf is live.', time: 'Yesterday', unread: false },
];

function initials(name: string) {
  return name.slice(0, 2).toUpperCase();
}

export function Topbar() {
  const user = useAuthStore((s) => s.user);
  const logout = useAuthStore((s) => s.logout);
  const setMobileSidebar = useUiStore((s) => s.setMobileSidebar);
  const theme = useUiStore((s) => s.theme);
  const toggleTheme = useUiStore((s) => s.toggleTheme);
  const showNotifications = useUiStore((s) => s.showNotifications);
  const navigate = useNavigate();
  const [query, setQuery] = useState('');
  const unread = showNotifications ? NOTIFICATIONS.filter((n) => n.unread).length : 0;

  if (!user) return null;

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <header className="glass sticky top-0 z-30 flex h-16 items-center gap-3 border-b border-border/80 px-4 lg:px-6 before:absolute before:inset-x-0 before:top-0 before:h-0.5 before:bg-gradient-to-r before:from-brand-sky before:via-brand-blue/60 before:to-transparent relative">
      <Button
        variant="ghost"
        size="icon"
        className="lg:hidden"
        onClick={() => setMobileSidebar(true)}
        aria-label="Open navigation"
      >
        <Menu className="size-5" />
      </Button>

      <div className="relative hidden max-w-md flex-1 md:block">
        <span className="pointer-events-none absolute inset-y-1 left-1 w-1 rounded-full bg-brand-sky/65" />
        <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
        <input
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          onKeyDown={(e) => e.key === 'Enter' && query.trim() && navigate('/app/chat')}
          placeholder="Search flights, bookings, cases…"
          aria-label="Search"
          className="h-9 w-full rounded-lg border border-input bg-input-background pl-10 pr-16 text-sm outline-none transition-colors focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
        />
        <kbd className="pointer-events-none absolute right-2.5 top-1/2 hidden -translate-y-1/2 items-center gap-0.5 rounded border border-border bg-muted px-1.5 py-0.5 text-[10px] text-muted-foreground lg:flex">
          <Command className="size-2.5" />K
        </kbd>
      </div>

      <div className="ml-auto flex items-center gap-1.5">
        <Button
          variant="ghost"
          size="icon"
          onClick={toggleTheme}
          title={`Theme: ${THEMES.find((t) => t.value === theme)?.label ?? theme} — click to cycle`}
          aria-label="Cycle theme"
        >
          {theme === 'light' ? <Sun className="size-5" /> : theme === 'dark' ? <Moon className="size-5" /> : <Palette className="size-5" />}
        </Button>

        <Popover>
          <PopoverTrigger asChild>
            <Button variant="ghost" size="icon" className="relative" aria-label={`Notifications (${unread} unread)`}>
              <Bell className="size-5" />
              {unread > 0 && (
                <span className="absolute right-1.5 top-1.5 grid size-4 place-items-center rounded-full bg-destructive text-[9px] font-bold text-destructive-foreground">
                  {unread}
                </span>
              )}
            </Button>
          </PopoverTrigger>
          {showNotifications && (
            <PopoverContent align="end" className="w-80 p-0">
              <div className="flex items-center justify-between border-b border-border px-4 py-3">
                <p className="font-medium">Notifications</p>
                <span className="text-xs text-muted-foreground">{unread} unread</span>
              </div>
              <ul className="max-h-80 divide-y divide-border overflow-y-auto">
                {NOTIFICATIONS.map((n) => (
                  <li key={n.id} className="flex gap-3 px-4 py-3 hover:bg-muted/50">
                    <span className={`mt-1.5 size-2 shrink-0 rounded-full ${n.unread ? 'bg-brand-sky' : 'bg-transparent'}`} />
                    <div className="min-w-0">
                      <p className="text-sm font-medium">{n.title}</p>
                      <p className="truncate text-xs text-muted-foreground">{n.body}</p>
                      <p className="mt-0.5 text-[11px] text-muted-foreground/70">{n.time}</p>
                    </div>
                  </li>
                ))}
              </ul>
            </PopoverContent>
          )}
        </Popover>

        <div className="mx-1 hidden sm:block">
          <RoleBadge role={user.role} />
        </div>

        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <button className="flex items-center gap-2 rounded-full p-0.5 pr-1 transition-colors hover:bg-muted focus:outline-none focus-visible:ring-2 focus-visible:ring-ring">
              <Avatar className="size-8">
                <AvatarFallback className="bg-brand-blue text-xs font-semibold text-white">
                  {initials(user.username)}
                </AvatarFallback>
              </Avatar>
            </button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="w-56">
            <DropdownMenuLabel>
              <p className="truncate">{user.username}</p>
              <p className="truncate text-xs font-normal text-muted-foreground">{user.userId}</p>
            </DropdownMenuLabel>
            <DropdownMenuSeparator />
            <DropdownMenuItem onClick={() => navigate('/app/settings')}>
              <User className="size-4" /> Profile
            </DropdownMenuItem>
            <DropdownMenuItem onClick={() => navigate('/app/settings')}>
              <SettingsIcon className="size-4" /> Settings
            </DropdownMenuItem>
            <DropdownMenuSeparator />
            <DropdownMenuItem onClick={handleLogout} className="text-destructive focus:text-destructive">
              <LogOut className="size-4" /> Sign out
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>
    </header>
  );
}
