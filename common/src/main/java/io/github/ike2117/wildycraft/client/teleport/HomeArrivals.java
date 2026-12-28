package io.github.ike2117.wildycraft.client.teleport;

/**
 * How far this game has shown the latest arrivals of other players. On a slow server an arrival goes on for longer than it
 * is shown here. Whoever comes back into range is told of it again, and must not see or hear it twice.
 */
final class HomeArrivals {
    /** Not one of them. */
    static final int NONE = -1;
    /** Many more than are ever shown at once. The one that was first seen the longest ago makes room for a new one. */
    static final int MOST = 128;

    private final int[] entityIds = new int[MOST];
    private final int[] castIds = new int[MOST];
    private final long[] began = new long[MOST];
    private final int[] ages = new int[MOST];
    private int size;
    private int next;

    /** Where the arrival of this cast is kept, or {@link #NONE}. */
    int find(int entityId, int castId) {
        for (int i = 0; i < size; i++) {
            if (castIds[i] == castId && entityIds[i] == entityId) {
                return i;
            }
        }
        return NONE;
    }

    void keep(int entityId, int castId, long since, int age) {
        int at = find(entityId, castId);
        if (at == NONE) {
            at = next;
            next = (next + 1) % MOST;
            size = Math.min(size + 1, MOST);
        }
        entityIds[at] = entityId;
        castIds[at] = castId;
        began[at] = since;
        ages[at] = age;
    }

    /** When it began, by the clock of this computer. */
    long began(int at) {
        return began[at];
    }

    int age(int at) {
        return ages[at];
    }

    void clear() {
        size = 0;
        next = 0;
    }
}
