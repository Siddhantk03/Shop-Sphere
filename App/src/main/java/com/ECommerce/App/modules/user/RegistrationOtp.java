package com.ECommerce.App.modules.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "registration_otps")
public class RegistrationOtp {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 254)
	private String email;

	@Column(nullable = false, length = 64)
	private String otpHash;

	@Column(nullable = false)
	private Instant expiresAt;

	@Column(nullable = false)
	private Instant lastSentAt;

	@Column(nullable = false)
	private int attempts;

	private Instant lockedUntil;

	@Column(nullable = false)
	private boolean used;

	protected RegistrationOtp() {
	}

	public RegistrationOtp(String email, String otpHash, Instant expiresAt, Instant lastSentAt) {
		this.email = email;
		this.otpHash = otpHash;
		this.expiresAt = expiresAt;
		this.lastSentAt = lastSentAt;
		this.attempts = 0;
		this.used = false;
	}

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getOtpHash() {
		return otpHash;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public Instant getLastSentAt() {
		return lastSentAt;
	}

	public int getAttempts() {
		return attempts;
	}

	public Instant getLockedUntil() {
		return lockedUntil;
	}

	public boolean isUsed() {
		return used;
	}

	public void reissue(String newOtpHash, Instant newExpiresAt, Instant sentAt) {
		this.otpHash = newOtpHash;
		this.expiresAt = newExpiresAt;
		this.lastSentAt = sentAt;
		this.attempts = 0;
		this.lockedUntil = null;
		this.used = false;
	}

	public void recordFailedAttempt(int maxAttempts, Instant lockUntil) {
		this.attempts += 1;
		if (this.attempts >= maxAttempts) {
			this.lockedUntil = lockUntil;
		}
	}

	public void markUsed() {
		this.used = true;
	}
}
