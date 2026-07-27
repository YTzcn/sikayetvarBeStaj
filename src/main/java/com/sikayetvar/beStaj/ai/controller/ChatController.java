package com.sikayetvar.beStaj.ai.controller;

import com.sikayetvar.beStaj.ai.dto.ChatRequest;
import com.sikayetvar.beStaj.ai.dto.ChatResponse;
import com.sikayetvar.beStaj.ai.service.AiChatService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI sağlayıcısı ile temel istek/cevap akışını HTTP üzerinden dışarıya açan controller.
 * Hangi sağlayıcının kullanıldığını bilmez; yalnızca {@link AiChatService} sözleşmesine bağlıdır.
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Validated
public class ChatController {

    final AiChatService chatService;

    /**
     * Kullanıcıdan gelen mesajı AI modeline iletir ve yanıtı döndürür.
     *
     * @param request istemciden gelen sohbet isteği
     * @return modelin ürettiği yanıtı içeren cevap gövdesi
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {

        String reply = chatService.getChatReply(request.message());

        return ResponseEntity.ok(new ChatResponse(reply));
    }
}
