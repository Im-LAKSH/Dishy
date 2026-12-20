import React from 'react';
import { ShoppingBag, LogOut, UtensilsCrossed } from 'lucide-react';
import { User } from '../types';

interface NavbarProps {
  activeTab: 'restaurants' | 'menu' | 'cart' | 'orders';
  setActiveTab: (tab: 'restaurants' | 'menu' | 'cart' | 'orders') => void;
  cartCount: number;
  cartTotal: number;
  activeUser: User | null;
  onLoginClick: () => void;
  onLogoutClick: () => void;
}

const getInitials = (name: string) =>
  name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() || '')
    .join('');

const formatRole = (role: User['role']) => {
  if (role === 'ADMIN') return 'Admin';
  if (role === 'RESTAURANT_OWNER') return 'Owner';
  return 'Customer';
};

export const Navbar: React.FC<NavbarProps> = ({
  activeTab,
  setActiveTab,
  cartCount,
  cartTotal,
  activeUser,
  onLoginClick,
  onLogoutClick,
}) => {
  const roleClass =
    activeUser?.role === 'ADMIN'
      ? 'role-admin'
      : activeUser?.role === 'RESTAURANT_OWNER'
      ? 'role-owner'
      : '';

  return (
    <header className="navbar">
      <div className="container nav-container">
        <button className="brand" onClick={() => setActiveTab('restaurants')} aria-label="Dishy home">
          <span className="brand-mark">
            <UtensilsCrossed size={17} strokeWidth={2.2} />
          </span>
          <span className="brand-wordmark">
            Dishy<span className="brand-dot">.</span>
          </span>
        </button>

        <nav className="nav-links" aria-label="Primary">
          <button
            className={`nav-link ${activeTab === 'restaurants' || activeTab === 'menu' ? 'active' : ''}`}
            onClick={() => setActiveTab('restaurants')}
          >
            Kitchens
          </button>
          <button
            className={`nav-link ${activeTab === 'orders' ? 'active' : ''}`}
            onClick={() => setActiveTab('orders')}
          >
            Orders
          </button>
        </nav>

        <div className="nav-actions">
          <button
            className={`bag-button ${cartCount > 0 ? 'has-items' : ''}`}
            onClick={() => setActiveTab('cart')}
            aria-label={`Open bag with ${cartCount} items`}
          >
            <ShoppingBag size={16} strokeWidth={2.1} />
            <span>Bag</span>
            {cartCount > 0 && (
              <>
                <span className="bag-count tabular">{cartCount}</span>
                <span className="bag-divider">·</span>
                <span className="tabular">${cartTotal.toFixed(2)}</span>
              </>
            )}
          </button>

          {activeUser ? (
            <div className="account-chip">
              <span className={`avatar ${roleClass}`}>{getInitials(activeUser.name)}</span>
              <span className="account-meta">
                <span className="account-name">{activeUser.name.split(' ')[0]}</span>
                <span className="account-role">{formatRole(activeUser.role)}</span>
              </span>
              <button
                className="icon-btn-subtle"
                onClick={onLogoutClick}
                title="Sign out"
                aria-label="Sign out"
              >
                <LogOut size={15} strokeWidth={2} />
              </button>
            </div>
          ) : (
            <button className="btn btn-primary btn-sm" onClick={onLoginClick}>
              Sign in
            </button>
          )}
        </div>
      </div>
    </header>
  );
};
