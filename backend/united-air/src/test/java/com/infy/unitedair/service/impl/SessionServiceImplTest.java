package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.infy.unitedair.dto.ChatMessageDto;

class SessionServiceImplTest {

    private final SessionServiceImpl service = new SessionServiceImpl();

    @Test
    void getOrCreate_null_generatesUuid() {
        String id = service.getOrCreate(null);
        assertThat(UUID.fromString(id)).isNotNull();
    }

    @Test
    void getOrCreate_blank_generatesUuid() {
        assertThat(service.getOrCreate("  ")).isNotBlank();
    }

    @Test
    void getOrCreate_validUuid_returnsSame() {
        String uuid = UUID.randomUUID().toString();
        assertThat(service.getOrCreate(uuid)).isEqualTo(uuid);
    }

    @Test
    void getOrCreate_invalid_generatesNew() {
        String id = service.getOrCreate("not-a-uuid");
        assertThat(UUID.fromString(id)).isNotNull();
    }

    @Test
    void recordAndHistory() {
        service.record("s1", "user", "hello");
        service.record("s1", "assistant", "hi");

        assertThat(service.history("s1")).hasSize(2);
        assertThat(service.history("s1").get(0).getContent()).isEqualTo("hello");
    }

    @Test
    void record_nullSessionOrContent_ignored() {
        service.record(null, "user", "x");
        service.record("s2", "user", null);
        assertThat(service.history("s2")).isEmpty();
    }

    @Test
    void history_unknown_returnsEmpty() {
        assertThat(service.history("nope")).isEmpty();
    }

    @Test
    void allHistories_snapshot() {
        service.record("s1", "user", "a");
        var all = service.allHistories();
        assertThat(all).containsKey("s1");
        assertThat(all.get("s1")).extracting(ChatMessageDto::getContent).containsExactly("a");
    }

    @Test
    void clear_existing_true_missing_false() {
        service.record("s1", "user", "a");
        assertThat(service.clear("s1")).isTrue();
        assertThat(service.clear("s1")).isFalse();
    }
}
