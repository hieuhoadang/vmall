package org.vti.dtn2504.usermanager.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.vti.dtn2504.usermanager.repository.UserSessionRepository;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomLogoutHandler implements LogoutHandler {
    private final UserSessionRepository userSessionRepository;
    private final OAuth2AuthorizationService authorizationService;

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication == null) {
            log.warn("Logout called but authentication is null");
            return;
        }

        String username = authentication.getName();
        log.info("Processing logout for user: {}", username);

        // 1. Xóa tất cả OAuth2 authorizations của user
        // Tìm và xóa các authorization có principal name = username
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                OAuth2Authorization authorization = authorizationService.findByToken(
                        token,
                        OAuth2TokenType.ACCESS_TOKEN
                );
                if (authorization != null) {
                    authorizationService.remove(authorization);
                    log.info("Removed OAuth2 authorization for user: {}", username);
                }
            }
        } catch (Exception e) {
            log.error("Error removing OAuth2 authorization", e);
        }

        // 2. Xóa user sessions từ database
        try {
            // Tìm user bằng username để xóa sessions
            userSessionRepository.deleteByUser_Username(username);
            log.info("Deleted user sessions for user: {}", username);
        } catch (Exception e) {
            log.error("Error deleting user sessions", e);
        }

        log.info("Logout completed for user: {}", username);
    }
}
