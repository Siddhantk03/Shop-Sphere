import { useEffect, useState } from "react";
import { formatPrice } from "../utils/formatPrice.js";

export default function ProductCard({
  product,
  onSelect,
  onAddToCart,
  cartQuantity = 0,
  compact = false,
  sampleDiscount,
}) {
  const inStock = product.stockQuantity > 0;
  const [image, setImage] = useState(product.imageUrl || "/images/product-placeholder.svg");

  useEffect(() => {
    setImage(product.imageUrl || "/images/product-placeholder.svg");
  }, [product.imageUrl]);

  return (
    <article className={`product-card ${compact ? "product-card--compact" : ""}`}>
      <button
        className="product-card__open"
        type="button"
        onClick={() => onSelect(product.id)}
        aria-label={`View details for ${product.name}`}
      >
        <span className="product-card__image">
          <img
            src={image}
            alt={image === product.imageUrl ? product.name : `Illustrated placeholder for ${product.name}`}
            loading="lazy"
            onError={() => setImage("/images/product-placeholder.svg")}
          />
          {sampleDiscount && (
            <span className="discount-badge">Sample {sampleDiscount}% off</span>
          )}
          {!compact && (
            <span className={`stock-badge ${inStock ? "stock-badge--available" : "stock-badge--empty"}`}>
              {inStock ? `${product.stockQuantity} in stock` : "Out of stock"}
            </span>
          )}
        </span>
        <span className="product-card__body">
          <span className="product-card__category">
            {product.categoryName || "ShopSphere selection"}
          </span>
          <span className="product-card__name">{product.name}</span>
          {!compact && (
            <span className="product-card__description">
              {product.description || "A considered pick for everyday living."}
            </span>
          )}
          <span className="product-card__footer">
            <span className="product-card__price">{formatPrice(product.price)}</span>
            <span className="product-card__detail">View details</span>
          </span>
          {sampleDiscount && (
            <span className="product-card__limited">Sample limited-time label</span>
          )}
        </span>
      </button>
      {(product.externalUrl || !compact) && (
        <div className="product-card__actions">
          {product.externalUrl && (
            <a
              className="product-card__external-link"
              href={product.externalUrl}
              target="_blank"
              rel="noopener noreferrer"
            >
              Shop at H&amp;M
            </a>
          )}
          {!compact && (
            <>
              <button
                className="button button--primary product-card__add"
                type="button"
                onClick={() => onAddToCart(product)}
                disabled={!inStock || cartQuantity >= product.stockQuantity}
              >
                {!inStock
                  ? "Out of stock"
                  : cartQuantity >= product.stockQuantity
                    ? "Stock limit reached"
                    : "Add to cart"}
              </button>
              {cartQuantity > 0 && (
                <span className="product-card__cart-quantity">
                  {cartQuantity} in cart
                </span>
              )}
            </>
          )}
        </div>
      )}
    </article>
  );
}
