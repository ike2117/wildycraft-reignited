package io.github.ike2117.wildycraft.equipment;

import org.jetbrains.annotations.Nullable;

/** How big a target counts for the scythe, and so how many hits of one swing it takes. */
public enum ScytheSize {
    SMALL(1, "small"),
    MEDIUM(2, "medium"),
    LARGE(3, "large");

    private static final ScytheSize[] ALL = values();

    private final int hits;
    private final String serializedName;

    ScytheSize(int hits, String serializedName) {
        this.hits = hits;
        this.serializedName = serializedName;
    }

    public int hits() {
        return hits;
    }

    /** The name in commands and in the settings file. */
    public String serializedName() {
        return serializedName;
    }

    @Nullable
    public static ScytheSize byName(String name) {
        for (ScytheSize size : ALL) {
            if (size.serializedName.equals(name)) {
                return size;
            }
        }
        return null;
    }
}
