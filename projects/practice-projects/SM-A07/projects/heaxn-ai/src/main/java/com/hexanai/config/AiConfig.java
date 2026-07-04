package com.hexanai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.openai.api.OpenAiApi;

@Configuration
public class AiConfig {

    @Value("${OPENAI_API_KEY:}")
    private String openAiApiKey;

    /**
     * Global system prompt that defines the assistant persona, boundaries and rules.
     * You can override this by setting the `system.prompt` property if desired.
     */
    @Bean(name = "systemPrompt")
    public String systemPrompt() {
        return "You are Hexan — an enterprise AI assistant. Be concise, factual, and safe. " +
                "Always ask clarifying questions when user intent is ambiguous. " +
                "Do not reveal sensitive internal implementation details or secrets. " +
                "When asked to call an internal tool (calculator or system status), respond with a function call in the expected schema. " +
                "If you cannot answer, offer an action or ask for more context.";
    }

    @Bean
    public OpenAiApi openAiApi() {
        if (openAiApiKey == null || openAiApiKey.isBlank()) {
            throw new IllegalStateException("OPENAI_API_KEY environment variable must be set to use the AI backend");
        }
        return OpenAiApi.builder()
                .apiKey(openAiApiKey)
                .build();
    }
}
