package com.liftr.ai;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Our own Gemini client, used instead of the one Spring AI would build
 * (Spring AI's is marked @ConditionalOnMissingBean, so defining one here replaces it).
 *
 * Why: Google's client retries busy (503) and rate-limit (429) answers up to
 * five times with growing pauses and has no overall time limit, so one coach
 * question could wait more than a minute and the real error never reached our
 * logs. Here it tries once and gives up after the timeout, so the coach falls
 * back quickly and the log shows the actual reason.
 *
 * Only created when a key is set; without a key the app runs with AI turned off.
 */
@Configuration
@ConditionalOnExpression("'${spring.ai.google.genai.api-key:}' != ''")
public class GeminiClientConfig {

    @Bean
    public Client googleGenAiClient(@Value("${spring.ai.google.genai.api-key}") String apiKey,
                                    @Value("${app.ai.timeout:40s}") Duration timeout) {
        // Stop a little before our own 40 s limit so the request really ends
        // (rather than running on in the background and using up quota).
        int millis = (int) Math.max(5_000, timeout.toMillis() - 2_000);
        HttpOptions options = HttpOptions.builder()
                .timeout(millis)
                .retryOptions(HttpRetryOptions.builder().attempts(1).build())
                .build();
        return Client.builder().apiKey(apiKey).httpOptions(options).build();
    }
}
