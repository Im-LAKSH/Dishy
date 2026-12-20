import React, { useState } from 'react';
import { X, Eye, EyeOff, AlertCircle } from 'lucide-react';
import { RegisterPayload } from '../types';

interface AuthModalProps {
  initialMode: 'login' | 'register';
  onClose: () => void;
  onLogin: (email: string, password: string) => Promise<void>;
  onRegister: (payload: RegisterPayload) => Promise<void>;
}

const DEMO_ACCOUNTS = [
  { label: 'Alex Johnson', role: 'Customer', email: 'alex@example.com', password: 'customer123' },
  { label: 'Chef Marco', role: 'Owner · Bella Italia', email: 'marco@bellaitalia.com', password: 'owner123' },
  { label: 'Chef Yuki', role: 'Owner · Sakura & Saffron', email: 'yuki@sakurasushi.com', password: 'owner123' },
  { label: 'System Admin', role: 'Admin · Full access', email: 'admin@dishy.com', password: 'admin123' },
];

export const AuthModal: React.FC<AuthModalProps> = ({
  initialMode,
  onClose,
  onLogin,
  onRegister,
}) => {
  const [mode, setMode] = useState<'login' | 'register'>(initialMode);
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [address, setAddress] = useState('');

  const switchMode = (next: 'login' | 'register') => {
    setMode(next);
    setError(null);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      if (mode === 'login') {
        await onLogin(email, password);
      } else {
        await onRegister({ name, email, password, phone, address });
      }
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (demoEmail: string, demoPassword: string) => {
    setMode('login');
    setEmail(demoEmail);
    setPassword(demoPassword);
    setError(null);
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="auth-modal" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
        <div className="auth-aside">
          <img
            src="https://images.unsplash.com/photo-1504674900247-0877df9cc836?auto=format&fit=crop&w=900&q=85"
            alt="Freshly plated neighborhood meal"
            className="auth-aside-bg"
          />
          <div className="auth-aside-overlay" />
          <div className="auth-aside-content">
            <span className="brand-wordmark" style={{ color: '#faf7f2' }}>
              Dishy<span className="brand-dot">.</span>
            </span>
          </div>
          <div className="auth-aside-content">
            <p className="auth-aside-quote">
              Good food tastes better when it comes from a kitchen down the street.
            </p>
            <p className="auth-aside-note">
              Sign in to keep your bag, delivery details, and order history private to your account.
            </p>
          </div>
        </div>

        <div className="auth-form-pane">
          <button className="modal-close" onClick={onClose} aria-label="Close dialog">
            <X size={16} />
          </button>

          <h2 className="modal-title">{mode === 'login' ? 'Welcome back' : 'Create your account'}</h2>
          <p className="modal-subtitle">
            {mode === 'login'
              ? 'Sign in with your email and password.'
              : 'New accounts start as Customer profiles.'}
          </p>

          <div className="segmented" role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'login'}
              className={mode === 'login' ? 'active' : ''}
              onClick={() => switchMode('login')}
            >
              Sign in
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'register'}
              className={mode === 'register' ? 'active' : ''}
              onClick={() => switchMode('register')}
            >
              Create account
            </button>
          </div>

          {error && (
            <div className="form-error" role="alert">
              <AlertCircle size={16} style={{ flexShrink: 0 }} />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit}>
            {mode === 'register' && (
              <div className="form-group">
                <label htmlFor="auth-name">Full name</label>
                <input
                  id="auth-name"
                  type="text"
                  required
                  placeholder="Maya Patel"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                />
              </div>
            )}

            <div className="form-group">
              <label htmlFor="auth-email">Email</label>
              <input
                id="auth-email"
                type="email"
                required
                autoComplete="email"
                placeholder="you@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="auth-password">Password</label>
              <div className="password-wrap">
                <input
                  id="auth-password"
                  type={showPassword ? 'text' : 'password'}
                  required
                  minLength={mode === 'register' ? 6 : undefined}
                  autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                  placeholder={mode === 'register' ? 'At least 6 characters' : 'Your password'}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                />
                <button
                  type="button"
                  className="password-eye"
                  onClick={() => setShowPassword((prev) => !prev)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
            </div>

            {mode === 'register' && (
              <div className="form-row">
                <div className="form-group">
                  <label htmlFor="auth-phone">Phone (optional)</label>
                  <input
                    id="auth-phone"
                    type="tel"
                    placeholder="555-0199"
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="auth-address">Default address (optional)</label>
                  <input
                    id="auth-address"
                    type="text"
                    placeholder="12 Elm St"
                    value={address}
                    onChange={(e) => setAddress(e.target.value)}
                  />
                </div>
              </div>
            )}

            <button type="submit" disabled={submitting} className="btn btn-primary w-full btn-lg" style={{ marginTop: '0.4rem' }}>
              {submitting
                ? mode === 'login'
                  ? 'Signing in…'
                  : 'Creating account…'
                : mode === 'login'
                ? 'Sign in'
                : 'Create account'}
            </button>
          </form>

          {mode === 'login' && (
            <div className="demo-strip">
              <div className="demo-strip-label">Local demo accounts (tap to fill)</div>
              <div className="demo-grid">
                {DEMO_ACCOUNTS.map((acct) => (
                  <button
                    key={acct.email}
                    type="button"
                    className="demo-btn"
                    onClick={() => fillDemo(acct.email, acct.password)}
                  >
                    <strong>{acct.label}</strong>
                    <span>{acct.role}</span>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
