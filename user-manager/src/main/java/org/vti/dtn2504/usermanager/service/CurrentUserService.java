package org.vti.dtn2504.usermanager.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class CurrentUserService {
    private final UserRepository userRepository;

    public Long getCurrentUserId(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();

            String username = jwt.getSubject();

            if (username == null) {
                throw new RuntimeException("Token does not contain subject (sub)");
            }

            // Tìm user trong database theo username
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() ->
                            new RuntimeException("Không tìm thấy user với username: " + username)
                    );

            return user.getId();
        }

        throw new RuntimeException("Invalid authentication type");
    }
}
