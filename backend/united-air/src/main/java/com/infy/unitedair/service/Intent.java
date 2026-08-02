package com.infy.unitedair.service;

public enum Intent {
    BAGGAGE_POLICY("baggage_policy"),
    FLIGHT_SEARCH("flight_search"),
    CHECKIN_STATUS("checkin_status"),
    UNKNOWN("unknown");

    private final String id;

    Intent(String id) { this.id = id; }

    public String id() { return id; }
}
