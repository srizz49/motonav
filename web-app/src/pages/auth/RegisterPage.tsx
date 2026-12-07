import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { CheckCircle2, Circle, Eye, EyeOff, Lock, Mail, MailCheck, User } from 'lucide-react';
import { Button, Input, useToast } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { validateEmailFormat, validatePasswordStrength } from '../../services/authService';

export const RegisterPage: React.FC = () => {
  const { register, checkVerification, resendVerification, logout } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [pendingEmail, setPendingEmail] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const hasMin8 = password.length >= 8;
  const hasUppercase = /[A-Z]/.test(password);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setInfo('');

    const cleanName = name.trim();
    if (cleanName.length < 2) {
      setError('Please enter your full name (at least 2 characters).');
      return;
    }
    const emailErr = validateEmailFormat(email);
    if (emailErr) {
      setError(emailErr);
      return;
    }
    const pwdErr = validatePasswordStrength(password);
    if (pwdErr) {
      setError(pwdErr);
      return;
    }
    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setIsLoading(true);
    try {
      const res = await register(cleanName, email.trim(), password);
      if (res.status === 'authenticated') {
        showToast(`Account created! Welcome, ${res.user.name}.`, 'success');
        navigate('/', { replace: true });
      } else {
        setPendingEmail(res.email);
        setInfo(res.message);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to create account.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleCheckVerification = async () => {
    setError('');
    setIsLoading(true);
    try {
      const res = await checkVerification();
      if (res.status === 'authenticated') {
        showToast('Email verified! Welcome to Moto Nav.', 'success');
        navigate('/', { replace: true });
      } else {
        setError(res.message);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not check verification.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleResend = async () => {
    setError('');
    setIsLoading(true);
    try {
      await resendVerification();
      setInfo(`Verification email resent to ${pendingEmail}.`);
      showToast('Verification email resent.', 'success');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to resend verification email.');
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
          <h2 className="text-xl font-bold text-[var(--text-primary)]">Verify Your Email</h2>
          <p className="text-xs text-[var(--text-secondary)] mt-1 leading-relaxed">
            {info || `A verification link has been sent to ${pendingEmail}. Click the link in your inbox, then continue below.`}
          </p>
        </div>

        {error && (
          <div className="p-3 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/40 text-xs text-[#EF4444] font-medium">
            {error}
          </div>
        )}

        <div className="space-y-2.5">
          <Button className="w-full" size="lg" isLoading={isLoading} onClick={handleCheckVerification}>
            I&apos;ve Verified — Continue
          </Button>
          <Button
            type="button"
            variant="secondary"
            className="w-full"
            disabled={isLoading}
            onClick={handleResend}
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
            Use a different email
          </button>
        </div>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div>
        <h2 className="text-xl font-bold text-[var(--text-primary)]">Create Rider Account</h2>
        <p className="text-xs text-[var(--text-secondary)] mt-1">
          Sync your motorcycles, routes, and trips via Firebase across Android &amp; Web.
        </p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/40 text-xs text-[#EF4444] font-medium">
          {error}
        </div>
      )}

      <Input
        label="Rider Name"
        type="text"
        placeholder="e.g. Alex Mercer"
        value={name}
        onChange={(e) => setName(e.target.value)}
        icon={<User className="w-4 h-4" />}
        autoComplete="name"
      />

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
          placeholder="Min 8 chars & 1 uppercase letter"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          icon={<Lock className="w-4 h-4" />}
          autoComplete="new-password"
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

      {/* Live Password Checklist */}
      <div className="space-y-1 pl-0.5">
        <div className={`flex items-center gap-2 text-xs ${hasMin8 ? 'text-[#10B981]' : 'text-[var(--text-secondary)]'}`}>
          {hasMin8 ? <CheckCircle2 className="w-3.5 h-3.5" /> : <Circle className="w-3.5 h-3.5" />}
          At least 8 characters
        </div>
        <div className={`flex items-center gap-2 text-xs ${hasUppercase ? 'text-[#10B981]' : 'text-[var(--text-secondary)]'}`}>
          {hasUppercase ? <CheckCircle2 className="w-3.5 h-3.5" /> : <Circle className="w-3.5 h-3.5" />}
          At least 1 uppercase letter (A-Z)
        </div>
      </div>

      <Input
        label="Confirm Password"
        type={showPassword ? 'text' : 'password'}
        placeholder="Re-enter password"
        value={confirmPassword}
        onChange={(e) => setConfirmPassword(e.target.value)}
        icon={<Lock className="w-4 h-4" />}
        autoComplete="new-password"
      />

      <Button type="submit" className="w-full" size="lg" isLoading={isLoading}>
        Create Account &amp; Verify Email
      </Button>

      <p className="text-center text-xs text-[var(--text-secondary)]">
        Already have an account?{' '}
        <Link to="/login" className="text-[var(--accent-bright)] font-semibold hover:underline">
          Log In
        </Link>
      </p>
    </form>
  );
};
