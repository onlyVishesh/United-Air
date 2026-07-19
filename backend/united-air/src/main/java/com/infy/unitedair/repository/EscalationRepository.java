package com.infy.unitedair.repository;

import com.infy.unitedair.entity.Escalation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EscalationRepository extends JpaRepository<Escalation, Long> {
    List<Escalation> findByPassengerUserId(String userId);
}
