import assert from "node:assert/strict";
import test from "node:test";
import { filterFashionCatalog } from "../src/utils/fashionCatalog.js";

test("the storefront keeps only the configured fashion categories", () => {
  const categories = [
    { id: 1, name: "shirt", slug: "shirts" },
    { id: 2, name: "pant", slug: "pants-bottomwear" },
    { id: 3, name: "Electronics" },
    { id: 4, name: "Shoes", slug: "shoes" },
  ];
  const products = [
    { id: 1, categoryId: 1, categoryName: "Shirt" },
    { id: 2, categoryId: 2, categoryName: null },
    { id: 3, categoryId: 3, categoryName: "Electronics" },
    { id: 4, categoryId: null, categoryName: "watch" },
  ];

  const catalog = filterFashionCatalog(products, categories);

  assert.deepEqual(catalog.categories.map(({ name }) => name), ["shirt", "pant"]);
  assert.deepEqual(catalog.products.map(({ id }) => id), [1, 2, 4]);
});
