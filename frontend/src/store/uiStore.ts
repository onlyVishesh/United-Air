import { create } from 'zustand';

export type Theme = 'light' | 'dark' | 'midnight' | 'runway';

export const THEMES: { value: Theme; label: string; description: string; dark: boolean; swatch: [string, string, string] }[] = [
  { value: 'light',    label: 'UnitedAir Light',  description: 'Crisp navy-blue on white', dark: false, swatch: ['#f7f8fb', '#0b3d91', '#2f6fed'] },
  { value: 'dark',     label: 'UnitedAir Dark',   description: 'Deep navy, cool blues',    dark: true,  swatch: ['#070d1c', '#3f7cf0', '#6ea0ff'] },
  { value: 'midnight', label: 'Midnight Ops',      description: 'Charcoal with violet glow', dark: true, swatch: ['#0e0e16', '#7c6af0', '#a78bfa'] },
  { value: 'runway',   label: 'Runway Sand',       description: 'Warm sand & teal accents', dark: false, swatch: ['#faf7f2', '#0e7490', '#06b6d4'] },
];

const THEME_KEY = 'unitedair.theme';
const DARK_THEMES: Theme[] = ['dark', 'midnight'];

function initialTheme(): Theme {
  const stored = localStorage.getItem(THEME_KEY) as Theme | null;
  if (stored && THEMES.find((t) => t.value === stored)) return stored;
  return window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

function applyTheme(theme: Theme) {
  const root = document.documentElement;
  // Remove all theme classes first
  root.classList.remove('dark', 'theme-midnight', 'theme-runway');
  if (DARK_THEMES.includes(theme)) root.classList.add('dark');
  if (theme === 'midnight') root.classList.add('theme-midnight');
  if (theme === 'runway') root.classList.add('theme-runway');
}

const STREAM_KEY = 'unitedair.streaming';
const DEMO_KEY = 'unitedair.demoCredentials';
const NOTIFICATIONS_KEY = 'unitedair.showNotifications';

interface UiState {
  sidebarCollapsed: boolean;
  mobileSidebarOpen: boolean;
  theme: Theme;
  devMode: boolean;
  streamingMode: boolean;
  enableDemoCredentials: boolean;
  showNotifications: boolean;
  toggleSidebar: () => void;
  setMobileSidebar: (open: boolean) => void;
  setTheme: (theme: Theme) => void;
  toggleTheme: () => void;
  toggleDevMode: () => void;
  toggleStreamingMode: () => void;
  toggleDemoCredentials: () => void;
  toggleNotifications: () => void;
}

const startTheme = initialTheme();
applyTheme(startTheme);

export const useUiStore = create<UiState>((set, get) => ({
  sidebarCollapsed: false,
  mobileSidebarOpen: false,
  theme: startTheme,
  devMode: false,
  streamingMode: localStorage.getItem(STREAM_KEY) === 'true',
  enableDemoCredentials: localStorage.getItem(DEMO_KEY) === 'true',
  showNotifications: localStorage.getItem(NOTIFICATIONS_KEY) !== 'false',
  toggleSidebar: () => set((s) => ({ sidebarCollapsed: !s.sidebarCollapsed })),
  setMobileSidebar: (open) => set({ mobileSidebarOpen: open }),
  setTheme: (theme) => {
    localStorage.setItem(THEME_KEY, theme);
    applyTheme(theme);
    set({ theme });
  },
  toggleTheme: () => {
    const order: Theme[] = ['light', 'dark', 'midnight', 'runway'];
    const cur = get().theme;
    const next = order[(order.indexOf(cur) + 1) % order.length];
    get().setTheme(next);
  },
  toggleDevMode: () => set((s) => ({ devMode: !s.devMode })),
  toggleStreamingMode: () => set((s) => {
    const next = !s.streamingMode;
    localStorage.setItem(STREAM_KEY, String(next));
    return { streamingMode: next };
  }),
  toggleDemoCredentials: () => set((s) => {
    const next = !s.enableDemoCredentials;
    localStorage.setItem(DEMO_KEY, String(next));
    return { enableDemoCredentials: next };
  }),
  toggleNotifications: () => set((s) => {
    const next = !s.showNotifications;
    localStorage.setItem(NOTIFICATIONS_KEY, String(next));
    return { showNotifications: next };
  }),
}));
