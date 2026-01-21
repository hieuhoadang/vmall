package org.vti.dtn2504.usermanager.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.usermanager.dto.request.LogoutRequest;
import org.vti.dtn2504.usermanager.repository.UserSessionRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class LogoutService {
    private final OAuth2AuthorizationService  authorizationService;
    private final UserSessionRepository userSessionRepository;
    private final CurrentUserService currentUserService;

    @Transactional
    public void completeLogout(
            LogoutRequest request,
            String authHeader,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse,
            Authentication authentication
    ) {
        log.info("=== Starting complete logout ===");

        Long userId = extractUserId(authentication);
        String accessToken = extractAccessToken(authHeader);
        String refreshToken = request != null ? request.getRefreshToken() : null;
        if (accessToken != null && !accessToken.isBlank()) {
            revokeAccessToken(accessToken);
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            revokeRefreshToken(refreshToken);
        }
        if (userId != null) {
            logoutAllUserSessions(userId);
        }
        clearSessionAndCookies(httpRequest, httpResponse);

        log.info("Complete logout finished");
    }
    /**
     * Extract userId from authentication
     */
    private Long extractUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            log.warn("No authenticated user found");
            return null;
        }

        try {
            Long userId = currentUserService.getCurrentUserId(authentication);
            log.info("User ID: {}", userId);
            return userId;
        } catch (Exception e) {
            log.error("Cannot extract userId from authentication", e);
            return null;
        }
    }

    /**
     * Extract access token from Authorization header
     */
    private String extractAccessToken(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    /**
     * Clear HTTP session and all cookies
     */
    private void clearSessionAndCookies(HttpServletRequest request, HttpServletResponse response) {
        // Invalidate HTTP session
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
            log.info("HTTP session invalidated");
        }

        // Clear all cookies
        clearAllCookies(request, response);
    }

    /**
     * Clear all cookies
     */
    private void clearAllCookies(HttpServletRequest request, HttpServletResponse response) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                Cookie clearCookie = new Cookie(cookie.getName(), null);
                clearCookie.setPath("/");
                clearCookie.setMaxAge(0);
                clearCookie.setHttpOnly(true);
                response.addCookie(clearCookie);
            }
            log.info("All cookies cleared");
        }
    }

    private void revokeAccessToken(String accessToken) {
        OAuth2Authorization authorization =
                authorizationService.findByToken(accessToken, OAuth2TokenType.ACCESS_TOKEN);

        if (authorization != null) {
            authorizationService.remove(authorization);
            log.info("Access token revoked");
        }
    }

    private void revokeRefreshToken(String refreshToken) {

        userSessionRepository.findByRefreshToken(refreshToken)
                .ifPresent(userSessionRepository::delete);

        OAuth2Authorization authorization =
                authorizationService.findByToken(refreshToken, OAuth2TokenType.REFRESH_TOKEN);

        if (authorization != null) {
            authorizationService.remove(authorization);
            log.info("Refresh token revoked");
        }
    }

    @Transactional
    public void logoutAllUserSessions(Long userId) {
        try {
            log.info("Deleting all sessions for user ID: {}", userId);

            int deletedCount = userSessionRepository.deleteByUser_Id(userId);

            if (deletedCount > 0) {
                log.info("Deleted {} session(s) for user ID: {}", deletedCount, userId);
            } else {
                log.info("No sessions found for user ID: {}", userId);
            }
        } catch (Exception e) {
            log.error("Error deleting sessions for user ID: {}", userId, e);
        }
    }
}
