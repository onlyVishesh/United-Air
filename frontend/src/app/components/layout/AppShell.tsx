import { useEffect } from 'react';
import { Outlet, useNavigate } from 'react-router';
import { toast } from 'sonner';
import { useAuthStore } from '../../../store/authStore';
import { useUiStore } from '../../../store/uiStore';
import { Sheet, SheetContent } from '../ui/sheet';
import { SidebarNav } from './SidebarNav';
import { Topbar } from './Topbar';

export function AppShell() {
  const navigate = useNavigate();
  const logout = useAuthStore((s) => s.logout);
  const mobileOpen = useUiStore((s) => s.mobileSidebarOpen);
  const setMobileSidebar = useUiStore((s) => s.setMobileSidebar);

  // Global 401 / 403 handling from the axios interceptor.
  useEffect(() => {
    const on401 = () => {
      logout();
      toast.error('Your session expired. Please sign in again.');
      navigate('/login', { replace: true });
    };
    const on403 = () => navigate('/unauthorized', { replace: true });
    window.addEventListener('auth:401', on401);
    window.addEventListener('auth:403', on403);
    return () => {
      window.removeEventListener('auth:401', on401);
      window.removeEventListener('auth:403', on403);
    };
  }, [logout, navigate]);

  return (
    <div className="relative flex h-screen w-full overflow-hidden bg-background">
      <div className="pointer-events-none absolute inset-0 bg-app-canvas" />
      <div className="hidden lg:block">
        <SidebarNav />
      </div>

      <Sheet open={mobileOpen} onOpenChange={setMobileSidebar}>
        <SheetContent side="left" className="w-64 border-0 p-0 [&>button]:text-white">
          <SidebarNav onNavigate={() => setMobileSidebar(false)} />
        </SheetContent>
      </Sheet>

      <div className="relative z-10 flex min-w-0 flex-1 flex-col">
        <Topbar />
        <main className="flex-1 overflow-y-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
