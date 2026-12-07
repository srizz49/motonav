import React from 'react';

export const EmptyState: React.FC<{
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
}> = ({ icon, title, description, action }) => (
  <div className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-surface)] shadow-[var(--glow-shadow)] p-10 text-center flex flex-col items-center max-w-md mx-auto">
    <div className="w-14 h-14 rounded-2xl bg-[var(--bg-elevated)] border border-[var(--border-glow)] shadow-[var(--glow-shadow)] flex items-center justify-center text-[var(--accent)] mb-4">
      {icon}
    </div>
    <h3 className="text-lg font-bold text-[var(--text-primary)]">{title}</h3>
    <p className="text-sm text-[var(--text-secondary)] mt-1.5 leading-relaxed">{description}</p>
    {action && <div className="mt-5">{action}</div>}
  </div>
);
