package org.vti.dtn2504.usermanager.repository;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.usermanager.entity.WalletTransaction;
import org.vti.dtn2504.usermanager.enums.TransactionType;
import org.vti.dtn2504.usermanager.enums.WithdrawStatus;

import java.util.Optional;
@Repository
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    Page<WalletTransaction> findByWalletUserIdOrderByCreatedAtDesc(
            Long userId, Pageable pageable);

    // Admin: Lấy danh sách rút tiền đang chờ xử lý
    Page<WalletTransaction> findByTransactionTypeAndWithdrawStatusOrderByCreatedAtDesc(
            TransactionType transactionType,
            WithdrawStatus withdrawStatus,
            Pageable pageable);
}
