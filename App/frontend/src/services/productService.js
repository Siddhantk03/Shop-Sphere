import { requestJson } from "./apiClient.js";

export async function getProducts(categoryId = null) {
  const query = categoryId === null ? "" : `?categoryId=${encodeURIComponent(categoryId)}`;
  const products = await requestJson(`/api/products${query}`);
  if (!Array.isArray(products)) {
    throw new Error("The product API returned an unexpected response.");
  }
  return products;
}

export async function getCategories() {
  const categories = await requestJson("/api/categories");
  if (!Array.isArray(categories)) {
    throw new Error("The category API returned an unexpected response.");
  }
  return categories;
}

export async function getProductById(id) {
  return requestJson(`/api/products/${encodeURIComponent(id)}`);
}
