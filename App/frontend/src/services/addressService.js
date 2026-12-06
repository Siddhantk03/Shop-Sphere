import { requestJson } from "./apiClient.js";

export function getAddresses() {
  return requestJson("/api/addresses");
}

export function createAddress(address, csrfToken) {
  return requestJson("/api/addresses", {
    method: "POST",
    body: {
      fullName: String(address.fullName || "").trim(),
      phoneNumber: String(address.phoneNumber || "").trim(),
      pincode: String(address.pincode || "").trim(),
      addressLine1: String(address.addressLine1 || "").trim(),
      addressLine2: String(address.addressLine2 || "").trim() || null,
      city: String(address.city || "").trim(),
      state: String(address.state || "").trim(),
      addressType: address.addressType || "HOME",
      isDefault: Boolean(address.isDefault),
    },
    csrfToken,
  });
}
