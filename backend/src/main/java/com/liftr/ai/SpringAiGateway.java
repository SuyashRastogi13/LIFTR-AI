package com.liftr.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AiGateway backed by Spring AI. Spring AI creates a ChatModel for the
 * configured provider (Gemini); ChatClient is its fluent API for building a prompt.
 * ObjectProvider lets the app start even when no ChatModel exists (no API key).
 */
@Slf4j
@Component
public class SpringAiGateway implements AiGateway {

    private final ChatClient client;

    public SpringAiGateway(ObjectProvider<ChatModel> chatModel) {
        ChatModel model = chatModel.getIfAvailable();
        this.client = model == null ? null : ChatClient.create(model);
    }

    @Override
    public boolean isConfigured() {
        return client != null;
    }

    @Override
    public String complete(String systemPrompt, List<Turn> history, String message) {
        if (client == null) {
            throw new AiUnavailableException("AI is not configured", null);
        }
        List<Message> messages = history.stream()
                .map(t -> t.fromUser() ? (Message) new UserMessage(t.text()) : new AssistantMessage(t.text()))
                .toList();
        try {
            String text = client.prompt()
                    .system(systemPrompt)
                    .messages(messages)
                    .user(message)
                    .call()
                    .content();
            if (text == null || text.isBlank()) {
                throw new AiUnavailableException("Empty answer from the AI provider", null);
            }
            return text.trim();
        } catch (AiUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            // Log the reason for us, but never pass provider details (or the key) to the user.
            log.warn("AI provider call failed: {}", rootCause(e).getMessage());
            throw new AiUnavailableException("AI provider call failed", e);
        }
    }

    /** The innermost exception usually has the useful reason (bad key, quota, unknown model). */
    private static Throwable rootCause(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        return t;
    }
}
