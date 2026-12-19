package com.liftr.achievement;

import java.util.List;

/**
 * XP, level, streaks and badges. Everything is worked out from the user's own logs
 * each time, so deleting a log takes its XP away again and nothing can drift.
 *
 * @param levelXp      XP earned inside the current level
 * @param levelSpan    XP needed to go from this level to the next
 * @param dayStreak    days in a row, up to today, with anything logged (today may still be empty)
 */
public record AchievementResponse(
        long xp, int level, String title, long levelXp, long levelSpan,
        int dayStreak, int bestDayStreak, boolean loggedToday,
        List<XpLine> breakdown, List<Badge> badges) {

    /** One source of XP: how many times it happened and what each one is worth. */
    public record XpLine(String key, String label, long count, int xpEach, long xp) {}

    public record Badge(String key, String name, String description, String tone, long current, long target, boolean earned) {}
}
