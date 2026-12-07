import React, { useState } from 'react';
import { Server, LogOut } from 'lucide-react';
import { Badge, Button, Card, CardContent, CardHeader, useToast } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { fuelService } from '../../services/rideService';

export const SettingsPage: React.FC = () => {
  const { logout } = useAuth();
  const { showToast } = useToast();
  const [backendStatus, setBackendStatus] = useState<'unknown' | 'online' | 'offline'>('unknown');
  const [checking, setChecking] = useState(false);

  const checkBackend = async () => {
    setChecking(true);
    try {
      await fuelService.getFuelData();
      setBackendStatus('online');
      showToast('Backend MySQL API is online!', 'success');
    } catch {
      setBackendStatus('offline');
      showToast('Backend server is unreachable at localhost:3000.', 'error');
    } finally {
      setChecking(false);
    }
  };

  return (
    <div className="space-y-6 max-w-2xl">
      <div>
        <h1 className="text-2xl font-extrabold text-[#F1F5F9]">Settings</h1>
        <p className="text-sm text-[#94A3B8] mt-0.5">Application &amp; backend connectivity</p>
      </div>

      <Card>
        <CardHeader
          title="MotoNav Backend Connectivity"
          subtitle={import.meta.env.VITE_API_BASE_URL || 'http://localhost:3000/motonav_api'}
          action={
            <Badge
              tone={
                backendStatus === 'online'
                  ? 'green'
                  : backendStatus === 'offline'
                  ? 'red'
                  : 'neutral'
              }
            >
              {backendStatus.toUpperCase()}
            </Badge>
          }
        />
        <CardContent>
          <Button
            variant="secondary"
            isLoading={checking}
            leftIcon={<Server className="w-4 h-4" />}
            onClick={checkBackend}
          >
            Test API Connection
          </Button>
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
