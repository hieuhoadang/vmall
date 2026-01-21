package org.vti.dtn2504.usermanager.repository;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.usermanager.entity.User;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByUsernameOrEmailOrPhone(String username, String email, String phone);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Page<User> findByFullNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(String fullNameSearch, String usernameSearch, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.username = :username AND u.isDeleted = false AND u.status = 'ACTIVE'")
    Optional<User> findActiveUserByUsername(@Param("username") String username);
}
