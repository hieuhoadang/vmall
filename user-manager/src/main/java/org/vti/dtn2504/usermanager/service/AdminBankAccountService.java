package org.vti.dtn2504.usermanager.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.vti.dtn2504.usermanager.dto.request.AdminBankAccountRequest;
import org.vti.dtn2504.usermanager.dto.response.AdminBankAccountResponse;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.entity.UserBankAccount;
import org.vti.dtn2504.usermanager.exception.ResourceNotFoundException;
import org.vti.dtn2504.usermanager.repository.UserBankAccountRepository;
import org.vti.dtn2504.usermanager.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Transactional
@PreAuthorize("hasRole('ADMIN')")
public class AdminBankAccountService {

    private final UserBankAccountRepository userBankAccountRepository;
    private final UserRepository userRepository;

    // Lấy ds, tìm kiếm, phân trang
    public Page<AdminBankAccountResponse> getAllBankAccounts(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("lastUsedAt").descending());
        Page<UserBankAccount> accounts = search == null || search.trim().isEmpty()
                ? userBankAccountRepository.findAll(pageable) : userBankAccountRepository.findByKeyword(search.trim(), pageable);
        return accounts.map(this::toResponse);
    }

    UserBankAccount account;
    String bankAccountNumber;
    // thêm tk
    public AdminBankAccountResponse createBankAccount(AdminBankAccountRequest request) {
        User user = userRepository.findById(request.getUserId()).orElseThrow(()-> new ResourceNotFoundException("User :" + request.getUserId()));
        bankAccountNumber = request.getBankAccount();
        if(bankAccountNumber == null || bankAccountNumber.trim().isEmpty()) {
            bankAccountNumber = generateBankAccountNumber();
        }
        // kiểm tra stk trùng
        if(userBankAccountRepository.existsByBankAccount(bankAccountNumber)) {
            throw new RuntimeException("User này đã có số tài khoản này");
        }
         account = UserBankAccount.builder()
                .user(user)
                .bankName(request.getBankName())
                .bankAccount(bankAccountNumber)
                .bankHolderName(request.getBankHolderName())
                .isVerified(request.getIsVerified())
                .lastUsedAt(LocalDateTime.now())
                .build();

        if(account.isVerified()){
            account.setVerifiedAt(LocalDateTime.now());
        }

        account = userBankAccountRepository.save(account);
        return toResponse(account);
    }

    // Sửa tk
    public AdminBankAccountResponse updateBankAccount(Long id, AdminBankAccountRequest request) {
         account = userBankAccountRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Không tìm thấy tài khoản ngân hàng ID: :" + id));

        if(!account.getBankAccount().equals(request.getBankAccount())) {
            if(userBankAccountRepository.existsByUserIdAndBankAccountAndIdNot(account.getUser().getId(),request.getBankAccount(), id)){
                throw new RuntimeException("Số tài khoản này đã được dùng cho user này");
            }
        }
        account.setBankName(request.getBankName());
        account.setBankAccount(request.getBankAccount());
        account.setBankHolderName(request.getBankHolderName());
        account.setLastUsedAt(LocalDateTime.now());
        if(request.getIsVerified() != null){
            account.setVerified(request.getIsVerified());
            if(request.getIsVerified() && account.getVerifiedAt() == null){
                account.setVerifiedAt(LocalDateTime.now());
            }
        }

        account = userBankAccountRepository.save(account);
        return toResponse(account);
    }

    // xóa tk
    public void deleteBankAccount(Long id) {
        account = userBankAccountRepository.findById(id)
                .orElseThrow(()-> new RuntimeException("Không tìm thấy tài khoản ngân hàng ID: " + id));
        userBankAccountRepository.delete(account);
    }

    private String generateBankAccountNumber() {
        int length = ThreadLocalRandom.current().nextInt(8,16);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(ThreadLocalRandom.current().nextInt(0,10));
        }
        return sb.toString();
    }



    private AdminBankAccountResponse toResponse(UserBankAccount acc) {
        String username = userRepository.findById(acc.getUser().getId())
                .map(User::getUsername)
                .orElse("unknown");

        return AdminBankAccountResponse.builder()
                .id(acc.getId())
                .userId(acc.getUser().getId())
                .username(username)
                .bankName(acc.getBankName())
                .bankAccount(acc.getBankAccount())
                .bankHolderName(acc.getBankHolderName())
                .isVerified(acc.isVerified())
                .lastUsedAt(acc.getLastUsedAt())
                .createdAt(acc.getCreatedAt())
                .build();
    }

//    private String normalizeName(String name) {
//        return name == null ? "" : name.toUpperCase().trim()
//                .replaceAll("\\s+", " ")
//                .replace("Đ", "D");
//    }
}
