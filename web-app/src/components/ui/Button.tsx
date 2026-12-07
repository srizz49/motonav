import React from 'react';
import { Loader2 } from 'lucide-react';

type Variant = 'primary' | 'secondary' | 'outline' | 'danger' | 'ghost';
type Size = 'sm' | 'md' | 'lg';

interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  size?: Size;
  isLoading?: boolean;
  leftIcon?: React.ReactNode;
}

const variantClasses: Record<Variant, string> = {
  primary: 'bg-[#3B82F6] hover:bg-[#2563EB] text-white border border-transparent shadow-sm',
  secondary: 'bg-[#1A2B47] hover:bg-[#22385C] text-[#F1F5F9] border border-[#1E3250]',
  outline: 'bg-transparent hover:bg-[#1A2B47]/60 text-[#60A5FA] border border-[#1E3250] hover:border-[#3B82F6]',
  danger: 'bg-[#EF4444] hover:bg-red-600 text-white border border-transparent',
  ghost: 'bg-transparent hover:bg-[#1E222A] text-[#94A3B8] hover:text-[#F1F5F9] border border-transparent',
};

const sizeClasses: Record<Size, string> = {
  sm: 'px-3 py-1.5 text-xs rounded-lg gap-1.5',
  md: 'px-4 py-2.5 text-sm rounded-xl gap-2',
  lg: 'px-5 py-3 text-base rounded-xl gap-2.5',
};

export const Button: React.FC<ButtonProps> = ({
  variant = 'primary',
  size = 'md',
  isLoading = false,
  leftIcon,
  disabled,
  children,
  className = '',
  ...props
}) => {
  return (
    <button
      disabled={disabled || isLoading}
      className={`inline-flex items-center justify-center font-semibold transition-all duration-150 cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed ${variantClasses[variant]} ${sizeClasses[size]} ${className}`}
      {...props}
    >
      {isLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : leftIcon}
      {children}
    </button>
  );
};
