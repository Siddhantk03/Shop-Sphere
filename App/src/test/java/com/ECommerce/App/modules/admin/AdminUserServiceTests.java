package com.ECommerce.App.modules.admin;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import com.ECommerce.App.modules.user.UserRole;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTests {

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private AdminUserService adminUserService;

	@Test
	void preventsRemovingTheLastAdministrator() {
		User lastAdmin = new User("only-admin@example.test", null, "hash");
		lastAdmin.setRole(UserRole.ADMIN);
		when(userRepository.findAllByRoleForUpdate(UserRole.ADMIN)).thenReturn(List.of(lastAdmin));
		when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(lastAdmin));

		assertThrows(ResourceConflictException.class,
				() -> adminUserService.updateRole(1L, UserRole.CUSTOMER));
		verify(userRepository, never()).save(lastAdmin);
	}
}
