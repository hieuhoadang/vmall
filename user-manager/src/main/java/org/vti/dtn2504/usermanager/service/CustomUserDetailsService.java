package org.vti.dtn2504.usermanager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.model.CustomUserDetails;
import org.vti.dtn2504.usermanager.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        log.info("Loading user by username: {}", username);

        User user = userRepository.findActiveUserByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found or not active: " + username
                ));

        log.info("User loaded successfully: {}, role: {}", username, user.getRole());

        return new CustomUserDetails(user);
    }
}
