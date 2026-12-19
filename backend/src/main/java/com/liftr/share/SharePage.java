package com.liftr.share;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Builds the HTML for a share link: the normal React page, with the default
 * link-preview tags (between the og:start and og:end comments) swapped for this card's.
 */
@Component
public class SharePage {

    private volatile String template;

    String html(ShareCard card, String slug, String baseUrl) {
        String title = card == null ? "LIFTR AI" : card.heading() + ": Level " + card.level() + " on LIFTR AI";
        String description = card == null ? "This share link doesn't exist any more." : card.summary();
        String image = card == null ? baseUrl + "/og-image.png" : baseUrl + "/api/public/shares/" + card.slug() + "/image.png";
        String url = baseUrl + "/s/" + (slug.matches("[A-Za-z0-9]{1,16}") ? slug : "");
        String tags = String.join("\n    ",
                "<meta property=\"og:type\" content=\"website\" />",
                "<meta property=\"og:site_name\" content=\"LIFTR AI\" />",
                meta("og:title", title), meta("og:description", description), meta("og:url", url),
                meta("og:image", image),
                "<meta property=\"og:image:width\" content=\"1200\" />",
                "<meta property=\"og:image:height\" content=\"630\" />",
                "<meta name=\"twitter:card\" content=\"summary_large_image\" />",
                "<meta name=\"twitter:title\" content=\"" + esc(title) + "\" />",
                "<meta name=\"twitter:description\" content=\"" + esc(description) + "\" />",
                "<meta name=\"twitter:image\" content=\"" + esc(image) + "\" />");

        String page = template();
        int start = page.indexOf("<!-- og:start -->"), end = page.indexOf("<!-- og:end -->");
        if (start >= 0 && end > start) {
            page = page.substring(0, start) + "<!-- og:start -->\n    " + tags + "\n    " + page.substring(end);
        } else {
            page = page.replace("</head>", "    " + tags + "\n  </head>");
        }
        return page.replaceFirst("<title>[^<]*</title>", "<title>" + java.util.regex.Matcher.quoteReplacement(esc(title)) + "</title>");
    }

    private String template() {
        String t = template;
        if (t == null) {
            ClassPathResource index = new ClassPathResource("static/index.html");
            if (index.exists()) {
                try (InputStream in = index.getInputStream()) {
                    t = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                } catch (IOException e) {
                    t = null;
                }
            }
            if (t == null) { // local development: the React app is served by Vite instead
                t = "<!doctype html><html lang=\"en\"><head><meta charset=\"UTF-8\" /><title>LIFTR AI</title></head>"
                        + "<body><p>Open this link on the website to see the card.</p></body></html>";
            }
            template = t;
        }
        return t;
    }

    private static String meta(String property, String content) {
        return "<meta property=\"" + property + "\" content=\"" + esc(content) + "\" />";
    }

    private static String esc(String s) {
        return HtmlUtils.htmlEscape(s, StandardCharsets.UTF_8.name());
    }
}
