package com.infy.unitedair.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.infy.unitedair.entity.Booking;

public interface BookingRepository extends JpaRepository<Booking, String> {
	List<Booking> findByUserUserId(String userId);

	Optional<Booking> findByPnrAndUserUserId(String pnr, String userId);

	List<Booking> findAllByOrderByBookedAtDesc();
}
