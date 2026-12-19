package com.liftr.donate;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.regex.Pattern;

/**
 * The "Support LIFTR AI" page's payment options, read from environment
 * variables. Every option only links out: UPI goes straight to the owner's
 * bank app, Stripe and Buy Me a Coffee run their own checkout pages, so no
 * payment ever passes through (or gets stuck in) this server. Anything not
 * set, or not in the expected form, is left out and its button isn't shown.
 */
@Slf4j
@RestController
public class SupportController {

    private static final Pattern UPI_ID = Pattern.compile("^[A-Za-z0-9._-]{2,256}@[A-Za-z][A-Za-z0-9]{1,63}$");
    private static final Pattern STRIPE = Pattern.compile("^https://(buy|donate)\\.stripe\\.com/[A-Za-z0-9_/-]{4,200}$");
    private static final Pattern BMC = Pattern.compile("^https://(www\\.)?buymeacoffee\\.com/[A-Za-z0-9_.-]{1,100}/?$");

    public record SupportOptions(boolean enabled, String upiId, String upiName, String stripeUrl, String coffeeUrl) {}

    private final SupportOptions options;

    public SupportController(@Value("${app.support.upi-id:}") String upiId,
                             @Value("${app.support.upi-name:}") String upiName,
                             @Value("${app.support.stripe-url:}") String stripeUrl,
                             @Value("${app.support.coffee-url:}") String coffeeUrl) {
        String upi = check("SUPPORT_UPI_ID", upiId, UPI_ID);
        String stripe = check("SUPPORT_STRIPE_URL", stripeUrl, STRIPE);
        String coffee = check("SUPPORT_COFFEE_URL", coffeeUrl, BMC);
        String name = upiName == null || upiName.isBlank() ? null : upiName.strip().replaceAll("[^\\p{L}\\p{N} .'-]", "");
        if (name != null && name.length() > 50) name = name.substring(0, 50);
        this.options = new SupportOptions(upi != null || stripe != null || coffee != null, upi, upi == null ? null : name, stripe, coffee);
    }

    @GetMapping("/api/public/support")
    public SupportOptions support() {
        return options;
    }

    private static String check(String name, String value, Pattern pattern) {
        if (value == null || value.isBlank()) return null;
        String v = value.strip();
        if (pattern.matcher(v).matches()) return v;
        log.warn("{} is set but doesn't look right, so it is hidden on the Support page", name);
        return null;
    }
}
