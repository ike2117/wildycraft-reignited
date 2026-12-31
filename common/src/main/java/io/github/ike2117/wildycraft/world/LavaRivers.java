package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorVolcanoes.Cone;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The rivers of lava that run down from the Wilderness's volcanoes, one from each that has the room. They follow from the seed and the
 * noise alone, see {@link GielinorVolcanoes}.
 *
 * <p>The terrain is bent towards a river's banks here, roughly. {@link LavaRiverFeature} then makes the bed, block by block.
 */
final class LavaRivers {
    private static final long SALT = 0x57494C444C415641L;
    /** With these, a river ends no more than some 390 blocks from its volcano, also with the land it shapes. */
    private static final int BENDS = 11;
    private static final double BEND = 27;
    private static final int DIRECTIONS = 24;
    /** In radii of the crater: a river springs from the slope this far out, and changes no ground closer than the other. */
    private static final double SPRING = 1.65;
    private static final double RIM = 1.3;
    /** The ground beyond a volcano, as good as one can know it here, and the lowest lava. Both are Y. */
    private static final double PLAIN = 73;
    private static final double LOWEST = 67.5;
    private static final int SHORTEST = 5;
    /** How far beyond its lava a river shapes the land. */
    private static final double BANKS = 5;
    private static final double VALLEY = 34;
    /** No river is wider than twice this. */
    private static final double WIDEST = 12;
    /** How much farther any other volcano has to be than its own, as two rivers must not meet at different heights. */
    static final double APART = 100;

    /** Where lava may run. */
    interface Land {
        boolean isWild(double x, double z);
    }

    /** A point of a river: where its middle is, how high its lava, and half its width. */
    private record Bend(double x, double z, double y, double half) {
        /** How far along the straight line from here to the next bend a position is, from 0 to 1. */
        double part(Bend next, double blockX, double blockZ) {
            double dx = next.x - x;
            double dz = next.z - z;
            return Mth.clamp(((blockX - x) * dx + (blockZ - z) * dz) / (dx * dx + dz * dz), 0, 1);
        }

        /** The distance to the edge of the lava between here and the next bend, negative in the lava. */
        double edge(Bend next, double blockX, double blockZ) {
            double part = part(next, blockX, blockZ);
            double awayX = blockX - Mth.lerp(part, x, next.x);
            double awayZ = blockZ - Mth.lerp(part, z, next.z);
            return Math.sqrt(awayX * awayX + awayZ * awayZ) - Mth.lerp(part, half, next.half);
        }

        double level(Bend next, double blockX, double blockZ) {
            return Mth.lerp(part(next, blockX, blockZ), y, next.y);
        }
    }

    record River(Cone cone, List<Bend> bends) {
        /** Whether a position is close enough to be shaped by it. */
        boolean isNear(double blockX, double blockZ) {
            double reach = SPRING * cone.craterRadius() + BENDS * BEND + WIDEST + VALLEY;
            return Math.abs(blockX - cone.x()) < reach && Math.abs(blockZ - cone.z()) < reach;
        }

        /** The number of the bend at the lower end of the stretch closest to a position. */
        int closest(double blockX, double blockZ) {
            int closest = 1;
            double least = Double.MAX_VALUE;
            for (int i = 1; i < bends.size(); i++) {
                double edge = edge(i, blockX, blockZ);
                if (edge < least) {
                    least = edge;
                    closest = i;
                }
            }
            return closest;
        }

        double edge(int bend, double blockX, double blockZ) {
            return bends.get(bend - 1).edge(bends.get(bend), blockX, blockZ);
        }

        double level(int bend, double blockX, double blockZ) {
            return bends.get(bend - 1).level(bends.get(bend), blockX, blockZ);
        }
    }

    /**
     * A position beside or in a river.
     *
     * @param edge the distance to the lava's edge, negative in the lava
     * @param level the Y of the highest lava next to it
     */
    record Place(double edge, double level) {
        int surface() {
            return Mth.floor(level);
        }
    }

    private LavaRivers() {
    }

    /** The longest course down from a volcano. Null if there is none. */
    static @Nullable River plan(Cone cone, Land land) {
        Random random = new Random(cone.rank() ^ SALT);
        double turn = random.nextDouble();
        double sway = random.nextDouble() * 6;
        List<Bend> best = List.of();
        for (int i = 0; i < DIRECTIONS; i++) {
            List<Bend> bends = course(cone, 2 * Math.PI * (i + turn) / DIRECTIONS, sway, land);
            if (bends.size() >= SHORTEST && bends.size() > best.size()) {
                best = bends;
            }
        }
        return best.isEmpty() ? null : new River(cone, best);
    }

    private static List<Bend> course(Cone cone, double angle, double sway, Land land) {
        List<Bend> bends = new ArrayList<>();
        double x = cone.x() + SPRING * cone.craterRadius() * StrictMath.cos(angle);
        double z = cone.z() + SPRING * cone.craterRadius() * StrictMath.sin(angle);
        double y = Double.MAX_VALUE;
        for (int i = 0; i < BENDS && land.isWild(x, z); i++) {
            y = Math.max(LOWEST, Math.min(y - 0.8, ground(cone, cone.distanceTo(x, z)) - 2));
            // It is narrow on the slope, widens into a pool halfway, and once more at the end.
            double half = i == 7 ? 7 : 2.4 + 0.16 * i + 0.7 * StrictMath.sin(i * 2.3 + sway);
            bends.add(new Bend(x, z, y, half));
            double heading = angle + 0.75 * StrictMath.sin(i * 0.95 + sway);
            x += BEND * StrictMath.cos(heading);
            z += BEND * StrictMath.sin(heading);
        }
        if (bends.size() >= SHORTEST) {
            Bend last = bends.remove(bends.size() - 1);
            bends.add(new Bend(last.x(), last.z(), last.y(), WIDEST - 1.5));
        }
        return bends;
    }

    private static double ground(Cone cone, double distance) {
        double foot = Mth.lerp(GielinorClimate.smoothstep(cone.craterRadius(), cone.radius(), distance), cone.foot(), PLAIN);
        return foot + cone.rise(distance);
    }

    /** A position beside a river, or null if there is no river. */
    static @Nullable Place place(@Nullable River river, double x, double z) {
        if (river == null) {
            return null;
        }
        int bend = river.closest(x, z);
        return new Place(river.edge(bend, x, z), river.level(bend, x, z));
    }

    /** The terrain's height offset with a river's banks in it. Every column of the terrain asks, so this allocates nothing. */
    static double shape(River river, double x, double z, double offset) {
        int bend = river.closest(x, z);
        double edge = river.edge(bend, x, z);
        if (edge >= VALLEY) {
            return offset;
        }
        double off = GielinorClimate.smoothstep(RIM, SPRING, river.cone().distanceTo(x, z) / river.cone().craterRadius());
        double strength = off * (1 - GielinorClimate.smoothstep(BANKS, VALLEY, edge));
        return Mth.lerp(strength, offset, GielinorClimate.offsetOf(river.level(bend, x, z) + 1.5));
    }
}
