import { useEffect, useState } from "react";
import { getCategoryShowcaseItems } from "../utils/categoryShowcase.js";

const fallbackImage = "/images/category-placeholder.svg";

function CategoryTile({ category, selected, onSelect }) {
  const [image, setImage] = useState(category.imageUrl || fallbackImage);

  useEffect(() => {
    setImage(category.imageUrl || fallbackImage);
  }, [category.imageUrl]);

  return (
    <button
      className={`category-tile ${selected ? "category-tile--selected" : ""}`}
      type="button"
      aria-pressed={selected}
      onClick={() => onSelect(category.id)}
    >
      <img
        src={image}
        alt=""
        loading="lazy"
        onError={() => setImage((current) => current === fallbackImage ? current : fallbackImage)}
      />
      <span>{category.name}</span>
    </button>
  );
}

export default function CategoryShowcase({ categories, selectedCategoryId, onSelectCategory }) {
  const categoryCards = getCategoryShowcaseItems(categories);
  if (categoryCards.length === 0) return null;

  return (
    <section className="category-showcase" aria-labelledby="category-showcase-title">
      <div className="section-heading">
        <div>
          <span className="section-eyebrow">BROWSE THE CATALOG</span>
          <h2 id="category-showcase-title">Shop by category</h2>
        </div>
        <span className="section-caption">{categoryCards.length} collections</span>
      </div>
      <div className="category-showcase__row" tabIndex={0} aria-label="Scrollable product categories">
        {categoryCards.map((category) => (
          <CategoryTile
            key={category.id}
            category={category}
            selected={String(selectedCategoryId) === String(category.id)}
            onSelect={onSelectCategory}
          />
        ))}
      </div>
    </section>
  );
}
