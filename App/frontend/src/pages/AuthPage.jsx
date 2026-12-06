import { useEffect, useState } from "react";
import {
  getCaptchaChallenge,
  getCsrfToken,
  loginAccount,
  registerAccount,
  requestPasswordReset,
  resetPassword,
  sendRegistrationOtp,
} from "../services/authService.js";
import { getAuthPageUrl, getReturnTo } from "../utils/authRoutes.js";

export default function AuthPage({ mode }) {
  const isRegister = mode === "register";
  const isForgotPassword = mode === "forgot-password";
  const isResetPassword = mode === "reset-password";
  const isLogin = !isRegister && !isForgotPassword && !isResetPassword;
  const returnTo = getReturnTo(window.location.search, window.location.origin);
  const resetToken = new URLSearchParams(window.location.search).get("token") || "";
  const [email, setEmail] = useState("");
  const [phoneNumber, setPhoneNumber] = useState("");
  const [password, setPassword] = useState("");
  const [showRegistrationPassword, setShowRegistrationPassword] = useState(false);
  const [passwordConfirmation, setPasswordConfirmation] = useState("");
  const [captchaAnswer, setCaptchaAnswer] = useState("");
  const [captchaQuestion, setCaptchaQuestion] = useState("");
  const [otp, setOtp] = useState("");
  const [otpSent, setOtpSent] = useState(false);
  const [sendingOtp, setSendingOtp] = useState(false);
  const [resendSeconds, setResendSeconds] = useState(0);
  const [csrfToken, setCsrfToken] = useState("");
  const [loadingCsrf, setLoadingCsrf] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [completed, setCompleted] = useState(false);

  useEffect(() => {
    if (resendSeconds <= 0) return undefined;
    const timer = window.setInterval(() => {
      setResendSeconds((current) => (current <= 1 ? 0 : current - 1));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [resendSeconds]);

  async function refreshCaptcha() {
    const challenge = await getCaptchaChallenge();
    setCaptchaQuestion(challenge.question);
    setCaptchaAnswer("");
  }

  useEffect(() => {
    let active = true;
    async function prepareForm() {
      try {
        const csrf = await getCsrfToken();
        if (active) setCsrfToken(csrf.token);
        if (isRegister) {
          const challenge = await getCaptchaChallenge();
          if (active) setCaptchaQuestion(challenge.question);
        }
      } catch (requestError) {
        if (active) setError(requestError.message);
      } finally {
        if (active) setLoadingCsrf(false);
      }
    }

    prepareForm();
    return () => {
      active = false;
    };
  }, [isRegister]);

  function validateRegistrationOtpInputs() {
    if (!email.trim() || !email.includes("@")) {
      return "Enter a valid email address before requesting an OTP.";
    }
    if (!captchaAnswer.trim()) {
      return "Solve the CAPTCHA challenge before requesting an OTP.";
    }
    return "";
  }

  async function handleSendOtp() {
    const validationError = validateRegistrationOtpInputs();
    if (validationError) {
      setError(validationError);
      return;
    }

    setSendingOtp(true);
    setError("");
    setMessage("");
    try {
      const result = await sendRegistrationOtp(
        email.trim(),
        phoneNumber.trim(),
        captchaAnswer.trim(),
        csrfToken,
      );
      setOtpSent(true);
      setOtp("");
      setResendSeconds(Number(result.resendCooldownSeconds) || 60);
      setMessage(result.message || "Verification OTP sent. Please check your inbox or server log.");
      await refreshCaptcha().catch(() => {});
    } catch (requestError) {
      setError(requestError.message);
      await refreshCaptcha().catch(() => {});
    } finally {
      setSendingOtp(false);
    }
  }

  async function submit(event) {
    event.preventDefault();
    setSubmitting(true);
    setError("");
    setMessage("");

    try {
      if (isRegister) {
        if (!otpSent) {
          setSubmitting(false);
          await handleSendOtp();
          return;
        }
        if (!/^\+?[0-9][0-9 ().-]{6,29}$/.test(phoneNumber.trim())) {
          setError("Enter a valid phone number.");
          return;
        }
        if (password.length < 8) {
          setError("Password must be at least 8 characters.");
          return;
        }
        if (!/^[0-9]{6}$/.test(otp.trim())) {
          setError("Enter the 6-digit verification OTP sent to you.");
          return;
        }
        await registerAccount(
          email.trim(),
          phoneNumber.trim(),
          password,
          captchaAnswer,
          csrfToken,
          otp.trim(),
        );
        window.location.assign(returnTo);
      } else if (isLogin) {
        await loginAccount(email.trim(), password, csrfToken);
        window.location.assign(returnTo);
      } else if (isForgotPassword) {
        const result = await requestPasswordReset(email.trim(), csrfToken);
        setMessage(result.message);
      } else {
        if (!resetToken) {
          setError("This password reset link is invalid or has expired. Request a new one.");
          return;
        }
        if (password !== passwordConfirmation) {
          setError("The passwords do not match.");
          return;
        }
        await resetPassword(resetToken, password, csrfToken);
        setCompleted(true);
      }
    } catch (requestError) {
      setError(requestError.message);
      if (isRegister && !otpSent) {
        try {
          await refreshCaptcha();
        } catch (captchaError) {
          setError(`${requestError.message} ${captchaError.message}`);
        }
      }
    } finally {
      setSubmitting(false);
    }
  }

  const title = isRegister
    ? "Create your account"
    : isForgotPassword
      ? "Reset your password"
      : isResetPassword
        ? "Choose a new password"
        : "Welcome back";

  return (
    <main className="auth-page">
      <a className="brand auth-page__brand" href="/" aria-label="ShopSphere home">
        <span className="brand__mark" aria-hidden="true">S</span>
        <span>shopsphere</span>
      </a>
      <section className="auth-panel" aria-labelledby="auth-title">
        <span className="section-eyebrow">SHOPSPHERE ACCOUNT</span>
        <h1 id="auth-title">{completed ? "Password updated" : title}</h1>
        <p className="auth-panel__intro">
          {completed
            ? "Your password has been changed. You can now sign in with your new password."
            : isRegister
              ? "Register to keep your cart connected to your account."
              : isForgotPassword
                ? "Enter your registered email and we’ll send password reset instructions if an account matches."
                : isResetPassword
                  ? "Choose a new password for your ShopSphere account."
                  : "Log in to see your cart and continue shopping."}
        </p>

        {completed ? (
          <a className="button button--primary auth-form__submit" href={getAuthPageUrl("login", returnTo)}>
            Continue to log in
          </a>
        ) : (
          <form className="auth-form" onSubmit={submit}>
            {(isLogin || isRegister || isForgotPassword) && (
              <label>
                <span>Email address</span>
                <div className="auth-form__phone-row">
                  <input
                    type="email"
                    name="email"
                    autoComplete="email"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    maxLength={254}
                    required
                  />
                  {isRegister && (
                    <button
                      className="button button--secondary auth-form__send-otp"
                      type="button"
                      onClick={handleSendOtp}
                      disabled={loadingCsrf || sendingOtp || submitting || !csrfToken || resendSeconds > 0}
                    >
                      {sendingOtp
                        ? "Sending…"
                        : resendSeconds > 0
                          ? `Wait ${resendSeconds}s`
                          : otpSent
                            ? "Resend OTP"
                            : "Send OTP"}
                    </button>
                  )}
                </div>
              </label>
            )}
            {isRegister && (
              <label>
                <span>Phone number</span>
                <input
                  type="tel"
                  name="phoneNumber"
                  autoComplete="tel"
                  value={phoneNumber}
                  onChange={(event) => setPhoneNumber(event.target.value)}
                  maxLength={30}
                  pattern="^\+?[0-9](?:[0-9 ]|\.|\(|\)|-){6,29}$"
                  title="Enter a valid phone number."
                  required
                />
              </label>
            )}
            {!(isForgotPassword) && (
              <label>
                <span>{isResetPassword ? "New password" : "Password"}</span>
                <div className="auth-form__password-control">
                  <input
                    type={isRegister && showRegistrationPassword ? "text" : "password"}
                    name="password"
                    autoComplete={isRegister || isResetPassword ? "new-password" : "current-password"}
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    minLength={isRegister || isResetPassword ? 8 : undefined}
                    maxLength={72}
                    required
                  />
                  {isRegister && (
                    <button
                      className="auth-form__password-toggle"
                      type="button"
                      aria-label={showRegistrationPassword ? "Hide password" : "Show password"}
                      aria-pressed={showRegistrationPassword}
                      onClick={() => setShowRegistrationPassword((visible) => !visible)}
                    >
                      {showRegistrationPassword ? "Hide" : "Show"}
                    </button>
                  )}
                </div>
              </label>
            )}
            {isRegister && (
              <>
                <div className="captcha-challenge">
                  <span className="captcha-challenge__question">{captchaQuestion || "Loading challenge…"}</span>
                  <button
                    className="text-button"
                    type="button"
                    onClick={() => refreshCaptcha().catch((captchaError) => setError(captchaError.message))}
                    aria-label="Get a new CAPTCHA challenge"
                  >
                    New challenge
                  </button>
                </div>
                <label>
                  <span>CAPTCHA answer</span>
                  <input
                    type="text"
                    name="captchaAnswer"
                    inputMode="numeric"
                    autoComplete="off"
                    value={captchaAnswer}
                    onChange={(event) => setCaptchaAnswer(event.target.value)}
                    maxLength={20}
                    required={!otpSent}
                  />
                </label>
                {otpSent && (
                  <div className="otp-verification-box">
                    <label>
                      <span>Enter 6-digit OTP</span>
                      <input
                        type="text"
                        name="otp"
                        inputMode="numeric"
                        autoComplete="one-time-code"
                        placeholder="6-digit code"
                        value={otp}
                        onChange={(event) => setOtp(event.target.value)}
                        maxLength={6}
                        pattern="^[0-9]{6}$"
                        required
                      />
                    </label>
                    <div className="otp-verification-box__actions">
                      <button
                        className="text-button"
                        type="button"
                        onClick={handleSendOtp}
                        disabled={sendingOtp || resendSeconds > 0}
                      >
                        {resendSeconds > 0 ? `Resend OTP in ${resendSeconds}s` : "Resend OTP"}
                      </button>
                    </div>
                  </div>
                )}
              </>
            )}
            {isResetPassword && (
              <label>
                <span>Confirm new password</span>
                <input
                  type="password"
                  name="passwordConfirmation"
                  autoComplete="new-password"
                  value={passwordConfirmation}
                  onChange={(event) => setPasswordConfirmation(event.target.value)}
                  minLength={8}
                  maxLength={72}
                  required
                />
              </label>
            )}
            {(isRegister || isResetPassword) && (
              <p className="auth-form__hint">Use a password with at least 8 characters.</p>
            )}
            {error && <p className="error-message" role="alert">{error}</p>}
            {message && <p className="success-message" role="status">{message}</p>}
            <button
              className="button button--primary auth-form__submit"
              type="submit"
              disabled={loadingCsrf || submitting || sendingOtp || !csrfToken || (isRegister && !otpSent && !captchaQuestion)}
            >
              {loadingCsrf
                ? "Preparing secure form…"
                : submitting
                  ? "Please wait…"
                  : isRegister
                    ? otpSent
                      ? "Verify & Register"
                      : "Send OTP & Register"
                    : isForgotPassword
                      ? "Send reset instructions"
                      : isResetPassword
                        ? "Save new password"
                        : "Log in"}
            </button>
          </form>
        )}

        <p className="auth-panel__switch">
          {isRegister ? (
            <>Already have an account? <a href={getAuthPageUrl("login", returnTo)}>Log in</a></>
          ) : isForgotPassword || isResetPassword || completed ? (
            <a href={getAuthPageUrl("login", returnTo)}>Return to log in</a>
          ) : (
            <>New to ShopSphere? <a href={getAuthPageUrl("register", returnTo)}>Create an account</a></>
          )}
        </p>
        {isLogin && (
          <p className="auth-panel__switch">
            <a href={`/forgot-password?returnTo=${encodeURIComponent(returnTo)}`}>Forgot password?</a>
          </p>
        )}
        <a className="auth-panel__back" href={returnTo}>Return to the store</a>
      </section>
    </main>
  );
}
