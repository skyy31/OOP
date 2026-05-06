package com.backend.demo.controller;

import com.backend.demo.dto.ChatRequest;
import com.backend.demo.dto.ChatResponse;
import com.backend.demo.service.ai.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("${api.prefix}/ai")
@CrossOrigin(origins = "*")
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/chat")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<ChatResponse> askChat(@Valid @RequestBody ChatRequest request) {
        return ResponseEntity.ok(chatService.askQuestion(request));
    }
}
