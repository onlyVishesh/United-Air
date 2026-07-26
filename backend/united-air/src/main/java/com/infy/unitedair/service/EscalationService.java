package com.infy.unitedair.service;

import com.infy.unitedair.dto.EscalationRequest;
import com.infy.unitedair.dto.EscalationResponse;

public interface EscalationService {
    EscalationResponse createEscalation(EscalationRequest request, String raisedByUserId);
}
