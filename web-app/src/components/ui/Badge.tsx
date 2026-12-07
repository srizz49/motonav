import React from 'react';

type BadgeTone = 'blue' | 'green' | 'yellow' | 'red' | 'neutral';

const tones: Record<BadgeTone, string> = {
  blue: 'bg-[var(--accent-soft)] text-[var(--text-primary)] border-[var(--border-glow)] shadow-[var(--glow-shadow)]',
  green: 'bg-[#10B981]/15 text-[#10B981] border-[#10B981]/30',
  yellow: 'bg-[#F59E0B]/15 text-[#F59E0B] border-[#F59E0B]/30',
  red: 'bg-[#EF4444]/15 text-[#EF4444] border-[#EF4444]/30',
  neutral: 'bg-[var(--bg-elevated)] text-[var(--text-secondary)] border-[var(--border-color)]',
};

export const Badge: React.FC<{
  tone?: BadgeTone;
  children: React.ReactNode;
  className?: string;
}> = ({ tone = 'blue', children, className = '' }) => (
  <span
    className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-semibold border ${tones[tone]} ${className}`}
  >
    {children}
  </span>
);
