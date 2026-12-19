package com.liftr.auth;

import com.liftr.common.mail.MailSender;
import com.liftr.user.EmailPreferenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sends a short welcome email after sign-up. It goes out on a background thread once the
 * new account is saved, so a slow or failing email service never slows or breaks sign-up.
 */
@Slf4j
@Service
public class WelcomeEmailService {

    private final MailSender mailSender;
    private final EmailPreferenceService emailPreferences;
    private final String appUrl;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public WelcomeEmailService(MailSender mailSender, EmailPreferenceService emailPreferences, @Value("${app.base-url}") String appUrl) {
        this.mailSender = mailSender;
        this.emailPreferences = emailPreferences;
        this.appUrl = appUrl.endsWith("/") ? appUrl.substring(0, appUrl.length() - 1) : appUrl;
    }

    public void sendAfterSignUp(Long userId, String email, String fullName) {
        Runnable send = () -> executor.submit(() -> send(userId, email, fullName));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }

    void send(Long userId, String email, String fullName) {
        String first = fullName.trim().split("\\s+")[0];
        String url = appUrl + "/dashboard";
        String text = "Hi " + first + ",\n\nWelcome to LIFTR AI! Your account is ready.\n\n"
                + "Start here: " + url + "\n\n"
                + "1. Finish your profile to get calorie and protein targets.\n"
                + "2. Log a meal, a glass of water or a workout.\n"
                + "3. Ask the AI coach anything about your training.\n\n"
                + "Every log earns XP, so you'll level up as you go.\n\nThe LIFTR AI team\n\n"
                + "Don't want emails from us? Unsubscribe: " + emailPreferences.unsubscribeLink(userId);
        String html = "<p>Hi " + HtmlUtils.htmlEscape(first) + ",</p>"
                + "<p><b>Welcome to LIFTR AI!</b> Your account is ready.</p>"
                + "<ol><li>Finish your profile to get calorie and protein targets.</li>"
                + "<li>Log a meal, a glass of water or a workout.</li>"
                + "<li>Ask the AI coach anything about your training.</li></ol>"
                + "<p>Every log earns XP, so you'll level up as you go.</p>"
                // Plain text, not <a href>, so the email service doesn't rewrite it into a tracking link.
                + "<p>Start here: <b>" + HtmlUtils.htmlEscape(url) + "</b></p>"
                + "<p>The LIFTR AI team</p>"
                + unsubscribeFooter(emailPreferences.unsubscribeLink(userId));
        try {
            mailSender.send(email, fullName, "Welcome to LIFTR AI", text, html);
        } catch (RuntimeException e) {
            log.warn("Welcome email failed: {}", e.getMessage());
        }
    }

    /** Small grey footer with the one-click unsubscribe link, as plain text (see the note above). */
    public static String unsubscribeFooter(String link) {
        return "<p style=\"color:#888;font-size:12px;margin-top:24px\">Don't want emails like this? Unsubscribe here: "
                + HtmlUtils.htmlEscape(link) + "<br>You'll still get password reset emails when you ask for them.</p>";
    }
}
