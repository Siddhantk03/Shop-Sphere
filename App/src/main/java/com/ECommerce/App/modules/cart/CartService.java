package com.ECommerce.App.modules.cart;

import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.cart.dto.CartItemResponse;
import com.ECommerce.App.modules.cart.dto.CartResponse;
import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.product.ProductRepository;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CartService {

	private final CartRepository cartRepository;
	private final ProductRepository productRepository;
	private final UserRepository userRepository;

	public CartService(
			CartRepository cartRepository,
			ProductRepository productRepository,
			UserRepository userRepository) {
		this.cartRepository = cartRepository;
		this.productRepository = productRepository;
		this.userRepository = userRepository;
	}

	public CartResponse getCart(String email) {
		Cart cart = getOrCreateCart(email);
		if (!cart.isCheckoutPending()) {
			synchronizeStock(cart);
		}
		return toResponse(cart);
	}

	public CartResponse addItem(String email, Long productId, int quantity) {
		Cart cart = getOrCreateCart(email);
		assertCheckoutNotPending(cart);
		Product product = productRepository.findByIdForUpdate(productId)
				.orElseThrow(() -> new ResourceNotFoundException("Product", productId));
		if (product.isArchived()) {
			throw new ResourceConflictException(product.getName() + " is no longer available.");
		}
		CartItem item = findItem(cart, productId);
		long requestedQuantity = (long) quantity + (item == null ? 0L : item.getQuantity());
		validateStock(product, requestedQuantity);
		int nextQuantity = Math.toIntExact(requestedQuantity);

		if (item == null) {
			cart.addItem(new CartItem(cart, product, nextQuantity));
		} else {
			item.setQuantity(nextQuantity);
		}
		return toResponse(cart);
	}

	public CartResponse updateItem(String email, Long productId, int quantity) {
		Cart cart = getOrCreateCart(email);
		assertCheckoutNotPending(cart);
		CartItem item = findItem(cart, productId);
		if (item == null) {
			throw new ResourceNotFoundException("Cart item", productId);
		}
		Product product = productRepository.findByIdForUpdate(productId)
				.orElseThrow(() -> new ResourceNotFoundException("Product", productId));
		if (product.isArchived() && quantity > item.getQuantity()) {
			throw new ResourceConflictException(product.getName() + " is no longer available.");
		}
		validateStock(product, quantity);
		item.setQuantity(quantity);
		return toResponse(cart);
	}

	public CartResponse removeItem(String email, Long productId) {
		Cart cart = getOrCreateCart(email);
		assertCheckoutNotPending(cart);
		CartItem item = findItem(cart, productId);
		if (item == null) {
			throw new ResourceNotFoundException("Cart item", productId);
		}
		cart.removeItem(item);
		return toResponse(cart);
	}

	private Cart getOrCreateCart(String email) {
		User user = userRepository.findFirstByEmailIgnoreCase(email)
				.orElseThrow(() -> new ResourceNotFoundException("User", email));
		return cartRepository.findForUpdateByUserId(user.getId())
				.orElseGet(() -> cartRepository.save(new Cart(user)));
	}

	private void assertCheckoutNotPending(Cart cart) {
		if (cart.isCheckoutPending()) {
			throw new ResourceConflictException("Finish or cancel the pending checkout before changing your cart.");
		}
	}

	private CartItem findItem(Cart cart, Long productId) {
		return cart.getItems().stream()
				.filter(item -> item.getProduct().getId().equals(productId))
				.findFirst()
				.orElse(null);
	}

	private void validateStock(Product product, long quantity) {
		if (quantity > product.getAvailableStockQuantity()) {
			throw new ResourceConflictException(
					product.getAvailableStockQuantity() <= 0
							? product.getName() + " is out of stock."
							: "Only " + product.getAvailableStockQuantity() + " unit(s) of "
									+ product.getName() + " are available.");
		}
	}

	private void synchronizeStock(Cart cart) {
		for (CartItem item : List.copyOf(cart.getItems())) {
			if (item.getProduct().isArchived()) {
				cart.removeItem(item);
				continue;
			}
			int available = item.getProduct().getAvailableStockQuantity();
			if (available <= 0) {
				cart.removeItem(item);
			} else if (item.getQuantity() > available) {
				item.setQuantity(available);
			}
		}
	}

	private CartResponse toResponse(Cart cart) {
		List<CartItemResponse> items = cart.getItems().stream()
				.map(item -> toResponse(item))
				.toList();
		int itemCount = cart.getItems().stream().mapToInt(CartItem::getQuantity).sum();
		BigDecimal subtotal = items.stream()
				.map(CartItemResponse::lineTotal)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new CartResponse(items, itemCount, subtotal, cart.isCheckoutPending());
	}

	private CartItemResponse toResponse(CartItem item) {
		Product product = item.getProduct();
		BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
		return new CartItemResponse(
				product.getId(),
				product.getName(),
				product.getDescription(),
				product.getPrice(),
				product.getImageUrl(),
				product.getAvailableStockQuantity()
						+ (item.getCart().isCheckoutPending() ? item.getQuantity() : 0),
				item.getQuantity(),
				lineTotal);
	}
}
