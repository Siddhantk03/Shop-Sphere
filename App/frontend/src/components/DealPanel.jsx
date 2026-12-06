import ProductCard from "./ProductCard.jsx";

export default function DealPanel({ group, products, onProductSelect }) {
  return (
    <article className="deal-panel">
      <div className="deal-panel__heading">
        <h3>{group.title}</h3>
        <span className="deal-panel__tag">Sample grouping</span>
      </div>
      <div className="deal-panel__products">
        {products.map(({ product, discount }) => (
          <ProductCard
            key={`${group.id}-${product.id}`}
            product={product}
            onSelect={onProductSelect}
            compact
            sampleDiscount={discount}
          />
        ))}
      </div>
      <p className="deal-panel__note">Sample discount badge · no discount is applied to the price.</p>
    </article>
  );
}
