package com.infy.unitedair.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService();

    @Test
    void generateAndParse_roundTrip() {
        String token = jwtService.generateToken("alice", "USR-000001", "PASSENGER");
        JwtService.ClaimsView claims = jwtService.parseAndValidate(token);

        assertThat(claims).isNotNull();
        assertThat(claims.username()).isEqualTo("alice");
        assertThat(claims.userId()).isEqualTo("USR-000001");
        assertThat(claims.role()).isEqualTo("PASSENGER");
    }

    @Test
    void parse_malformed_returnsNull() {
        assertThat(jwtService.parseAndValidate("not.a.jwt.token.extra")).isNull();
        assertThat(jwtService.parseAndValidate("only-one-part")).isNull();
    }

    @Test
    void parse_tamperedSignature_returnsNull() {
        String token = jwtService.generateToken("bob", "USR-2", "STAFF");
        String[] parts = token.split("\\.");
        String tampered = parts[0] + "." + parts[1] + ".deadbeef";
        assertThat(jwtService.parseAndValidate(tampered)).isNull();
    }
}
