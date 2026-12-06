package com.ECommerce.App.modules.category;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

	Optional<Category> findFirstByName(String name);

	List<Category> findAllByOrderByNameAsc();
}
