package com.liftr.ai;

import java.util.List;

/**
 * The only class that talks to the AI provider. Everything else depends on
 * this interface, so tests can replace it with a mock and the provider can
 * change (Gemini today) without touching the coach logic.
 */
public interface AiGateway {

    /** One earlier message in the conversation. */
    record Turn(boolean fromUser, String text) {
    }

    /** False when no API key is set; the coach then answers from the user's data only. */
    boolean isConfigured();

    /**
     * Sends a system prompt, earlier turns and the new message; returns the model's text.
     * Throws AiUnavailableException when the provider fails or times out.
     */
    String complete(String systemPrompt, List<Turn> history, String message);
}
