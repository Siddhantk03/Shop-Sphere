package com.ECommerce.App.modules.address;

import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.address.dto.AddressResponse;
import com.ECommerce.App.modules.address.dto.CreateAddressRequest;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AddressService {

	private final AddressRepository addressRepository;
	private final UserRepository userRepository;

	public AddressService(AddressRepository addressRepository, UserRepository userRepository) {
		this.addressRepository = addressRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public List<AddressResponse> listMyAddresses(String email) {
		User user = getUser(email);
		return addressRepository.findAllByUser_IdOrderByIsDefaultDescIdDesc(user.getId()).stream()
				.map(AddressResponse::from)
				.toList();
	}

	public AddressResponse createAddress(String email, CreateAddressRequest request) {
		User user = getUser(email);
		boolean hasExisting = addressRepository.existsByUser_Id(user.getId());
		boolean makeDefault = request.isDefault() || !hasExisting;
		if (makeDefault && hasExisting) {
			addressRepository.clearDefaultForUser(user.getId());
		}

		String line2 = request.addressLine2() == null || request.addressLine2().isBlank()
				? null
				: request.addressLine2().trim();

		Address saved = addressRepository.save(new Address(
				user,
				request.fullName().trim(),
				request.phoneNumber().trim(),
				request.pincode().trim(),
				request.addressLine1().trim(),
				line2,
				request.city().trim(),
				request.state().trim(),
				request.addressType(),
				makeDefault));
		return AddressResponse.from(saved);
	}

	private User getUser(String email) {
		return userRepository.findFirstByEmailIgnoreCase(email)
				.orElseThrow(() -> new ResourceNotFoundException("User", email));
	}
}
