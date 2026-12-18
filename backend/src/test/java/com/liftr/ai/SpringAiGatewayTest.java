package com.liftr.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The gateway must give up on a provider that never answers, instead of hanging the request. */
class SpringAiGatewayTest {

    @Test
    @SuppressWarnings("unchecked")
    void slowProviderTimesOut() {
        ChatModel slow = mock(ChatModel.class);
        when(slow.call(any(Prompt.class))).thenAnswer(inv -> {
            Thread.sleep(5_000);
            return null;
        });
        ObjectProvider<ChatModel> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(slow);

        SpringAiGateway gateway = new SpringAiGateway(provider, Duration.ofMillis(300));

        long start = System.nanoTime();
        assertThatThrownBy(() -> gateway.complete("system", List.of(), "hi"))
                .isInstanceOf(AiUnavailableException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
    }
}
