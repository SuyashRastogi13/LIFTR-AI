package com.liftr.suggestion;

import com.liftr.common.exception.BadRequestException;
import com.liftr.common.exception.NotFoundException;
import com.liftr.suggestion.SuggestionDtos.AdminSuggestion;
import com.liftr.suggestion.SuggestionDtos.Category;
import com.liftr.suggestion.SuggestionDtos.MySuggestion;
import com.liftr.suggestion.SuggestionDtos.SuggestionRequest;
import com.liftr.user.Role;
import com.liftr.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.util.List;

/** Suggestions from users. Anyone logged in can send; only admins can read them all. */
@Service
@RequiredArgsConstructor
public class SuggestionService {

    static final int MAX_PER_DAY = 5;

    private final JdbcTemplate jdbc;
    private final UserRepository userRepository;
    private final Clock clock;
    private final com.liftr.user.GuestGuard guestGuard;

    @Transactional
    public MySuggestion create(Long userId, SuggestionRequest req) {
        guestGuard.requireAccount(userId, "send suggestions");
        Timestamp since = Timestamp.from(clock.instant().minus(Duration.ofDays(1)));
        Integer recent = jdbc.queryForObject("SELECT count(*) FROM suggestions WHERE user_id = ? AND created_at > ?",
                Integer.class, userId, since);
        if (recent != null && recent >= MAX_PER_DAY) {
            throw new BadRequestException("Thanks! You've sent " + MAX_PER_DAY + " suggestions today. Please send more tomorrow.");
        }
        Long id = jdbc.queryForObject("INSERT INTO suggestions (user_id, category, message, created_at) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class, userId, req.category().name(), req.message().trim(), Timestamp.from(clock.instant()));
        return mine(userId).stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
    }

    @Transactional(readOnly = true)
    public List<MySuggestion> mine(Long userId) {
        return jdbc.query("SELECT id, category, message, created_at FROM suggestions WHERE user_id = ? ORDER BY created_at DESC LIMIT 20",
                (rs, i) -> new MySuggestion(rs.getLong(1), Category.valueOf(rs.getString(2)), rs.getString(3), rs.getTimestamp(4).toInstant()),
                userId);
    }

    @Transactional(readOnly = true)
    public List<AdminSuggestion> all(Long adminId) {
        requireAdmin(adminId);
        return jdbc.query("""
                SELECT s.id, s.category, s.message, s.created_at, u.id, u.full_name, u.email
                FROM suggestions s JOIN users u ON u.id = s.user_id
                ORDER BY s.created_at DESC LIMIT 500""",
                (rs, i) -> new AdminSuggestion(rs.getLong(1), Category.valueOf(rs.getString(2)), rs.getString(3),
                        rs.getTimestamp(4).toInstant(), rs.getLong(5), rs.getString(6), rs.getString(7)));
    }

    @Transactional
    public void delete(Long adminId, Long id) {
        requireAdmin(adminId);
        if (jdbc.update("DELETE FROM suggestions WHERE id = ?", id) == 0) {
            throw new NotFoundException("Suggestion not found");
        }
    }

    /** The JWT role is checked by SecurityConfig too; this checks the database, so removing admin works at once. */
    private void requireAdmin(Long userId) {
        boolean admin = userRepository.findById(userId).map(u -> u.getRole() == Role.ADMIN).orElse(false);
        if (!admin) throw new AccessDeniedException("Admins only");
    }
}
