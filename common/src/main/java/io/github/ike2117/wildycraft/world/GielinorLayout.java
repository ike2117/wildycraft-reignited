package io.github.ike2117.wildycraft.world;

import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Where the regions of one world lie around the origin, and what land they lie on. {@link GielinorPlanner} makes one from
 * the world's seed, {@link GielinorAtlas} reads it. North is -Z and east is +X. All positions are warped ones, see there.
 *
 * <p>Two layouts of the same seed are equal, however they came to be.
 *
 * @param seas ellipses that no land but an island rises from
 * @param wilds ellipses of land that is on no region's ground: what grows there follows from the climate
 * @param isles whose the islands are that have a region of their own, by the number of the island. The others belong to the
 *        region that they lie closest to.
 * @param districts the middles of the parts of Fossil Island. A place there is in the part whose middle is the closest.
 * @param volcano the one on Karamja, which is also among the {@code cones}
 * @param whiteWolf the spur of Troll Country into Misthalin, which is also among the {@code anchors}, or null if the two
 *        have no border
 * @param peaks where the high mountains of the Fremennik are, inside their region. They are not among the {@code anchors}.
 */
record GielinorLayout(long seed, List<Land> lands, List<Oval> seas, List<Oval> wilds, List<Anchor> anchors,
                      Map<Integer, GielinorBiome> isles, List<District> districts, List<Cone> cones, Cone volcano,
                      @Nullable Oval whiteWolf, Oval peaks, List<Reach> rivers) {
    /** The depth function has the ground at Y = 128 + 128 * offset. */
    private static final double BLOCKS_PER_OFFSET = 128;
    /** The part of a crater's radius that is flat. */
    private static final double CRATER_FLOOR = 0.35;
    /** More than the 3D noise raises the floor of nearly any crater. */
    private static final int LAVA_DEPTH = 14;

    GielinorLayout {
        lands = List.copyOf(lands);
        seas = List.copyOf(seas);
        wilds = List.copyOf(wilds);
        anchors = List.copyOf(anchors);
        isles = Map.copyOf(isles);
        districts = List.copyOf(districts);
        cones = List.copyOf(cones);
        rivers = List.copyOf(rivers);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GielinorLayout layout && layout.seed == seed;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(seed);
    }

    /** An ellipse. One of its radii points along the direction with the given cosine and sine, the other across it. */
    record Oval(double x, double z, double cos, double sin, double along, double across) {
        /** 0 in the middle, 1 on the edge. */
        double distanceTo(double wx, double wz) {
            return Math.sqrt(squareTo(wx, wz));
        }

        /** The square of that, which is quicker and will do to compare two distances. */
        double squareTo(double wx, double wz) {
            double dx = wx - x;
            double dz = wz - z;
            return Mth.square((dx * cos + dz * sin) / along) + Mth.square((dz * cos - dx * sin) / across);
        }

        double narrowest() {
            return Math.min(along, across);
        }

        /** Roughly how many blocks inside the edge a position is; negative outside. */
        double inside(double wx, double wz) {
            return (1 - distanceTo(wx, wz)) * narrowest();
        }

        /** The distance from the middle to the edge, in the direction of an angle. */
        double reach(double angle) {
            double dx = StrictMath.cos(angle);
            double dz = StrictMath.sin(angle);
            return 1 / Math.sqrt(Mth.square((dx * cos + dz * sin) / along) + Mth.square((dz * cos - dx * sin) / across));
        }

        /** The same ellipse, so many times as large. */
        Oval scaled(double factor) {
            return new Oval(x, z, cos, sin, along * factor, across * factor);
        }

        /** How far from the origin a position can be that is no more than {@code margin} blocks out of the ellipse. */
        double farthest(double margin) {
            return Math.sqrt(x * x + z * z) + Math.max(along, across) * (1 + margin / narrowest());
        }
    }

    /**
     * An ellipse of dry land. {@code isle} is 0 on the mainland and the number of the island elsewhere, which can consist of
     * several ellipses. The sea around an island has no other land in it.
     */
    record Land(Oval oval, int isle) {
        static final int MAINLAND = 0;

        boolean island() {
            return isle != MAINLAND;
        }

        /** Roughly how many blocks inside the shore a position is; negative at sea. */
        double inland(double wx, double wz) {
            return oval.inside(wx, wz);
        }
    }

    /**
     * The middle of a region. {@code erosion} is the vanilla terrain parameter there (-1 is alpine, 1 is flat),
     * {@code variety} how much of the noise's own erosion is added. {@code uplift} raises the ground, in units of 128
     * blocks. {@code dryness} fills in the noise's own river valleys: from about 0.15, only mapped rivers are left.
     */
    record Anchor(GielinorBiome biome, Oval oval, double erosion, double variety, double uplift, double dryness) {
        double distanceTo(double wx, double wz) {
            return oval.distanceTo(wx, wz);
        }
    }

    /** The middle of a part of Fossil Island. */
    record District(GielinorBiome biome, double x, double z) {
        double distanceTo(double wx, double wz) {
            return Math.sqrt(Mth.square(wx - x) + Mth.square(wz - z));
        }
    }

    /**
     * A volcano's cone, with a crater in its top. {@code foot} is the Y it stands on, whatever the land around it does,
     * so that the lava in its crater can be level. Heights and depths are in blocks.
     */
    record Cone(double x, double z, double radius, double foot, double height, double craterRadius, double craterDepth) {
        double distanceTo(double wx, double wz) {
            return Math.sqrt(Mth.square(wx - x) + Mth.square(wz - z));
        }

        /** How far the cone rises above its foot. */
        double rise(double distance) {
            if (distance >= radius) {
                return 0;
            }
            double slope = 1 - Math.max(distance, craterRadius) / radius;
            double crater = 1 - GielinorAtlas.smoothstep(craterRadius * CRATER_FLOOR, craterRadius, distance);
            return height * slope * Math.sqrt(slope) - craterDepth * crater;
        }

        /** The ground's height offset, from the one it would have without the cone. */
        double shape(double wx, double wz, double offset) {
            double distance = distanceTo(wx, wz);
            double ground = Mth.lerp(GielinorAtlas.smoothstep(craterRadius, radius, distance), offsetOf(foot), offset);
            return ground + rise(distance) / BLOCKS_PER_OFFSET;
        }

        int lavaLevel() {
            return Mth.floor(foot + rise(0)) + LAVA_DEPTH;
        }
    }

    /** The rivers that every map has, but for the Salve. */
    enum River { LUM, SALVE, ELID }

    /** A straight stretch of river. The warp bends it. */
    record Reach(River river, double fromX, double fromZ, double toX, double toZ) {
        double distanceTo(double wx, double wz) {
            double dx = toX - fromX;
            double dz = toZ - fromZ;
            double along = Mth.clamp(((wx - fromX) * dx + (wz - fromZ) * dz) / (dx * dx + dz * dz), 0, 1);
            return Math.sqrt(Mth.square(wx - fromX - along * dx) + Mth.square(wz - fromZ - along * dz));
        }
    }

    static double offsetOf(double y) {
        return y / BLOCKS_PER_OFFSET - 1;
    }
}
