package com.liftr.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

/**
 * Spring AI's Gemini client refuses to start without an API key, which would
 * stop the whole app. An EnvironmentPostProcessor runs after application.yml
 * is read but before any beans are created, so here we can say: "no key, so
 * don't create a chat model at all". The AI features then report
 * "not configured" instead of crashing. Registered in META-INF/spring.factories.
 */
public class AiKeyCheck implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        String provider = env.getProperty("spring.ai.model.chat", "google-genai");
        String key = env.getProperty("spring.ai.google.genai.api-key", "");
        if ("google-genai".equals(provider) && key.isBlank()) {
            env.getPropertySources().addFirst(new MapPropertySource("liftrAiOff", Map.of(
                    "spring.ai.model.chat", "none",
                    "spring.ai.model.embedding", "none",
                    "spring.ai.model.embedding.text", "none")));
        }
    }
}
