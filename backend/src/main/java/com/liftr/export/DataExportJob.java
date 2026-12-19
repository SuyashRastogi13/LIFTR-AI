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
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Emails every user a PDF of their data before the free database expires.
 *
 * DATA_EXPORT_DATE (e.g. 2027-01-15) turns it on. From that date on, the job
 * checks when the app starts and then every hour, and emails each user who
 * hasn't had their export yet. Render's free server sleeps when nobody visits,
 * so a GitHub Actions workflow (keep-awake.yml) visits the site each day; the
 * check runs as soon as the server wakes. data_export_log makes sure nobody
 * gets it twice. Without an email service set up, it waits and tries again.
 */
@Slf4j
@Component
public class DataExportJob {

    /** Brevo's free plan sends up to 300 emails a day; stay below that per run. */
    static final int MAX_PER_RUN = 250;

    private final UserRepository userRepository;
    private final DataExportService exportService;
    private final MailSender mailSender;
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final String sendOn;
    private final String expiresOn;
    private final String appUrl;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public DataExportJob(UserRepository userRepository, DataExportService exportService, MailSender mailSender,
                         JdbcTemplate jdbc, Clock clock,
                         @Value("${app.data-export.date:}") String sendOn,
                         @Value("${app.data-export.expires-on:}") String expiresOn,
                         @Value("${app.base-url}") String appUrl) {
        this.userRepository = userRepository;
        this.exportService = exportService;
        this.mailSender = mailSender;
        this.jdbc = jdbc;
        this.clock = clock;
        this.sendOn = sendOn.trim();
        this.expiresOn = expiresOn.trim();
        this.appUrl = appUrl;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        // A separate thread, so a slow send never delays the app starting up.
        Thread.ofVirtual().start(this::runIfDue);
    }

    @Scheduled(cron = "0 5 * * * *") // every hour, at minute 5
    public void hourly() {
        runIfDue();
    }

    /** Returns how many emails were sent this run. */
    public int runIfDue() {
        if (sendOn.isEmpty()) return 0;
        LocalDate today = LocalDate.now(clock.withZone(ZoneId.of("Asia/Kolkata")));
        if (today.isBefore(LocalDate.parse(sendOn))) return 0;
        if (!mailSender.isConfigured()) {
            log.warn("Data export is due but email isn't set up (BREVO_API_KEY / MAIL_FROM); will retry");
            return 0;
        }
        if (!running.compareAndSet(false, true)) return 0;
        try {
            List<Long> pending = jdbc.queryForList(
                    "SELECT u.id FROM users u WHERE NOT EXISTS (SELECT 1 FROM data_export_log l WHERE l.user_id = u.id) "
                            + "ORDER BY u.id LIMIT " + MAX_PER_RUN, Long.class);
            int sent = 0;
            for (Long userId : pending) {
                if (sendOne(userId)) sent++;
            }
            if (sent > 0) log.info("Data export emailed to {} users", sent);
            return sent;
        } finally {
            running.set(false);
        }
    }

    private boolean sendOne(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return false;
        try {
            byte[] pdf = exportService.buildPdf(userId);
            String when = expiresOn.isEmpty() ? "soon"
                    : "on " + LocalDate.parse(expiresOn).format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH));
            String name = HtmlUtils.htmlEscape(user.getFullName());
            String html = "<p>Hi " + name + ",</p>"
                    + "<p>LIFTR AI runs on a free database that will be reset " + when + ". "
                    + "Attached is a PDF with everything you logged: your profile and targets, meals, workouts, plans, "
                    + "water, weight and measurements, and your AI coach chats.</p>"
                    + "<p>You can also download it any time from Settings, then Account, at "
                    + "<a href=\"" + HtmlUtils.htmlEscape(appUrl) + "\">" + HtmlUtils.htmlEscape(appUrl) + "</a>.</p>"
                    + "<p>Thanks for using LIFTR AI.</p>";
            mailSender.send(user.getEmail(), user.getFullName(), "Your LIFTR AI data (before the database reset)",
                    null, html, new MailSender.Attachment("liftr-ai-my-data.pdf", pdf));
            jdbc.update("INSERT INTO data_export_log (user_id) VALUES (?) ON CONFLICT DO NOTHING", userId);
            return true;
        } catch (RuntimeException e) {
            // Not recorded, so the next run tries this user again.
            log.warn("Data export email failed for user {}: {}", userId, e.getMessage());
            return false;
        }
    }
}
