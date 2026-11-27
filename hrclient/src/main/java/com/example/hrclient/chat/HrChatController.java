package com.example.hrclient.chat;

import com.example.hrclient.security.EmployeeIdResolver;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hr/chat")
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "openai")
public class HrChatController {
    private final HrChatService hrChatService;
    private final EmployeeIdResolver employeeIdResolver;

    public HrChatController(HrChatService hrChatService, EmployeeIdResolver employeeIdResolver) {
        this.hrChatService = hrChatService;
        this.employeeIdResolver = employeeIdResolver;
    }

    @PostMapping
    public ChatResponse chat(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChatRequest request) {
        return hrChatService.handle(employeeIdResolver.resolve(jwt), request);
    }
}
