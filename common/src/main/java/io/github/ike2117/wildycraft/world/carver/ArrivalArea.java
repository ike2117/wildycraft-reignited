package io.github.ike2117.wildycraft.world.carver;

/** The ground around the origin, where people arrive by command. Caves do not open it and no lake lies in it. */
public final class ArrivalArea {
    /** Half the width of the square, in blocks. */
    public static final int RADIUS = 8;
    /** Caves below this Y are far enough down. */
    private static final int BOTTOM = 50;

    private ArrivalArea() {
    }

    /** Whether a column is in the area or fewer than {@code margin} blocks beside it. */
    public static boolean covers(int x, int z, int margin) {
        return Math.abs(x) <= RADIUS + margin && Math.abs(z) <= RADIUS + margin;
    }

    static boolean supports(int x, int y, int z) {
        return y >= BOTTOM && covers(x, z, 0);
    }
}
