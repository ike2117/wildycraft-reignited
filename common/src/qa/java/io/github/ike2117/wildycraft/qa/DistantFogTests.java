package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.FogMap;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.CameraType;
//? if >=26.1 {
import net.minecraft.server.level.ParticleStatus;
//?} else {
/*import net.minecraft.client.ParticleStatus;
*///?}
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.Heightmap;

/** The fog of a land shows from outside of it and adds nothing inside, where a shader pack leaves it to this to show it. */
final class DistantFogTests {
    private static final int VIEW = 8;
    /** The land begins somewhere between these two distances from the place outside, and goes on up to the third. */
    private static final int BEFORE = 20;
    private static final int BEHIND = 60;
    private static final int DEEP = 240;
    private static final int INSIDE = 180;
    private static final int ASIDE = 140;
    private static final double LEVEL = 7;
    private static final int STEP = 20;
    private static final int REACH = 4000;
    private static final int GRID = 40;
    private static final int WAYS = 8;
    private static final List<GielinorBiome> DARK = List.of(GielinorBiome.WILDERNESS, GielinorBiome.MORYTANIA_FOREST, GielinorBiome.MORYTANIA_SWAMP);
    /** How high above the ground the camera is: over most trees, but in the fog. */
    static final int UP = 16;
    private static final int SEA = 60;
    /** For the map to be read and the fog to fade in. */
    static final int FADE = 80;
    /** How much a pixel changes on average, out of 255. */
    private static final double SEEN = 12;
    private static final double SAME = 1.5;

    record View(GielinorMap.Spot spot, int way) {
        GielinorMap.Spot ahead(int blocks) {
            double angle = way * 2 * Math.PI / WAYS;
            return new GielinorMap.Spot((int) (spot.x() - Math.sin(angle) * blocks), (int) (spot.z() + Math.cos(angle) * blocks));
        }

        float yaw() {
            return way * 360F / WAYS;
        }
    }

    private DistantFogTests() {
    }

