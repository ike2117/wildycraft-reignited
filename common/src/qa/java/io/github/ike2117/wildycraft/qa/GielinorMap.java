package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Gielinor's biomes and heights around the origin, from the generator itself and without generating any chunks. */
final class GielinorMap {
    static final int SIZE = 256;
    private static final int STEP = 26;
    private static final int SCALE = 2;
    /** Rows that one thread samples at a time. */
    private static final int ROWS = 32;
    private static final int LOWLANDS = 6;
    private static final double LOWLANDS_APART = 200;
    /** Within this distance of the origin, every world has every biome. */
    static final double NEAR = 2800;
    private static final double MAINLAND = 1950;
    /** One colour per biome, in the order of the enum. */
    private static final int[] COLORS = {0x8DB360, 0x4C8E3A, 0xD08A30, 0x6B6058, 0x5A1A12, 0x56663A, 0x2F3E28, 0xF0D890,
            0x40D060, 0x2FA020, 0xA04020, 0xA8D8D8, 0x5F8CA8, 0xF4F8FF, 0x1F9A7A, 0xC8A848, 0x9A5AA0, 0x3A2A40, 0xC88AD8, 0xF8F0B0, 0x4060FF, 0x20308A};

    record Spot(int x, int z) {
        double distance() {
            return distance(new Spot(0, 0));
        }

        double distance(Spot other) {
            return Math.hypot(x - other.x, z - other.z);
        }
    }

    private final GielinorBiome[][] biomes = new GielinorBiome[SIZE][SIZE];
    private final double[][] heights = new double[SIZE][SIZE];
    private final int step;

    private GielinorMap(int step) {
        this.step = step;
    }

    static ServerLevel level(QaServerContext q) {
        return Objects.requireNonNull(q.minecraftServer().getLevel(GielinorWorld.GIELINOR), "no Gielinor dimension");
    }

    /** The map of the world that is open, worked out afresh. */
    static GielinorMap sample(QaServerContext q) {
        return sample(q, sampler(q), STEP);
    }

    /**
     * The same, but only worked out once for each world that is opened. For tests that look for a place, not for those that
     * check whether the map stays the same.
     */
    static GielinorMap known(QaServerContext q) {
        Climate.Sampler sampler = sampler(q);
        return q.host.maps().computeIfAbsent(sampler, any -> sample(q, sampler, STEP));
    }

    private static Climate.Sampler sampler(QaServerContext q) {
        return q.server(() -> level(q).getChunkSource().randomState().sampler());
    }

    /** The map of any world, with one sample every {@code step} blocks. */
    static GielinorMap sample(QaServerContext q, Climate.Sampler sampler, int step) {
        GielinorMap map = new GielinorMap(step);
        List<Integer> parts = IntStream.range(0, SIZE / ROWS).boxed().toList();
        QaWork.inOrder(q, parts, part -> map.fill(sampler, part * ROWS, (part + 1) * ROWS), any -> { });
        return map;
    }

    /** The same, all on this thread. */
    static GielinorMap sample(Climate.Sampler sampler, int step) {
        return new GielinorMap(step).fill(sampler, 0, SIZE);
    }

    private GielinorMap fill(Climate.Sampler sampler, int fromRow, int toRow) {
        for (int row = fromRow; row < toRow; row++) {
            for (int column = 0; column < SIZE; column++) {
                biomes[column][row] = biome(block(column), block(row), sampler);
                heights[column][row] = height(block(column), block(row), sampler);
            }
        }
        return this;
    }

    static GielinorBiome biome(int x, int z, Climate.Sampler sampler) {
        return GielinorBiomeSource.classify(QuartPos.fromBlock(x), QuartPos.fromBlock(z), sampler);
    }

    /** Where the ground will be, give or take the 3D noise. */
    static double height(int x, int z, Climate.Sampler sampler) {
        return 64 + 128 * sampler.depth().compute(new DensityFunction.SinglePointContext(x, 64, z));
    }

    int block(int index) {
        return (index - SIZE / 2) * step;
    }

    GielinorBiome at(int column, int row) {
        return biomes[column][row];
    }

    static int color(GielinorBiome biome) {
        return COLORS[biome.ordinal()];
    }

    /** The middle of all of a biome's samples within a distance of the origin, and how many there are. */
    Map<GielinorBiome, double[]> centres(double radius) {
        Map<GielinorBiome, double[]> centres = new EnumMap<>(GielinorBiome.class);
        for (int column = 0; column < SIZE; column++) {
            for (int row = 0; row < SIZE; row++) {
                Spot spot = new Spot(block(column), block(row));
                if (spot.distance() < radius) {
                    double[] sum = centres.computeIfAbsent(biomes[column][row], biome -> new double[3]);
                    sum[0] += spot.x();
                    sum[1] += spot.z();
                    sum[2]++;
                }
            }
        }
        centres.values().forEach(sum -> {
            sum[0] /= sum[2];
            sum[1] /= sum[2];
        });
        return centres;
    }

