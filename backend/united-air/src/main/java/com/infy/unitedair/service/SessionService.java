package com.infy.unitedair.service;

import java.util.List;
import java.util.Map;

import com.infy.unitedair.dto.ChatMessageDto;

public interface SessionService {
    /**
     * Return existing sessionId if valid, otherwise generate and return a new UUID
     * string.
     */
    String getOrCreate(String sessionId);

    /**
     * Append a message ("user" or "assistant") to the session's conversation
     * history.
     */
    void record(String sessionId, String role, String content);

    /**
     * Return the conversation history for a session (empty list if unknown).
     */
    List<ChatMessageDto> history(String sessionId);

    /**
     * Snapshot all known session histories keyed by session id.
     */
    Map<String, List<ChatMessageDto>> allHistories();

    /**
     * End a session and clear its history. Returns true if the session existed.
     */
    boolean clear(String sessionId);
}
