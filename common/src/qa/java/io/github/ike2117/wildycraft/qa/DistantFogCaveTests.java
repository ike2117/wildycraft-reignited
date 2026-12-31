package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.FogMap;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.Callable;
import javax.imageio.ImageIO;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
//? if >=26.1 {
import net.minecraft.server.level.ParticleStatus;
//?} else {
/*import net.minecraft.client.ParticleStatus;
*///?}
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The fog of a land shows neither in a cave nor in a ravine below it, but from the mouth of a cave. */
final class DistantFogCaveTests {
    private static final int VIEW = 8;
    /** The tunnel goes from the place outside the land to below it, so far below the lowest ground on its way. */
    private static final int ASIDE = 20;
    private static final int CLOSE = 3;
    private static final int LONG = 100;
    private static final int BELOW = 24;
    private static final int STEP = 2;
    /** Stone around everything keeps water and sand out. */
    private static final int WALL = 2;
    /** So steep and so long is the way up to the mouth. Its end is above the ground. */
    private static final float UP = -25;
    private static final int MOUTH = 90;
    private static final int RAVINE = 40;
    private static final int RIM = 36;
    /** For the light to follow, and the map of the fog. */
    private static final int SETTLE = 40;
    /** How much of a change in how far it is underground the camera may see in a step of so many blocks. */
    private static final double WALK = 0.1;
    private static final double SMOOTH = 0.1;
    /** How many pixels around the middle of the picture are the mouth, and how much the fog has to change them. */
    private static final int MIDDLE = 6;
    private static final double SEEN = 8;

    private DistantFogCaveTests() {
    }

