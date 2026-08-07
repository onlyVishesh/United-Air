package com.infy.unitedair.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;

import com.infy.unitedair.dto.ChatMessageDto;
import com.infy.unitedair.service.SessionService;

@Service
public class SessionServiceImpl implements SessionService {

    private final ConcurrentHashMap<String, List<ChatMessageDto>> histories = new ConcurrentHashMap<>();

    @Override
    public String getOrCreate(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return UUID.randomUUID().toString();
        }
        try {
            UUID parsed = UUID.fromString(sessionId.trim());
            return parsed.toString();
        } catch (Exception e) {
            return UUID.randomUUID().toString();
        }
    }

    @Override
    public void record(String sessionId, String role, String content) {
        if (sessionId == null || content == null) {
            return;
        }
        histories.computeIfAbsent(sessionId, k -> new CopyOnWriteArrayList<>())
                .add(new ChatMessageDto(role, content));
    }

    @Override
    public List<ChatMessageDto> history(String sessionId) {
        List<ChatMessageDto> messages = histories.get(sessionId);
        return messages == null ? new ArrayList<>() : new ArrayList<>(messages);
    }

    @Override
    public Map<String, List<ChatMessageDto>> allHistories() {
        Map<String, List<ChatMessageDto>> snapshot = new LinkedHashMap<>();
        histories.forEach((sessionId, messages) -> snapshot.put(sessionId, new ArrayList<>(messages)));
        return snapshot;
    }

    @Override
    public boolean clear(String sessionId) {
        return histories.remove(sessionId) != null;
    }
}
