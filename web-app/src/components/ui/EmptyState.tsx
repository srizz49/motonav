import React from 'react';

export const EmptyState: React.FC<{
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
}> = ({ icon, title, description, action }) => (
  <div className="rounded-2xl border border-[#1E3250] bg-[#131F33] p-10 text-center flex flex-col items-center max-w-md mx-auto">
    <div className="w-14 h-14 rounded-2xl bg-[#1A2B47] border border-[#1E3250] flex items-center justify-center text-[#3B82F6] mb-4">
      {icon}
    </div>
    <h3 className="text-lg font-bold text-[#F1F5F9]">{title}</h3>
    <p className="text-sm text-[#94A3B8] mt-1.5 leading-relaxed">{description}</p>
    {action && <div className="mt-5">{action}</div>}
  </div>
);
