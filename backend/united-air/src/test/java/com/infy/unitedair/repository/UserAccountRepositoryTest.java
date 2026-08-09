package com.infy.unitedair.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.entity.UserRole;

@DataJpaTest
class UserAccountRepositoryTest {

    @Autowired
    private UserAccountRepository userAccountRepository;

    @BeforeEach
    void setUp() {
        UserAccount u = new UserAccount();
        u.setUserId("U-1");
        u.setUsername("carol");
        u.setPassword("hash");
        u.setRole(UserRole.ADMIN);
        userAccountRepository.save(u);
    }

    @Test
    void findByUsername_found() {
        Optional<UserAccount> result = userAccountRepository.findByUsername("carol");
        assertThat(result).isPresent();
        assertThat(result.get().getRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void findByUsername_notFound() {
        assertThat(userAccountRepository.findByUsername("nobody")).isEmpty();
    }

    @Test
    void existsByUsername() {
        assertThat(userAccountRepository.existsByUsername("carol")).isTrue();
        assertThat(userAccountRepository.existsByUsername("ghost")).isFalse();
    }
}
