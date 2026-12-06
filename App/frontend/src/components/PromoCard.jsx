export default function PromoCard({ promotion, onExplore }) {
  return (
    <article className={`promo-card promo-card--${promotion.theme}`}>
      <img className="promo-card__art" src={promotion.image} alt="" loading="lazy" />
      <div className="promo-card__shade" />
      <div className="promo-card__copy">
        <span className="promo-card__eyebrow">{promotion.eyebrow}</span>
        <h2>{promotion.title}</h2>
        <p>{promotion.description}</p>
        <a
          className="promo-card__link"
          href="#products"
          onClick={() => {
            if (onExplore) onExplore(promotion);
          }}
        >
          {promotion.action}
          <span aria-hidden="true">→</span>
        </a>
      </div>
      <span className="promo-card__sample">Seasonal edit</span>
    </article>
  );
}
