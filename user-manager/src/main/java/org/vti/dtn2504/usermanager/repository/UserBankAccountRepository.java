package org.vti.dtn2504.usermanager.repository;

import feign.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.usermanager.entity.UserBankAccount;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserBankAccountRepository extends JpaRepository<UserBankAccount,Long> {
    List<UserBankAccount> findByUserIdOrderByLastUsedAt(Long userId);
    Optional<UserBankAccount> findByUserIdAndBankAccount(Long userId, String bankAccount);

    // Tìm theo số tài khoản hoặc tên chủ tài khoản (dùng cho admin search)
    @Query("SELECT usa FROM UserBankAccount usa WHERE " +
            "LOWER(usa.bankAccount) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(usa.bankHolderName) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    Page<UserBankAccount> findByKeyword(@Param("keyword") String keyword, Pageable pageable);

    // Tìm tất cả (phân trang + sort mặc định)
    Page<UserBankAccount> findAll(Pageable pageable);

    // Kiểm tra trùng số tài khoản của 1 user
    boolean existsByUserIdAndBankAccountAndIdNot(Long userId, String bankAccount, Long excludeId);

    boolean existsByBankAccount(String bankAccount);
}
