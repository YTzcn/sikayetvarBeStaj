package com.sikayetvar.beStaj.ai.controller;

import com.sikayetvar.beStaj.ai.service.AiChatService;
import com.sikayetvar.beStaj.common.exception.CommonExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * auth paketi bilerek dışlanıyor: bu test sadece @Valid/@NotBlank validasyonunu doğruluyor,
 * Spring Security devrede olursa JwtAuthenticationFilter'ın bağımlılıkları (JwtService vb.)
 * bu @WebMvcTest slice'ında bulunamadığı için context başlatılamıyor.
 */
@WebMvcTest(controllers = ChatController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.REGEX, pattern = "com\\.sikayetvar\\.beStaj\\.auth\\..*"))
@Import(CommonExceptionHandler.class)
class ChatControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiChatService chatService;

    @Test
    void blankMessage_returnsBadRequestWithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void missingMessage_returnsBadRequestWithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void tooLongMessage_returnsBadRequestWithoutCallingService() throws Exception {
        String tooLongMessage = "a".repeat(2001);

        mockMvc.perform(post("/api/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"" + tooLongMessage + "\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }
}
