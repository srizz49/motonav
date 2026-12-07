import React from 'react';

interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  elevated?: boolean;
  interactive?: boolean;
}

export const Card: React.FC<CardProps> = ({
  elevated = false,
  interactive = false,
  className = '',
  children,
  ...props
}) => {
  return (
    <div
      className={`rounded-2xl border border-[var(--border-color)] shadow-[var(--glow-shadow)] ${
        elevated ? 'bg-[var(--bg-elevated)]' : 'bg-[var(--bg-surface)]'
      } ${
        interactive
          ? 'transition-all duration-150 hover:border-[var(--border-glow)] hover:shadow-[var(--glow-shadow-lg)] hover:bg-[var(--bg-elevated)] cursor-pointer'
          : ''
      } ${className}`}
      {...props}
    >
      {children}
    </div>
  );
};

export const CardHeader: React.FC<{
  title: string;
  subtitle?: string;
  action?: React.ReactNode;
  className?: string;
}> = ({ title, subtitle, action, className = '' }) => (
  <div className={`flex items-start justify-between gap-4 p-5 pb-3 ${className}`}>
    <div>
      <h3 className="text-base font-bold text-[var(--text-primary)]">{title}</h3>
      {subtitle && <p className="text-xs text-[var(--text-secondary)] mt-0.5">{subtitle}</p>}
    </div>
    {action && <div>{action}</div>}
  </div>
);

export const CardContent: React.FC<React.HTMLAttributes<HTMLDivElement>> = ({
  className = '',
  children,
  ...props
}) => (
  <div className={`p-5 pt-2 ${className}`} {...props}>
    {children}
  </div>
);
