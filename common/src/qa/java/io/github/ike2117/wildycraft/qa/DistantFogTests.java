package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.FogMap;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.client.CameraType;
//? if >=26.1 {
import net.minecraft.server.level.ParticleStatus;
//?} else {
/*import net.minecraft.client.ParticleStatus;
*///?}
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.Heightmap;

/** The fog of a land shows from outside of it, adds nothing inside, and leaves the picture alone while a shader pack is in use. */
final class DistantFogTests {
    private static final int VIEW = 8;
    /** The land begins somewhere between these two distances from the place outside, and goes on up to the third. */
    private static final int BEFORE = 20;
    private static final int BEHIND = 60;
    private static final int DEEP = 240;
    private static final int INSIDE = 180;
    private static final int STEP = 20;
    private static final int REACH = 2800;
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
            double outside = change(q, visit, packs, asked, view.spot(), view.yaw(), "look-distant_fog");
            double inside = change(q, visit, packs, asked, view.ahead(INSIDE), view.yaw(), "look-distant_fog_inside");
            q.note("the fog changes a pixel by " + outside + " from outside and by " + inside + " inside");
            QaContext.check(outside > SEEN, "from outside, the fog only changes a pixel by " + outside);
            QaContext.check(inside < SAME, "inside, the fog changes a pixel by " + inside);
        } finally {
            q.client(() -> {
                QaReflect.set(packs, "inUse", asked);
                q.mc.options.particles().set(particles);
            });
        }
    }

    /** How much the ground and the horizon differ at a place between the game as it is and one with a shader pack in use. */
    private static double change(QaContext q, GielinorVisit visit, Object packs, Object asked, GielinorMap.Spot at, float yaw, String name)
            throws IOException {
        int ground = ground(q, at);
        q.client(() -> QaReflect.set(packs, "inUse", asked));
        visit.go(at.x() + 0.5, ground + UP, at.z() + 0.5, yaw, 0);
        q.ticks(FADE);
        q.screenshot(name + ".png");
        q.client(() -> QaReflect.set(packs, "inUse", MethodHandles.constant(boolean.class, true)));
        q.ticks(2);
        q.screenshot(name + "_off.png");
        BufferedImage on = ImageIO.read(new File(q.spec.screenshotDir(), name + ".png"));
        BufferedImage off = ImageIO.read(new File(q.spec.screenshotDir(), name + "_off.png"));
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
        if (isFoggy(sampler, view.ahead(BEFORE)) || isFoggy(sampler, back) || isWet(sampler, view.spot()) || isWet(sampler, back)) {
            return false;
        }
        for (int ahead = BEHIND; ahead <= DEEP; ahead += STEP) {
            GielinorMap.Spot there = view.ahead(ahead);
            if (!DARK.contains(GielinorMap.biome(there.x(), there.z(), sampler))) {
                return false;
            }
        }
        return true;
    }

    /** Over water, the camera's own fog may be that of the land. */
    private static boolean isWet(Climate.Sampler sampler, GielinorMap.Spot spot) {
        return GielinorMap.biome(spot.x(), spot.z(), sampler).ordinal() >= GielinorBiome.GIELINOR_BEACH.ordinal();
    }
}
