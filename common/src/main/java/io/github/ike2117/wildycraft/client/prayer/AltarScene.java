package io.github.ike2117.wildycraft.client.prayer;

import static io.github.ike2117.wildycraft.client.prayer.AltarMotion.smooth;

import org.joml.Vector3d;

/** One moment of a gesture, as its light is drawn: where the player and the offering are, in blocks from the middle of the altar's foot. */
final class AltarScene {
    /** When the offering lies on the altar, and when the light has taken it. */
    static final double LANDS = 12;
    static final double TAKEN = 24;
    /** When the light reaches the player who prays. */
    static final double BLESSED = 21;
    /** The light outlasts the gesture a little. */
    static final int OFFER_TICKS = 40;
    static final int RESTORE_TICKS = 42;
    /** Where the offering lies, on the book on the altar, and where the light lifts it. */
    private static final double LIES = 0.86;
    private static final double LIFTED = 1.12;
    private static final double PIXEL = 0.9375 / 16;
    /** The offering lies on the palms. */
    private static final double ON_PALMS = 0.12;
    /** When the hands let go of it. */
    private static final double LET_GO = 9.5;

    /** The feet of the player. */
    final Vector3d player = new Vector3d();
    /** The offering. */
    final Vector3d item = new Vector3d();
    private final double[] hands = new double[AltarMotion.SIZE];
    private double time;
    private double fade = 1;
    private double angle;
    private boolean offering;
    private boolean saved;

    void set(boolean offer, boolean kept, double at, double left, double playerX, double playerY, double playerZ) {
        offering = offer;
        saved = kept;
        time = at;
        fade = left;
        player.set(playerX, playerY, playerZ);
        angle = Math.atan2(playerX, playerZ);
        double far = Math.max(1e-3, Math.hypot(playerX, playerZ));
        // Given back, it returns to where the hands are then.
        AltarMotion.sample(true, at < TAKEN ? Math.min(at, LET_GO) : at, hands);
        double reach = Math.max(0, far - hands[AltarMotion.HAND_Z] * PIXEL) / far;
        double there = smooth(at, LET_GO - 1, LANDS) * (kept ? 1 - smooth(at, TAKEN + 0.5, TAKEN + 7) : 1);
        double away = 1 - there;
        double low = playerY + hands[AltarMotion.HAND_Y] * PIXEL + ON_PALMS;
        double high = LIES + (LIFTED - LIES) * smooth(at, TAKEN - 7, TAKEN);
        item.set(playerX * reach * away, low + (high - low) * there + 0.10 * Math.sin(Math.PI * there), playerZ * reach * away);
    }

    /** In ticks. */
    double time() {
        return time;
    }

    /** 1, or less as the gesture breaks off. */
    double fade() {
        return fade;
    }

    /** Some of the offering was not used up. */
    boolean saved() {
        return saved;
    }

    /** The way from the altar to the player, as the canvas counts angles. */
    double angle() {
        return angle;
    }

    /** How large the offering is: it shrinks as it is taken, unless the player gets it back. */
    double itemSize() {
        double end = saved ? 1 - smooth(time, TAKEN + 5, TAKEN + 7.5) : 1 - smooth(time, TAKEN - 5, TAKEN);
        return offering ? smooth(time, 0, 3) * end * fade : 0;
    }

    /** How far it is tilted back from upright in the hands to flat on the altar, in radians. */
    double itemTilt() {
        double flat = smooth(time, LET_GO - 2, LANDS) * (1 - 0.6 * smooth(time, TAKEN - 6, TAKEN));
        return -flat * Math.PI / 2;
    }

    /** It lies still, and then turns faster and faster as it is taken. */
    double itemTurn() {
        double late = Math.max(0, time - TAKEN + 9);
        return angle + (saved ? 0.05 * late : 0.05 * late * late);
    }

    /** How much light falls on the player. */
    static float light(boolean offering, double time) {
        return offering ? smooth(time, 9, 16) * (1 - smooth(time, 27, 39)) * 0.85F
                : smooth(time, 9, BLESSED) * (1 - smooth(time, 27, 41));
    }

    static int ticks(boolean offering) {
        return offering ? OFFER_TICKS : RESTORE_TICKS;
    }
}
