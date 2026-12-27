package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorLayout.Cone;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The rivers of lava that run down from the Wilderness's volcanoes, one from each. They follow from the map and its seed
 * alone, and have random numbers of their own, so they do not move a region. Positions are warped ones, as on the map.
 *
 * <p>The terrain is bent towards a river's banks here, roughly. {@link LavaRiverFeature} then makes the bed, block by block.
 */
final class LavaRivers {
    private static final long SALT = 0x57494C444C415641L;
    private static final int BENDS = 13;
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
    private static final double APART = 100;

    /** What the map knows about a place. */
    interface Land {
        /** Whether lava may run here: well inside the Wilderness and away from water. */
        boolean isWild(double wx, double wz);

        /** How far the map raises the ground there, in blocks. */
        double rise(double wx, double wz);
    }

    /** A point of a river: where its middle is, how high its lava, and half its width. */
    private record Bend(double x, double z, double y, double half) {
        /** How far along the straight line from here to the next bend a position is, from 0 to 1. */
        double part(Bend next, double wx, double wz) {
            double dx = next.x - x;
            double dz = next.z - z;
            return Mth.clamp(((wx - x) * dx + (wz - z) * dz) / (dx * dx + dz * dz), 0, 1);
        }

        /** The distance to the edge of the lava between here and the next bend, negative in the lava. */
        double edge(Bend next, double wx, double wz) {
            double part = part(next, wx, wz);
            double awayX = wx - Mth.lerp(part, x, next.x);
            double awayZ = wz - Mth.lerp(part, z, next.z);
            return Math.sqrt(awayX * awayX + awayZ * awayZ) - Mth.lerp(part, half, next.half);
        }

        double level(Bend next, double wx, double wz) {
            return Mth.lerp(part(next, wx, wz), y, next.y);
        }
    }

    private record River(Cone cone, List<Bend> bends) {
        /** Whether a position is close enough to be shaped by it. */
        boolean isNear(double wx, double wz) {
            double reach = SPRING * cone.craterRadius() + BENDS * BEND + WIDEST + VALLEY;
            return Math.abs(wx - cone.x()) < reach && Math.abs(wz - cone.z()) < reach;
        }

        /** The number of the bend at the lower end of the stretch closest to a position. */
        int closest(double wx, double wz) {
            int closest = 1;
            double least = Double.MAX_VALUE;
            for (int i = 1; i < bends.size(); i++) {
                double edge = edge(i, wx, wz);
                if (edge < least) {
                    least = edge;
                    closest = i;
                }
            }
            return closest;
        }

        double edge(int bend, double wx, double wz) {
            return bends.get(bend - 1).edge(bends.get(bend), wx, wz);
        }

        double level(int bend, double wx, double wz) {
            return bends.get(bend - 1).level(bends.get(bend), wx, wz);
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

    private final List<River> rivers;

    private LavaRivers(List<River> rivers) {
        this.rivers = List.copyOf(rivers);
    }

    static LavaRivers plan(long seed, List<Cone> cones, Land land) {
        List<River> rivers = new ArrayList<>();
        for (int i = 0; i < cones.size(); i++) {
            River river = plan(new Random(seed ^ SALT + i), cones.get(i), cones, apart(land, rivers));
            if (river != null) {
                rivers.add(river);
            }
        }
        return new LavaRivers(rivers);
    }

    /** The same land without the surroundings of the rivers there are, as two must not meet at different heights. */
    private static Land apart(Land land, List<River> rivers) {
        List<Bend> taken = rivers.stream().flatMap(river -> river.bends().stream()).toList();
        return new Land() {
            @Override
            public boolean isWild(double wx, double wz) {
                return land.isWild(wx, wz) && taken.stream()
                        .noneMatch(bend -> Mth.square(bend.x() - wx) + Mth.square(bend.z() - wz) < APART * APART);
            }

            @Override
            public double rise(double wx, double wz) {
                return land.rise(wx, wz);
            }
        };
    }

    /** The longest course down from a volcano, and of those the one over the lowest land. Null if there is none. */
    private static @Nullable River plan(Random random, Cone cone, List<Cone> cones, Land land) {
        double turn = random.nextDouble();
        double sway = random.nextDouble() * 6;
        List<Bend> best = List.of();
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < DIRECTIONS; i++) {
            List<Bend> bends = course(cone, 2 * Math.PI * (i + turn) / DIRECTIONS, sway, cones, land);
            double score = bends.size() * 10 - bends.stream().mapToDouble(bend -> land.rise(bend.x(), bend.z())).average().orElse(0);
            if (bends.size() >= SHORTEST && score > bestScore) {
                bestScore = score;
                best = bends;
            }
        }
        return best.isEmpty() ? null : new River(cone, best);
    }

    private static List<Bend> course(Cone cone, double angle, double sway, List<Cone> cones, Land land) {
        List<Bend> bends = new ArrayList<>();
        double x = cone.x() + SPRING * cone.craterRadius() * StrictMath.cos(angle);
        double z = cone.z() + SPRING * cone.craterRadius() * StrictMath.sin(angle);
        double y = Double.MAX_VALUE;
        for (int i = 0; i < BENDS && isOpen(cone, x, z, cones, land); i++) {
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

    private static boolean isOpen(Cone own, double x, double z, List<Cone> cones, Land land) {
        for (Cone cone : cones) {
            if (!cone.equals(own) && cone.distanceTo(x, z) < cone.radius()) {
                return false;
            }
        }
        return land.isWild(x, z);
    }

    private static double ground(Cone cone, double distance) {
        double foot = Mth.lerp(GielinorAtlas.smoothstep(cone.craterRadius(), cone.radius(), distance), cone.foot(), PLAIN);
        return foot + cone.rise(distance);
    }

    /** The river next to a position, or null if none is near. */
    @Nullable Place near(double wx, double wz) {
        River nearest = null;
        int bend = 0;
        double least = Double.MAX_VALUE;
        for (River river : rivers) {
            int closest = river.isNear(wx, wz) ? river.closest(wx, wz) : 0;
            double edge = closest > 0 ? river.edge(closest, wx, wz) : Double.MAX_VALUE;
            if (edge < least) {
                nearest = river;
                bend = closest;
                least = edge;
            }
        }
        return nearest == null ? null : new Place(least, nearest.level(bend, wx, wz));
    }

    /** The terrain's height offset with the rivers' banks in it. Every column of the terrain asks, so this allocates nothing. */
    double shape(double wx, double wz, double offset) {
        for (River river : rivers) {
            int bend = river.isNear(wx, wz) ? river.closest(wx, wz) : 0;
            double edge = bend > 0 ? river.edge(bend, wx, wz) : VALLEY;
            if (edge < VALLEY) {
                double off = GielinorAtlas.smoothstep(RIM, SPRING, river.cone().distanceTo(wx, wz) / river.cone().craterRadius());
                double strength = off * (1 - GielinorAtlas.smoothstep(BANKS, VALLEY, edge));
                return Mth.lerp(strength, offset, GielinorLayout.offsetOf(river.level(bend, wx, wz) + 1.5));
            }
        }
        return offset;
    }
}