    static void noneUnderground(QaContext q) throws IOException, ReflectiveOperationException {
        DistantFogTests.View view = q.server(() -> DistantFogTests.find(GielinorMap.level(q).getChunkSource().randomState().sampler()));
        ParticleStatus particles = q.client(() -> q.mc.options.particles().get());
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 6000");
            q.client(() -> q.mc.options.particles().set(ParticleStatus.MINIMAL));
            GielinorMap.Spot spot = view.spot();
            visit.go(spot.x() + 0.5, DistantFogTests.ground(q, spot) + DistantFogTests.UP, spot.z() + 0.5, view.yaw(), 0);
            Vec3 start = new Vec3(spot.x() + 0.5, lowest(q, view) - BELOW + 0.5, spot.z() + 0.5);

            dig(q, start, way(view, 0), LONG, 1);
            stand(q, visit, start, view.yaw(), 0);
            QaContext.equal(underground(q, start), 1F, "how far underground a tunnel is");
            checkClear(q, "distant_fog_cave", 0);
            QaContext.equal(q.client(() -> arrived(q, start)), 1F, "how far underground a tunnel is one tick after a jump into it");
            q.ticks(SETTLE);
            unknown(q, start);

            Vec3 up = way(view, UP);
            dig(q, start, up, MOUTH, 1);
            stand(q, visit, start, view.yaw(), UP);
            double mouth = middle(takeBoth(q, "distant_fog_mouth", () -> null));
            QaContext.check(mouth > SEEN, "from inside a cave, the fog changes a pixel of its mouth by " + mouth);
            q.client(() -> {
                walk(q, start, up);
                return null;
            });

            dig(q, start, way(view, 0), RAVINE, RIM);
            stand(q, visit, start, view.yaw(), 0);
            QaContext.equal(underground(q, start), 1F, "how far underground a ravine is");
            // Above the middle of the picture one looks out of it.
            checkClear(q, "distant_fog_ravine", 1);
        } finally {
            q.client(() -> q.mc.options.particles().set(particles));
        }
    }

    /** Has the map forget all, as after a jump, and look around once. */
    private static float arrived(QaContext q, Vec3 eye) throws ReflectiveOperationException {
        FogMap map = (FogMap) QaReflect.get(DistantFog.INSTANCE, "map");
        map.leave();
        // Where the map goes on reading is far from the camera then, so that only what it reads first can know of the cave.
        QaReflect.set(map, "reading", 0);
        map.tick(q.mc.level, eye.x, eye.z, 16 * VIEW);
        return undergroundNow(q, eye);
    }

    /**
     * Ground of which the map knows nothing does not count as a way out of the cave: here every third cell along each axis, but for
     * those around the camera, by which the fog knows that it is in a cave.
     */
    private static void unknown(QaContext q, Vec3 eye) throws IOException, ReflectiveOperationException {
        compare(takeBoth(q, "distant_fog_unknown", () -> {
            Object map = QaReflect.get(DistantFog.INSTANCE, "map");
            byte[] shown = (byte[]) QaReflect.get(map, "shown");
            for (int cell = 0; cell < FogMap.SIDE * FogMap.SIDE; cell++) {
                int height = 4 * (FogMap.SIDE * FogMap.SIDE + cell) + 3;
                boolean isUnknown = (cell % FogMap.SIDE + cell / FogMap.SIDE) % 3 == 0
                        && (cellsApart(cell % FogMap.SIDE, eye.x) > CLOSE || cellsApart(cell / FogMap.SIDE, eye.z) > CLOSE);
                shown[height] = isUnknown ? 0 : shown[height];
            }
            QaReflect.set(map, "changed", true);
            // As over a land with a deep valley, or the shader leaves out all that stays below the lowest ground.
            QaReflect.set(map, "lowest", 0F);
            return null;
        }), "distant_fog_unknown", 0);
    }

    /** How many cells of the map lie between one of them and a place, along one axis. The map repeats itself. */
    private static int cellsApart(int cell, double at) {
        int apart = Math.floorMod(cell - Math.floorDiv((int) Math.floor(at), FogMap.CELL), FogMap.SIDE);
        return Math.min(apart, FogMap.SIDE - apart);
    }

    private static int lowest(QaContext q, DistantFogTests.View view) {
        int lowest = Integer.MAX_VALUE;
        for (int ahead = 0; ahead <= LONG; ahead += STEP) {
            GielinorMap.Spot middle = view.ahead(ahead);
            // The fog's map also goes by the ground beside the tunnel.
            for (int beside = 0; beside < 9; beside++) {
                GielinorMap.Spot there = new GielinorMap.Spot(middle.x() + (beside % 3 - 1) * ASIDE, middle.z() + (beside / 3 - 1) * ASIDE);
                lowest = Math.min(lowest, DistantFogTests.ground(q, there));
            }
        }
        return lowest;
    }

    private static Vec3 way(DistantFogTests.View view, float pitch) {
        return Vec3.directionFromRotation(pitch, view.yaw());
    }

    /** A way of three by three blocks, or higher ones. All of its walls come first, or they would close it again. */
    private static void dig(QaContext q, Vec3 from, Vec3 way, int length, int height) {
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            for (int ahead = 0; ahead <= length; ahead++) {
                box(level, BlockPos.containing(from.add(way.scale(ahead))), 1 + WALL, height + WALL, Blocks.STONE.defaultBlockState());
            }
            for (int ahead = 0; ahead <= length; ahead++) {
                box(level, BlockPos.containing(from.add(way.scale(ahead))), 1, height, Blocks.AIR.defaultBlockState());
            }
        });
    }

    /** Fills the blocks around a place, but nothing above the ground or the water. */
    private static void box(ServerLevel level, BlockPos at, int side, int above, BlockState block) {
        for (BlockPos spot : BlockPos.betweenClosed(at.offset(-side, -side, -side), at.offset(side, above, side))) {
            if (spot.getY() < level.getHeight(Heightmap.Types.WORLD_SURFACE, spot.getX(), spot.getZ())) {
                level.setBlock(spot, block, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** With the eyes at a place. */
    private static void stand(QaContext q, GielinorVisit visit, Vec3 eye, float yaw, float pitch) {
        visit.go(eye.x, eye.y - q.client(() -> q.mc.player.getEyeHeight()), eye.z, yaw, pitch);
        q.ticks(SETTLE);
    }

    private static float underground(QaContext q, Vec3 eye) {
        return q.client(() -> undergroundNow(q, eye));
    }

    private static float undergroundNow(QaContext q, Vec3 eye) throws ReflectiveOperationException {
        Object map = QaReflect.get(DistantFog.INSTANCE, "map");
        return (float) QaReflect.call(QaReflect.get(DistantFog.INSTANCE, "underground"), "at", q.mc.level, map, eye);
    }

    /** On the way out nothing jumps, and outside there is nothing left of the cave. */
    private static void walk(QaContext q, Vec3 from, Vec3 way) throws ReflectiveOperationException {
        float last = undergroundNow(q, from);
        QaContext.equal(last, 1F, "how far underground the way out begins");
        for (int i = 1; i * WALK <= MOUTH; i++) {
            float now = undergroundNow(q, from.add(way.scale(i * WALK)));
            QaContext.check(Math.abs(now - last) < SMOOTH, "on the way out, the fog jumps from " + last + " to " + now + " after " + i * WALK + " blocks");
            last = now;
        }
        QaContext.equal(last, 0F, "how far underground the end of the way out is");
    }

    private static void checkClear(QaContext q, String name, int half) throws IOException, ReflectiveOperationException {
        compare(takeBoth(q, name, () -> null), name, half);
    }

    private static void compare(BufferedImage[] both, String name, int half) {
        int worst = 0;
        for (int y = half * both[0].getHeight() / 2; y < both[0].getHeight(); y++) {
            for (int x = 0; x < both[0].getWidth(); x++) {
                worst = Math.max(worst, DistantFogTests.difference(both[0].getRGB(x, y), both[1].getRGB(x, y)));
            }
        }
        QaContext.check(worst <= 1, "the fog changes a pixel of " + name + " by " + worst);
    }

    private static double middle(BufferedImage[] both) {
        int left = both[0].getWidth() / 2 - MIDDLE;
        int top = both[0].getHeight() / 2 - MIDDLE;
        int side = 2 * MIDDLE;
        double sum = 0;
        for (int i = 0; i < side * side; i++) {
            sum += DistantFogTests.difference(both[0].getRGB(left + i % side, top + i / side), both[1].getRGB(left + i % side, top + i / side));
        }
        return sum / side / side;
    }

    /**
     * Takes one moment with the fog and without it, after an action between the ticks. Without a level the fog is not drawn, and no tick
     * gives it another one meanwhile.
     */
    private static BufferedImage[] takeBoth(QaContext q, String name, Callable<Object> first) throws IOException, ReflectiveOperationException {
        QaContext.check(q.client(DistantFog.INSTANCE::isDrawn), "no fog is drawn for " + name);
        return withAndWithout(q, name, first);
    }

    /** One moment as it is, and without the fog that shows from afar. */
    static BufferedImage[] withAndWithout(QaContext q, String name, Callable<Object> first) throws IOException, ReflectiveOperationException {
        QaClock clock = q.runtime.clock;
        clock.hold();
        try {
            q.runtime.afterFrames(1, first);
            q.captureFrame(name + ".png", 2);
            Object level = q.runtime.afterFrames(1, () -> level(null));
            q.captureFrame(name + "_off.png", 2);
            q.runtime.afterFrames(1, () -> level(level));
        } finally {
            clock.release();
        }
        return new BufferedImage[] {read(q, name), read(q, name + "_off")};
    }

    private static Object level(Object next) throws ReflectiveOperationException {
        Object last = QaReflect.get(DistantFog.INSTANCE, "level");
        QaReflect.set(DistantFog.INSTANCE, "level", next);
        return last;
    }

    private static BufferedImage read(QaContext q, String name) throws IOException {
        return ImageIO.read(new File(q.spec.screenshotDir(), name + ".png"));
    }
}
