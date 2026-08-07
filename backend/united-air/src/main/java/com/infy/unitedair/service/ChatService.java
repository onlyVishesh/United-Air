package com.infy.unitedair.service;

import com.infy.unitedair.dto.ChatRequest;
import com.infy.unitedair.dto.ChatResponse;

public interface ChatService {
    ChatResponse handleChat(ChatRequest request) throws InterruptedException;
}
