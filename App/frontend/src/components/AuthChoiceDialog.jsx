import { getAuthPageUrl } from "../utils/authRoutes.js";

export default function AuthChoiceDialog({
  open,
  returnTo,
  productName,
  purpose = "cart",
  onClose,
}) {
  if (!open) return null;

  const isOrders = purpose === "orders";

  return (
    <div
      className="dialog-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <section
        className="auth-choice-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="auth-choice-title"
      >
        <button
          className="product-dialog__close"
          type="button"
          aria-label="Close sign-in choice"
          onClick={onClose}
          autoFocus
        >
          ×
        </button>
        <span className="section-eyebrow">YOUR SHOPSPHERE ACCOUNT</span>
        <h2 id="auth-choice-title">
          {isOrders ? "Sign in to view your orders" : "Sign in to add this to your cart"}
        </h2>
        <p>
          {isOrders
            ? "Sign in or create an account to view your order history and delivery status."
            : productName
              ? `Sign in or create an account before adding ${productName}.`
              : "Sign in or create an account to view and manage your cart."}
        </p>
        <div className="auth-choice-dialog__actions">
          <a className="button button--primary" href={getAuthPageUrl("login", returnTo)}>
            Log in
          </a>
          <a className="button button--secondary" href={getAuthPageUrl("register", returnTo)}>
            Create an account
          </a>
        </div>
      </section>
    </div>
  );
}
