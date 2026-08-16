import { Navigate, Outlet, useLocation } from 'react-router';
import { useAuthStore } from '../../../store/authStore';
import type { Role } from '../../../types';

/** Requires an authenticated session; otherwise redirects to /login. */
export function ProtectedRoute() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const location = useLocation();
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  return <Outlet />;
}

/** Requires the current user to hold one of the allowed roles. */
export function RoleGuard({ allow }: { allow: Role[] }) {
  const role = useAuthStore((s) => s.user?.role);
  if (!role || !allow.includes(role)) {
    return <Navigate to="/unauthorized" replace state={{ required: allow, actual: role }} />;
  }
  return <Outlet />;
}

/** Sends already-authenticated users away from public auth pages. */
export function PublicOnlyRoute() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  if (isAuthenticated) return <Navigate to="/app/chat" replace />;
  return <Outlet />;
}
