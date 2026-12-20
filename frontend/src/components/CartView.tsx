import React, { useState } from 'react';
import { Cart, User, CreateOrderPayload } from '../types';
import { ShoppingBag, Plus, Minus, Trash2, ArrowRight, X, AlertCircle, Lock } from 'lucide-react';

interface CartViewProps {
  cart: Cart | null;
  activeUser: User | null;
  onUpdateQuantity: (cartItemId: number, quantity: number) => Promise<void>;
  onRemoveItem: (cartItemId: number) => Promise<void>;
  onClearCart: () => Promise<void>;
  onPlaceOrder: (payload: CreateOrderPayload) => Promise<void>;
  onBrowseRestaurants: () => void;
  onSignInClick: () => void;
}

export const CartView: React.FC<CartViewProps> = ({
  cart,
  activeUser,
  onUpdateQuantity,
  onRemoveItem,
  onClearCart,
  onPlaceOrder,
  onBrowseRestaurants,
  onSignInClick,
}) => {
  const [showCheckoutModal, setShowCheckoutModal] = useState(false);
  const [deliveryAddress, setDeliveryAddress] = useState('');
  const [contactPhone, setContactPhone] = useState('');
  const [deliveryInstructions, setDeliveryInstructions] = useState('');
  const [checkoutError, setCheckoutError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const items = cart?.items || [];
  const total = cart?.total || 0;

  if (!activeUser) {
    return (
      <section>
        <div className="page-header">
          <div>
            <h1 className="page-title">Your bag</h1>
            <p className="page-subtitle">Keep your selections private to your account.</p>
          </div>
        </div>
        <div className="empty-panel">
          <span className="empty-glyph">
            <Lock size={24} />
          </span>
          <h3>Sign in to view your bag</h3>
          <p>Each customer has their own private bag and saved delivery details.</p>
          <button className="btn btn-primary" onClick={onSignInClick}>
            Sign in or create account
          </button>
        </div>
      </section>
    );
  }

  const openCheckout = () => {
    setDeliveryAddress(activeUser.address || '');
    setContactPhone(activeUser.phone || '');
    setDeliveryInstructions('');
    setCheckoutError(null);
    setShowCheckoutModal(true);
  };

  const handleConfirmOrder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!deliveryAddress.trim()) {
      setCheckoutError('Please enter a delivery address.');
      return;
    }
    setCheckoutError(null);
    setIsSubmitting(true);
    try {
      await onPlaceOrder({
        deliveryAddress: deliveryAddress.trim(),
        contactPhone: contactPhone.trim() || undefined,
        deliveryInstructions: deliveryInstructions.trim() || undefined,
      });
      setShowCheckoutModal(false);
    } catch (err) {
      setCheckoutError(err instanceof Error ? err.message : 'Unable to place your order.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <section>
      <div className="page-header">
        <div>
          <h1 className="page-title">Your bag</h1>
          <p className="page-subtitle">
            {items.length > 0
              ? 'Review your items and confirm delivery details before ordering.'
              : 'Pick a neighborhood kitchen to start building your meal.'}
          </p>
        </div>
        {items.length > 0 && (
          <button className="btn btn-ghost btn-sm" onClick={onClearCart}>
            Clear bag
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <div className="empty-panel">
          <span className="empty-glyph">
            <ShoppingBag size={24} />
          </span>
          <h3>Your bag is empty</h3>
          <p>Explore kitchens nearby and add a few dishes to get started.</p>
          <button className="btn btn-primary" onClick={onBrowseRestaurants}>
            Browse kitchens
          </button>
        </div>
      ) : (
        <div className="cart-grid">
          <div className="cart-list-card">
            <div className="cart-restaurant-bar">
              <span>
                Ordering from <strong>{cart?.restaurantName || 'Kitchen'}</strong>
              </span>
              <span style={{ color: 'var(--ink-muted)' }}>
                {items.reduce((sum, i) => sum + i.quantity, 0)} items
              </span>
            </div>

            {items.map((item) => (
              <div key={item.id} className="cart-line">
                <div>
                  <div className="cart-line-name">{item.menuItemName}</div>
                  <div className="cart-line-unit tabular">${item.price.toFixed(2)} each</div>
                </div>

                <div className="qty-control">
                  <button
                    type="button"
                    onClick={() => onUpdateQuantity(item.id, item.quantity - 1)}
                    aria-label={`Decrease quantity of ${item.menuItemName}`}
                  >
                    <Minus size={13} />
                  </button>
                  <span className="tabular">{item.quantity}</span>
                  <button
                    type="button"
                    onClick={() => onUpdateQuantity(item.id, item.quantity + 1)}
                    aria-label={`Increase quantity of ${item.menuItemName}`}
                  >
                    <Plus size={13} />
                  </button>
                </div>

                <div className="cart-line-total tabular">${item.subtotal.toFixed(2)}</div>

                <button
                  type="button"
                  className="icon-btn-subtle"
                  onClick={() => onRemoveItem(item.id)}
                  title="Remove item"
                  aria-label={`Remove ${item.menuItemName}`}
                >
                  <Trash2 size={15} />
                </button>
              </div>
            ))}
          </div>

          <aside className="receipt-card sticky">
            <h2 className="receipt-heading">Order summary</h2>
            <div className="receipt-row">
              <span>Subtotal</span>
              <span className="tabular">${total.toFixed(2)}</span>
            </div>
            <div className="receipt-row free">
              <span>Local delivery</span>
              <span>Free</span>
            </div>
            <hr className="receipt-rule" />
            <div className="receipt-total">
              <span>Total</span>
              <span className="tabular">${total.toFixed(2)}</span>
            </div>
            <button onClick={openCheckout} className="btn btn-primary w-full btn-lg">
              Review &amp; place order <ArrowRight size={17} />
            </button>
            <p className="receipt-note">Confirm your address and phone on the next step.</p>
          </aside>
        </div>
      )}

      {showCheckoutModal && (
        <div className="modal-backdrop" onClick={() => setShowCheckoutModal(false)}>
          <div className="modal-card wide" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
            <button className="modal-close" onClick={() => setShowCheckoutModal(false)} aria-label="Close dialog">
              <X size={16} />
            </button>
            <h3 className="modal-title">Confirm your order</h3>
            <p className="modal-subtitle">
              Double-check where we should deliver your meal from {cart?.restaurantName || 'the kitchen'}.
            </p>

            {checkoutError && (
              <div className="form-error" role="alert">
                <AlertCircle size={16} style={{ flexShrink: 0 }} />
                <span>{checkoutError}</span>
              </div>
            )}

            <form onSubmit={handleConfirmOrder}>
              <div className="form-group">
                <label htmlFor="checkout-address">Delivery address</label>
                <input
                  id="checkout-address"
                  type="text"
                  required
                  placeholder="742 Evergreen Terrace, Apt 4B"
                  value={deliveryAddress}
                  onChange={(e) => setDeliveryAddress(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label htmlFor="checkout-phone">Contact phone</label>
                <input
                  id="checkout-phone"
                  type="tel"
                  placeholder="555-0199"
                  value={contactPhone}
                  onChange={(e) => setContactPhone(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label htmlFor="checkout-note">Delivery instructions (optional)</label>
                <textarea
                  id="checkout-note"
                  placeholder="Gate code, drop-off preference, extra napkins…"
                  value={deliveryInstructions}
                  onChange={(e) => setDeliveryInstructions(e.target.value)}
                />
              </div>

              <div className="checkout-summary">
                {items.map((it) => (
                  <div key={it.id} className="receipt-row" style={{ marginBottom: '0.4rem' }}>
                    <span>
                      {it.quantity}× {it.menuItemName}
                    </span>
                    <span className="tabular">${it.subtotal.toFixed(2)}</span>
                  </div>
                ))}
                <hr className="receipt-rule" style={{ margin: '0.75rem 0' }} />
                <div className="receipt-total" style={{ marginBottom: 0 }}>
                  <span>Order total</span>
                  <span className="tabular">${total.toFixed(2)}</span>
                </div>
              </div>

              <div className="modal-actions">
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setShowCheckoutModal(false)}
                >
                  Back to bag
                </button>
                <button type="submit" disabled={isSubmitting} className="btn btn-primary">
                  {isSubmitting ? 'Placing order…' : `Place order · $${total.toFixed(2)}`}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </section>
  );
};
