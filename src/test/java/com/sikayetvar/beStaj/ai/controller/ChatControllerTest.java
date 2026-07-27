package com.sikayetvar.beStaj.ai.controller;

import com.sikayetvar.beStaj.ai.dto.ChatRequest;
import com.sikayetvar.beStaj.ai.dto.ChatResponse;
import com.sikayetvar.beStaj.ai.service.AiChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatControllerTest {

    @Mock
    private AiChatService chatService;

    private ChatController controller;

    @BeforeEach
    void setUp() {
        controller = new ChatController(chatService);
    }

    @Test
    void validMessage_callsServiceAndReturnsReply() {
        when(chatService.getChatReply("Hello")).thenReturn("Hi, how can I help you?");

        ResponseEntity<ChatResponse> response = controller.chat(new ChatRequest("Hello"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().reply()).isEqualTo("Hi, how can I help you?");
        verify(chatService).getChatReply("Hello");
    }
}
