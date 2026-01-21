package org.vti.dtn2504.usermanager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.entity.UserSession;
import org.vti.dtn2504.usermanager.repository.UserRepository;
import org.vti.dtn2504.usermanager.repository.UserSessionRepository;

import java.time.LocalDateTime;

@RequiredArgsConstructor
@Slf4j
@Service
public class SessionSaveService {
    private final UserSessionRepository userSessionRepository;
    private final UserRepository userRepository;

    @Transactional
    public void saveSessionWithRefreshToken(String username, String refreshToken) {
        try {
            if (refreshToken == null || refreshToken.isEmpty()) {
                log.warn("Refresh token is null or empty");
                return;
            }
            // Check if session already exists
            if (userSessionRepository.existsByRefreshToken(refreshToken)) {
                log.info("Session already exists for this refresh token");
                return;
            }

            // Find user
            User user = userRepository.findActiveUserByUsername(username)
                    .orElse(null);

            if (user == null) {
                log.warn("User not found: {}", username);
                return;
            }

            LocalDateTime now = LocalDateTime.now();
            LocalDateTime expiredAt = now.plusDays(7);

            // Create session
            UserSession session = UserSession.builder()
                    .user(user)
                    .refreshToken(refreshToken)
                    .createdAt(now)
                    .expiredAt(expiredAt)
                    .build();

            userSessionRepository.save(session);

        } catch (Exception e) {
            log.error("ERROR SAVING SESSION", e);
        }
    }

}
