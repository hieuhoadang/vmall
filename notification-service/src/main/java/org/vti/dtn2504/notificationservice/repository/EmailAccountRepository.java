package org.vti.dtn2504.notificationservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.notificationservice.entity.EmailAccount;

import java.util.Optional;

@Repository
public interface EmailAccountRepository extends JpaRepository<EmailAccount, Long> {
    Optional<EmailAccount> findByActiveTrue();
}
