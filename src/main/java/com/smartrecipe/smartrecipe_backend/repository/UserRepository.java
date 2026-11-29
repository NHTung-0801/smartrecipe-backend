package com.smartrecipe.smartrecipe_backend.repository;

import com.smartrecipe.smartrecipe_backend.entity.User;
import com.smartrecipe.smartrecipe_backend.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    // Admin Users Management Queries
    @Query("SELECT u FROM User u WHERE " +
           "(:role IS NULL OR u.role = :role) AND " +
           "(:keyword IS NULL OR :keyword = '' OR " +
           "LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(u.displayName) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<User> findAdminUsers(@Param("role") Role role, @Param("keyword") String keyword, Pageable pageable);

    long countByRole(Role role);

    long countByCreatedAtAfter(LocalDateTime date);

    /**
     * Khóa dòng user để tuần tự hóa các thao tác thêm nguyên liệu vào tủ lạnh, tránh race condition tạo trùng.
     * Dùng native SQL {@code FOR UPDATE} thay vì {@code @Lock(PESSIMISTIC_WRITE)} vì Hibernate 7 sinh
     * {@code FOR UPDATE OF u1_0} không tương thích TiDB Cloud ("Table 'smart_recipe_db.u1_0' doesn't exist").
     */
    @Query(value = "SELECT * FROM users WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<User> findByIdForUpdate(@Param("id") Long id);
}
