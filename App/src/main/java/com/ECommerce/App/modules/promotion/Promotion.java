package com.ECommerce.App.modules.promotion;

import com.ECommerce.App.common.exception.ResourceConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "store_promotions", uniqueConstraints = @UniqueConstraint(
		name = "uk_store_promotion_code", columnNames = "code"))
public class Promotion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 32)
	private String code;

	@Column(nullable = false)
	private int percentOff;

	@Column(nullable = false)
	private long minimumOrderPaise;

	private Integer maxUses;

	@Column(nullable = false)
	private int usedCount;

	@Column(nullable = false)
	private int reservedUses;

	@Column(length = 254)
	private String eligibleEmail;

	@Column(nullable = false)
	private Instant validFrom;

	@Column(nullable = false)
	private Instant validUntil;

	@Column(nullable = false)
	private boolean active;

	protected Promotion() {
	}

	public Promotion(
			String code,
			int percentOff,
			long minimumOrderPaise,
			Integer maxUses,
			String eligibleEmail,
			Instant validFrom,
			Instant validUntil,
			boolean active) {
		update(code, percentOff, minimumOrderPaise, maxUses, eligibleEmail, validFrom, validUntil, active);
	}

	public Long getId() { return id; }
	public String getCode() { return code; }
	public int getPercentOff() { return percentOff; }
	public long getMinimumOrderPaise() { return minimumOrderPaise; }
	public Integer getMaxUses() { return maxUses; }
	public int getUsedCount() { return usedCount; }
	public int getReservedUses() { return reservedUses; }
	public String getEligibleEmail() { return eligibleEmail; }
	public Instant getValidFrom() { return validFrom; }
	public Instant getValidUntil() { return validUntil; }
	public boolean isActive() { return active; }

	public void update(
			String code,
			int percentOff,
			long minimumOrderPaise,
			Integer maxUses,
			String eligibleEmail,
			Instant validFrom,
			Instant validUntil,
			boolean active) {
		if (!validFrom.isBefore(validUntil)) {
			throw new IllegalArgumentException("Promotion end time must be after its start time.");
		}
		if (maxUses != null && maxUses < usedCount + reservedUses) {
			throw new ResourceConflictException("Usage limit cannot be lower than already used or reserved uses.");
		}
		this.code = code.trim().toUpperCase(Locale.ROOT);
		this.percentOff = percentOff;
		this.minimumOrderPaise = minimumOrderPaise;
		this.maxUses = maxUses;
		this.eligibleEmail = eligibleEmail == null || eligibleEmail.isBlank()
				? null
				: eligibleEmail.trim().toLowerCase(Locale.ROOT);
		this.validFrom = validFrom;
		this.validUntil = validUntil;
		this.active = active;
	}

	public long reserve(String email, long subtotalPaise, Instant now) {
		if (!active || now.isBefore(validFrom) || !now.isBefore(validUntil)) {
			throw new ResourceConflictException("This promotion is not currently valid.");
		}
		if (eligibleEmail != null && !eligibleEmail.equalsIgnoreCase(email)) {
			throw new ResourceConflictException("This promotion is not eligible for this account.");
		}
		if (subtotalPaise < minimumOrderPaise) {
			throw new ResourceConflictException("Your cart does not meet the minimum for this promotion.");
		}
		if (maxUses != null && usedCount + reservedUses >= maxUses) {
			throw new ResourceConflictException("This promotion has reached its usage limit.");
		}
		reservedUses++;
		long discount = java.math.BigDecimal.valueOf(subtotalPaise)
				.multiply(java.math.BigDecimal.valueOf(percentOff))
				.divide(java.math.BigDecimal.valueOf(100), 0, java.math.RoundingMode.DOWN)
				.longValueExact();
		if (discount <= 0 || discount >= subtotalPaise) {
			reservedUses--;
			throw new ResourceConflictException("This promotion cannot be applied to this cart total.");
		}
		return discount;
	}

	public void consumeReservation() {
		if (reservedUses <= 0) throw new IllegalStateException("Promotion has no checkout reservation to consume.");
		reservedUses--;
		usedCount++;
	}

	public void releaseReservation() {
		if (reservedUses <= 0) throw new IllegalStateException("Promotion has no checkout reservation to release.");
		reservedUses--;
	}
}
