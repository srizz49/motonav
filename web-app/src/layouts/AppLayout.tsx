import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../store/AuthContext';
import {
  LayoutDashboard,
  Map,
  Sparkles,
  Bike,
  Fuel,
  History,
  CloudSun,
  Bot,
  User,
  Settings,
  Menu,
  X,
  LogOut,
  Navigation,
} from 'lucide-react';

const navItems = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/map', label: 'Live Map', icon: Map },
  { to: '/routes', label: 'Scenic Route AI', icon: Sparkles },
  { to: '/garage', label: 'My Garage', icon: Bike },
  { to: '/fuel', label: 'Fuel System AI', icon: Fuel },
  { to: '/rides', label: 'My Trips', icon: History },
  { to: '/weather', label: 'Weather', icon: CloudSun },
  { to: '/copilot', label: 'AI Copilot', icon: Bot },
  { to: '/profile', label: 'Rider Profile', icon: User },
  { to: '/settings', label: 'Settings', icon: Settings },
];

export const AppLayout: React.FC = () => {
  const [mobileOpen, setMobileOpen] = useState(false);
  const navigate = useNavigate();
  const { user, logout } = useAuth();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const SidebarContent = () => (
    <div className="flex flex-col h-full bg-[#0D1524] border-r border-[#1E3250]">
      {/* Brand */}
      <div className="flex items-center justify-between px-5 py-5 border-b border-[#1E3250]">
        <div className="flex items-center gap-3">
          <div className="w-9 h-9 rounded-xl bg-[#3B82F6] flex items-center justify-center text-white shadow-md">
            <Navigation className="w-5 h-5" />
          </div>
          <div>
            <div className="text-base font-extrabold tracking-tight text-[#F1F5F9]">
              Moto <span className="text-[#3B82F6]">Nav</span>
            </div>
            <div className="text-[10px] tracking-widest uppercase text-[#94A3B8]">
              Ride • Plan • Explore
            </div>
          </div>
        </div>
        <button
          onClick={() => setMobileOpen(false)}
          className="lg:hidden p-1.5 rounded-lg text-[#94A3B8] hover:text-[#F1F5F9]"
          aria-label="Close menu"
        >
          <X className="w-5 h-5" />
        </button>
      </div>

      {/* Navigation Links */}
      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
        {navItems.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            end={to === '/'}
            onClick={() => setMobileOpen(false)}
            className={({ isActive }) =>
              `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-all duration-150 ${
                isActive
                  ? 'bg-[#1A2B47] text-[#60A5FA] border border-[#3B82F6]/40 shadow-sm'
                  : 'text-[#94A3B8] hover:text-[#F1F5F9] hover:bg-[#131F33] border border-transparent'
              }`
            }
          >
            <Icon className="w-4 h-4 shrink-0" />
            <span>{label}</span>
          </NavLink>
        ))}
      </nav>

      {/* Bottom Sign Out */}
      <div className="p-3 border-t border-[#1E3250]">
        <button
          onClick={handleLogout}
          className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium text-[#94A3B8] hover:text-[#EF4444] hover:bg-[#EF4444]/10 transition-colors cursor-pointer"
        >
          <LogOut className="w-4 h-4" />
          <span>Sign Out</span>
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-[#121418] text-[#F1F5F9] flex">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:block w-64 shrink-0 sticky top-0 h-screen">
        <SidebarContent />
      </aside>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div
            className="fixed inset-0 bg-black/60 backdrop-blur-xs"
            onClick={() => setMobileOpen(false)}
          />
          <aside className="relative w-72 max-w-[85vw] h-full z-10">
            <SidebarContent />
          </aside>
        </div>
      )}

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top Navbar */}
        <header className="sticky top-0 z-30 h-16 bg-[#181B22]/90 backdrop-blur-md border-b border-[#1E3250] px-4 sm:px-6 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setMobileOpen(true)}
              className="lg:hidden p-2 rounded-xl bg-[#131F33] border border-[#1E3250] text-[#F1F5F9] hover:border-[#3B82F6] cursor-pointer"
              aria-label="Open navigation menu"
            >
              <Menu className="w-5 h-5" />
            </button>
            <span className="text-sm font-semibold text-[#94A3B8] hidden sm:inline">
              Motorcycle Navigation & Telemetry Cockpit
            </span>
          </div>

          <div className="flex items-center gap-2.5">
            <button
              onClick={() => navigate('/weather')}
              className="p-2 rounded-xl bg-[#131F33] border border-[#1E3250] text-[#94A3B8] hover:text-[#60A5FA] hover:border-[#3B82F6] transition-colors cursor-pointer"
              title="Weather & Alerts"
            >
              <CloudSun className="w-4 h-4" />
            </button>
            <button
              onClick={() => navigate('/copilot')}
              className="px-3 py-1.5 rounded-xl bg-[#1A2B47] border border-[#3B82F6]/40 text-xs font-semibold text-[#60A5FA] hover:bg-[#22385C] transition-colors flex items-center gap-1.5 cursor-pointer"
            >
              <Bot className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">AI Copilot</span>
            </button>
            <button
              onClick={() => navigate('/profile')}
              className="px-3 py-1.5 rounded-xl bg-[#131F33] border border-[#1E3250] text-xs font-semibold text-[#F1F5F9] hover:border-[#3B82F6] transition-colors flex items-center gap-2 cursor-pointer"
              title="Rider Profile"
            >
              <User className="w-4 h-4 text-[#60A5FA]" />
              <span className="hidden sm:inline">{user?.name || 'Rider'}</span>
            </button>
          </div>
        </header>

        {/* Page Container */}
        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
