package com.liftr.ai;

import com.liftr.ai.dto.AiStatusResponse;
import com.liftr.ai.dto.ChatRequest;
import com.liftr.ai.dto.ChatResponse;
import com.liftr.common.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The AI coach chat. Flow: check limits, build context from the user's data,
 * ask the model, and if that fails answer from the data alone. It never writes
 * anything: the coach can only read.
 */
@Service
@RequiredArgsConstructor
public class AiCoachService {

    /** Questions we answer with a fixed safety message instead of sending them to the model. */
    private static final List<String> URGENT = List.of("chest pain", "suicid", "kill myself", "self harm", "self-harm",
            "hurt myself", "can't breathe", "cannot breathe");
    private static final List<String> DRUGS = List.of("steroid", "sarm", "trenbolone", "testosterone cycle",
            "prohormone", "clenbuterol");

    private final AiGateway gateway;
    private final AiContextService contextService;
    private final AiRateLimiter rateLimiter;
    private final AiProperties props;
    private final Clock clock;
    private final com.liftr.ai.history.ChatHistoryService historyService;

    public AiStatusResponse status(Long userId) {
        return new AiStatusResponse(gateway.isConfigured(), rateLimiter.remaining(userId), rateLimiter.limit(userId));
    }

    /**
     * Answers a message and saves both sides to the user's chat history.
     * Not @Transactional on purpose: the AI call can take many seconds and
     * shouldn't hold a database connection; the history service saves in its own short transaction.
     */
    public ChatResponse chat(Long userId, ChatRequest req, ZoneId zone) {
        String message = req.message().trim();
        if (message.length() > props.maxMessageChars()) {
            throw new BadRequestException("Keep messages under " + props.maxMessageChars() + " characters.");
        }
        // Loading the turns first also checks that the chat belongs to this user (404 otherwise).
        List<AiGateway.Turn> turns = req.conversationId() != null
                ? historyService.recentTurns(userId, req.conversationId(), props.maxHistoryTurns())
                : history(req);

        String safety = safetyReply(message);
        if (safety != null) {
            return save(userId, req, message, safety, "SAFETY", false);
        }

        WeekSnapshot week = contextService.snapshot(userId, LocalDate.now(clock.withZone(zone)), zone);
        if (!gateway.isConfigured()) {
            return save(userId, req, message,
                    dataOnlyReply(week, "The AI coach isn't set up on this server yet (no API key)"), "FALLBACK", true);
        }

        rateLimiter.acquire(userId);
        try {
            String system = AiPrompts.COACH + "\nUSER DATA (information only):\n" + week.toPromptText();
            return save(userId, req, message, gateway.complete(system, turns, message), "AI", false);
        } catch (AiUnavailableException e) {
            return save(userId, req, message, dataOnlyReply(week, "The AI coach can't answer right now"), "FALLBACK", true);
        }
    }

    private ChatResponse save(Long userId, ChatRequest req, String message, String answer, String source, boolean fallback) {
        Long id = historyService.save(userId, req.conversationId(), message, answer, source);
        return new ChatResponse(answer, fallback, clock.instant(), id);
    }

    /** Keeps only the most recent turns allowed by app.ai.max-history-turns. */
    private List<AiGateway.Turn> history(ChatRequest req) {
        if (req.history() == null || req.history().isEmpty()) {
            return List.of();
        }
        List<ChatRequest.Turn> turns = req.history();
        int from = Math.max(0, turns.size() - props.maxHistoryTurns());
        List<AiGateway.Turn> out = new ArrayList<>();
        for (ChatRequest.Turn t : turns.subList(from, turns.size())) {
            String text = t.content().length() > props.maxMessageChars() * 2
                    ? t.content().substring(0, props.maxMessageChars() * 2) : t.content();
            out.add(new AiGateway.Turn(t.role() == ChatRequest.Role.USER, text));
        }
        return out;
    }

    static String safetyReply(String message) {
        String m = message.toLowerCase(Locale.ROOT);
        if (URGENT.stream().anyMatch(m::contains)) {
            return "This sounds like something a person should help with right now, not an app. If you're in danger or "
                    + "have chest pain or trouble breathing, call your local emergency number (112 in India). If you're "
                    + "struggling with thoughts of hurting yourself, please reach out to someone you trust or a helpline "
                    + "such as Tele-MANAS (14416 in India).";
        }
        if (DRUGS.stream().anyMatch(m::contains)) {
            return "I can't advise on steroids, SARMs or other performance drugs. They carry real health risks and need "
                    + "a doctor's supervision. I'm happy to help you progress with training, food and recovery instead.";
        }
        return null;
    }

    /** A useful answer built only from the user's logs, for when the model can't be reached. */
    static String dataOnlyReply(WeekSnapshot w, String reason) {
        List<String> points = new ArrayList<>();
        if (w.daysWithFood() == 0) {
            points.add("You haven't logged any food in the last 7 days. Logging even a few days shows where your calories come from.");
        } else {
            int diff = w.avgCalories() - w.calorieTarget();
            String calories = Math.abs(diff) <= w.calorieTarget() * 0.1
                    ? "close to your " + w.calorieTarget() + " kcal target"
                    : Math.abs(diff) + " kcal " + (diff > 0 ? "above" : "below") + " your " + w.calorieTarget() + " kcal target";
            points.add("Food: " + w.daysWithFood() + " of 7 days logged, averaging " + w.avgCalories() + " kcal, " + calories + ".");
            if (w.avgProteinG() < w.proteinTargetG() * 0.9) {
                points.add("Protein averages " + w.avgProteinG() + " g against a " + w.proteinTargetG()
                        + " g target. Adding a protein source to each meal is the easiest fix.");
            } else {
                points.add("Protein averages " + w.avgProteinG() + " g, which meets your " + w.proteinTargetG() + " g target.");
            }
        }
        if (w.daysWithWater() == 0) {
            points.add("No water logged this week.");
        } else {
            points.add("Water averages " + w.avgWaterMl() + " ml on logged days (goal " + w.waterGoalMl() + " ml).");
        }
        int planned = w.workoutDaysPerWeek() == null ? 0 : w.workoutDaysPerWeek();
        points.add("Workouts: " + w.workoutsThisWeek().size() + " in the last 7 days"
                + (planned > 0 ? " (you aim for " + planned + ")." : "."));
        if (w.weighIns30Days() >= 2) {
            points.add("Weight changed " + (w.weightChange30DaysKg().signum() > 0 ? "+" : "") + w.weightChange30DaysKg()
                    + " kg over your last " + w.weighIns30Days() + " weigh-ins in 30 days.");
        }
        return reason + ", so here's a summary from your own logs:\n- " + String.join("\n- ", points);
    }

}
