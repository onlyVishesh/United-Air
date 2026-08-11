import { create } from "zustand";
import { setAuthToken } from "../services/apiClient";
import type { AuthResponse, AuthUser, Role } from "../types";

const USER_KEY = "unitedair.user";

function loadUser(): AuthUser | null {
  try {
    const raw = sessionStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as AuthUser) : null;
  } catch {
    return null;
  }
}

interface AuthState {
  user: AuthUser | null;
  token: string | null;
  isAuthenticated: boolean;
  login: (res: AuthResponse) => void;
  logout: () => void;
  hasRole: (roles: Role[]) => boolean;
}

const initialUser = loadUser();
const initialToken = sessionStorage.getItem("unitedair.token");

export const useAuthStore = create<AuthState>((set, get) => ({
  user: initialUser,
  token: initialToken,
  isAuthenticated: Boolean(initialUser && initialToken),
  login: (res) => {
    const user: AuthUser = {
      userId: res.userId,
      username: res.username,
      role: res.role,
    };
    setAuthToken(res.token);
    sessionStorage.setItem(USER_KEY, JSON.stringify(user));
    set({ user, token: res.token, isAuthenticated: true });
  },
  logout: () => {
    setAuthToken(null);
    sessionStorage.removeItem(USER_KEY);
    set({ user: null, token: null, isAuthenticated: false });
  },
  hasRole: (roles) => {
    const role = get().user?.role;
    return role ? roles.includes(role) : false;
  },
}));
