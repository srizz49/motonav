import React from 'react';
import { Outlet } from 'react-router-dom';
import { Moon, Navigation, Sun } from 'lucide-react';
import { useTheme } from '../store/ThemeContext';

export const AuthLayout: React.FC = () => {
  const { isDark, toggleTheme } = useTheme();

  return (
    <div className="min-h-screen bg-[var(--bg-canvas)] text-[var(--text-primary)] flex flex-col items-center justify-center p-4 relative">
      <button
        onClick={toggleTheme}
        className="fixed top-4 right-4 inline-flex items-center gap-2 px-3 py-2 rounded-xl border border-[var(--border-glow)] bg-[var(--bg-surface)] text-xs font-semibold text-[var(--text-primary)] shadow-[var(--glow-shadow)] hover:bg-[var(--bg-elevated)] transition-all cursor-pointer"
        aria-label="Toggle dark or light mode"
      >
        {isDark ? <Sun className="w-4 h-4 text-[var(--accent)]" /> : <Moon className="w-4 h-4 text-[var(--accent)]" />}
        <span>{isDark ? 'Light Mode' : 'Dark Mode'}</span>
      </button>

      <div className="w-full max-w-md space-y-6">
        <div className="flex flex-col items-center text-center">
          <div className="w-12 h-12 rounded-2xl bg-[var(--accent)] flex items-center justify-center text-[var(--on-accent)] shadow-[var(--glow-shadow-lg)] mb-3">
            <Navigation className="w-6 h-6" />
          </div>
          <h1 className="text-2xl font-extrabold tracking-tight text-[var(--text-primary)]">
            Moto <span className="text-[var(--accent)]">Nav</span>
          </h1>
          <p className="text-xs tracking-widest uppercase text-[var(--text-secondary)] mt-1">
            Ride • Plan • Explore
          </p>
        </div>

        <div className="rounded-2xl border border-[var(--border-glow)] bg-[var(--bg-surface)] p-6 sm:p-8 shadow-[var(--glow-shadow-lg)]">
          <Outlet />
        </div>
      </div>
    </div>
  );
};
