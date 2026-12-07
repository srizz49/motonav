import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Lock, Mail, MailCheck } from 'lucide-react';
import { Button, Input, useToast } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { validateEmailFormat } from '../../services/authService';

export const LoginPage: React.FC = () => {
  const { login, checkVerification, resendVerification, sendPasswordReset, logout } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: { pathname: string } } | null)?.from?.pathname || '/';

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [pendingEmail, setPendingEmail] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setInfo('');

    const emailErr = validateEmailFormat(email);
    if (emailErr) {
      setError(emailErr);
      return;
    }
    if (!password) {
      setError('Password is required.');
      return;
    }

    setIsLoading(true);
    try {
      const res = await login(email.trim(), password);
      if (res.status === 'authenticated') {
        showToast(`Welcome back, ${res.user.name}!`, 'success');
        navigate(from, { replace: true });
      } else {
        setPendingEmail(res.email);
        setInfo(res.message);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to sign in.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleForgotPassword = async () => {
    setError('');
    setInfo('');
    const emailErr = validateEmailFormat(email);
    if (emailErr) {
      setError('Enter a valid email address above first to reset your password.');
      return;
    }
    setIsLoading(true);
    try {
      await sendPasswordReset(email.trim());
      setInfo(`Password reset link sent to ${email.trim()}.`);
      showToast('Password reset email sent!', 'success');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to send reset email.');
    } finally {
      setIsLoading(false);
    }
  };

  if (pendingEmail) {
    return (
      <div className="space-y-5">
        <div className="w-12 h-12 rounded-2xl bg-[var(--accent)]/15 border border-[var(--accent)]/40 flex items-center justify-center text-[var(--accent-bright)]">
          <MailCheck className="w-6 h-6" />
        </div>
        <div>
          <h2 className="text-xl font-bold text-[var(--text-primary)]">Email Verification Required</h2>
          <p className="text-xs text-[var(--text-secondary)] mt-1 leading-relaxed">{info}</p>
        </div>

        {error && (
          <div className="p-3 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/40 text-xs text-[#EF4444] font-medium">
            {error}
          </div>
        )}

        <div className="space-y-2.5">
          <Button
            className="w-full"
            size="lg"
            isLoading={isLoading}
            onClick={async () => {
              setError('');
              setIsLoading(true);
              try {
                const res = await checkVerification();
                if (res.status === 'authenticated') {
                  showToast('Email verified! Welcome back.', 'success');
                  navigate(from, { replace: true });
                } else {
                  setError(res.message);
                }
              } catch (err) {
                setError(err instanceof Error ? err.message : 'Verification check failed.');
              } finally {
                setIsLoading(false);
              }
            }}
          >
            I&apos;ve Verified — Log In
          </Button>
          <Button
            type="button"
            variant="secondary"
            className="w-full"
            disabled={isLoading}
            onClick={async () => {
              setError('');
              try {
                await resendVerification();
                setInfo(`Verification email resent to ${pendingEmail}.`);
                showToast('Verification email resent.', 'success');
              } catch (err) {
                setError(err instanceof Error ? err.message : 'Could not resend email.');
              }
            }}
          >
            Resend Verification Email
          </Button>
          <button
            type="button"
            onClick={async () => {
              await logout();
              setPendingEmail(null);
              setError('');
              setInfo('');
            }}
            className="w-full text-center text-xs text-[var(--text-secondary)] hover:text-[var(--text-primary)] pt-1 cursor-pointer"
          >
            Back to Login
          </button>
        </div>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div>
        <h2 className="text-xl font-bold text-[var(--text-primary)]">Welcome Back</h2>
        <p className="text-xs text-[var(--text-secondary)] mt-1">
          Sign in with your verified Moto Nav Firebase account.
        </p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/40 text-xs text-[#EF4444] font-medium">
          {error}
        </div>
      )}

      {info && (
        <div className="p-3 rounded-xl bg-[#10B981]/15 border border-[#10B981]/40 text-xs text-[#10B981] font-medium">
          {info}
        </div>
      )}

      <Input
        label="Email Address"
        type="email"
        placeholder="rider@example.com"
        value={email}
        onChange={(e) => setEmail(e.target.value)}
        icon={<Mail className="w-4 h-4" />}
        autoComplete="email"
      />

      <div className="relative">
        <Input
          label="Password"
          type={showPassword ? 'text' : 'password'}
          placeholder="Enter your password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          icon={<Lock className="w-4 h-4" />}
          autoComplete="current-password"
        />
        <button
          type="button"
          onClick={() => setShowPassword((prev) => !prev)}
          className="absolute right-3 top-[30px] p-1 text-[var(--text-secondary)] hover:text-[var(--text-primary)] cursor-pointer"
          aria-label={showPassword ? 'Hide password' : 'Show password'}
        >
          {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
        </button>
      </div>

      <div className="flex justify-end">
        <button
          type="button"
          onClick={handleForgotPassword}
          className="text-xs text-[var(--accent-bright)] font-medium hover:underline cursor-pointer"
        >
          Forgot Password?
        </button>
      </div>

      <Button type="submit" className="w-full" size="lg" isLoading={isLoading}>
        Log In
      </Button>

      <p className="text-center text-xs text-[var(--text-secondary)]">
        Don&apos;t have an account?{' '}
        <Link to="/register" className="text-[var(--accent-bright)] font-semibold hover:underline">
          Create Account
        </Link>
      </p>
    </form>
  );
};
