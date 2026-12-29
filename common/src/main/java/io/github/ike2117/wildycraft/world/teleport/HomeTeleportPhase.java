package io.github.ike2117.wildycraft.world.teleport;

/** The stages of a home teleport, in the order in which they are sent to clients. */
public enum HomeTeleportPhase {
    /** Nothing going on, or whatever did was broken off. */
    IDLE,
    CASTING,
    /** There, but the player's own game may still be loading the place. */
    HOLDING,
    ARRIVING;

    /** Ticks from the start of the cast to the moment the player is moved. */
    public static final int CAST_TICKS = 259;
    /** Ticks after the arrival at which the player can move again. */
    public static final int CONTROL_TICKS = 85;
    /** Ticks after the arrival at which the last of the circle has faded. */
    public static final int ARRIVAL_TICKS = 100;

    /** The phase of this number, or IDLE if there is none. */
    public static HomeTeleportPhase of(int id) {
        for (HomeTeleportPhase phase : values()) {
            if (phase.ordinal() == id) {
                return phase;
            }
        }
        return IDLE;
    }
}
