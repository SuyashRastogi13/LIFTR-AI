package com.liftr.ai;

/** The AI provider failed, timed out, hit its quota, or isn't configured. Services catch this and fall back. */
public class AiUnavailableException extends RuntimeException {
    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
