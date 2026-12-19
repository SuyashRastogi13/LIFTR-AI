package com.liftr.share;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ShareApiTest extends IntegrationTest {

    @Test
    void shareLinkShowsTheCardToAnyoneAndOnlyTheOwnerCanDeleteIt() throws Exception {
        String owner = registerUserWithProfile();
        String other = registerUser();

        String created = mvc.perform(withJson(auth(post("/api/shares"), owner), Map.of("showName", true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.heading").value("Test’s progress"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();
        String url = json.readTree(created).get("url").asText();
        String slug = url.substring(url.lastIndexOf('/') + 1);
        assertThat(slug).matches("[A-Za-z0-9]{10}");

        // Public, no login: the card's numbers but nothing private
        mvc.perform(get("/api/public/shares/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value(1))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());

        byte[] png = mvc.perform(get("/api/public/shares/" + slug + "/image.png"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
        assertThat(img.getWidth()).isEqualTo(1200);
        assertThat(img.getHeight()).isEqualTo(630);

        String page = mvc.perform(get("/s/" + slug)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(page).contains("og:image", "/api/public/shares/" + slug + "/image.png", "Level 1");

        mvc.perform(auth(get("/api/shares/mine"), owner)).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].views").value(1));
        mvc.perform(auth(delete("/api/shares/" + id), other)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/shares/" + id), owner)).andExpect(status().isNoContent());
        mvc.perform(get("/api/public/shares/" + slug)).andExpect(status().isNotFound());
    }

    @Test
    void nameCanBeLeftOff() throws Exception {
        String owner = registerUserWithProfile();
        mvc.perform(withJson(auth(post("/api/shares"), owner), Map.of("showName", false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.heading").value("My LIFTR AI progress"));
    }

    @Test
    void creatingNeedsLogin() throws Exception {
        mvc.perform(withJson(post("/api/shares"), Map.of("showName", true))).andExpect(status().isUnauthorized());
    }
}
