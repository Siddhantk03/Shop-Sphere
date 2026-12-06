package com.ECommerce.App.modules.address.dto;

import com.ECommerce.App.modules.address.Address;
import com.ECommerce.App.modules.address.AddressType;

public record AddressResponse(
		Long id,
		String fullName,
		String phoneNumber,
		String pincode,
		String addressLine1,
		String addressLine2,
		String city,
		String state,
		AddressType addressType,
		boolean isDefault) {

	public static AddressResponse from(Address address) {
		return new AddressResponse(
				address.getId(),
				address.getFullName(),
				address.getPhoneNumber(),
				address.getPincode(),
				address.getAddressLine1(),
				address.getAddressLine2(),
				address.getCity(),
				address.getState(),
				address.getAddressType(),
				address.isDefault());
	}
}
