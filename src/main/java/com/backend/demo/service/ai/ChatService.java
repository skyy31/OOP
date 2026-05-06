package com.backend.demo.service.ai;

import com.backend.demo.dto.ChatRequest;
import com.backend.demo.dto.ChatResponse;

public interface ChatService {
    ChatResponse askQuestion(ChatRequest request);
}
