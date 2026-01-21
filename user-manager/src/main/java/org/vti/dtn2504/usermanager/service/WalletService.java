package org.vti.dtn2504.usermanager.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.vti.dtn2504.usermanager.dto.request.WalletDepositRequest;
import org.vti.dtn2504.usermanager.dto.request.WalletWithdrawRequest;
import org.vti.dtn2504.usermanager.dto.response.UserBankAccountResponse;
import org.vti.dtn2504.usermanager.dto.response.WalletPaymentResponse;
import org.vti.dtn2504.usermanager.dto.response.WalletResponse;
import org.vti.dtn2504.usermanager.dto.response.WalletTransactionResponse;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.entity.UserBankAccount;
import org.vti.dtn2504.usermanager.entity.Wallet;
import org.vti.dtn2504.usermanager.entity.WalletTransaction;
import org.vti.dtn2504.usermanager.enums.TransactionType;
import org.vti.dtn2504.usermanager.enums.WithdrawStatus;
import org.vti.dtn2504.usermanager.exception.ResourceNotFoundException;
import org.vti.dtn2504.usermanager.repository.UserBankAccountRepository;
import org.vti.dtn2504.usermanager.repository.UserRepository;
import org.vti.dtn2504.usermanager.repository.WalletRepository;
import org.vti.dtn2504.usermanager.repository.WalletTransactionRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final UserRepository userRepository;
    private final UserBankAccountRepository userBankAccountRepository;

    // Xem so du
    public WalletResponse getBalance(Long userId) {
        Wallet wallet = getWalletByUserId(userId);
        return WalletResponse.builder()
                .walletId(wallet.getId())
                .balance(wallet.getBalance())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }
    // nap tien
    public WalletResponse deposit (Long userId, WalletDepositRequest request)
    {
        Wallet wallet = getWalletByUserId(userId);
        BigDecimal newBalance = wallet.getBalance().add(request.getAmount());

        createTransaction(wallet, TransactionType.DEPOSIT, request.getAmount(),
                wallet.getBalance(), newBalance, null, request.getDescription()
        );
        wallet.setBalance(newBalance);
        walletRepository.save(wallet);
        return WalletResponse.builder()
                .walletId(wallet.getId())
                .balance(newBalance)
                .build();
    }
    UserBankAccount bankAccount;
    // rút tiền
    public WalletResponse withdraw(Long userId, WalletWithdrawRequest request){
        Wallet wallet = getWalletByUserId(userId);
        if(wallet.getBalance().compareTo(request.getAmount()) < 0){
            throw new RuntimeException("Số dư không đủ để rút");
        }
        bankAccount = userBankAccountRepository.findByUserIdAndBankAccount(userId, request.getBankAccount()).orElse(null);
        if(bankAccount == null){
            bankAccount = UserBankAccount.builder()
                    .user(userRepository.getReferenceById(userId))
                    .bankName(request.getBankAccount())
                    .bankAccount(request.getBankAccount())
                    .bankHolderName(normalizeName(request.getBankHolderName()))
                    .isVerified(false)
                    .lastUsedAt(LocalDateTime.now())
                    .build();
            userBankAccountRepository.save(bankAccount);
        }
        else {
            String savedName = normalizeName(bankAccount.getBankHolderName());
            String inputName = normalizeName(request.getBankHolderName());
            if(!savedName.equals(inputName)){
                throw new RuntimeException("Tên chủ tài khoản không khớp với lần rút trước, Vui lòng sử dụng đúng tên đã xác minh: " + savedName);

            }
            if(!bankAccount.isVerified()) {
                bankAccount.setVerified(true);
                bankAccount.setVerifiedAt(LocalDateTime.now());
            }
            userBankAccountRepository.save(bankAccount);
        }

        BigDecimal oldBalance = wallet.getBalance();
        BigDecimal newBalance = oldBalance.subtract(request.getAmount());
        String desc = String.format("RÚT TIỀN - %s - %s - %s - %,.0f₫%s",
                request.getBankName(), maskAccount(request.getBankAccount()),
                request.getBankHolderName().toUpperCase().trim(), request.getAmount(),
                bankAccount.isVerified() ? "" : " [LẦN ĐẦU]");

        WalletTransaction wt = createTransaction(wallet, TransactionType.WITHDRAW,
                request.getAmount().negate(), oldBalance, newBalance, null, desc);
        wt.setWithdrawStatus(WithdrawStatus.PENDING);
        walletTransactionRepository.save(wt);

        wallet.setBalance(newBalance);
        walletRepository.save(wallet);

        return WalletResponse.builder()
                .walletId(wallet.getId())
                .balance(newBalance)
                .build();
    }
    public Page<WalletTransactionResponse> getMyTransactions(Long userId, Pageable pageable) {
        return walletTransactionRepository.findByWalletUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::toResponse);
    }

    public List<UserBankAccountResponse> getMyBankAccounts(Long userId) {
        return userBankAccountRepository.findByUserIdOrderByLastUsedAt(userId)
                .stream()
                .map(a -> UserBankAccountResponse.builder()
                        .id(a.getId())
                        .bankName(a.getBankName())
                        .bankAccount(a.getBankAccount())
                        .bankHolderName(a.getBankHolderName())
                        .isVerified(a.isVerified())
                        .lastUsedAt(a.getLastUsedAt())
                        .build())
                .toList();
    }


    @Transactional
    public WalletPaymentResponse payOrder(Long userId, Long orderId, BigDecimal amount) {
        Wallet wallet = getWalletByUserId(userId);
        if(wallet.getBalance().compareTo(amount) < 0){
            throw new RuntimeException("Số dư ví không đủ để thực hiện giao dịch này");
        }

        BigDecimal beforeBalance = wallet.getBalance();
        BigDecimal afterBalance = beforeBalance.subtract(amount);

        WalletTransaction transaction = createTransaction(wallet, TransactionType.PAY_ORDER, amount.negate(), beforeBalance, afterBalance, orderId, "Thanh toán đơn hàng #" + orderId);
        wallet.setBalance(afterBalance);
        walletRepository.save(wallet);

        return WalletPaymentResponse.builder()
                .transactionId(transaction.getId())
                .orderId(orderId)
                .paidAmount(amount)
                .balanceAfter(afterBalance)
                .build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Page<WalletTransactionResponse> getPendingWithdrawals(Pageable pageable) {
        return walletTransactionRepository.findByTransactionTypeAndWithdrawStatusOrderByCreatedAtDesc(
                        TransactionType.WITHDRAW, WithdrawStatus.PENDING, pageable)
                .map(this::toResponse);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void completeWithdraw(Long txId, String note, Long adminId) {
        WalletTransaction tx = walletTransactionRepository.findById(txId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
        if (tx.getWithdrawStatus() != WithdrawStatus.PENDING) {
            throw new RuntimeException("Giao dịch đã được xử lý");
        }
        tx.setWithdrawStatus(WithdrawStatus.COMPLETED);
        tx.setAdminNote(note);
        tx.setProcessedBy(adminId);
        tx.setProcessedAt(LocalDateTime.now());
        walletTransactionRepository.save(tx);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void rejectWithdraw(Long txId, String reason, Long adminId) {
        WalletTransaction tx = walletTransactionRepository.findById(txId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
        if (tx.getWithdrawStatus() != WithdrawStatus.PENDING) {
            throw new RuntimeException("Giao dịch đã được xử lý");
        }

        // Hoàn tiền
        Wallet wallet = tx.getWallet();
        BigDecimal refundAmount = tx.getAmount().abs();
        wallet.setBalance(wallet.getBalance().add(refundAmount));
        walletRepository.save(wallet);

        createTransaction(wallet, TransactionType.REFUND, refundAmount,
                wallet.getBalance().subtract(refundAmount), wallet.getBalance(),
                null, "Hoàn tiền rút bị từ chối: " + reason);

        tx.setWithdrawStatus(WithdrawStatus.REJECTED);
        tx.setAdminNote(reason);
        tx.setProcessedBy(adminId);
        tx.setProcessedAt(LocalDateTime.now());
        walletTransactionRepository.save(tx);
    }


    private String normalizeName(String name) {
        return name == null ? "" : name.toUpperCase().trim()
                .replaceAll("\\s+", " ")
                .replace("Đ", "D");
    }
    private String maskAccount(String acc) {
        return acc != null && acc.length() > 6 ?
                "****" + acc.substring(acc.length() - 4) : acc;
    }
    private Wallet getWalletByUserId(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseGet(()-> {
                    User user = userRepository.findById(userId)
                            .orElseThrow();
                    Wallet newWallet = Wallet.builder()
                            .user(user)
                            .balance(BigDecimal.ZERO)
                            .build();
                    return walletRepository.save(newWallet);
                });
    }

    private WalletTransaction createTransaction (Wallet wallet, TransactionType type, BigDecimal amount,
                                                      BigDecimal before, BigDecimal after, Long orderId, String description)
    {
        WalletTransaction wt = WalletTransaction.builder()
                .wallet(wallet)
                .transactionType(type)
                .amount(amount)
                .balanceBefore(before)
                .balanceAfter(after)
                .orderId(orderId)
                .description(description)
                .build();
       return walletTransactionRepository.save(wt);
    }

    private WalletTransactionResponse toResponse(WalletTransaction wt) {
        return WalletTransactionResponse.builder()
                .id(wt.getId())
                .type(wt.getTransactionType().name())
                .amount(wt.getAmount())
                .balanceBefore(wt.getBalanceBefore())
                .balanceAfter(wt.getBalanceAfter())
                .description(wt.getDescription())
                .orderId(wt.getOrderId())
                .createdAt(wt.getCreatedAt())
                .build();
    }
}
