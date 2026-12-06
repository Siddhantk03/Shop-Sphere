import { requestJson } from "./apiClient.js";

export function getCart() {
  return requestJson("/api/cart");
}

export function addCartItem(productId, quantity, csrfToken) {
  return requestJson("/api/cart/items", {
    method: "POST",
    body: { productId, quantity },
    csrfToken,
  });
}

export function updateCartItem(productId, quantity, csrfToken) {
  return requestJson(`/api/cart/items/${encodeURIComponent(productId)}`, {
    method: "PATCH",
    body: { quantity },
    csrfToken,
  });
}

export function removeCartItem(productId, csrfToken) {
  return requestJson(`/api/cart/items/${encodeURIComponent(productId)}`, {
    method: "DELETE",
    csrfToken,
  });
}
