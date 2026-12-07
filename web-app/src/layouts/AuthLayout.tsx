import React from 'react';
import { Outlet } from 'react-router-dom';
import { Navigation } from 'lucide-react';

export const AuthLayout: React.FC = () => {
  return (
    <div className="min-h-screen bg-[#121418] text-[#F1F5F9] flex flex-col items-center justify-center p-4">
      <div className="w-full max-w-md space-y-6">
        <div className="flex flex-col items-center text-center">
          <div className="w-12 h-12 rounded-2xl bg-[#3B82F6] flex items-center justify-center text-white shadow-lg mb-3">
            <Navigation className="w-6 h-6" />
          </div>
          <h1 className="text-2xl font-extrabold tracking-tight">
            Moto <span className="text-[#3B82F6]">Nav</span>
          </h1>
          <p className="text-xs tracking-widest uppercase text-[#94A3B8] mt-1">
            Ride • Plan • Explore
          </p>
        </div>

        <div className="rounded-2xl border border-[#1E3250] bg-[#131F33] p-6 sm:p-8 shadow-2xl">
          <Outlet />
        </div>
      </div>
    </div>
  );
};
