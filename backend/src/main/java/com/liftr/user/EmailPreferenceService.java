package com.liftr.user;

import com.liftr.common.config.AppProperties;
import com.liftr.common.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Email on/off, and the one-click unsubscribe link put in every non-essential email.
 *
 * The link carries the user id and an HMAC of it, signed with a key derived from the
 * server secret. Nobody can make a valid link for another user, and the link needs no login,
 * so it works from any mail app. It only ever turns emails OFF.
 */
@Service
public class EmailPreferenceService {

    private final UserRepository userRepository;
    private final byte[] key;
    private final String appUrl;

    public EmailPreferenceService(UserRepository userRepository, AppProperties props, @Value("${app.base-url}") String appUrl) {
        this.userRepository = userRepository;
        this.key = ("unsubscribe:" + props.jwt().secret()).getBytes(StandardCharsets.UTF_8);
        this.appUrl = appUrl.endsWith("/") ? appUrl.substring(0, appUrl.length() - 1) : appUrl;
    }

    /** The link to show in an email, e.g. https://site/unsubscribe?u=12&t=abc… */
    public String unsubscribeLink(Long userId) {
        return appUrl + "/unsubscribe?u=" + userId + "&t=" + sign(userId);
    }

    @Transactional
    public void unsubscribe(Long userId, String token) {
        if (userId == null || token == null
                || !MessageDigest.isEqual(sign(userId).getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            throw new BadRequestException("This unsubscribe link isn't valid. Turn emails off in Settings instead.");
        }
        // A deleted account simply has nothing left to unsubscribe.
        userRepository.findById(userId).ifPresent(user -> {
            user.setEmailUpdates(false);
            user.setMonthlyExport(false);
        });
    }

    @Transactional
    public void setEmailUpdates(Long userId, boolean enabled) {
        User user = userRepository.findById(userId).orElseThrow();
        if (user.isGuest()) {
            throw new com.liftr.common.exception.GuestNotAllowedException("Guest mode can't receive emails. Save your account (it's free) to do this.");
        }
        user.setEmailUpdates(enabled);
    }

    String sign(Long userId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] sig = mac.doFinal(String.valueOf(userId).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(sig).substring(0, 32);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
