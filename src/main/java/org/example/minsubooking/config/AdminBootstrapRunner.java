package org.example.minsubooking.config;

import org.example.minsubooking.entity.User;
import org.example.minsubooking.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Creates the first cloud administrator from deployment environment variables.
 * No account details are stored in source control, and an existing user is never modified.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public AdminBootstrapRunner(UserService userService,
                                PasswordEncoder passwordEncoder,
                                @Value("${ADMIN_BOOTSTRAP_USERNAME:}") String username,
                                @Value("${ADMIN_BOOTSTRAP_PASSWORD:}") String password) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.username = username == null ? "" : username.trim();
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            return;
        }

        if (userService.lambdaQuery().eq(User::getUsername, username).exists()) {
            return;
        }

        User admin = new User();
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setNickname("系统管理员");
        admin.setRole("ADMIN");
        admin.setStatus(1);
        userService.save(admin);
    }
}
