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
      className={`rounded-2xl border border-[#1E3250] ${
        elevated ? 'bg-[#1A2B47]' : 'bg-[#131F33]'
      } ${
        interactive
          ? 'transition-all duration-150 hover:border-[#3B82F6]/70 hover:bg-[#1A2B47] cursor-pointer'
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
      <h3 className="text-base font-bold text-[#F1F5F9]">{title}</h3>
      {subtitle && <p className="text-xs text-[#94A3B8] mt-0.5">{subtitle}</p>}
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
