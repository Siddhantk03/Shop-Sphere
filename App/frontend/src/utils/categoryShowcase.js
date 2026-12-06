import { categoryImages } from "../data/categoryImages.js";

export function getCategoryShowcaseItems(categories) {
  return categoryImages.flatMap((card) => {
    const category = categories.find((candidate) => candidate.name === card.categoryName);

    return category
      ? [{
        id: category.id,
        name: card.name,
        slug: card.slug,
        imageUrl: category.imageUrl || card.imageUrl,
      }]
      : [];
  });
}
