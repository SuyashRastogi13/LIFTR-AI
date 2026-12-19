package com.liftr.export;

import com.liftr.ai.history.AiConversation;
import com.liftr.ai.history.AiConversationRepository;
import com.liftr.ai.history.AiMessage;
import com.liftr.ai.history.AiMessageRepository;
import com.liftr.common.exception.NotFoundException;
import com.liftr.hydration.WaterEntry;
import com.liftr.hydration.WaterEntryRepository;
import com.liftr.nutrition.FoodEntry;
import com.liftr.nutrition.FoodEntryRepository;
import com.liftr.plan.PlanExercise;
import com.liftr.plan.WorkoutPlan;
import com.liftr.plan.WorkoutPlanRepository;
import com.liftr.progress.ProgressEntry;
import com.liftr.progress.ProgressEntryRepository;
import com.liftr.user.User;
import com.liftr.user.UserProfile;
import com.liftr.user.UserProfileRepository;
import com.liftr.user.UserRepository;
import com.liftr.workout.Workout;
import com.liftr.workout.WorkoutExercise;
import com.liftr.workout.WorkoutRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Builds one PDF with everything a user has stored in LIFTR AI: profile and
 * targets, food log, workouts, plans, water, body measurements and coach chats.
 * Used for the "Download my data" button and the email sent before the free
 * database expires.
 */
@Service
@RequiredArgsConstructor
public class DataExportService {

