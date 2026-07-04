package com.hexanai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hexanai.memory.ChatMemoryService;
import com.hexanai.model.ChatRequest;
import com.hexanai.model.ChatResponse;
import com.hexanai.tools.CustomTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.openai.api.OpenAiApi.ChatCompletionMessage;
import org.springframework.ai.openai.api.OpenAiApi.FunctionTool;
import org.springframework.ai.openai.api.OpenAiApi.FunctionTool.Function;
import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final String DEFAULT_MODEL = "gpt-4o-mini";
    private static final String AI_BUSY_MESSAGE = "The AI is currently busy. Please try again in a moment.";

    private final OpenAiApi openAiApi;
    private final ChatMemoryService memoryService;
    private final CustomTools customTools;
    private final ObjectMapper objectMapper;
    private final String systemPrompt;

    public ChatService(OpenAiApi openAiApi,
                       ChatMemoryService memoryService,
                       CustomTools customTools,
                       ObjectMapper objectMapper,
                       String systemPrompt) {
        this.openAiApi = openAiApi;
        this.memoryService = memoryService;
        this.customTools = customTools;
        this.objectMapper = objectMapper;
        this.systemPrompt = systemPrompt;
    }

    public ChatResponse chat(ChatRequest request) {
        String sessionId = request.getSessionId();
        String userMessage = request.getMessage();

        memoryService.addUserMessage(sessionId, userMessage);

        try {
            OpenAiApi.ChatCompletionRequest completionRequest = buildChatRequest(sessionId, userMessage);
            ResponseEntity<OpenAiApi.ChatCompletion> completionEntity = openAiApi.chatCompletionEntity(completionRequest);
            OpenAiApi.ChatCompletion completion = completionEntity.getBody();

            if (completion == null || completion.choices().isEmpty()) {
                return new ChatResponse(sessionId, "I could not generate a response right now. Please try again.");
            }

            OpenAiApi.ChatCompletion.Choice choice = completion.choices().get(0);
            String finalText = resolveAssistantResponse(sessionId, choice);

            memoryService.addAssistantMessage(sessionId, finalText);
            return new ChatResponse(sessionId, finalText);
        } catch (WebClientResponseException ex) {
            log.warn("AI API call failed with HTTP status {}", ex.getStatusCode(), ex);
            return buildAiErrorResponse(sessionId, ex);
        } catch (ToolExecutionException ex) {
            log.warn("AI tool execution failed", ex);
            return new ChatResponse(sessionId, AI_BUSY_MESSAGE);
        } catch (Exception ex) {
            log.error("Unexpected AI error", ex);
            return new ChatResponse(sessionId, AI_BUSY_MESSAGE);
        }
    }

    public Flux<String> streamChat(ChatRequest request) {
        String sessionId = request.getSessionId();
        String userMessage = request.getMessage();

        memoryService.addUserMessage(sessionId, userMessage);
        OpenAiApi.ChatCompletionRequest completionRequest = buildChatRequest(sessionId, userMessage);

        return Flux.defer(() -> openAiApi.chatCompletionStream(completionRequest)
                .flatMap(chunk -> Flux.fromIterable(chunk.choices()))
                .map(choice -> {
                    ChatCompletionMessage delta = choice.delta();
                    if (delta == null || delta.rawContent() == null) {
                        return "";
                    }
                    return delta.rawContent().toString();
                })
                .onErrorResume(throwable -> {
                    log.warn("Streaming AI call failed", throwable);
                    return Flux.just(AI_BUSY_MESSAGE);
                }))
                .onErrorResume(throwable -> {
                    log.warn("Failed to initialize AI stream", throwable);
                    return Flux.just(AI_BUSY_MESSAGE);
                });
    }

    private OpenAiApi.ChatCompletionRequest buildChatRequest(String sessionId, String userMessage) {
        List<ChatCompletionMessage> conversation = new ArrayList<>();
        conversation.add(new ChatCompletionMessage(systemPrompt, ChatCompletionMessage.Role.SYSTEM));

        memoryService.getConversation(sessionId).forEach(entry ->
                conversation.add(new ChatCompletionMessage(entry.getContent(), resolveRole(entry.getRole())))
        );

        conversation.add(new ChatCompletionMessage(userMessage, ChatCompletionMessage.Role.USER));

        return new OpenAiApi.ChatCompletionRequest(conversation, DEFAULT_MODEL, List.of(calculatorFunction()), "auto");
    }

    private FunctionTool calculatorFunction() {
        Map<String, Object> expressionProperty = Map.of(
                "type", "string",
                "description", "A mathematical expression to evaluate."
        );

        Map<String, Object> parameters = Map.of(
                "type", "object",
                "properties", Map.of("expr", expressionProperty),
                "required", List.of("expr")
        );

        Function function = new Function(
                "calculate",
                "Evaluate a simple arithmetic expression and return structured JSON with result and error fields.",
                parameters,
                Boolean.FALSE
        );

        return new FunctionTool(FunctionTool.Type.FUNCTION, function);
    }

    private ChatCompletionMessage.Role resolveRole(String role) {
        return switch (role.toLowerCase()) {
            case "assistant" -> ChatCompletionMessage.Role.ASSISTANT;
            case "system" -> ChatCompletionMessage.Role.SYSTEM;
            default -> ChatCompletionMessage.Role.USER;
        };
    }

    private String resolveAssistantResponse(String sessionId, OpenAiApi.ChatCompletion.Choice choice) {
        ChatCompletionMessage message = choice.message();
        if (message == null) {
            return "I received an empty response from the AI model.";
        }

        if (message.toolCalls() != null && !message.toolCalls().isEmpty()) {
            return handleFunctionCall(sessionId, message.toolCalls().get(0));
        }

        Object content = message.rawContent();
        return content != null ? content.toString().trim() : "";
    }

    private ChatResponse buildAiErrorResponse(String sessionId, WebClientResponseException ex) {
        if (ex.getStatusCode().is5xxServerError() || ex.getStatusCode().value() == 429) {
            return new ChatResponse(sessionId, AI_BUSY_MESSAGE);
        }
        return new ChatResponse(sessionId, "The AI service returned an error. Please try again later.");
    }

    private String handleFunctionCall(String sessionId, OpenAiApi.ChatCompletionMessage.ToolCall toolCall) {
        try {
            OpenAiApi.ChatCompletionMessage.ChatCompletionFunction function = toolCall.function();
            if (function == null) {
                return "Unable to execute tool: missing function payload.";
            }

            String functionName = function.name();
            String arguments = function.arguments();
            JsonNode parsedArguments = objectMapper.readTree(arguments);

            if ("calculate" .equals(functionName)) {
                String expression = parsedArguments.path("expr").asText();
                Map<String, Object> toolResult = customTools.calculate(expression);
                String toolContent = objectMapper.writeValueAsString(toolResult);
                memoryService.addAssistantMessage(sessionId, "[Tool calculate] " + toolContent);

                OpenAiApi.ChatCompletionMessage assistantToolCall = new ChatCompletionMessage(function, ChatCompletionMessage.Role.ASSISTANT);
                OpenAiApi.ChatCompletionMessage functionResult = new ChatCompletionMessage(
                        toolContent,
                        ChatCompletionMessage.Role.TOOL,
                        "calculate",
                        null,
                        null,
                        null,
                        null,
                        null
                );

                OpenAiApi.ChatCompletionRequest followUpRequest = new OpenAiApi.ChatCompletionRequest(
                        List.of(new ChatCompletionMessage(systemPrompt, ChatCompletionMessage.Role.SYSTEM), assistantToolCall, functionResult),
                        DEFAULT_MODEL,
                        List.of(calculatorFunction()),
                        "auto"
                );

                ResponseEntity<OpenAiApi.ChatCompletion> followUpEntity = openAiApi.chatCompletionEntity(followUpRequest);
                OpenAiApi.ChatCompletion followUpCompletion = followUpEntity.getBody();
                if (followUpCompletion == null || followUpCompletion.choices().isEmpty()) {
                    return toolContent;
                }

                OpenAiApi.ChatCompletion.Choice followUpChoice = followUpCompletion.choices().get(0);
                ChatCompletionMessage followUpMessage = followUpChoice.message();
                String followUpText = followUpMessage != null && followUpMessage.rawContent() != null ? followUpMessage.rawContent().toString() : null;
                return followUpText != null ? followUpText.trim() : toolContent;
            }

            return "Unsupported tool requested: " + functionName;
        } catch (Exception e) {
            log.error("Failed to execute function call", e);
            return "Unable to execute tool function: " + e.getMessage();
        }
    }
}
