import { requestJson } from "./apiClient.js";

export function getCsrfToken() {
  return requestJson("/api/auth/csrf");
}

export function getCaptchaChallenge() {
  return requestJson("/api/auth/captcha");
}

export function getCurrentUser() {
  return requestJson("/api/auth/me");
}

export function sendRegistrationOtp(email, phone, captchaAnswer, csrfToken) {
  return requestJson("/api/auth/send-otp", {
    method: "POST",
    body: { email, phone, captchaAnswer },
    csrfToken,
  });
}

export function registerAccount(email, phoneNumber, password, captchaAnswer, csrfToken, otp = "") {
  return requestJson("/api/auth/register", {
    method: "POST",
    body: {
      email,
      phoneNumber,
      password,
      captchaAnswer,
      ...(otp ? { otp } : {}),
    },
    csrfToken,
  });
}

export function requestPasswordReset(email, csrfToken) {
  return requestJson("/api/auth/password-reset-requests", {
    method: "POST",
    body: { email },
    csrfToken,
  });
}

export function resetPassword(token, password, csrfToken) {
  return requestJson("/api/auth/password-resets", {
    method: "POST",
    body: { token, password },
    csrfToken,
  });
}

export function loginAccount(email, password, csrfToken) {
  return requestJson("/api/auth/login", {
    method: "POST",
    body: { email, password },
    csrfToken,
  });
}

export function logoutAccount(csrfToken) {
  return requestJson("/api/auth/logout", {
    method: "POST",
    csrfToken,
  });
}
