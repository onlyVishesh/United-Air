import { describe, it, expect, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { ProtectedRoute, RoleGuard } from './guards';
import { useAuthStore } from '../../../store/authStore';
import type { AuthResponse } from '../../../types';

function renderAt(path: string, element: React.ReactNode) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/login" element={<div>Login Page</div>} />
        <Route path="/unauthorized" element={<div>Unauthorized Page</div>} />
        <Route path="/app" element={element}>
          <Route path="kb" element={<div>KB Admin Page</div>} />
        </Route>
      </Routes>
    </MemoryRouter>,
  );
}

const login = (res: Partial<AuthResponse>) =>
  useAuthStore.getState().login({ token: 't', userId: 'u', username: 'n', role: 'PASSENGER', ...res } as AuthResponse);

describe('route guards', () => {
  beforeEach(() => {
    useAuthStore.getState().logout();
  });

  it('redirects unauthenticated users to /login', () => {
    renderAt('/app/kb', <ProtectedRoute />);
    expect(screen.getByText('Login Page')).toBeInTheDocument();
  });

  it('blocks a passenger from an admin-only route', () => {
    login({ role: 'PASSENGER' });
    renderAt('/app/kb', <RoleGuard allow={['ADMIN']} />);
    expect(screen.getByText('Unauthorized Page')).toBeInTheDocument();
  });

  it('allows an admin into an admin-only route', () => {
    login({ role: 'ADMIN' });
    renderAt('/app/kb', <RoleGuard allow={['ADMIN']} />);
    expect(screen.getByText('KB Admin Page')).toBeInTheDocument();
  });
});
