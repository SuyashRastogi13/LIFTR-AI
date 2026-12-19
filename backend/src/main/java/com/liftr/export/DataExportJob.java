package com.liftr.export;

import com.liftr.common.mail.MailSender;
import com.liftr.user.User;
import com.liftr.user.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Emails a PDF of the month's data to every user who said yes to it.
 *
 * When: on the last day of each month from 8 pm India time, so it covers the
 * 1st to the last day. Render's free server sleeps when nobody visits, so a
 * GitHub Actions workflow (keep-awake.yml) wakes it at 9 pm; the check runs at
 * start-up and every hour. If the server was asleep all evening, the first two
 * days of the next month catch up on the missed month.
 *
 * Who: users with monthly_export = TRUE. monthly_export_log makes sure each
 * user gets each month only once. If email isn't set up, it waits and retries.
 */
@Slf4j
@Component
public class DataExportJob {

    static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    static final int SEND_FROM_HOUR = 20;
    static final int CATCH_UP_DAYS = 2;
    /** Brevo's free plan sends up to 300 emails a day; stay below that per run. */
    static final int MAX_PER_RUN = 250;

    private final UserRepository userRepository;
    private final DataExportService exportService;
    private final MailSender mailSender;
    private final com.liftr.user.EmailPreferenceService emailPreferences;
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final boolean enabled;
    private final String appUrl;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public DataExportJob(UserRepository userRepository, DataExportService exportService, MailSender mailSender,
                         com.liftr.user.EmailPreferenceService emailPreferences, JdbcTemplate jdbc, Clock clock,
                         @Value("${app.monthly-export.enabled:true}") boolean enabled,
                         @Value("${app.base-url}") String appUrl) {
        this.userRepository = userRepository;
        this.exportService = exportService;
        this.mailSender = mailSender;
        this.emailPreferences = emailPreferences;
        this.jdbc = jdbc;
        this.clock = clock;
        this.enabled = enabled;
        this.appUrl = appUrl;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        // A separate thread, so a slow send never delays the app starting up.
        Thread.ofVirtual().start(this::runIfDue);
    }

    @Scheduled(cron = "0 5 * * * *", zone = "Asia/Kolkata") // every hour, at minute 5
    public void hourly() {
        runIfDue();
    }

    /** Which month is due right now, if any. */
    static Optional<YearMonth> dueMonth(LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        boolean lastDay = today.equals(YearMonth.from(today).atEndOfMonth());
        if (lastDay && now.getHour() >= SEND_FROM_HOUR) {
            return Optional.of(YearMonth.from(today));
        }
        if (today.getDayOfMonth() <= CATCH_UP_DAYS) {
            return Optional.of(YearMonth.from(today).minusMonths(1));
        }
        return Optional.empty();
    }

    /** Returns how many emails were sent this run. */
    public int runIfDue() {
        if (!enabled) return 0;
        Optional<YearMonth> due = dueMonth(LocalDateTime.now(clock.withZone(ZONE)));
        if (due.isEmpty()) return 0;
        if (!mailSender.isConfigured()) {
            log.warn("Monthly data PDFs are due but email isn't set up (BREVO_API_KEY / MAIL_FROM); will retry");
            return 0;
        }
        if (!running.compareAndSet(false, true)) return 0;
        try {
            return sendFor(due.get());
        } finally {
            running.set(false);
        }
    }

    int sendFor(YearMonth month) {
        String period = month.toString(); // 2026-12
        List<Long> pending = jdbc.queryForList(
                "SELECT u.id FROM users u WHERE u.monthly_export = TRUE AND u.email_updates = TRUE AND NOT EXISTS "
                        + "(SELECT 1 FROM monthly_export_log l WHERE l.user_id = u.id AND l.period = ?) "
                        + "ORDER BY u.id LIMIT " + MAX_PER_RUN, Long.class, period);
        int sent = 0;
        for (Long userId : pending) {
            if (sendOne(userId, month)) sent++;
        }
        if (sent > 0) log.info("Monthly data PDF for {} emailed to {} users", period, sent);
        return sent;
    }

    private boolean sendOne(Long userId, YearMonth month) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return false;
        try {
            byte[] pdf = exportService.buildPdf(userId, month);
            String monthName = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
            String url = HtmlUtils.htmlEscape(appUrl);
            String html = "<p>Hi " + HtmlUtils.htmlEscape(user.getFullName()) + ",</p>"
                    + "<p>Here’s your LIFTR AI data for " + monthName + ", from the 1st to the last day of the month: "
                    + "meals, workouts, water, weight and measurements, and AI coach chats, plus your current profile, "
                    + "targets and plans.</p>"
                    + "<p>You get this because you turned on the monthly PDF. To stop it, open Settings, then Account, "
                    + "at " + url + ".</p>" // plain text, so the email service doesn't rewrite it into a tracking link
                    + com.liftr.auth.WelcomeEmailService.unsubscribeFooter(emailPreferences.unsubscribeLink(userId));
            mailSender.send(user.getEmail(), user.getFullName(), "Your LIFTR AI data for " + monthName,
                    null, html, new MailSender.Attachment("liftr-ai-" + month + ".pdf", pdf));
            jdbc.update("INSERT INTO monthly_export_log (user_id, period) VALUES (?, ?) ON CONFLICT DO NOTHING",
                    userId, month.toString());
            return true;
        } catch (RuntimeException e) {
            // Not recorded, so the next run tries this user again.
            log.warn("Monthly data PDF failed for user {}: {}", userId, e.getMessage());
            return false;
        }
    }
}
