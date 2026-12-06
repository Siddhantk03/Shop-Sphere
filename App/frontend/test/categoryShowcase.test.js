import assert from "node:assert/strict";
import test from "node:test";
import { getCategoryShowcaseItems } from "../src/utils/categoryShowcase.js";

test("category cards use the five fashion titles and preserve backend category IDs", () => {
  const categories = [
    { id: 15, name: "watch", slug: "watches" },
    { id: 11, name: "shoes", slug: "shoes" },
    { id: 14, name: "sunglass", slug: "sunglasses" },
    { id: 12, name: "pant", slug: "pants-bottomwear" },
    { id: 13, name: "shirt", slug: "shirts" },
    { id: 16, name: "lighting", slug: "lighting" },
  ];

  const cards = getCategoryShowcaseItems(categories);

  assert.deepEqual(cards.map(({ name }) => name), [
    "Shoes",
    "Pants / Bottomwear",
    "Shirts",
    "Sunglasses",
    "Watches",
  ]);
  assert.deepEqual(cards.map(({ id }) => id), [11, 12, 13, 14, 15]);
  assert.deepEqual(cards.map(({ imageUrl }) => imageUrl), [
    "https://cdn.dummyjson.com/product-images/mens-shoes/nike-air-jordan-1-red-and-black/thumbnail.webp",
    "/images/category-placeholder.svg",
    "https://image.hm.com/assets/hm/f1/b8/f1b8308f0756851db110ccfcb198c0f6a34cc9d7.jpg?imwidth=396",
    "https://cdn.dummyjson.com/product-images/sunglasses/black-sun-glasses/thumbnail.webp",
    "https://cdn.dummyjson.com/product-images/mens-watches/rolex-submariner-watch/thumbnail.webp",
  ]);
});
