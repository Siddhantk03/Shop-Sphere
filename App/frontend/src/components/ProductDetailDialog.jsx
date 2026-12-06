import { useEffect, useState } from "react";
import { getProductById } from "../services/productService.js";
import { formatPrice } from "../utils/formatPrice.js";

export default function ProductDetailDialog({
  productId,
  onClose,
  onAddToCart,
  onBuyNow,
  cartQuantity = 0,
}) {
  const [product, setProduct] = useState(null);
  const [image, setImage] = useState("/images/product-placeholder.svg");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    setProduct(null);
    setImage("/images/product-placeholder.svg");
    setError("");
    setLoading(true);

    getProductById(productId)
      .then((result) => {
        if (active) {
          setProduct(result);
          setImage(result.imageUrl || "/images/product-placeholder.svg");
        }
      })
      .catch((requestError) => {
        if (active) setError(requestError.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [productId]);

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === "Escape") onClose();
    }

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [onClose]);

  return (
    <div
      className="dialog-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <section
        className="product-dialog"
        role="dialog"
        aria-modal="true"
        aria-label="Product details"
        aria-busy={loading}
      >
        <button
          className="product-dialog__close"
          type="button"
          aria-label="Close product details"
          onClick={onClose}
          autoFocus
        >
          ×
        </button>
        {loading && <p className="dialog-state" role="status">Loading product details…</p>}
        {!loading && error && <p className="dialog-state dialog-state--error" role="alert">{error}</p>}
        {!loading && product && (
          <div className="product-dialog__content">
            <img
              className="product-dialog__image"
              src={image}
              alt={image === product.imageUrl ? product.name : `Illustrated placeholder for ${product.name}`}
              onError={() => setImage("/images/product-placeholder.svg")}
            />
            <div className="product-dialog__copy">
              <span className="section-eyebrow">{product.categoryName || "ShopSphere selection"}</span>
              <h2 id="product-dialog-title">{product.name}</h2>
              <p>{product.description || "A considered pick for everyday living."}</p>
              <strong className="product-dialog__price">{formatPrice(product.price)}</strong>
              <span className={`detail-stock ${product.stockQuantity > 0 ? "detail-stock--available" : ""}`}>
                {product.stockQuantity > 0
                  ? `${product.stockQuantity} available`
                  : "Currently out of stock"}
              </span>
              {product.externalUrl && (
                <a
                  className="product-dialog__external-link"
                  href={product.externalUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  Shop at H&amp;M
                </a>
              )}
              <div className="product-dialog__actions">
                <button
                  className="button button--primary product-dialog__add"
                  type="button"
                  onClick={() => onAddToCart(product)}
                  disabled={product.stockQuantity <= 0 || cartQuantity >= product.stockQuantity}
                >
                  {product.stockQuantity <= 0
                    ? "Out of stock"
                    : cartQuantity >= product.stockQuantity
                      ? "Stock limit reached"
                      : "Add to cart"}
                </button>
                {onBuyNow && product.stockQuantity > 0 && (
                  <button
                    className="button button--secondary product-dialog__buy-now"
                    type="button"
                    onClick={() => onBuyNow(product)}
                  >
                    Buy Now
                  </button>
                )}
              </div>
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
