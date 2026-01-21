package org.vti.dtn2504.usermanager.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.authorization.InMemoryOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.vti.dtn2504.usermanager.service.SessionSaveService;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private final OAuth2AuthorizationService authorizationService;
    private final SessionSaveService sessionSaveService;
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {

        log.info("=== CustomAuthenticationSuccessHandler triggered ===");
        log.info("Username: {}", authentication.getName());

        // Gọi super để xử lý redirect
        super.onAuthenticationSuccess(request, response, authentication);

        // Chạy async để không block response
        CompletableFuture.runAsync(() -> {
            try {
                Thread.sleep(1500);

                String username = authentication.getName();
                log.info("Finding refresh token for user: {}", username);

                String refreshToken = findRefreshTokenForUser(username);

                if (refreshToken != null) {
                    log.info("Found refresh token: {}...", refreshToken.substring(0, Math.min(30, refreshToken.length())));
                    sessionSaveService.saveSessionWithRefreshToken(username, refreshToken);
                } else {
                    log.warn("No refresh token found for user: {}", username);
                }
            } catch (Exception e) {
                log.error("Error in async session save", e);
            }
        });
    }

    private String findRefreshTokenForUser(String username) {
        if (!(authorizationService instanceof InMemoryOAuth2AuthorizationService inMemoryService)) {
            log.warn("OAuth2AuthorizationService is not InMemoryOAuth2AuthorizationService");
            return null;
        }

        try {
            Field field = InMemoryOAuth2AuthorizationService.class
                    .getDeclaredField("authorizations");
            field.setAccessible(true);

            Map<String, OAuth2Authorization> authorizations =
                    (Map<String, OAuth2Authorization>) field.get(inMemoryService);

            OAuth2Authorization latestAuth = authorizations.values().stream()
                    .filter(auth -> username.equals(auth.getPrincipalName()))
                    .filter(auth -> auth.getRefreshToken() != null)
                    .max(Comparator.comparing(auth ->
                            auth.getRefreshToken().getToken().getIssuedAt()))
                    .orElse(null);

            if (latestAuth != null && latestAuth.getRefreshToken() != null) {
                return latestAuth.getRefreshToken().getToken().getTokenValue();
            }

            return null;

        } catch (NoSuchFieldException | IllegalAccessException e) {
            log.error("Error accessing authorizations field for user: {}", username, e);
            return null;
        }
    }

}
