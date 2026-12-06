import { useEffect, useMemo, useState } from "react";
import { createAddress, getAddresses } from "../services/addressService.js";
import { formatPrice } from "../utils/formatPrice.js";

const EMPTY_FORM = {
  fullName: "",
  phoneNumber: "",
  pincode: "",
  addressLine1: "",
  addressLine2: "",
  city: "",
  state: "",
  addressType: "HOME",
  isDefault: false,
};

function validateAddressForm(form) {
  const errors = {};
  if (!form.fullName.trim()) errors.fullName = "Full name is required.";
  if (!/^[0-9]{10}$/.test(form.phoneNumber.trim())) {
    errors.phoneNumber = "Enter a valid 10-digit phone number.";
  }
  if (!/^[1-9][0-9]{5}$/.test(form.pincode.trim())) {
    errors.pincode = "Enter a valid 6-digit pincode.";
  }
  if (!form.addressLine1.trim()) errors.addressLine1 = "Address line 1 is required.";
  if (!form.city.trim()) errors.city = "City is required.";
  if (!form.state.trim()) errors.state = "State is required.";
  if (!["HOME", "WORK"].includes(form.addressType)) {
    errors.addressType = "Select Home or Work.";
  }
  return errors;
}

export default function CheckoutModal({
  open,
  cart,
  csrfToken,
  ensureCsrfToken,
  promotionCode,
  onPromotionCodeChange,
  checkoutLoading,
  error: externalError,
  onClose,
  onProceedToPayment,
  onAuthError,
}) {
  const [step, setStep] = useState("address");
  const [addresses, setAddresses] = useState([]);
  const [selectedAddressId, setSelectedAddressId] = useState(null);
  const [loadingAddresses, setLoadingAddresses] = useState(false);
  const [showNewForm, setShowNewForm] = useState(false);
  const [form, setForm] = useState(EMPTY_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [savingAddress, setSavingAddress] = useState(false);
  const [localError, setLocalError] = useState("");

  useEffect(() => {
    if (!open) return undefined;

    function handleKeyDown(event) {
      if (event.key === "Escape" && !checkoutLoading) onClose();
    }

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [open, checkoutLoading, onClose]);

  useEffect(() => {
    if (!open) return undefined;
    let active = true;
    setStep("address");
    setLocalError("");
    setFieldErrors({});
    setLoadingAddresses(true);

    getAddresses()
      .then((list) => {
        if (!active) return;
        setAddresses(list);
        const preferred = list.find((item) => item.isDefault) || list[0] || null;
        setSelectedAddressId(preferred ? preferred.id : null);
        setShowNewForm(list.length === 0);
      })
      .catch((requestError) => {
        if (!active) return;
        if (onAuthError && onAuthError(requestError)) return;
        setLocalError(requestError.message);
      })
      .finally(() => {
        if (active) setLoadingAddresses(false);
      });

    return () => {
      active = false;
    };
  }, [open]);

  const selectedAddress = useMemo(
    () => addresses.find((address) => String(address.id) === String(selectedAddressId)) || null,
    [addresses, selectedAddressId],
  );

  if (!open) return null;

  async function handleSaveAddress(event) {
    event.preventDefault();
    const errors = validateAddressForm(form);
    setFieldErrors(errors);
    setLocalError("");
    if (Object.keys(errors).length > 0) return;

    setSavingAddress(true);
    try {
      const token = csrfToken || (await ensureCsrfToken());
      const saved = await createAddress(form, token);
      setAddresses((current) => {
        const updated = saved.isDefault
          ? current.map((item) => ({ ...item, isDefault: false }))
          : current;
        return [saved, ...updated];
      });
      setSelectedAddressId(saved.id);
      setForm(EMPTY_FORM);
      setFieldErrors({});
      setShowNewForm(false);
    } catch (requestError) {
      if (onAuthError && onAuthError(requestError)) return;
      setLocalError(requestError.message);
    } finally {
      setSavingAddress(false);
    }
  }

  function continueToSummary() {
    if (!selectedAddress) {
      setLocalError("Please select or save a delivery address before continuing.");
      return;
    }
    setLocalError("");
    setStep("summary");
  }

  function handlePaymentClick() {
    if (!selectedAddress) {
      setLocalError("Please select a delivery address before proceeding to payment.");
      setStep("address");
      return;
    }
    setLocalError("");
    onProceedToPayment(selectedAddress.id);
  }

  const displayError = localError || externalError;

  return (
    <div
      className="dialog-backdrop checkout-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !checkoutLoading) onClose();
      }}
    >
      <section
        className="checkout-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="checkout-modal-title"
        aria-busy={loadingAddresses || savingAddress || checkoutLoading}
      >
        <div className="checkout-modal__header">
          <div>
            <span className="section-eyebrow">SECURE CHECKOUT</span>
            <h2 id="checkout-modal-title">
              {step === "address" ? "Select delivery address" : "Order summary & confirmation"}
            </h2>
          </div>
          <button
            className="product-dialog__close"
            type="button"
            aria-label="Close checkout"
            onClick={onClose}
            disabled={checkoutLoading}
          >
            ×
          </button>
        </div>

        <ol className="checkout-steps" aria-label="Checkout steps">
          <li className={step === "address" ? "is-active" : "is-complete"}>
            <span>1</span>
            <span>Delivery Address</span>
          </li>
          <li className={step === "summary" ? "is-active" : ""}>
            <span>2</span>
            <span>Order Summary</span>
          </li>
          <li>
            <span>3</span>
            <span>Payment</span>
          </li>
        </ol>

        {displayError && (
          <p className="cart-message cart-message--error" role="alert">
            {displayError}
          </p>
        )}

        {step === "address" ? (
          <div className="checkout-step-body">
            {loadingAddresses ? (
              <div className="dialog-state" role="status">Loading saved addresses…</div>
            ) : (
              <>
                {addresses.length > 0 && (
                  <div className="address-list" role="radiogroup" aria-label="Saved delivery addresses">
                    {addresses.map((address) => {
                      const isSelected = String(address.id) === String(selectedAddressId);
                      return (
                        <label
                          key={address.id}
                          className={`address-card ${isSelected ? "address-card--selected" : ""}`}
                        >
                          <input
                            type="radio"
                            name="deliveryAddress"
                            checked={isSelected}
                            onChange={() => {
                              setSelectedAddressId(address.id);
                              setLocalError("");
                            }}
                          />
                          <div className="address-card__content">
                            <div className="address-card__top">
                              <strong>{address.fullName}</strong>
                              <span className="address-badge">{address.addressType}</span>
                              {address.isDefault && (
                                <span className="address-badge address-badge--default">Default</span>
                              )}
                            </div>
                            <p>
                              {address.addressLine1}
                              {address.addressLine2 ? `, ${address.addressLine2}` : ""}
                            </p>
                            <p>
                              {address.city}, {address.state} – {address.pincode}
                            </p>
                            <span className="address-card__phone">Phone: {address.phoneNumber}</span>
                          </div>
                        </label>
                      );
                    })}
                  </div>
                )}

                <div className="address-add-toggle">
                  <button
                    className="button button--secondary"
                    type="button"
                    onClick={() => {
                      setShowNewForm((visible) => !visible);
                      setFieldErrors({});
                      setLocalError("");
                    }}
                  >
                    {showNewForm && addresses.length > 0 ? "Hide new address form" : "+ Add New Address"}
                  </button>
                </div>

                {showNewForm && (
                  <form className="address-form" onSubmit={handleSaveAddress} noValidate>
                    <div className="address-form__grid">
                      <label>
                        <span>Full name *</span>
                        <input
                          type="text"
                          value={form.fullName}
                          onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                          maxLength={100}
                          required
                        />
                        {fieldErrors.fullName && <small className="field-error">{fieldErrors.fullName}</small>}
                      </label>

                      <label>
                        <span>Phone number (10 digits) *</span>
                        <input
                          type="tel"
                          inputMode="numeric"
                          maxLength={10}
                          placeholder="9876543210"
                          value={form.phoneNumber}
                          onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })}
                          required
                        />
                        {fieldErrors.phoneNumber && <small className="field-error">{fieldErrors.phoneNumber}</small>}
                      </label>

                      <label>
                        <span>Pincode (6 digits) *</span>
                        <input
                          type="text"
                          inputMode="numeric"
                          maxLength={6}
                          placeholder="560001"
                          value={form.pincode}
                          onChange={(e) => setForm({ ...form, pincode: e.target.value })}
                          required
                        />
                        {fieldErrors.pincode && <small className="field-error">{fieldErrors.pincode}</small>}
                      </label>

                      <label>
                        <span>Address type *</span>
                        <select
                          value={form.addressType}
                          onChange={(e) => setForm({ ...form, addressType: e.target.value })}
                        >
                          <option value="HOME">Home</option>
                          <option value="WORK">Work</option>
                        </select>
                        {fieldErrors.addressType && <small className="field-error">{fieldErrors.addressType}</small>}
                      </label>

                      <label className="address-form__wide">
                        <span>Address line 1 *</span>
                        <input
                          type="text"
                          value={form.addressLine1}
                          onChange={(e) => setForm({ ...form, addressLine1: e.target.value })}
                          maxLength={200}
                          placeholder="House / Flat No., Building, Street"
                          required
                        />
                        {fieldErrors.addressLine1 && <small className="field-error">{fieldErrors.addressLine1}</small>}
                      </label>

                      <label className="address-form__wide">
                        <span>Address line 2 (optional)</span>
                        <input
                          type="text"
                          value={form.addressLine2}
                          onChange={(e) => setForm({ ...form, addressLine2: e.target.value })}
                          maxLength={200}
                          placeholder="Landmark, Area"
                        />
                      </label>

                      <label>
                        <span>City *</span>
                        <input
                          type="text"
                          value={form.city}
                          onChange={(e) => setForm({ ...form, city: e.target.value })}
                          maxLength={100}
                          required
                        />
                        {fieldErrors.city && <small className="field-error">{fieldErrors.city}</small>}
                      </label>

                      <label>
                        <span>State *</span>
                        <input
                          type="text"
                          value={form.state}
                          onChange={(e) => setForm({ ...form, state: e.target.value })}
                          maxLength={100}
                          required
                        />
                        {fieldErrors.state && <small className="field-error">{fieldErrors.state}</small>}
                      </label>
                    </div>

                    <label className="address-form__checkbox">
                      <input
                        type="checkbox"
                        checked={form.isDefault}
                        onChange={(e) => setForm({ ...form, isDefault: e.target.checked })}
                      />
                      <span>Make this my default delivery address</span>
                    </label>

                    <button
                      className="button button--primary"
                      type="submit"
                      disabled={savingAddress}
                    >
                      {savingAddress ? "Saving address…" : "Save and use this address"}
                    </button>
                  </form>
                )}

                <div className="checkout-actions">
                  <button
                    className="button button--secondary"
                    type="button"
                    onClick={onClose}
                  >
                    Back to cart
                  </button>
                  <button
                    className="button button--primary"
                    type="button"
                    onClick={continueToSummary}
                    disabled={!selectedAddress || savingAddress}
                  >
                    Continue to Order Summary
                  </button>
                </div>
              </>
            )}
          </div>
        ) : (
          <div className="checkout-step-body">
            {selectedAddress && (
              <div className="checkout-summary-address">
                <div>
                  <span className="section-eyebrow">DELIVERING TO</span>
                  <strong>
                    {selectedAddress.fullName} · {selectedAddress.addressType}
                  </strong>
                  <p>
                    {selectedAddress.addressLine1}
                    {selectedAddress.addressLine2 ? `, ${selectedAddress.addressLine2}` : ""},{" "}
                    {selectedAddress.city}, {selectedAddress.state} – {selectedAddress.pincode}
                  </p>
                  <small>Phone: {selectedAddress.phoneNumber}</small>
                </div>
                <button
                  className="text-button"
                  type="button"
                  onClick={() => {
                    setStep("address");
                    setLocalError("");
                  }}
                  disabled={checkoutLoading}
                >
                  Change address
                </button>
              </div>
            )}

            <ul className="checkout-summary-items">
              {cart.items.map((item) => (
                <li key={item.productId}>
                  <span>
                    {item.quantity} × {item.productName}
                  </span>
                  <strong>{formatPrice(item.lineTotal)}</strong>
                </li>
              ))}
            </ul>

            <div className="cart-subtotal">
              <span>Order subtotal ({cart.itemCount} {cart.itemCount === 1 ? "item" : "items"})</span>
              <strong>{formatPrice(cart.subtotal)}</strong>
            </div>

            <label className="promotion-code">
              <span>Promotion code (optional)</span>
              <input
                type="text"
                autoComplete="off"
                maxLength={32}
                value={promotionCode}
                onChange={(e) => onPromotionCodeChange(e.target.value)}
                disabled={checkoutLoading || cart.checkoutPending}
              />
            </label>

            <div className="checkout-actions">
              <button
                className="button button--secondary"
                type="button"
                onClick={() => setStep("address")}
                disabled={checkoutLoading}
              >
                Back
              </button>
              <button
                className="cart-checkout-button checkout-pay-button"
                type="button"
                onClick={handlePaymentClick}
                disabled={!selectedAddress || checkoutLoading || cart.items.length === 0}
              >
                {checkoutLoading ? "Connecting to Razorpay…" : "Proceed to Payment"}
              </button>
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
