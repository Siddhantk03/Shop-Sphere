const FASHION_CATEGORY_NAMES = new Set(["shirt", "pant", "shoes", "sunglass", "watch"]);
const CATEGORY_NAME_BY_SLUG = new Map([
  ["shirts", "shirt"],
  ["pants-bottomwear", "pant"],
  ["shoes", "shoes"],
  ["sunglasses", "sunglass"],
  ["watches", "watch"],
]);

function isFashionCategory(name, slug = "") {
  const categoryName = String(name || "").trim();
  return FASHION_CATEGORY_NAMES.has(categoryName)
    || CATEGORY_NAME_BY_SLUG.get(String(slug || "").trim()) === categoryName;
}

export function filterFashionCatalog(products, categories) {
  const fashionCategories = categories.filter((category) => isFashionCategory(category.name, category.slug));
  const fashionCategoryIds = new Set(fashionCategories.map((category) => String(category.id)));
  return {
    categories: fashionCategories,
    products: products.filter((product) =>
      isFashionCategory(product.categoryName)
      || fashionCategoryIds.has(String(product.categoryId)),
    ),
  };
}
