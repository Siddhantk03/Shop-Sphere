import { sampleDealGroups } from "../data/sampleDealGroups.js";
import DealPanel from "./DealPanel.jsx";

export default function RecommendedDeals({ products, onProductSelect }) {
  const panels = sampleDealGroups
    .map((group, groupIndex) => {
      const start = groupIndex * 2;
      const entries = products.slice(start, start + 2);
      return {
        group,
        products: entries.map((product, index) => ({
          product,
          discount: group.sampleDiscounts[index],
        })),
      };
    })
    .filter((panel) => panel.products.length > 0);

  return (
    <section className="deals-section" id="recommended-deals" aria-labelledby="deals-title">
      <div className="section-heading">
        <div>
          <span className="section-eyebrow">A LITTLE SOMETHING SPECIAL</span>
          <h2 id="deals-title">Recommended deals for you</h2>
        </div>
        <span className="section-caption">Live catalog · sample campaign labels</span>
      </div>
      <p className="deals-disclaimer">
        Products and prices are from your catalog. Discount badges and groupings are illustrative only.
      </p>
      {panels.length > 0 ? (
        <div className="deal-grid">
          {panels.map(({ group, products: groupProducts }) => (
            <DealPanel
              key={group.id}
              group={group}
              products={groupProducts}
              onProductSelect={onProductSelect}
            />
          ))}
        </div>
      ) : (
        <div className="deals-empty">
          <div className="deals-empty__mark" aria-hidden="true">✳</div>
          <div>
            <h3>Deals will show up when your catalog has products</h3>
            <p>No sample products are shown as real inventory.</p>
          </div>
        </div>
      )}
    </section>
  );
}