    private static final Color BRAND = new Color(0x0E, 0x7A, 0x55);
    private static final Color HEADER_BG = new Color(0xE8, 0xF3, 0xEE);
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, BRAND);
    private static final Font H2 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, BRAND);
    private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 9);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
    private static final Font MUTED = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final FoodEntryRepository foodEntryRepository;
    private final WaterEntryRepository waterEntryRepository;
    private final WorkoutRepository workoutRepository;
    private final WorkoutPlanRepository planRepository;
    private final ProgressEntryRepository progressRepository;
    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;
    private final Clock clock;

    /** Times in the PDF use this zone (the app's users are in India by default). */
    private final ZoneId zone = ZoneId.of("Asia/Kolkata");

    /** Everything the user has ever stored. */
    @Transactional(readOnly = true)
    public byte[] buildPdf(Long userId) {
        return build(userId, null);
    }

    /**
     * One month: logs from the 1st to the last day of that month (India time),
     * plus the current profile, targets and plans.
     */
    @Transactional(readOnly = true)
    public byte[] buildPdf(Long userId, YearMonth month) {
        return build(userId, month);
    }

    /** This month so far: the 1st of the current month (India time) up to today. Same layout as the monthly email. */
    @Transactional(readOnly = true)
    public byte[] buildCurrentMonthPdf(Long userId) {
        return build(userId, YearMonth.from(clock.instant().atZone(zone)));
    }

    private byte[] build(Long userId, YearMonth month) {
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 40, 40);
        PdfWriter.getInstance(doc, out);
        doc.open();

        LocalDate today = LocalDate.ofInstant(clock.instant(), zone);
        boolean soFar = month != null && month.equals(YearMonth.from(today));
        String title = month == null ? "LIFTR AI: your data"
                : "LIFTR AI: your data for " + month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
                + (soFar ? " so far" : "");
        doc.add(new Paragraph(title, TITLE));
        doc.add(new Paragraph(user.getFullName() + " · " + user.getEmail(), BOLD));
        doc.add(new Paragraph("Exported " + DATE_TIME.format(clock.instant().atZone(zone))
                + " (India time). " + (month == null ? "Everything LIFTR AI has stored for your account."
                : "Logs from " + DATE.format(month.atDay(1)) + " to " + DATE.format(soFar ? today : month.atEndOfMonth())
                + ", with your current profile, targets and plans."), MUTED));

        LocalDate from = month == null ? null : month.atDay(1);
        LocalDate to = month == null ? null : month.atEndOfMonth();
        Instant start = from == null ? null : from.atStartOfDay(zone).toInstant();
        Instant end = to == null ? null : to.plusDays(1).atStartOfDay(zone).toInstant();

        profile(doc, user);
        food(doc, month == null ? foodEntryRepository.findByUserIdOrderByConsumedAtAsc(userId)
                : foodEntryRepository.findByUserIdAndConsumedAtGreaterThanEqualAndConsumedAtLessThanOrderByConsumedAtAsc(userId, start, end));
        workouts(doc, month == null ? workoutRepository.findByUserIdOrderByWorkoutDateAscIdAsc(userId)
                : workoutRepository.findByUserIdAndWorkoutDateBetweenOrderByWorkoutDateAsc(userId, from, to));
        plans(doc, planRepository.findByUserIdOrderByActiveDescUpdatedAtDesc(userId));
        water(doc, month == null ? waterEntryRepository.findByUserIdOrderByConsumedAtAsc(userId)
                : waterEntryRepository.findByUserIdAndConsumedAtGreaterThanEqualAndConsumedAtLessThanOrderByConsumedAtAsc(userId, start, end));
        progress(doc, month == null ? progressRepository.findByUserIdOrderByEntryDateAsc(userId)
                : progressRepository.findByUserIdAndEntryDateBetweenOrderByEntryDateAsc(userId, from, to));
        chats(doc, conversationRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .filter(c -> month == null || (!c.getCreatedAt().isBefore(start) && c.getCreatedAt().isBefore(end)))
                .toList());

        doc.close();
        return out.toByteArray();
    }

    // ---- Sections ----

    private void profile(Document doc, User user) {
        section(doc, "Profile and targets", null);
        UserProfile p = profileRepository.findByUserId(user.getId()).orElse(null);
        if (p == null) {
            empty(doc, "No profile yet.");
            return;
        }
        PdfPTable t = table(new float[]{1, 2});
        row(t, "Name", user.getFullName());
        row(t, "Email", user.getEmail());
        row(t, "Joined", date(user.getCreatedAt()));
        row(t, "Age", str(p.getAge()));
        row(t, "Height", num(p.getHeightCm()) + " cm");
        row(t, "Weight (profile)", num(p.getWeightKg()) + " kg");
        row(t, "Sex", label(p.getSex()));
        row(t, "Goal", label(p.getGoal()));
        row(t, "Activity level", label(p.getActivityLevel()));
        row(t, "Experience", label(p.getExperience()));
        row(t, "Workout days a week", str(p.getWorkoutDays()));
        row(t, "Diet preference", label(p.getDietaryPreference()));
        row(t, "Diet restrictions", p.getDietaryRestrictions());
        row(t, "Takes creatine", p.isTakesCreatine() ? "Yes" : "No");
        row(t, "Daily calories target", str(p.getCalorieTarget()) + " kcal");
        row(t, "Protein / carbs / fat targets", str(p.getProteinTargetG()) + " g / " + str(p.getCarbsTargetG())
                + " g / " + str(p.getFatTargetG()) + " g");
        add(doc, t);
    }

    private void food(Document doc, List<FoodEntry> entries) {
        section(doc, "Food log", entries.size() + " entries");
        if (entries.isEmpty()) { empty(doc, "No food logged."); return; }
        PdfPTable t = table(new float[]{2.2f, 1.1f, 3.2f, 1.3f, 0.9f, 1.2f, 1.1f, 0.9f});
        header(t, "Date and time", "Meal", "Food", "Servings", "kcal", "Protein g", "Carbs g", "Fat g");
        for (FoodEntry e : entries) {
            cells(t, dateTime(e.getConsumedAt()), label(e.getMealType()), e.getFoodName(), num(e.getServings()),
                    num0(e.getCalories()), num(e.getProteinG()), num(e.getCarbsG()), num(e.getFatG()));
        }
        add(doc, t);
    }

    private void workouts(Document doc, List<Workout> workouts) {
        section(doc, "Workouts", workouts.size() + " sessions");
        if (workouts.isEmpty()) { empty(doc, "No workouts logged."); return; }
        for (Workout w : workouts) {
            String head = DATE.format(w.getWorkoutDate()) + " · " + w.getName()
                    + (w.getDurationMin() != null ? " · " + w.getDurationMin() + " min" : "");
            Paragraph p = new Paragraph(head, BOLD);
            p.setSpacingBefore(6);
            doc.add(p);
            if (w.getNotes() != null && !w.getNotes().isBlank()) doc.add(new Paragraph(w.getNotes(), MUTED));
            PdfPTable t = table(new float[]{3, 1, 1, 1.2f, 3});
            header(t, "Exercise", "Sets", "Reps", "Weight kg", "Notes");
            for (WorkoutExercise x : w.getExercises()) {
                cells(t, x.getExercise().getName(), str(x.getSets()), str(x.getReps()), num(x.getWeightKg()), x.getNotes());
            }
            add(doc, t);
        }
    }

    private void plans(Document doc, List<WorkoutPlan> plans) {
        section(doc, "Workout plans", plans.size() + " plans");
        if (plans.isEmpty()) { empty(doc, "No plans saved."); return; }
        for (WorkoutPlan plan : plans) {
            Paragraph p = new Paragraph(plan.getName() + (plan.isActive() ? " (active)" : ""), BOLD);
            p.setSpacingBefore(6);
            doc.add(p);
            if (plan.getDescription() != null && !plan.getDescription().isBlank()) doc.add(new Paragraph(plan.getDescription(), MUTED));
            PdfPTable t = table(new float[]{1.4f, 3, 1, 1, 1.2f, 1});
            header(t, "Day", "Exercise", "Sets", "Reps", "Target kg", "Rest s");
            for (PlanExercise x : plan.getExercises()) {
                cells(t, label(x.getDayOfWeek()), x.getExercise().getName(), str(x.getSets()), x.getReps(),
                        num(x.getTargetWeightKg()), str(x.getRestSeconds()));
            }
            add(doc, t);
        }
    }

    private void water(Document doc, List<WaterEntry> entries) {
        section(doc, "Water", entries.size() + " entries");
        if (entries.isEmpty()) { empty(doc, "No water logged."); return; }
        PdfPTable t = table(new float[]{2, 1});
        header(t, "Date and time", "Amount ml");
        for (WaterEntry e : entries) cells(t, dateTime(e.getConsumedAt()), str(e.getAmountMl()));
        add(doc, t);
    }

    private void progress(Document doc, List<ProgressEntry> entries) {
        section(doc, "Weight and measurements", entries.size() + " entries");
        if (entries.isEmpty()) { empty(doc, "No progress entries."); return; }
        PdfPTable t = table(new float[]{1.6f, 1, 1, 1, 1, 1, 1});
        header(t, "Date", "Weight kg", "Waist cm", "Chest cm", "Arm cm", "Hip cm", "Body fat %");
        for (ProgressEntry e : entries) {
            cells(t, DATE.format(e.getEntryDate()), num(e.getWeightKg()), num(e.getWaistCm()), num(e.getChestCm()),
                    num(e.getArmCm()), num(e.getHipCm()), num(e.getBodyFatPct()));
        }
        add(doc, t);
    }

    private void chats(Document doc, List<AiConversation> conversations) {
        section(doc, "AI coach chats", conversations.size() + " chats");
        if (conversations.isEmpty()) { empty(doc, "No saved chats."); return; }
        for (AiConversation c : conversations) {
            Paragraph p = new Paragraph(c.getTitle() + " · " + date(c.getCreatedAt()), BOLD);
            p.setSpacingBefore(6);
            doc.add(p);
            for (AiMessage m : messageRepository.findByConversationIdOrderByIdAsc(c.getId())) {
                Paragraph line = new Paragraph();
                line.add(new Chunk((m.getRole() == AiMessage.Role.USER ? "You: " : "Coach: "), BOLD));
                line.add(new Chunk(m.getContent(), BODY));
                line.setSpacingAfter(3);
                doc.add(line);
            }
        }
    }

    // ---- Small helpers ----

    private static void section(Document doc, String title, String note) {
        Paragraph p = new Paragraph(title + (note == null ? "" : "  "), H2);
        if (note != null) p.add(new Chunk(note, MUTED));
        p.setSpacingBefore(16);
        p.setSpacingAfter(6);
        doc.add(p);
    }

    private static void empty(Document doc, String text) {
        doc.add(new Paragraph(text, MUTED));
    }

    private static PdfPTable table(float[] widths) {
        PdfPTable t = new PdfPTable(widths);
        t.setWidthPercentage(100);
        t.setHeaderRows(0);
        return t;
    }

    private static void header(PdfPTable t, String... titles) {
        for (String s : titles) {
            PdfPCell c = new PdfPCell(new Phrase(s, BOLD));
            c.setBackgroundColor(HEADER_BG);
            c.setPadding(4);
            t.addCell(c);
        }
        t.setHeaderRows(1); // repeat the header on each new page
    }

    private static void cells(PdfPTable t, String... values) {
        for (String v : values) {
            PdfPCell c = new PdfPCell(new Phrase(v == null ? "" : v, BODY));
            c.setPadding(4);
            t.addCell(c);
        }
    }

    private static void row(PdfPTable t, String key, String value) {
        PdfPCell k = new PdfPCell(new Phrase(key, BOLD));
        k.setBackgroundColor(HEADER_BG);
        k.setPadding(4);
        t.addCell(k);
        cells(t, value);
    }

    private static void add(Document doc, PdfPTable t) {
        t.setSpacingBefore(2);
        doc.add(t);
    }

    private String dateTime(Instant i) {
        return i == null ? "" : DATE_TIME.format(i.atZone(zone));
    }

    private String date(Instant i) {
        return i == null ? "" : DATE.format(i.atZone(zone));
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    /** "1.50" -> "1.5", "80.00" -> "80". */
    private static String num(BigDecimal b) {
        return b == null ? "" : b.stripTrailingZeros().toPlainString();
    }

    private static String num0(BigDecimal b) {
        return b == null ? "" : b.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    /** WEIGHT_LOSS -> "Weight loss". */
    private static String label(Enum<?> e) {
        if (e == null) return "";
        String s = e.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
