package com.ECommerce.App.modules.address;

import com.ECommerce.App.modules.address.dto.AddressResponse;
import com.ECommerce.App.modules.address.dto.CreateAddressRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

	private final AddressService addressService;

	public AddressController(AddressService addressService) {
		this.addressService = addressService;
	}

	@GetMapping
	public List<AddressResponse> listAddresses(Authentication authentication) {
		return addressService.listMyAddresses(authentication.getName());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public AddressResponse createAddress(
			Authentication authentication,
			@Valid @RequestBody CreateAddressRequest request) {
		return addressService.createAddress(authentication.getName(), request);
	}
}
