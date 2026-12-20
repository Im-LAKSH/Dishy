import React, { useState } from 'react';
import { Order } from '../types';
import { Check, X, MapPin, Phone, FileText, ArrowRight } from 'lucide-react';

interface OrderConfirmationProps {
  order: Order;
  onViewOrders: () => void;
  onBrowseRestaurants: () => void;
  onCancelOrder: (orderId: number) => Promise<void>;
}

export const OrderConfirmation: React.FC<OrderConfirmationProps> = ({
  order,
  onViewOrders,
  onBrowseRestaurants,
  onCancelOrder,
}) => {
  const [confirmCancel, setConfirmCancel] = useState(false);
  const [cancelling, setCancelling] = useState(false);

  const isCancelled = order.status === 'CANCELLED';

  const handleCancel = async () => {
    setCancelling(true);
    try {
      await onCancelOrder(order.id);
      setConfirmCancel(false);
    } finally {
      setCancelling(false);
    }
  };

  return (
    <section className="confirmation-wrap">
      <div className="ticket-card">
        <div className={`ticket-icon ${isCancelled ? 'cancelled' : ''}`}>
          {isCancelled ? <X size={28} strokeWidth={2.2} /> : <Check size={28} strokeWidth={2.5} />}
        </div>

        <h1 className="ticket-title">{isCancelled ? 'Order cancelled' : 'Order placed'}</h1>
        <p className="ticket-lead">
          {isCancelled
            ? `Order #${order.id} has been cancelled.`
            : `We've sent order #${order.id} to ${order.restaurantName || 'the kitchen'}.`}
        </p>

        <div className="ticket-body">
          <div className="ticket-top">
            <div>
              <div className="ticket-kitchen">{order.restaurantName || 'Kitchen order'}</div>
              <div style={{ fontSize: '0.8rem', color: 'var(--ink-muted)', marginTop: '0.2rem' }}>
                {new Date(order.createdAt).toLocaleString([], {
                  dateStyle: 'medium',
                  timeStyle: 'short',
                })}
              </div>
            </div>
            <span className={`status-pill ${isCancelled ? 'cancelled' : ''}`}>{order.status}</span>
          </div>

          {order.items.map((item) => (
            <div key={item.id} className="receipt-row">
              <span>
                <strong>{item.quantity}×</strong> {item.menuItemName}
              </span>
              <span className="tabular">${item.subtotal.toFixed(2)}</span>
            </div>
          ))}

          <hr className="receipt-rule" />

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

          <hr className="receipt-rule" />

          <div className="receipt-total" style={{ marginBottom: 0 }}>
            <span>Total</span>
            <span className="tabular">${order.totalAmount.toFixed(2)}</span>
          </div>
        </div>

        <div className="ticket-actions">
          {!isCancelled && (
            <button className="btn btn-danger-outline" onClick={() => setConfirmCancel(true)}>
              Cancel order
            </button>
          )}
          <button className="btn btn-outline" onClick={onViewOrders}>
            View order history
          </button>
          <button className="btn btn-primary" onClick={onBrowseRestaurants}>
            Order again <ArrowRight size={15} />
          </button>
        </div>
      </div>

      {confirmCancel && (
        <div className="modal-backdrop" onClick={() => setConfirmCancel(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
            <h3 className="modal-title">Cancel order #{order.id}?</h3>
            <p className="modal-subtitle">This cannot be undone once confirmed.</p>
            <div className="modal-actions">
              <button className="btn btn-outline" onClick={() => setConfirmCancel(false)}>
                Keep order
              </button>
              <button className="btn btn-danger" disabled={cancelling} onClick={handleCancel}>
                {cancelling ? 'Cancelling…' : 'Yes, cancel order'}
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};
