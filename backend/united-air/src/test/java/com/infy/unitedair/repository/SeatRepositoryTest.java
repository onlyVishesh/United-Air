package com.infy.unitedair.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.infy.unitedair.entity.Seat;
import com.infy.unitedair.entity.SeatClass;
import com.infy.unitedair.entity.SeatId;

@DataJpaTest
class SeatRepositoryTest {

    @Autowired
    private SeatRepository seatRepository;

    @Test
    void findByIdFlightNo_returnsOnlyMatchingFlight() {
        seatRepository.save(newSeat("UA400", "1A", SeatClass.BUSINESS));
        seatRepository.save(newSeat("UA400", "10C", SeatClass.ECO));
        seatRepository.save(newSeat("UA401", "5B", SeatClass.PREM_ECO));

        List<Seat> result = seatRepository.findByIdFlightNo("UA400");

        assertThat(result).hasSize(2)
                .allSatisfy(s -> assertThat(s.getId().getFlightNo()).isEqualTo("UA400"));
    }

    @Test
    void findByIdFlightNo_noMatch_empty() {
        seatRepository.save(newSeat("UA500", "1A", SeatClass.ECO));
        assertThat(seatRepository.findByIdFlightNo("UA999")).isEmpty();
    }

    private Seat newSeat(String flightNo, String seatNo, SeatClass seatClass) {
        Seat s = new Seat();
        s.setId(new SeatId(flightNo, seatNo));
        s.setSeatClass(seatClass);
        s.setFare(new BigDecimal("150.00"));
        return s;
    }
}
