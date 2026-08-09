package com.infy.unitedair.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.infy.unitedair.entity.Escalation;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.entity.UserRole;

@DataJpaTest
class EscalationRepositoryTest {

    @Autowired
    private EscalationRepository escalationRepository;
    @Autowired
    private UserAccountRepository userAccountRepository;

    @Test
    void findByPassengerUserId_returnsMatching() {
        UserAccount pax = newUser("U-PAX", "pax");
        UserAccount other = newUser("U-OTH", "oth");
        userAccountRepository.save(pax);
        userAccountRepository.save(other);

        escalationRepository.save(newEscalation(pax, "BAGGAGE"));
        escalationRepository.save(newEscalation(pax, "REFUND"));
        escalationRepository.save(newEscalation(other, "SEAT"));

        List<Escalation> result = escalationRepository.findByPassengerUserId("U-PAX");

        assertThat(result).hasSize(2)
                .allSatisfy(e -> assertThat(e.getPassenger().getUserId()).isEqualTo("U-PAX"));
    }

    @Test
    void findByPassengerUserId_noMatch_empty() {
        assertThat(escalationRepository.findByPassengerUserId("U-NONE")).isEmpty();
    }

    private UserAccount newUser(String id, String username) {
        UserAccount u = new UserAccount();
        u.setUserId(id);
        u.setUsername(username);
        u.setPassword("hash");
        u.setRole(UserRole.PASSENGER);
        return u;
    }

    private Escalation newEscalation(UserAccount passenger, String issueType) {
        Escalation e = new Escalation();
        e.setPassenger(passenger);
        e.setIssueType(issueType);
        e.setSummary("summary for " + issueType);
        e.setTarget("AIRLINE_STAFF");
        e.setStatus("OPEN");
        return e;
    }
}
