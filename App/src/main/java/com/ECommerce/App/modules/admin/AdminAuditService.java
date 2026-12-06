package com.ECommerce.App.modules.admin;

import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminAuditService {

	private final AdminAuditLogRepository auditRepository;
	private final UserRepository userRepository;

	public AdminAuditService(AdminAuditLogRepository auditRepository, UserRepository userRepository) {
		this.auditRepository = auditRepository;
		this.userRepository = userRepository;
	}

	public void record(Authentication authentication, String action, String entityType, String entityId, String summary) {
		User actor = userRepository.findFirstByEmailIgnoreCase(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("Admin", authentication.getName()));
		auditRepository.save(new AdminAuditLog(
				actor.getId(),
				actor.getEmail(),
				action,
				entityType,
				entityId,
				summary));
	}

	@Transactional(readOnly = true)
	public Page<AdminAuditLog> find(String query, Pageable pageable) {
		if (query == null || query.isBlank()) return auditRepository.findAllByOrderByCreatedAtDesc(pageable);
		String search = query.trim();
		return auditRepository
				.findByActionContainingIgnoreCaseOrEntityTypeContainingIgnoreCaseOrActorEmailContainingIgnoreCaseOrderByCreatedAtDesc(
						search, search, search, pageable);
	}
}
