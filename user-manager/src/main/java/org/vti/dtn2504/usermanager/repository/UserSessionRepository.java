package org.vti.dtn2504.usermanager.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.entity.UserSession;
import java.util.Optional;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, Long> {
    Optional<UserSession> findByRefreshToken(String refreshToken);
    boolean existsByRefreshToken(String refreshToken);
    void deleteByRefreshToken(String refreshToken);
    void deleteByUser(User user);

    @Modifying
    @Query("DELETE FROM UserSession us WHERE us.user.username = :username")
    void deleteByUser_Username(@Param("username") String username);

    @Modifying
    @Query("DELETE FROM UserSession us WHERE us.user.id = :userId")
    int deleteByUser_Id(@Param("userId") Long userId);
}
