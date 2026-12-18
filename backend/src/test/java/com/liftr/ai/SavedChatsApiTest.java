package com.liftr.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Saved coach chats and meal ideas, with the AI replaced by a mock. */
class SavedChatsApiTest extends IntegrationTest {

    @MockitoBean
    AiGateway gateway;

    private JsonNode chat(String token, Map<String, Object> body) throws Exception {
        return json.readTree(mvc.perform(withJson(auth(post("/api/ai/chat"), token), body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void chatsAreSavedAndContinuedFromTheServer() throws Exception {
        String token = registerUserWithProfile();
        when(gateway.isConfigured()).thenReturn(true);
        when(gateway.complete(anyString(), anyList(), anyString())).thenReturn("First answer", "Second answer");

        long id = chat(token, Map.of("message", "What should I eat after training?")).get("conversationId").asLong();
        chat(token, Map.of("message", "And before?", "conversationId", id));

        ArgumentCaptor<List<AiGateway.Turn>> turns = ArgumentCaptor.forClass(List.class);
        verify(gateway, times(2)).complete(anyString(), turns.capture(), anyString());
        assertThat(turns.getAllValues().get(1)).containsExactly(
                new AiGateway.Turn(true, "What should I eat after training?"), new AiGateway.Turn(false, "First answer"));

        mvc.perform(auth(get("/api/ai/conversations"), token))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].title").value("What should I eat after training?"));
        mvc.perform(auth(get("/api/ai/conversations/" + id), token))
                .andExpect(jsonPath("$.messages.length()").value(4))
                .andExpect(jsonPath("$.messages[3].content").value("Second answer"));
    }

    @Test
    void otherUsersCantSeeOrContinueSomeonesChat() throws Exception {
        String owner = registerUserWithProfile();
        when(gateway.isConfigured()).thenReturn(false);
        long id = chat(owner, Map.of("message", "hi")).get("conversationId").asLong();

        String other = registerUserWithProfile();
        mvc.perform(auth(get("/api/ai/conversations/" + id), other)).andExpect(status().isNotFound());
        mvc.perform(withJson(auth(post("/api/ai/chat"), other), Map.of("message", "hi", "conversationId", id)))
                .andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/ai/conversations/" + id), other)).andExpect(status().isNotFound());

        mvc.perform(auth(delete("/api/ai/conversations/" + id), owner)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/ai/conversations/" + id), owner)).andExpect(status().isNotFound());
    }

    @Test
    void mealIdeasFallBackToTheBuiltInListAndRespectTheDiet() throws Exception {
        String token = registerUserWithProfile();
        when(gateway.isConfigured()).thenReturn(false);
        JsonNode res = json.readTree(mvc.perform(withJson(auth(post("/api/ai/meal-ideas"), token),
                        Map.of("mealType", "DINNER")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(res.get("fallback").asBoolean()).isTrue();
        assertThat(res.get("ideas")).hasSize(3);
        assertThat(res.get("aimCalories").asInt()).isBetween(150, 1500);
        verify(gateway, never()).complete(anyString(), anyList(), anyString());
    }

    @Test
    void mealIdeasFromTheAiAreParsedAndCapped() throws Exception {
        String token = registerUserWithProfile();
        when(gateway.isConfigured()).thenReturn(true);
        when(gateway.complete(anyString(), anyList(), anyString())).thenReturn("""
                Here you go: {"ideas": [
                  {"name": "Paneer bowl", "description": "x", "ingredients": ["100 g paneer"], "calories": 500, "proteinG": 30, "carbsG": 40, "fatG": 20},
                  {"name": "", "calories": 400},
                  {"name": "Huge", "calories": 99999}
                ]}""");
        JsonNode res = json.readTree(mvc.perform(withJson(auth(post("/api/ai/meal-ideas"), token),
                        Map.of("mealType", "LUNCH", "note", "quick")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(res.get("fallback").asBoolean()).isFalse();
        assertThat(res.get("ideas")).hasSize(1);
        assertThat(res.get("ideas").get(0).get("name").asText()).isEqualTo("Paneer bowl");
    }
}
