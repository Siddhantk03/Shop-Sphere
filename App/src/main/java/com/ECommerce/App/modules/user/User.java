package com.ECommerce.App.modules.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "store_users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 254)
	private String email;

	@Column(length = 30)
	private String phoneNumber;

	@Column(length = 100)
	private String fullName;

	@Column(length = 500)
	private String bio;

	@Column(nullable = false, length = 100)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16, columnDefinition = "varchar(16) default 'CUSTOMER'")
	private UserRole role = UserRole.CUSTOMER;

	protected User() {
	}

	public User(String email, String phoneNumber, String passwordHash) {
		this.email = email;
		this.phoneNumber = phoneNumber;
		this.passwordHash = passwordHash;
	}

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public String getFullName() {
		return fullName;
	}

	public String getBio() {
		return bio;
	}

	public void updateProfile(String fullName, String phoneNumber, String bio) {
		this.fullName = fullName;
		this.phoneNumber = phoneNumber;
		this.bio = bio;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public UserRole getRole() {
		return role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}

	public void changePassword(String passwordHash) {
		this.passwordHash = passwordHash;
	}
}
