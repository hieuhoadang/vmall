package org.vti.dtn2504.usermanager.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class CustomJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    @Override
    public AbstractAuthenticationToken convert(Jwt source) {
        // Lấy userId từ custom claim (đã thêm trong JwtTokenCustomizer)
        Long userId = source.getClaim("userId");
        String email = source.getClaim("email");

        // Lấy roles từ claim "roles" (mảng), nếu null thì mặc định "USER"
        List<String> roles = source.getClaimAsStringList("roles");
        if (roles == null || roles.isEmpty()) {
            roles = List.of("USER");
        }

        // Tạo authorities từ role
        Collection<GrantedAuthority> authorities = roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toList());

        String principalName;
        if (email != null && !email.isBlank()) {
            principalName = email;
        } else if (userId != null) {
            principalName = userId.toString();
        } else {
            principalName = source.getSubject();
        }

        // Trả về JwtAuthenticationToken với userId làm principal name
        return new JwtAuthenticationToken(
                source,
                authorities,
                principalName
        );
    }
}
