package com.infy.unitedair.config;

import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.entity.UserRole;
import com.infy.unitedair.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserBootstrapConfig {

    @Bean
    public CommandLineRunner seedUsers(UserAccountRepository userAccountRepository,
                                       PasswordHashService passwordHashService) {
        return args -> {
            upsertUser(userAccountRepository, passwordHashService,
                    "USR-000001", "vishesh.passenger", "password123", UserRole.PASSENGER);
            upsertUser(userAccountRepository, passwordHashService,
                    "USR-000002", "airline.staff", "password123", UserRole.AIRLINE_STAFF);
            upsertUser(userAccountRepository, passwordHashService,
                    "USR-000003", "admin.user", "password123", UserRole.ADMIN);
        };
    }

    private void upsertUser(UserAccountRepository repo,
                            PasswordHashService passwordHashService,
                            String userId,
                            String username,
                            String rawPassword,
                            UserRole role) {
        UserAccount user = repo.findByUsername(username).orElseGet(UserAccount::new);
        user.setUserId(userId);
        user.setUsername(username);
        user.setPassword(passwordHashService.hash(rawPassword));
        user.setRole(role);
        repo.save(user);
    }
}
