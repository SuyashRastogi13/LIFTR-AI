package com.liftr.share;

import com.liftr.achievement.AchievementResponse;
import com.liftr.achievement.AchievementService;
import com.liftr.common.exception.BadRequestException;
import com.liftr.common.exception.NotFoundException;
import com.liftr.user.User;
import com.liftr.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/**
 * "Share my progress": freezes the user's current numbers into a card behind a
 * random link. Only what's on the card is public: no email, no logs, no weight.
 */
@Service
@RequiredArgsConstructor
public class ShareService {

    static final int MAX_PER_DAY = 10;
    static final int KEEP_PER_USER = 20;
    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String COLUMNS = "id, slug, display_name, level, level_title, xp, level_xp, level_span, day_streak, "
            + "best_streak, workouts, records, badges_earned, badges_total, views, created_at";
    private static final RowMapper<ShareCard> MAPPER = (rs, i) -> new ShareCard(rs.getLong(1), rs.getString(2), rs.getString(3),
            rs.getInt(4), rs.getString(5), rs.getLong(6), rs.getLong(7), rs.getLong(8), rs.getInt(9), rs.getInt(10),
            rs.getInt(11), rs.getInt(12), rs.getInt(13), rs.getInt(14), rs.getInt(15), rs.getTimestamp(16).toInstant());

    private final JdbcTemplate jdbc;
    private final AchievementService achievementService;
    private final UserRepository userRepository;
    private final Clock clock;
    private final com.liftr.user.GuestGuard guestGuard;

    @Transactional
    public ShareCard create(Long userId, boolean showName, ZoneId zone) {
        guestGuard.requireAccount(userId, "make public share links");
        Integer recent = jdbc.queryForObject("SELECT count(*) FROM progress_shares WHERE user_id = ? AND created_at > ?",
                Integer.class, userId, Timestamp.from(clock.instant().minus(Duration.ofDays(1))));
        if (recent != null && recent >= MAX_PER_DAY) {
            throw new BadRequestException("You've made " + MAX_PER_DAY + " share links today. Reuse one below, or try again tomorrow.");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        AchievementResponse a = achievementService.summary(userId, LocalDate.now(clock.withZone(zone)), zone);
        long workouts = count(a, "workouts"), records = count(a, "records");
        long earned = a.badges().stream().filter(AchievementResponse.Badge::earned).count();
        String name = showName ? firstName(user.getFullName()) : null;

        String slug = newSlug();
        jdbc.update("INSERT INTO progress_shares (user_id, slug, display_name, level, level_title, xp, level_xp, level_span, "
                        + "day_streak, best_streak, workouts, records, badges_earned, badges_total, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                userId, slug, name, a.level(), a.title(), a.xp(), a.levelXp(), a.levelSpan(), a.dayStreak(), a.bestDayStreak(),
                (int) workouts, (int) records, (int) earned, a.badges().size(), Timestamp.from(clock.instant()));
        // Keep the newest few; older links stop working.
        jdbc.update("""
                DELETE FROM progress_shares WHERE user_id = ? AND id NOT IN (
                    SELECT id FROM progress_shares WHERE user_id = ? ORDER BY created_at DESC, id DESC LIMIT ?)""",
                userId, userId, KEEP_PER_USER);
        return jdbc.queryForObject("SELECT " + COLUMNS + " FROM progress_shares WHERE slug = ?", MAPPER, slug);
    }

    @Transactional(readOnly = true)
    public List<ShareCard> mine(Long userId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM progress_shares WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                MAPPER, userId);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        if (jdbc.update("DELETE FROM progress_shares WHERE id = ? AND user_id = ?", id, userId) == 0) {
            throw new NotFoundException("Share link not found");
        }
    }

    /** Public: anyone with the link. Counts a view each time the page is opened. */
    @Transactional
    public ShareCard view(String slug) {
        ShareCard card = find(slug).orElseThrow(() -> new NotFoundException("This share link doesn't exist any more"));
        jdbc.update("UPDATE progress_shares SET views = views + 1 WHERE id = ?", card.id());
        return card;
    }

    @Transactional(readOnly = true)
    public Optional<ShareCard> find(String slug) {
        if (slug == null || !slug.matches("[A-Za-z0-9]{6,16}")) return Optional.empty();
        return jdbc.query("SELECT " + COLUMNS + " FROM progress_shares WHERE slug = ?", MAPPER, slug).stream().findFirst();
    }

    private static long count(AchievementResponse a, String key) {
        return a.breakdown().stream().filter(l -> l.key().equals(key)).mapToLong(AchievementResponse.XpLine::count).findFirst().orElse(0);
    }

    static String firstName(String fullName) {
        if (fullName == null || fullName.isBlank()) return null;
        String first = fullName.strip().split("\\s+")[0];
        return first.length() > 30 ? first.substring(0, 30) : first;
    }

    private static String newSlug() {
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return sb.toString();
    }
}
