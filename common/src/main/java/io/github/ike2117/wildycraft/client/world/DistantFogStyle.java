package io.github.ike2117.wildycraft.client.world;

import java.util.Locale;

/** PROTOTYPE: the looks of {@link DistantFog} to choose from. One of them stays, as constants, once the owner has picked it. */
public enum DistantFogStyle {
    /** As it was: a land's fog is only there for a camera inside of the land. */
    NOW(0, 0, 0, 0, 0, 0, 0),
    /** The fog that is inside, up to a little above the trees. */
    A(10, 42, 0.5F, 1, 0.94F, 0.35F, 0.34F),
    /** A tall, thick bank that begins right at the border. */
    B(16, 62, 0, 1.4F, 0.97F, 0.2F, 0.24F),
    /** Pale mist in drifts, out of which hills and the tops of trees rise. */
    C(5, 21, 0.2F, 2.2F, 0.9F, 0.75F, 0.52F);

    /** The system property that names the one to begin with. */
    private static final String PROPERTY = "wildycraft.distant_fog";

    private final float full;
    private final float top;
    private final float start;
    private final float density;
    private final float most;
    private final float drifts;
    private final float pale;

    DistantFogStyle(float full, float top, float start, float density, float most, float drifts, float pale) {
        this.full = full;
        this.top = top;
        this.start = start;
        this.density = density;
        this.most = most;
        this.drifts = drifts;
        this.pale = pale;
    }

    static DistantFogStyle first() {
        String name = System.getProperty(PROPERTY, A.name()).toUpperCase(Locale.ROOT);
        for (DistantFogStyle style : values()) {
            if (style.name().equals(name)) {
                return style;
            }
        }
        return A;
    }

    /** Up to this many blocks above the ground all of the fog is there. */
    public float full() {
        return full;
    }

    /** So many blocks above the ground there is none left. */
    public float top() {
        return top;
    }

    /** How much of the clear air at the start of a land's fog is kept. */
    public float start() {
        return start;
    }

    /** How thick it is, compared with inside. */
    public float density() {
        return density;
    }

    /** How much of what is behind it can be hidden. */
    public float most() {
        return most;
    }

    /** How uneven it is. */
    public float drifts() {
        return drifts;
    }

    /** How much of the colour of the air around the camera it takes on. */
    public float pale() {
        return pale;
    }
}
