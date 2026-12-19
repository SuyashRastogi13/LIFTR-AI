package com.liftr.auth.reset;

import com.liftr.auth.LoginAttemptLimiter;
import com.liftr.common.exception.BadRequestException;
import com.liftr.common.mail.MailSender;
import com.liftr.user.User;
import com.liftr.user.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * "Forgot password": email a one-time link, then let the user pick a new password.
 *
 * Safety rules:
 * - The answer is the same whether or not the email has an account, so nobody
 *   can use this form to find out who is registered.
 * - The token is 32 random bytes; only its SHA-256 hash is stored.
 * - A link works once and expires after 30 minutes.
 * - At most 3 links per account per hour.
 */
@Slf4j
@Service
public class PasswordResetService {

    static final Duration LIFETIME = Duration.ofMinutes(30);
    static final int MAX_PER_HOUR = 3;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailSender mailSender;
    private final LoginAttemptLimiter loginLimiter;
    private final Clock clock;
    private final String appUrl;
    private final SecureRandom random = new SecureRandom();
    // Email is sent in the background so the reply takes the same time for every address.
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public PasswordResetService(UserRepository userRepository, PasswordResetTokenRepository tokenRepository,
                                PasswordEncoder passwordEncoder, MailSender mailSender,
                                LoginAttemptLimiter loginLimiter, Clock clock,
                                @Value("${app.base-url}") String appUrl) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.loginLimiter = loginLimiter;
        this.clock = clock;
        this.appUrl = appUrl.endsWith("/") ? appUrl.substring(0, appUrl.length() - 1) : appUrl;
    }

    @Transactional
    public void requestReset(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || user.isGuest()) {
            log.info("Password reset asked for an email with no account; nothing sent");
            return; // Same reply as a real account; see the class comment.
        }
        Instant now = clock.instant();
        if (tokenRepository.countByUserIdAndCreatedAtAfter(user.getId(), now.minus(Duration.ofHours(1))) >= MAX_PER_HOUR) {
            log.info("Password reset limit reached for user {}", user.getId());
            return;
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        PasswordResetToken entity = new PasswordResetToken();
        entity.setUser(user);
        entity.setTokenHash(hash(token));
        entity.setExpiresAt(now.plus(LIFETIME));
        tokenRepository.save(entity);

        String link = appUrl + "/reset-password?token=" + token;
        String name = user.getFullName();
        executor.submit(() -> sendEmail(email, name, link));
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        Instant now = clock.instant();
        PasswordResetToken entity = tokenRepository.findByTokenHash(hash(token))
                .filter(t -> t.getUsedAt() == null && t.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new BadRequestException(
                        "This reset link has expired or was already used. Ask for a new one."));
        User user = entity.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        entity.setUsedAt(now);
        tokenRepository.markAllUsed(user.getId(), now);
        // A fresh password should not stay locked by earlier wrong guesses.
        loginLimiter.recordSuccess(user.getEmail());
    }

    private void sendEmail(String email, String name, String link) {
        String text = "Hi " + name + ",\n\n"
                + "Someone asked to reset the password for your LIFTR AI account.\n"
                + "Open this link within 30 minutes to choose a new password:\n\n" + link + "\n\n"
                + "If this wasn't you, ignore this email. Your password stays the same.";
        String html = "<p>Hi " + HtmlUtils.htmlEscape(name) + ",</p>"
                + "<p>Someone asked to reset the password for your LIFTR AI account. "
                + "Open this link within 30 minutes to choose a new password:</p>"
                // Plain text on purpose, not <a href>: the email service rewrites real links to pass
                // through its click tracker, which can stop the link working. Mail apps still make it clickable.
                + "<p style=\"font-size:15px;word-break:break-all\"><b>" + HtmlUtils.htmlEscape(link) + "</b></p>"
                + "<p style=\"color:#666;font-size:13px\">If the link isn't clickable, copy it into your browser.</p>"
                + "<p>If this wasn't you, ignore this email. Your password stays the same.</p>";
        try {
            mailSender.send(email, name, "Reset your LIFTR AI password", text, html);
        } catch (RuntimeException e) {
            log.warn("Password reset email failed: {}", e.getMessage());
        }
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
