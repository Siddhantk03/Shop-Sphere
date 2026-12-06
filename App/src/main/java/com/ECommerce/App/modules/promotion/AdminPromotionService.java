package com.ECommerce.App.modules.promotion;

import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.promotion.dto.PromotionRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminPromotionService {

	private final PromotionRepository promotionRepository;

	public AdminPromotionService(PromotionRepository promotionRepository) {
		this.promotionRepository = promotionRepository;
	}

	@Transactional(readOnly = true)
	public Page<Promotion> findAll(Pageable pageable) {
		return promotionRepository.findAllByOrderByIdDesc(pageable);
	}

	@Transactional(readOnly = true)
	public Promotion findById(Long id) {
		return promotionRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Promotion", id));
	}

	public Promotion create(PromotionRequest request) {
		if (promotionRepository.findByCodeForUpdate(request.code()).isPresent()) {
			throw new ResourceConflictException("A promotion with this code already exists.");
		}
		try {
			return promotionRepository.saveAndFlush(new Promotion(
					request.code(),
					request.percentOff(),
					request.minimumOrderPaise(),
					request.maxUses(),
					request.eligibleEmail(),
					request.validFrom(),
					request.validUntil(),
					request.active()));
		} catch (DataIntegrityViolationException exception) {
			throw new ResourceConflictException("A promotion with this code already exists.");
		}
	}

	public Promotion update(Long id, PromotionRequest request) {
		Promotion promotion = promotionRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException("Promotion", id));
		if (promotionRepository.existsByCodeIgnoreCaseAndIdNot(request.code(), id)) {
			throw new ResourceConflictException("A promotion with this code already exists.");
		}
		promotion.update(
				request.code(),
				request.percentOff(),
				request.minimumOrderPaise(),
				request.maxUses(),
				request.eligibleEmail(),
				request.validFrom(),
				request.validUntil(),
				request.active());
		return promotion;
	}

	public void delete(Long id) {
		Promotion promotion = promotionRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException("Promotion", id));
		if (promotion.getUsedCount() > 0 || promotion.getReservedUses() > 0) {
			throw new ResourceConflictException(
					"Promotion history or pending checkouts exist. Deactivate the promotion instead.");
		}
		promotionRepository.delete(promotion);
	}
}