    /**
     * A place well inside a biome: the one with the most of it around, and of those the nearest to the origin. On the
     * mainland if it is there, and not in the wild lands beyond.
     */
    Spot inside(GielinorBiome biome) {
        Spot best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int column = 4; column < SIZE - 4; column++) {
            for (int row = 4; row < SIZE - 4; row++) {
                if (biomes[column][row] != biome) {
                    continue;
                }
                Spot spot = new Spot(block(column), block(row));
                if (spot.distance() > NEAR) {
                    continue;
                }
                double score = around(column, row, 4, biome) - spot.distance() / 1500 + (spot.distance() < MAINLAND ? 100 : 0);
                if (score > bestScore) {
                    bestScore = score;
                    best = spot;
                }
            }
        }
        QaServerContext.check(best != null, "no " + biome.path() + " on the map");
        return best;
    }

    /** A few places on the lowest dry ground in a biome, away from each other. */
    List<Spot> lowlands(GielinorBiome biome) {
        List<Spot> spots = new ArrayList<>();
        for (int i = 0; i < LOWLANDS; i++) {
            Spot best = null;
            double lowest = Double.MAX_VALUE;
            for (int column = 0; column < SIZE; column++) {
                for (int row = 0; row < SIZE; row++) {
                    double height = heights[column][row];
                    Spot spot = new Spot(block(column), block(row));
                    if (biomes[column][row] == biome && height > 64 && height < lowest && spot.distance() < NEAR
                            && spots.stream().allMatch(other -> other.distance(spot) > LOWLANDS_APART)) {
                        lowest = height;
                        best = spot;
                    }
                }
            }
            if (best != null) {
                spots.add(best);
            }
        }
        return spots;
    }

    /** The foot of the highest step to the south in a biome's ground. */
    Spot step(GielinorBiome biome) {
        Spot best = null;
        double highest = 0;
        for (int column = 2; column < SIZE - 2; column++) {
            for (int row = 2; row < SIZE - 2; row++) {
                Spot spot = new Spot(block(column), block(row));
                double rise = heights[column][row + 1] - heights[column][row];
                boolean inside = around(column, row, 2, biome) == 25 && spot.distance() < NEAR;
                if (inside && rise > highest) {
                    highest = rise;
                    best = spot;
                }
            }
        }
        QaServerContext.check(best != null && highest > 8, "the highest step in " + biome.path() + " is " + highest);
        return best;
    }

    /** The middle of Karamja's crater: where the ground rises the most in every direction. */
    Spot crater() {
        Spot best = null;
        double deepest = 0;
        for (int column = 4; column < SIZE - 4; column++) {
            for (int row = 4; row < SIZE - 4; row++) {
                double depth = rim(column, row) - heights[column][row];
                Spot spot = new Spot(block(column), block(row));
                if (biomes[column][row] == GielinorBiome.KARAMJA_VOLCANO && spot.distance() < NEAR && depth > deepest) {
                    deepest = depth;
                    best = spot;
                }
            }
        }
        QaServerContext.check(best != null && deepest > 10, "Karamja's volcano has a crater " + deepest + " blocks deep");
        return best;
    }

    /** The lowest ground on a ring around a sample. */
    private double rim(int column, int row) {
        double lowest = Double.MAX_VALUE;
        for (int angle = 0; angle < 8; angle++) {
            int dx = (int) Math.round(2.2 * Math.cos(angle * Math.PI / 4));
            int dz = (int) Math.round(2.2 * Math.sin(angle * Math.PI / 4));
            lowest = Math.min(lowest, heights[column + dx][row + dz]);
        }
        return lowest;
    }

    private int around(int column, int row, int radius, GielinorBiome biome) {
        int count = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                count += biomes[column + dx][row + dz] == biome ? 1 : 0;
            }
        }
        return count;
    }

    BufferedImage biomeImage() {
        return image((column, row) -> color(biomes[column][row]));
    }

    /** Height as brightness, water in blue, and the borders between biomes in dark red. */
    BufferedImage terrainImage() {
        return image((column, row) -> {
            boolean border = column > 0 && biomes[column][row] != biomes[column - 1][row]
                    || row > 0 && biomes[column][row] != biomes[column][row - 1];
            double height = heights[column][row];
            if (height < 62) {
                int blue = (int) Math.max(60, 210 - (62 - height) * 4);
                return new Color(blue / 5, blue / 2, blue).getRGB();
            }
            if (border) {
                return 0x802020;
            }
            double slope = column > 0 ? height - heights[column - 1][row] : 0;
            int grey = (int) Math.max(0, Math.min(255, 60 + (height - 62) * 0.85 + slope * 3));
            return new Color(grey, grey, (int) (grey * 0.8)).getRGB();
        });
    }

    private interface Painter {
        int color(int column, int row);
    }

    private static BufferedImage image(Painter painter) {
        BufferedImage image = new BufferedImage(SIZE * SCALE, SIZE * SCALE, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                image.setRGB(x, y, painter.color(x / SCALE, y / SCALE));
            }
        }
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.RED);
        int middle = SIZE * SCALE / 2;
        graphics.drawLine(middle - 5, middle, middle + 5, middle);
        graphics.drawLine(middle, middle - 5, middle, middle + 5);
        graphics.dispose();
        return image;
    }
}
