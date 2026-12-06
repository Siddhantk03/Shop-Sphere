package com.ECommerce.App.modules.address;

import com.ECommerce.App.modules.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "addresses")
public class Address {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(nullable = false, length = 100)
	private String fullName;

	@Column(nullable = false, length = 15)
	private String phoneNumber;

	@Column(nullable = false, length = 10)
	private String pincode;

	@Column(nullable = false, length = 200)
	private String addressLine1;

	@Column(length = 200)
	private String addressLine2;

	@Column(nullable = false, length = 100)
	private String city;

	@Column(nullable = false, length = 100)
	private String state;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private AddressType addressType;

	@Column(name = "is_default", nullable = false)
	private boolean isDefault;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected Address() {
	}

	public Address(
			User user,
			String fullName,
			String phoneNumber,
			String pincode,
			String addressLine1,
			String addressLine2,
			String city,
			String state,
			AddressType addressType,
			boolean isDefault) {
		this.user = user;
		this.fullName = fullName;
		this.phoneNumber = phoneNumber;
		this.pincode = pincode;
		this.addressLine1 = addressLine1;
		this.addressLine2 = addressLine2;
		this.city = city;
		this.state = state;
		this.addressType = addressType;
		this.isDefault = isDefault;
	}

	@PrePersist
	void setCreatedAt() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public Long getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getFullName() {
		return fullName;
	}

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public String getPincode() {
		return pincode;
	}

	public String getAddressLine1() {
		return addressLine1;
	}

	public String getAddressLine2() {
		return addressLine2;
	}

	public String getCity() {
		return city;
	}

	public String getState() {
		return state;
	}

	public AddressType getAddressType() {
		return addressType;
	}

	public boolean isDefault() {
		return isDefault;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
