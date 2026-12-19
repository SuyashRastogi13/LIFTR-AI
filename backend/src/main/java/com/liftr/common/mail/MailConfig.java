package com.liftr.common.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Picks how email is sent.
 *
 * Render's free plan blocks the usual email ports (SMTP 465/587), so we send
 * through Brevo's web API over normal HTTPS instead. Brevo's free plan allows
 * 300 emails a day. Set BREVO_API_KEY and MAIL_FROM (a sender address you
 * verified in Brevo). Without them, emails are written to the server log,
 * which is fine for local development.
 */
@Slf4j
@Configuration
public class MailConfig {

    @Bean
    public MailSender mailSender(@Value("${app.mail.brevo-api-key:}") String apiKey,
                                 @Value("${app.mail.from:}") String from,
                                 @Value("${app.mail.from-name:LIFTR AI}") String fromName) {
        if (apiKey.isBlank() || from.isBlank()) {
            log.info("Email is not set up (BREVO_API_KEY / MAIL_FROM); emails will be written to the log");
            return new MailSender() {
                @Override
                public void send(String toEmail, String toName, String subject, String text, String html) {
                    log.info("Email not sent (no email service). To: {} | {}\n{}", toEmail, subject, text);
                }

                @Override
                public void send(String toEmail, String toName, String subject, String text, String html, Attachment file) {
                    log.info("Email not sent (no email service). To: {} | {} | attachment {} ({} bytes)",
                            toEmail, subject, file.fileName(), file.content().length);
                }

                @Override
                public boolean isConfigured() {
                    return false;
                }
            };
        }
        log.info("Email is set up: Brevo, sender {}", from);
        RestClient client = RestClient.builder()
                .baseUrl("https://api.brevo.com/v3")
                .defaultHeader("api-key", apiKey)
                .build();
        return new MailSender() {
            @Override
            public void send(String toEmail, String toName, String subject, String text, String html) {
                post(toEmail, toName, subject, html, null);
            }

            @Override
            public void send(String toEmail, String toName, String subject, String text, String html, Attachment file) {
                post(toEmail, toName, subject, html, file);
            }

            private void post(String toEmail, String toName, String subject, String html, Attachment file) {
                Map<String, Object> body = new java.util.HashMap<>(Map.of(
                        "sender", Map.of("name", fromName, "email", from),
                        "to", List.of(Map.of("email", toEmail, "name", toName)),
                        "subject", subject,
                        // Brevo takes one body type per email; HTML shows the link as a button-like link.
                        "htmlContent", html));
                if (file != null) {
                    // Brevo takes attachments as base64 text.
                    body.put("attachment", List.of(Map.of("name", file.fileName(),
                            "content", java.util.Base64.getEncoder().encodeToString(file.content()))));
                }
                // A refusal (wrong key, blocked IP, sender not verified) throws with Brevo's reason in the message.
                String reply = client.post().uri("/smtp/email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);
                log.info("Email accepted by Brevo: \"{}\" {}", subject, reply);
            }

            @Override
            public boolean isConfigured() {
                return true;
            }
        };
    }
}
