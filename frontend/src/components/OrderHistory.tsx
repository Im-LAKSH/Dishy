import React, { useState } from 'react';
import { Order, User } from '../types';
import { History, MapPin, Phone, FileText, Lock } from 'lucide-react';

interface OrderHistoryProps {
  orders: Order[];
  activeUser: User | null;
  onBrowseRestaurants: () => void;
  onCancelOrder: (orderId: number) => Promise<void>;
  onSignInClick: () => void;
}

export const OrderHistory: React.FC<OrderHistoryProps> = ({
  orders,
  activeUser,
  onBrowseRestaurants,
  onCancelOrder,
  onSignInClick,
}) => {
  const [confirmOrderId, setConfirmOrderId] = useState<number | null>(null);
  const [cancelling, setCancelling] = useState(false);

  if (!activeUser) {
    return (
      <section>
        <div className="page-header">
          <div>
            <h1 className="page-title">Your orders</h1>
            <p className="page-subtitle">Sign in to review your past meals and receipts.</p>
          </div>
        </div>
        <div className="empty-panel">
          <span className="empty-glyph">
            <Lock size={24} />
          </span>
          <h3>Sign in to see your orders</h3>
          <p>Order history is private to each signed-in account.</p>
          <button className="btn btn-primary" onClick={onSignInClick}>
            Sign in or create account
          </button>
        </div>
      </section>
    );
  }

  const handleConfirmCancel = async () => {
    if (confirmOrderId == null) return;
    setCancelling(true);
    try {
      await onCancelOrder(confirmOrderId);
      setConfirmOrderId(null);
    } finally {
      setCancelling(false);
    }
  };

  return (
    <section>
      <div className="page-header">
        <div>
          <h1 className="page-title">Your orders</h1>
          <p className="page-subtitle">
            {orders.length > 0
              ? `${orders.length} ${orders.length === 1 ? 'order' : 'orders'} placed under ${activeUser.email}`
              : 'Past receipts and active orders will appear here.'}
          </p>
        </div>
      </div>

      {orders.length === 0 ? (
        <div className="empty-panel">
          <span className="empty-glyph">
            <History size={24} />
          </span>
          <h3>No orders yet</h3>
          <p>Your first meal from a local kitchen is just a few clicks away.</p>
          <button className="btn btn-primary" onClick={onBrowseRestaurants}>
            Explore kitchens
          </button>
        </div>
      ) : (
        <div className="orders-stack">
          {orders.map((order) => {
            const isPlaced = order.status === 'PLACED';
            const isCancelled = order.status === 'CANCELLED';

            return (
              <article key={order.id} className="order-card">
                <div className="order-head">
                  <div>
                    <h2 className="order-title">{order.restaurantName || `Order #${order.id}`}</h2>
                    <div className="order-meta">
                      <span>Order #{order.id}</span>
                      <span>·</span>
                      <span>
                        {new Date(order.createdAt).toLocaleString([], {
                          dateStyle: 'medium',
                          timeStyle: 'short',
                        })}
                      </span>
                    </div>
                  </div>
                  <div className="order-total-col">
                    <span className={`status-pill ${isCancelled ? 'cancelled' : ''}`}>{order.status}</span>
                    <span className="order-total-value tabular">${order.totalAmount.toFixed(2)}</span>
                  </div>
                </div>

                <ul className="order-items">
                  {order.items.map((item) => (
                    <li key={item.id}>
                      <span>
                        <strong>{item.quantity}×</strong> {item.menuItemName}
                      </span>
                      <span className="tabular">${item.subtotal.toFixed(2)}</span>
                    </li>
                  ))}
                </ul>

                <div className="order-foot">
                  <div className="ticket-details">
                    {order.deliveryAddress && (
                      <span>
                        <MapPin size={14} /> {order.deliveryAddress}
                      </span>
                    )}
                    {order.contactPhone && (
                      <span>
                        <Phone size={14} /> {order.contactPhone}
                      </span>
                    )}
                    {order.deliveryInstructions && (
                      <span>
                        <FileText size={14} /> {order.deliveryInstructions}
                      </span>
                    )}
                  </div>

                  {isPlaced && (
                    <button
                      className="btn btn-danger-outline btn-sm"
                      onClick={() => setConfirmOrderId(order.id)}
                    >
                      Cancel order
                    </button>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}

      {confirmOrderId != null && (
        <div className="modal-backdrop" onClick={() => setConfirmOrderId(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
            <h3 className="modal-title">Cancel order #{confirmOrderId}?</h3>
            <p className="modal-subtitle">This cannot be undone once confirmed.</p>
            <div className="modal-actions">
              <button className="btn btn-outline" onClick={() => setConfirmOrderId(null)}>
                Keep order
              </button>
              <button className="btn btn-danger" disabled={cancelling} onClick={handleConfirmCancel}>
                {cancelling ? 'Cancelling…' : 'Yes, cancel order'}
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};
