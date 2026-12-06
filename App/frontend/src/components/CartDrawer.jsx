import { useEffect } from "react";
import { formatPrice } from "../utils/formatPrice.js";

export default function CartDrawer({
  open,
  cart,
  loading,
  checkoutLoading,
  error,
  notice,
  promotionCode,
  onPromotionCodeChange,
  onClose,
  onIncrease,
  onDecrease,
  onRemove,
  onCheckout,
  onCancelPendingCheckout,
}) {
  useEffect(() => {
    if (!open) return undefined;

    function handleKeyDown(event) {
      if (event.key === "Escape") onClose();
    }

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div
      className="cart-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <aside
        className="cart-drawer"
        role="dialog"
        aria-modal="true"
        aria-labelledby="cart-title"
        aria-busy={loading || checkoutLoading}
      >
        <div className="cart-drawer__heading">
          <div>
            <span className="section-eyebrow">YOUR ACCOUNT CART</span>
            <h2 id="cart-title">Shopping cart</h2>
          </div>
          <button
            className="product-dialog__close"
            type="button"
            aria-label="Close shopping cart"
            onClick={onClose}
            autoFocus
          >
            ×
          </button>
        </div>

        {error && <p className="cart-message cart-message--error" role="alert">{error}</p>}
        {notice && <p className="cart-message" role="status">{notice}</p>}

        {loading && (
          <div className="dialog-state" role="status">Updating your cart…</div>
        )}

        {!loading && cart.items.length === 0 ? (
          <div className="cart-empty">
            <span aria-hidden="true">▱</span>
            <h3>Your cart is empty</h3>
            <p>Add products to keep them in the cart for your account.</p>
          </div>
        ) : (
          !loading && (
            <>
              <p className="cart-count" aria-live="polite">
                {cart.itemCount} {cart.itemCount === 1 ? "item" : "items"}
              </p>
              <ul className="cart-items">
                {cart.items.map((item) => (
                  <li className="cart-item" key={item.productId}>
                    <img
                      className="cart-item__image"
                      src={item.imageUrl || "/images/product-placeholder.svg"}
                      alt=""
                      loading="lazy"
                      onError={(event) => {
                        event.currentTarget.src = "/images/product-placeholder.svg";
                      }}
                    />
                    <div className="cart-item__details">
                      <h3>{item.productName}</h3>
                      <span>{formatPrice(item.price)} each</span>
                      <strong>{formatPrice(item.lineTotal)}</strong>
                      <div className="cart-item__controls" aria-label={`Quantity for ${item.productName}`}>
                        <button
                          type="button"
                          aria-label={`Decrease ${item.productName} quantity`}
                          onClick={() => onDecrease(item)}
                          disabled={loading || checkoutLoading || cart.checkoutPending}
                        >
                          −
                        </button>
                        <span aria-live="polite">{item.quantity}</span>
                        <button
                          type="button"
                          aria-label={`Increase ${item.productName} quantity`}
                          onClick={() => onIncrease(item)}
                          disabled={loading || checkoutLoading || cart.checkoutPending || item.quantity >= item.stockQuantity}
                        >
                          +
                        </button>
                        <button
                          className="cart-item__remove"
                          type="button"
                          onClick={() => onRemove(item)}
                          disabled={loading || checkoutLoading || cart.checkoutPending}
                        >
                          Remove
                        </button>
                      </div>
                    </div>
                  </li>
                ))}
              </ul>
              <div className="cart-subtotal">
                <span>Subtotal</span>
                <strong>{formatPrice(cart.subtotal)}</strong>
              </div>
              <label className="promotion-code">
                <span>Promotion code</span>
                <input
                  type="text"
                  autoComplete="off"
                  maxLength={32}
                  value={promotionCode}
                  onChange={(event) => onPromotionCodeChange(event.target.value)}
                  disabled={checkoutLoading || cart.checkoutPending}
                  aria-describedby="promotion-code-hint"
                />
              </label>
              <p className="cart-disclaimer" id="promotion-code-hint">
                Any code is validated securely against your account and cart at checkout.
              </p>
              {cart.checkoutPending && (
                <p className="cart-disclaimer" role="status">
                  A checkout is already open. Complete it or close it before editing your cart.
                </p>
              )}
              <button
                className="cart-checkout-button"
                type="button"
                onClick={onCheckout}
                disabled={loading || checkoutLoading}
              >
                {checkoutLoading
                  ? "Connecting to secure checkout…"
                  : cart.checkoutPending
                    ? "Resume secure checkout"
                    : "Proceed to Checkout"}
              </button>
              {cart.checkoutPending && onCancelPendingCheckout && (
                <button
                  className="cart-cancel-checkout-button"
                  type="button"
                  onClick={onCancelPendingCheckout}
                  disabled={loading || checkoutLoading}
                >
                  Cancel pending checkout
                </button>
              )}
              <p className="cart-disclaimer">
                Secure INR payment. Your cart is cleared only after payment is verified.
              </p>
            </>
          )
        )}
        {checkoutLoading && (
          <div className="dialog-state" role="status">
            Preparing your secure checkout…
          </div>
        )}
      </aside>
    </div>
  );
}
