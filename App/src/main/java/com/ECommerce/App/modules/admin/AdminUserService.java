package com.ECommerce.App.modules.admin;

import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import com.ECommerce.App.modules.user.UserRole;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminUserService {

	private final UserRepository userRepository;

	public AdminUserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public Page<User> findAdmins(Pageable pageable) {
		return userRepository.findByRoleAndEmailContainingIgnoreCase(UserRole.ADMIN, "", pageable);
	}

	public User updateRole(Long userId, UserRole role) {
		List<User> admins = userRepository.findAllByRoleForUpdate(UserRole.ADMIN);
		User user = userRepository.findByIdForUpdate(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User", userId));
		if (user.getRole() == role) return user;
		if (user.getRole() == UserRole.ADMIN
				&& role != UserRole.ADMIN
				&& admins.size() <= 1) {
			throw new ResourceConflictException("The last administrator cannot be removed.");
		}
		user.setRole(role);
		return userRepository.save(user);
	}
}
