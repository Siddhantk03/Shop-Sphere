package com.ECommerce.App.modules.address.dto;

import com.ECommerce.App.modules.address.AddressType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateAddressRequest(
		@NotBlank(message = "Full name is required")
		@Size(max = 100, message = "Full name must be at most 100 characters")
		String fullName,

		@NotBlank(message = "Phone number is required")
		@Pattern(regexp = "^[0-9]{10}$", message = "Enter a valid 10-digit phone number")
		String phoneNumber,

		@NotBlank(message = "Pincode is required")
		@Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a valid 6-digit pincode")
		String pincode,

		@NotBlank(message = "Address line 1 is required")
		@Size(max = 200, message = "Address line 1 must be at most 200 characters")
		String addressLine1,

		@Size(max = 200, message = "Address line 2 must be at most 200 characters")
		String addressLine2,

		@NotBlank(message = "City is required")
		@Size(max = 100, message = "City must be at most 100 characters")
		String city,

		@NotBlank(message = "State is required")
		@Size(max = 100, message = "State must be at most 100 characters")
		String state,

		@NotNull(message = "Address type is required")
		AddressType addressType,

		boolean isDefault) {
}
