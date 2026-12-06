import { useEffect, useState } from "react";
import { getMyOrder } from "../services/orderService.js";
import { formatPrice } from "../utils/formatPrice.js";

const PAYMENT_STATUS_LABELS = {
  PAID: "Paid",
  PENDING: "Pending",
  CANCELLED: "Cancelled",
  FAILED: "Failed",
};

const FULFILLMENT_STATUS_LABELS = {
  UNFULFILLED: "Unfulfilled",
  PROCESSING: "Processing",
  SHIPPED: "Shipped",
  DELIVERED: "Delivered",
};

const TRACKING_STEPS = [
  { status: "ORDER_PLACED", title: "Order placed" },
  { status: "PROCESSING", title: "Processing" },
  { status: "SHIPPED", title: "Shipped" },
  { status: "DELIVERED", title: "Delivered" },
];

function formatOrderDate(value) {
  if (!value) return "";
  return new Date(value).toLocaleString();
}

function getActiveTrackingStep(status) {
  return {
    UNFULFILLED: 1,
    PROCESSING: 1,
    SHIPPED: 2,
    DELIVERED: 3,
  }[status] ?? 1;
}

export default function OrdersDrawer({
  open,
  ordersPage,
  loading,
  error,
  onClose,
  onRefresh,
  onPageChange,
  onAuthError,
}) {
  const [expandedOrderId, setExpandedOrderId] = useState(null);
  const [trackingOrderId, setTrackingOrderId] = useState(null);
  const [orderDetails, setOrderDetails] = useState({});
  const [detailLoadingId, setDetailLoadingId] = useState(null);
  const [detailError, setDetailError] = useState("");

  useEffect(() => {
    if (!open) return undefined;

    function handleKeyDown(event) {
      if (event.key === "Escape") onClose();
    }

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [open, onClose]);

  useEffect(() => {
    if (!open) {
      setExpandedOrderId(null);
      setTrackingOrderId(null);
      setDetailError("");
    }
  }, [open]);

  if (!open) return null;

  const orders = ordersPage?.items || [];

  async function toggleOrderDetails(orderId) {
    if (expandedOrderId === orderId) {
      setExpandedOrderId(null);
      setDetailError("");
      return;
    }

    setExpandedOrderId(orderId);
    setDetailError("");
    if (orderDetails[orderId]) return;

    setDetailLoadingId(orderId);
    try {
      const detail = await getMyOrder(orderId);
      setOrderDetails((current) => ({ ...current, [orderId]: detail }));
    } catch (requestError) {
      if (onAuthError && onAuthError(requestError)) return;
      setDetailError(requestError.message);
    } finally {
      setDetailLoadingId(null);
    }
  }

  return (
    <div
      className="cart-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <aside
        className="cart-drawer orders-drawer"
        role="dialog"
        aria-modal="true"
        aria-labelledby="orders-title"
        aria-busy={loading}
      >
        <div className="cart-drawer__heading">
          <div>
            <span className="section-eyebrow">YOUR ACCOUNT ORDERS</span>
            <h2 id="orders-title">Order history</h2>
          </div>
          <div className="orders-drawer__heading-actions">
            <button
              className="orders-refresh-button"
              type="button"
              onClick={onRefresh}
              disabled={loading}
            >
              {loading ? "Loading…" : "Refresh"}
            </button>
            <button
              className="product-dialog__close"
              type="button"
              aria-label="Close order history"
              onClick={onClose}
              autoFocus
            >
              ×
            </button>
          </div>
        </div>

        {error && <p className="cart-message cart-message--error" role="alert">{error}</p>}

        {loading && (
          <div className="dialog-state" role="status">Loading your orders…</div>
        )}

        {!loading && !error && orders.length === 0 ? (
          <div className="cart-empty">
            <span aria-hidden="true">□</span>
            <h3>No orders yet</h3>
            <p>Once you complete checkout, your orders and delivery status will appear here.</p>
          </div>
        ) : (
          !loading && orders.length > 0 && (
            <>
              <p className="cart-count" aria-live="polite">
                {ordersPage.totalElements} {ordersPage.totalElements === 1 ? "order" : "orders"}
              </p>
              <ul className="order-list">
                {orders.map((order) => {
                  const isExpanded = expandedOrderId === order.id;
                  const detail = orderDetails[order.id];
                  return (
                    <li className="order-card" key={order.id}>
                      <div className="order-card__top">
                        <div>
                          <h3>Order #{order.id}</h3>
                          <span className="order-card__date">{formatOrderDate(order.createdAt)}</span>
                        </div>
                        <strong className="order-card__total">
                          {formatPrice((order.amountPaise || 0) / 100)}
                        </strong>
                      </div>

                      <div className="order-card__statuses">
                        <span className={`order-badge order-badge--${String(order.paymentStatus || "").toLowerCase()}`}>
                          Payment: {PAYMENT_STATUS_LABELS[order.paymentStatus] || order.paymentStatus}
                        </span>
                        {order.paymentStatus === "PAID" && (
                          <span className="order-badge order-badge--fulfillment">
                            {FULFILLMENT_STATUS_LABELS[order.fulfillmentStatus] || order.fulfillmentStatus}
                          </span>
                        )}
                      </div>

                      {order.promotionCode && (
                        <p className="order-card__promo">
                          Promo {order.promotionCode} · Saved {formatPrice((order.discountPaise || 0) / 100)}
                        </p>
                      )}

                      <div className="order-card__actions">
                        {order.paymentStatus === "PAID" && (
                          <button
                            className="order-card__toggle"
                            type="button"
                            aria-expanded={trackingOrderId === order.id}
                            aria-controls={`order-tracking-${order.id}`}
                            onClick={() => setTrackingOrderId(
                              trackingOrderId === order.id ? null : order.id,
                            )}
                          >
                            {trackingOrderId === order.id ? "Hide tracking" : "Track order"}
                          </button>
                        )}
                        <button
                          className="order-card__toggle"
                          type="button"
                          aria-expanded={isExpanded}
                          onClick={() => toggleOrderDetails(order.id)}
                        >
                          {isExpanded ? "Hide items" : "View items"}
                        </button>
                      </div>

                      {trackingOrderId === order.id && order.paymentStatus === "PAID" && (
                        <section
                          className="order-tracking"
                          id={`order-tracking-${order.id}`}
                          aria-label={`Tracking for order ${order.id}`}
                        >
                          <h4>Delivery progress</h4>
                          <ol className="order-tracking__steps">
                            {TRACKING_STEPS.map((step, index) => {
                              const activeStep = getActiveTrackingStep(order.fulfillmentStatus);
                              const isComplete = index < activeStep;
                              const isCurrent = index === activeStep;
                              const stepClass = isComplete
                                ? "order-tracking__step--complete"
                                : isCurrent
                                  ? "order-tracking__step--current"
                                  : "";
                              return (
                                <li className={`order-tracking__step ${stepClass}`} key={step.status}>
                                  <span className="order-tracking__marker" aria-hidden="true" />
                                  <div>
                                    <strong>{step.title}</strong>
                                    {index === 0 && <span>{formatOrderDate(order.createdAt)}</span>}
                                    {step.status === "PROCESSING" && order.fulfillmentStatus === "UNFULFILLED" && (
                                      <span>Waiting for fulfillment to begin</span>
                                    )}
                                    {step.status === "PROCESSING" && order.fulfillmentStatus === "PROCESSING" && (
                                      <span>Your order is being prepared</span>
                                    )}
                                    {step.status === "SHIPPED" && order.fulfillmentStatus === "SHIPPED" && (
                                      <span>Your package is on the way</span>
                                    )}
                                    {step.status === "DELIVERED" && order.fulfillmentStatus === "DELIVERED" && (
                                      <span>Package delivered</span>
                                    )}
                                  </div>
                                </li>
                              );
                            })}
                          </ol>
                          {order.fulfillmentUpdatedAt ? (
                            <p className="order-tracking__updated">
                              Last status update: {formatOrderDate(order.fulfillmentUpdatedAt)}
                            </p>
                          ) : (
                            <p className="order-tracking__updated">
                              Tracking will update when fulfillment begins.
                            </p>
                          )}
                        </section>
                      )}

                      {isExpanded && (
                        <div className="order-card__items">
                          {detailLoadingId === order.id && (
                            <p className="cart-disclaimer">Loading items…</p>
                          )}
                          {detailError && detailLoadingId === null && !detail && (
                            <p className="cart-message cart-message--error" role="alert">{detailError}</p>
                          )}
                          {detail?.shippingAddress && (
                            <div className="order-card__shipping">
                              <strong>Deliver to: {detail.shippingAddress.fullName}</strong>
                              <span>
                                {detail.shippingAddress.addressLine1}
                                {detail.shippingAddress.addressLine2 ? `, ${detail.shippingAddress.addressLine2}` : ""},{" "}
                                {detail.shippingAddress.city}, {detail.shippingAddress.state} – {detail.shippingAddress.pincode}
                              </span>
                              <span>Phone: {detail.shippingAddress.phoneNumber} ({detail.shippingAddress.addressType})</span>
                            </div>
                          )}
                          {detail?.items && (
                            <ul>
                              {detail.items.map((item, index) => (
                                <li key={`${item.productId}-${index}`}>
                                  <span>{item.quantity} × {item.productName}</span>
                                  <strong>{formatPrice(item.lineTotal)}</strong>
                                </li>
                              ))}
                            </ul>
                          )}
                        </div>
                      )}
                    </li>
                  );
                })}
              </ul>

              {ordersPage.totalPages > 1 && (
                <nav className="orders-pagination" aria-label="Orders pagination">
                  <button
                    type="button"
                    disabled={ordersPage.page <= 0}
                    onClick={() => onPageChange(ordersPage.page - 1)}
                  >
                    Previous
                  </button>
                  <span>
                    Page {ordersPage.page + 1} of {ordersPage.totalPages}
                  </span>
                  <button
                    type="button"
                    disabled={ordersPage.page + 1 >= ordersPage.totalPages}
                    onClick={() => onPageChange(ordersPage.page + 1)}
                  >
                    Next
                  </button>
                </nav>
              )}
            </>
          )
        )}
      </aside>
    </div>
  );
}
