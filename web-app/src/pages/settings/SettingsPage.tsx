import React from 'react';
import { Flame, LogOut, Moon, Sun } from 'lucide-react';
import { Badge, Button, Card, CardContent, CardHeader } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { useTheme } from '../../store/ThemeContext';

export const SettingsPage: React.FC = () => {
  const { user, logout } = useAuth();
  const { isDark, toggleTheme } = useTheme();

  return (
    <div className="space-y-6 max-w-2xl">
      <div>
        <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">Settings</h1>
        <p className="text-sm text-[var(--text-secondary)] mt-0.5">
          Appearance, application &amp; Firebase sync status
        </p>
      </div>

      <Card>
        <CardHeader
          title="Appearance"
          subtitle={
            isDark
              ? 'Dark Mode — Dark Grey canvas with Glowing Light Grey accents'
              : 'Light Mode — Light Grey canvas with Dark Grey accents'
          }
          action={
            <Button variant="primary" size="sm" onClick={toggleTheme} leftIcon={isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}>
              {isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
            </Button>
          }
        />
        <CardContent className="text-xs text-[var(--text-secondary)]">
          Theme preference is saved locally and applies instantly across the entire cockpit.
        </CardContent>
      </Card>

      <Card>
        <CardHeader
          title="Firebase Cloud Sync"
          subtitle={`Project: ${import.meta.env.VITE_FIREBASE_PROJECT_ID || 'motonav-412f3'}`}
          action={<Badge tone="green">CONNECTED</Badge>}
        />
        <CardContent className="text-xs text-[var(--text-secondary)] flex items-center gap-2">
          <Flame className="w-4 h-4 text-[#F59E0B]" />
          Signed in as <strong className="text-[var(--text-primary)]">{user?.email}</strong> — synced with Android via Cloud Firestore.
        </CardContent>
      </Card>

      <Card>
        <CardHeader title="Session" subtitle="Manage your web session" />
        <CardContent>
          <Button variant="danger" leftIcon={<LogOut className="w-4 h-4" />} onClick={logout}>
            Sign Out
          </Button>
        </CardContent>
      </Card>
    </div>
  );
};
