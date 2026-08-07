package com.sikayetvar.beStaj.ai.service;

import com.sikayetvar.beStaj.ai.config.openai.OpenAiProperties;
import com.sikayetvar.beStaj.ai.dto.openai.OpenAiChatRequest;
import com.sikayetvar.beStaj.ai.dto.openai.OpenAiChatResponse;
import com.sikayetvar.beStaj.ai.dto.openai.OpenAiMessage;
import com.sikayetvar.beStaj.ai.exception.openai.OpenAiIntegrationException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/**
 * {@link AiChatService} sözleşmesinin OpenAI Chat Completions API'sini kullanan implementasyonu.
 */
@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OpenAiChatService implements AiChatService {

    static final String CHAT_COMPLETIONS_PATH = "/chat/completions";
    static final String ROLE_USER = "user";
    static final String ROLE_SYSTEM = "system";

    final RestClient openAiRestClient;
    final OpenAiProperties properties;

    /**
     * Verilen kullanıcı mesajını OpenAI modeline iletir ve üretilen yanıtı döndürür.
     *
     * @param userMessage kullanıcının modele iletmek istediği mesaj
     * @return modelin ürettiği yanıt metni
     * @throws OpenAiIntegrationException API anahtarı tanımlı değilse, istek başarısız olursa
     *                                     veya model boş/eksik yanıt dönerse fırlatılır
     */
    @Override
    public String getChatReply(String userMessage) {

        if (properties.apiKey() == null || properties.apiKey().isBlank())
            throw new OpenAiIntegrationException(
                    "OPENAI_API_KEY tanımlı değil. Lütfen ortam değişkeni olarak ayarlayın.");

        OpenAiChatRequest request = new OpenAiChatRequest(
                properties.model(),
                List.of(new OpenAiMessage(ROLE_USER, userMessage))
        );

        OpenAiChatResponse response = sendRequest(request);

        return extractReply(response);
    }

    /**
     * Sistem talimatını ve kullanıcı mesajını ayrı rollerde OpenAI modeline iletir ve üretilen yanıtı döndürür.
     *
     * @param systemPrompt modele verilecek sistem talimatı
     * @param userMessage  analiz edilecek/işlenecek asıl içerik
     * @return modelin ürettiği yanıt metni
     * @throws OpenAiIntegrationException API anahtarı tanımlı değilse, istek başarısız olursa
     *                                     veya model boş/eksik yanıt dönerse fırlatılır
     */
    @Override
    public String getChatReply(String systemPrompt, String userMessage) {

        if (properties.apiKey() == null || properties.apiKey().isBlank())
            throw new OpenAiIntegrationException(
                    "OPENAI_API_KEY tanımlı değil. Lütfen ortam değişkeni olarak ayarlayın.");

        OpenAiChatRequest request = new OpenAiChatRequest(
                properties.model(),
                List.of(new OpenAiMessage(ROLE_SYSTEM, systemPrompt), new OpenAiMessage(ROLE_USER, userMessage))
        );

        OpenAiChatResponse response = sendRequest(request);

        return extractReply(response);
    }

    private OpenAiChatResponse sendRequest(OpenAiChatRequest request) {

        try {
            return openAiRestClient.post()
                    .uri(CHAT_COMPLETIONS_PATH)
                    .body(request)
                    .retrieve()
                    .body(OpenAiChatResponse.class);
        } catch (RestClientException exception) {
            log.error(exception.getMessage(), exception);
            throw new OpenAiIntegrationException("OpenAI isteği gönderilirken bir hata oluştu.", exception);
        }
    }

    private String extractReply(OpenAiChatResponse response) {

        if (response == null || response.choices() == null || response.choices().isEmpty())
            throw new OpenAiIntegrationException("OpenAI boş yanıt döndürdü.");

        OpenAiMessage message = response.choices().getFirst().message();
        if (message == null || message.content() == null || message.content().isBlank())
            throw new OpenAiIntegrationException("OpenAI modelden gelen mesaj içeriği boş.");

        return message.content();
    }
}
