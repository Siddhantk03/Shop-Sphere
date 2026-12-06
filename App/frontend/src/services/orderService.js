import { requestJson } from "./apiClient.js";

export function getMyOrders(page = 0, size = 20) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  return requestJson(`/api/orders?${params.toString()}`);
}

export function getMyOrder(orderId) {
  return requestJson(`/api/orders/${encodeURIComponent(orderId)}`);
}
