package com.liftr.share;

import java.time.Instant;

public final class ShareDtos {
    private ShareDtos() {}

    public record CreateShareRequest(boolean showName) {}

    /** What the owner sees: the card plus its link and how often it was opened. */
    public record MyShare(Long id, String slug, String url, String imageUrl, String heading, int level, String levelTitle, long xp,
                          int views, Instant createdAt) {
        static MyShare of(ShareCard c, String baseUrl) {
            return new MyShare(c.id(), c.slug(), baseUrl + "/s/" + c.slug(), baseUrl + "/api/public/shares/" + c.slug() + "/image.png",
                    c.heading(), c.level(), c.levelTitle(), c.xp(), c.views(), c.createdAt());
        }
    }

    /** What anyone with the link sees. No ids, no view count, nothing beyond the card. */
    public record PublicShare(String heading, String displayName, int level, String levelTitle, long xp, long levelXp,
                              long levelSpan, int dayStreak, int bestStreak, int workouts, int records, int badgesEarned,
                              int badgesTotal, String imageUrl, Instant createdAt) {
        static PublicShare of(ShareCard c) {
            return new PublicShare(c.heading(), c.displayName(), c.level(), c.levelTitle(), c.xp(), c.levelXp(), c.levelSpan(),
                    c.dayStreak(), c.bestStreak(), c.workouts(), c.records(), c.badgesEarned(), c.badgesTotal(),
                    "/api/public/shares/" + c.slug() + "/image.png", c.createdAt());
        }
    }
}
