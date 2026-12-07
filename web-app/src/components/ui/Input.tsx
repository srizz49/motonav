import React from 'react';

interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  error?: string;
  icon?: React.ReactNode;
}

export const Input: React.FC<InputProps> = ({
  label,
  error,
  icon,
  className = '',
  id,
  ...props
}) => {
  const inputId = id || label?.toLowerCase().replace(/\s+/g, '-');

  return (
    <div className="w-full space-y-1.5">
      {label && (
        <label htmlFor={inputId} className="block text-xs font-medium text-[var(--text-secondary)]">
          {label}
        </label>
      )}
      <div className="relative">
        {icon && (
          <div className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[var(--text-secondary)] pointer-events-none">
            {icon}
          </div>
        )}
        <input
          id={inputId}
          className={`w-full rounded-xl bg-[var(--bg-elevated)] border text-sm text-[var(--text-primary)] placeholder-[var(--text-muted)] transition-all outline-none py-2.5 ${
            icon ? 'pl-10 pr-4' : 'px-4'
          } ${
            error
              ? 'border-[#EF4444] focus:border-[#EF4444]'
              : 'border-[var(--border-color)] focus:border-[var(--border-glow)] focus:shadow-[var(--glow-shadow)]'
          } ${className}`}
          {...props}
        />
      </div>
      {error && <p className="text-xs text-[#EF4444]">{error}</p>}
    </div>
  );
};
