package com.hexanai.memory;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory chat memory that stores ordered messages per sessionId.
 * This is intentionally lightweight and suitable for single-instance deployments
 * or as a reference implementation. Replace with Redis or a persistent store for
 * production horizontal scaling.
 */
@Service
public class ChatMemoryService {

    private final Map<String, List<Message>> memory = new ConcurrentHashMap<>();

    public static class Message {
        private final String role; // "user" | "assistant" | "system"
        private final String content;
        private final Instant createdAt;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
            this.createdAt = Instant.now();
        }

        public String getRole() {
            return role;
        }

        public String getContent() {
            return content;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }
    }

    public List<Message> getConversation(String sessionId) {
        return Collections.unmodifiableList(memory.getOrDefault(sessionId, new ArrayList<>()));
    }

    public void addUserMessage(String sessionId, String content) {
        addMessage(sessionId, new Message("user", content));
    }

    public void addAssistantMessage(String sessionId, String content) {
        addMessage(sessionId, new Message("assistant", content));
    }

    public void addSystemMessage(String sessionId, String content) {
        addMessage(sessionId, new Message("system", content));
    }

    private void addMessage(String sessionId, Message message) {
        memory.computeIfAbsent(sessionId, id -> new ArrayList<>()).add(message);
    }

    public void clearSession(String sessionId) {
        memory.remove(sessionId);
    }

    public void importMessages(String sessionId, List<Message> messages) {
        memory.put(sessionId, new ArrayList<>(messages));
    }
}
