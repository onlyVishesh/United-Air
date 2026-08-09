package com.infy.unitedair.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.entity.UserRole;

@DataJpaTest
class BookingRepositoryTest {

    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private UserAccountRepository userAccountRepository;

    private UserAccount alice;
    private UserAccount bob;

    @BeforeEach
    void setUp() {
        alice = newUser("U-ALICE", "alice");
        bob = newUser("U-BOB", "bob");
        userAccountRepository.save(alice);
        userAccountRepository.save(bob);

        bookingRepository.save(newBooking("PNR001", alice, LocalDateTime.now().minusDays(2)));
        bookingRepository.save(newBooking("PNR002", alice, LocalDateTime.now().minusDays(1)));
        bookingRepository.save(newBooking("PNR003", bob, LocalDateTime.now()));
    }

    @Test
    void findByUserUserId_returnsOnlyThatUsersBookings() {
        List<Booking> result = bookingRepository.findByUserUserId("U-ALICE");
        assertThat(result).hasSize(2)
                .extracting(Booking::getPnr)
                .containsExactlyInAnyOrder("PNR001", "PNR002");
    }

    @Test
    void findByPnrAndUserUserId_matchesOwner() {
        Optional<Booking> result = bookingRepository.findByPnrAndUserUserId("PNR001", "U-ALICE");
        assertThat(result).isPresent();
        assertThat(result.get().getUser().getUserId()).isEqualTo("U-ALICE");
    }

    @Test
    void findByPnrAndUserUserId_wrongOwner_empty() {
        Optional<Booking> result = bookingRepository.findByPnrAndUserUserId("PNR001", "U-BOB");
        assertThat(result).isEmpty();
    }

    @Test
    void findAllByOrderByBookedAtDesc_isSortedNewestFirst() {
        List<Booking> result = bookingRepository.findAllByOrderByBookedAtDesc();
        assertThat(result).extracting(Booking::getPnr)
                .containsExactly("PNR003", "PNR002", "PNR001");
    }

    private UserAccount newUser(String id, String username) {
        UserAccount u = new UserAccount();
        u.setUserId(id);
        u.setUsername(username);
        u.setPassword("hash");
        u.setRole(UserRole.PASSENGER);
        return u;
    }

    private Booking newBooking(String pnr, UserAccount user, LocalDateTime bookedAt) {
        Booking b = new Booking();
        b.setPnr(pnr);
        b.setFlightNo("UA100");
        b.setFlightDate(LocalDate.of(2026, 6, 1));
        b.setSeatNo("12A");
        b.setFare(new BigDecimal("199.99"));
        b.setUser(user);
        b.setStatus("CONFIRMED");
        b.setBookedAt(bookedAt);
        return b;
    }
}
