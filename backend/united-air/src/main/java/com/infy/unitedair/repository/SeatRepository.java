package com.infy.unitedair.repository;

import com.infy.unitedair.entity.Seat;
import com.infy.unitedair.entity.SeatClass;
import com.infy.unitedair.entity.SeatId;
import com.infy.unitedair.entity.SeatOccupancyStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, SeatId> {

    List<Seat> findByIdFlightNo(String flightNo);

    Optional<Seat> findFirstByIdFlightNoAndSeatClassAndOccupancyStatusOrderByIdSeatNoAsc(
            String flightNo,
            SeatClass seatClass,
            SeatOccupancyStatus occupancyStatus
    );
}
