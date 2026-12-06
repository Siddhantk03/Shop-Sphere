package com.ECommerce.App.modules.promotion;

import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.common.exception.ResourceNotFoundException;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PromotionService {

	private final PromotionRepository promotionRepository;

	public PromotionService(PromotionRepository promotionRepository) {
		this.promotionRepository = promotionRepository;
	}

	public PromotionReservation reserveForCheckout(String code, String email, long subtotalPaise) {
		if (code == null || code.isBlank()) return null;
		Promotion promotion = promotionRepository.findByCodeForUpdate(code.trim())
				.orElseThrow(() -> new ResourceConflictException("That promotion code is not valid."));
		long discount = promotion.reserve(email, subtotalPaise, Instant.now());
		return new PromotionReservation(promotion.getId(), promotion.getCode(), discount);
	}

	public void consumeReservation(Long promotionId) {
		if (promotionId == null) return;
		getForUpdate(promotionId).consumeReservation();
	}

	public void releaseReservation(Long promotionId) {
		if (promotionId == null) return;
		getForUpdate(promotionId).releaseReservation();
	}

	private Promotion getForUpdate(Long id) {
		return promotionRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException("Promotion", id));
	}
}