    static void fromOutside(QaContext q) throws IOException, ReflectiveOperationException {
        View view = q.server(() -> find(GielinorMap.level(q).getChunkSource().randomState().sampler()));
        q.note("looking at the fog from " + view.spot() + " with a yaw of " + view.yaw());
        Object packs = QaReflect.get(DistantFog.INSTANCE, "packs");
        Object asked = QaReflect.get(packs, "inUse");
        ParticleStatus particles = q.client(() -> q.mc.options.particles().get());
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 6000");
            // A leaf that falls right in front of the camera would count as a change.
            q.client(() -> q.mc.options.particles().set(ParticleStatus.MINIMAL));
            double outside = change(q, visit, view.spot(), view.yaw(), "look-distant_fog");
            double inside = change(q, visit, view.ahead(INSIDE), view.yaw(), "look-distant_fog_inside");
            q.note("the fog changes a pixel by " + outside + " from outside and by " + inside + " inside");
            QaContext.check(outside > SEEN, "from outside, the fog only changes a pixel by " + outside);
            QaContext.check(inside < SAME, "inside, the fog changes a pixel by " + inside);
            withShaderPack(q, visit, packs, view);
        } finally {
            q.client(() -> {
                QaReflect.set(packs, "inUse", asked);
                q.mc.options.particles().set(particles);
            });
        }
    }

    /** A shader pack leaves out the game's fog, so this draws all of it then, also inside a land, unless the camera is blind. */
    private static void withShaderPack(QaContext q, GielinorVisit visit, Object packs, View view)
            throws IOException, ReflectiveOperationException {
        q.client(() -> QaReflect.set(packs, "inUse", MethodHandles.constant(boolean.class, true)));
        double outside = change(q, visit, view.spot(), view.yaw(), "look-distant_fog_shader");
        q.ticks(2);
        QaContext.check(q.client(DistantFog.INSTANCE::isDrawn), "no fog is drawn from outside with a shader pack");
        double inside = change(q, visit, view.ahead(INSIDE), view.yaw(), "look-distant_fog_shader_inside");
        q.ticks(2);
        QaContext.check(q.client(DistantFog.INSTANCE::isDrawn), "no fog is drawn inside with a shader pack");
        q.note("with a shader pack the fog changes a pixel by " + outside + " from outside and by " + inside + " inside");
        QaContext.check(outside > SEEN, "with a shader pack, the fog only changes a pixel by " + outside + " from outside");
        QaContext.check(inside > SAME, "with a shader pack, the fog only changes a pixel by " + inside + " inside");
        DistantFogSolidTests.solidAtItsEnd(q, visit, view, INSIDE, INSIDE - BEHIND);
        for (String effect : List.of("blindness", "darkness")) {
            q.cmd("effect give @a minecraft:" + effect + " 30");
            try {
                q.ticks(FADE);
                QaContext.check(!q.client(DistantFog.INSTANCE::isDrawn), "the fog is drawn over " + effect);
            } finally {
                q.cmd("effect clear @a");
            }
        }
    }

    /** How much the ground and the horizon differ at a place with and without the fog that shows from afar. */
    private static double change(QaContext q, GielinorVisit visit, GielinorMap.Spot at, float yaw, String name)
            throws IOException, ReflectiveOperationException {
        visit.go(at.x() + 0.5, ground(q, at) + UP, at.z() + 0.5, yaw, 0);
        q.ticks(FADE);
        BufferedImage[] both = DistantFogCaveTests.withAndWithout(q, name, () -> null);
        BufferedImage on = both[0];
        BufferedImage off = both[1];
        long sum = 0;
        int top = on.getHeight() * 2 / 5;
        for (int y = top; y < on.getHeight(); y++) {
            for (int x = 0; x < on.getWidth(); x++) {
                sum += difference(on.getRGB(x, y), off.getRGB(x, y));
            }
        }
        return (double) sum / on.getWidth() / (on.getHeight() - top);
    }

    /** The first free block above the ground. */
    static int ground(QaContext q, GielinorMap.Spot at) {
        // Only a chunk that is there has a height.
        int ground = q.server(() -> GielinorMap.level(q).getChunk(at.x() >> 4, at.z() >> 4)
                .getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.x() & 15, at.z() & 15)) + 1;
        QaContext.check(ground > SEA, "the ground at " + at + " is at " + ground);
        return ground;
    }

    static int difference(int one, int other) {
        int most = 0;
        for (int shift = 0; shift < 24; shift += 8) {
            most = Math.max(most, Math.abs((one >> shift & 0xFF) - (other >> shift & 0xFF)));
        }
        return most;
    }

    /** The place closest to the origin with clear air that has a dark land right ahead, and nothing else behind that. */
    static View find(Climate.Sampler sampler) {
        List<GielinorMap.Spot> spots = new ArrayList<>();
        for (int x = -REACH; x <= REACH; x += GRID) {
            for (int z = -REACH; z <= REACH; z += GRID) {
                spots.add(new GielinorMap.Spot(x, z));
            }
        }
        spots.sort(Comparator.comparingDouble(GielinorMap.Spot::distance));
        for (GielinorMap.Spot spot : spots) {
            for (int way = WAYS - 1; way >= 0 && !isFoggy(sampler, spot); way--) {
                View view = new View(spot, way);
                if (isGood(sampler, view)) {
                    return view;
                }
            }
        }
        throw new QaContext.QaFailure("no place to see a foggy land from");
    }

    private static boolean isFoggy(Climate.Sampler sampler, GielinorMap.Spot spot) {
        return FogMap.LANDS.contains(GielinorMap.biome(spot.x(), spot.z(), sampler));
    }

    private static boolean isGood(Climate.Sampler sampler, View view) {
        GielinorMap.Spot back = view.ahead(-3 * STEP);
        if (isFoggy(sampler, view.ahead(BEFORE)) || isFoggy(sampler, back) || isWet(sampler, view.spot()) || isWet(sampler, back)
                || !isOpen(sampler, view.spot()) || !isOpen(sampler, view.ahead(BEFORE)) || !isLevel(sampler, view)) {
            return false;
        }
        for (int ahead = BEHIND; ahead <= DEEP; ahead += STEP) {
            GielinorMap.Spot there = view.ahead(ahead);
            if (!DARK.contains(GielinorMap.biome(there.x(), there.z(), sampler))) {
                return false;
            }
        }
        return isWide(sampler, new View(view.spot(), view.way() + 1)) && isWide(sampler, new View(view.spot(), view.way() - 1));
    }

    /** Whether the land goes on to one side of the view as well, or its fog would only be a small part of the picture. */
    private static boolean isWide(Climate.Sampler sampler, View side) {
        GielinorMap.Spot there = side.ahead(ASIDE);
        return DARK.contains(GielinorMap.biome(there.x(), there.z(), sampler));
    }

    /** No hill hides the land, and a tunnel does not come out of one. */
    private static boolean isLevel(Climate.Sampler sampler, View view) {
        double start = GielinorMap.height(view.spot().x(), view.spot().z(), sampler);
        for (int ahead = STEP; ahead <= DEEP; ahead += STEP) {
            GielinorMap.Spot there = view.ahead(ahead);
            if (Math.abs(GielinorMap.height(there.x(), there.z(), sampler) - start) > LEVEL) {
                return false;
            }
        }
        return true;
    }

    /** Trees would hide what lies behind them. */
    private static boolean isOpen(Climate.Sampler sampler, GielinorMap.Spot spot) {
        return GielinorMap.biome(spot.x(), spot.z(), sampler) == GielinorBiome.MISTHALIN_PLAINS;
    }

    /** Over water, the camera's own fog may be that of the land. */
    private static boolean isWet(Climate.Sampler sampler, GielinorMap.Spot spot) {
        return GielinorMap.biome(spot.x(), spot.z(), sampler).ordinal() >= GielinorBiome.GIELINOR_BEACH.ordinal();
    }
}
