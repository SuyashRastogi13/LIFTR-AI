package com.liftr.visit;

import com.liftr.user.Role;
import com.liftr.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Simple visitor stats, kept in our own database (no cookies, no paid service).
 * Days are counted in India time, like the rest of the app's reports.
 */
@Service
@RequiredArgsConstructor
public class VisitService {

    static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final Pattern SEGMENT = Pattern.compile("[a-z0-9-]{1,40}");
    private static final Pattern BOT = Pattern.compile("(?i)bot|crawl|spider|preview|facebookexternalhit|headless|curl|wget|python|java/");
    /** Visitor hashes are only needed to count unique visitors per day; old ones are deleted. */
    static final int KEEP_VISITOR_DAYS = 120;

    public record DayStat(LocalDate date, long views, long visitors) {}
    public record PageStat(String path, long views) {}
    public record VisitStats(int days, long viewsToday, long visitorsToday, long views7, long visitors7,
                             long viewsTotal, long visitorsTotal, List<DayStat> daily, List<PageStat> topPages) {}

    private final JdbcTemplate jdbc;
    private final UserRepository userRepository;
    private final Clock clock;

    @Value("${app.jwt.secret}")
    private String secret;

    /** Counts one page view. Bots and odd paths are ignored rather than rejected. */
    @Transactional
    public void record(String rawPath, String ip, String userAgent) {
        if (userAgent == null || userAgent.isBlank() || BOT.matcher(userAgent).find()) return;
        String path = normalise(rawPath);
        if (path == null) return;
        LocalDate day = LocalDate.now(clock.withZone(ZONE));
        jdbc.update("""
                INSERT INTO page_views (day, path, views) VALUES (?, ?, 1)
                ON CONFLICT (day, path) DO UPDATE SET views = page_views.views + 1""", Date.valueOf(day), path);
        jdbc.update("INSERT INTO daily_visitors (day, visitor_hash) VALUES (?, ?) ON CONFLICT DO NOTHING",
                Date.valueOf(day), visitorHash(day, ip, userAgent));
    }

    @Transactional(readOnly = true)
    public VisitStats stats(Long adminId, int days) {
        boolean admin = userRepository.findById(adminId).map(u -> u.getRole() == Role.ADMIN).orElse(false);
        if (!admin) throw new AccessDeniedException("Admins only");
        int span = Math.max(7, Math.min(days, 90));
        LocalDate today = LocalDate.now(clock.withZone(ZONE));
        LocalDate from = today.minusDays(span - 1L);

        Map<LocalDate, long[]> byDay = new LinkedHashMap<>();
        for (LocalDate d = from; !d.isAfter(today); d = d.plusDays(1)) byDay.put(d, new long[2]);
        jdbc.query("SELECT day, SUM(views) FROM page_views WHERE day >= ? GROUP BY day",
                rs -> { long[] v = byDay.get(rs.getDate(1).toLocalDate()); if (v != null) v[0] = rs.getLong(2); },
                Date.valueOf(from));
        jdbc.query("SELECT day, COUNT(*) FROM daily_visitors WHERE day >= ? GROUP BY day",
                rs -> { long[] v = byDay.get(rs.getDate(1).toLocalDate()); if (v != null) v[1] = rs.getLong(2); },
                Date.valueOf(from));
        List<DayStat> daily = byDay.entrySet().stream().map(e -> new DayStat(e.getKey(), e.getValue()[0], e.getValue()[1])).toList();

        List<PageStat> top = jdbc.query("""
                SELECT path, SUM(views) AS v FROM page_views WHERE day >= ?
                GROUP BY path ORDER BY v DESC, path LIMIT 10""",
                (rs, i) -> new PageStat(rs.getString(1), rs.getLong(2)), Date.valueOf(from));

        LocalDate weekStart = today.minusDays(6);
        long viewsToday = 0, visitorsToday = 0, views7 = 0, visitors7 = 0, viewsTotal = 0, visitorsTotal = 0;
        for (DayStat d : daily) {
            viewsTotal += d.views(); visitorsTotal += d.visitors();
            if (!d.date().isBefore(weekStart)) { views7 += d.views(); visitors7 += d.visitors(); }
            if (d.date().equals(today)) { viewsToday = d.views(); visitorsToday = d.visitors(); }
        }
        return new VisitStats(span, viewsToday, visitorsToday, views7, visitors7, viewsTotal, visitorsTotal, daily, top);
    }

    /** Once a day: visitor hashes are only kept as long as the stats need them. */
    @Scheduled(cron = "0 15 3 * * *", zone = "Asia/Kolkata")
    @Transactional
    public void forgetOldVisitors() {
        LocalDate cutoff = LocalDate.now(clock.withZone(ZONE)).minusDays(KEEP_VISITOR_DAYS);
        jdbc.update("DELETE FROM daily_visitors WHERE day < ?", Date.valueOf(cutoff));
    }

    /** Keeps only the first part of the address, so /s/abc123 counts as /s and no ids or tokens are stored. */
    static String normalise(String raw) {
        if (raw == null) return null;
        String p = raw.split("[?#]", 2)[0].toLowerCase(Locale.ROOT);
        if (!p.startsWith("/")) return null;
        String first = p.substring(1).split("/", 2)[0];
        if (first.isEmpty()) return "/";
        return SEGMENT.matcher(first).matches() ? "/" + first : null;
    }

    private String visitorHash(LocalDate day, String ip, String userAgent) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(("visits:" + secret).getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] h = mac.doFinal((day + "|" + ip + "|" + userAgent).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h, 0, 16);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
