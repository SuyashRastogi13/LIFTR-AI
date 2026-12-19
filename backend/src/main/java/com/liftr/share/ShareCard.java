package com.liftr.share;

import java.time.Instant;

/** The numbers frozen into one shared progress card. */
public record ShareCard(Long id, String slug, String displayName, int level, String levelTitle, long xp,
                        long levelXp, long levelSpan, int dayStreak, int bestStreak, int workouts, int records,
                        int badgesEarned, int badgesTotal, int views, Instant createdAt) {

    /** "Riya's progress" or, without a name, "My progress". */
    public String heading() {
        return displayName == null ? "My LIFTR AI progress" : displayName + "’s progress";
    }

    public String summary() {
        return "Level " + level + " " + levelTitle + " · " + xp + " XP · " + workouts + " workouts · "
                + badgesEarned + " of " + badgesTotal + " badges";
    }
}
