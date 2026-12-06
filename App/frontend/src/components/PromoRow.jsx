import { useRef } from "react";
import PromoCard from "./PromoCard.jsx";

export default function PromoRow({ promotions, featuredProduct, onSelectPromotion }) {
  const rowRef = useRef(null);

  function scrollRow(direction) {
    rowRef.current?.scrollBy({
      left: direction * Math.round(rowRef.current.clientWidth * 0.72),
      behavior: "smooth",
    });
  }

  return (
    <section className="promo-section" aria-labelledby="promotions-title">
      <div className="fashion-hero">
        <div className="fashion-hero__copy">
          <span className="section-eyebrow">THE NEW SHOPSPHERE EDIT</span>
          <h1 id="promotions-title">Find clothes that match your style</h1>
          <p>Everyday pieces, thoughtful details, and new favorites for your wardrobe.</p>
          <a className="fashion-hero__button" href="#products">Shop collection</a>
        </div>
        <div className="fashion-hero__image">
          <img
            src={featuredProduct?.imageUrl || "blob:https://gemini.google.com/7358b99d-cbc1-4e8f-ae33-15fa6539b92b"}
            alt={featuredProduct?.name || "Selected ShopSphere product"}
            onError={(event) => {
              if (event.currentTarget.src.endsWith("blob:https://gemini.google.com/7358b99d-cbc1-4e8f-ae33-15fa6539b92b")) return;
              event.currentTarget.alt = "";
              event.currentTarget.src = "blob:https://gemini.google.com/7358b99d-cbc1-4e8f-ae33-15fa6539b92b";
            }}
          />
        </div>
      </div>
      <div className="section-heading promo-section__heading">
        <div>
          <span className="section-eyebrow">CURATED FOR YOU</span>
          <h2>Explore the edit</h2>
        </div>
        <div className="scroll-controls" aria-label="Promotional cards">
          <button type="button" aria-label="Scroll promotions left" onClick={() => scrollRow(-1)}>
            <span aria-hidden="true">←</span>
          </button>
          <button type="button" aria-label="Scroll promotions right" onClick={() => scrollRow(1)}>
            <span aria-hidden="true">→</span>
          </button>
        </div>
      </div>
      <div className="promo-row" ref={rowRef} tabIndex={0} aria-label="Seasonal promotional cards">
        {promotions.map((promotion) => (
          <PromoCard
            key={promotion.id}
            promotion={promotion}
            onExplore={onSelectPromotion}
          />
        ))}
      </div>
      <p className="promo-disclaimer">Seasonal inspiration. Product prices and availability come from the live catalog.</p>
    </section>
  );
}
