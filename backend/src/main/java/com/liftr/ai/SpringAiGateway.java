package com.liftr.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * AiGateway backed by Spring AI. Spring AI creates a ChatModel for the
 * configured provider (Gemini); ChatClient is its fluent API for building a prompt.
 * ObjectProvider lets the app start even when no ChatModel exists (no API key).
 */
@Slf4j
@Component
public class SpringAiGateway implements AiGateway {

    private final ChatClient client;
    private final Duration timeout;

    /*
     * The Gemini client has no overall time limit, so a slow or stalled call
     * could hang a request forever. We run each call on a virtual thread
     * (cheap, Java 21) and stop waiting after `timeout`; the coach then falls
     * back to its data-only answer instead of the browser timing out.
     */
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public SpringAiGateway(ObjectProvider<ChatModel> chatModel,
                           @Value("${app.ai.timeout:40s}") Duration timeout) {
        ChatModel model = chatModel.getIfAvailable();
        this.client = model == null ? null : ChatClient.create(model);
        this.timeout = timeout;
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
        CompletableFuture<String> call = CompletableFuture.supplyAsync(() -> client.prompt()
                .system(systemPrompt)
                .messages(messages)
                .user(message)
                .call()
                .content(), executor);
        try {
            String text = call.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (text == null || text.isBlank()) {
                throw new AiUnavailableException("Empty answer from the AI provider", null);
            }
            return text.trim();
        } catch (TimeoutException e) {
            call.cancel(true);
            log.warn("AI provider call failed: no answer within {} s", timeout.toSeconds());
            throw new AiUnavailableException("AI provider timed out", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiUnavailableException("Interrupted while waiting for the AI provider", e);
        } catch (ExecutionException e) {
            // The call itself failed (bad key, quota, unknown model...): unwrap and handle below.
            log.warn("AI provider call failed: {}", rootCause(e).getMessage());
            throw new AiUnavailableException("AI provider call failed", e.getCause());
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
