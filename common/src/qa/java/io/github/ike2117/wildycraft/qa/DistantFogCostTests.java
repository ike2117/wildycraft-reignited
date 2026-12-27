package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.FogMap;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Climate;
//? if >=26.1
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL33C;

/** The distant fog is only drawn where it shows, and what it then costs the graphics card. */
final class DistantFogCostTests {
    private static final int VIEW = 8;
    private static final int RANGE = 16 * VIEW;
    /** Above all fog, and a look from there with nothing but sky in it. */
    private static final int HIGH = 330;
    private static final float SKY = -60;
    /** For the map to read all of its cells and to fade in, and blocks for each tick of a fast flight away from there. */
    private static final int READ = 60;
    private static final int FLIGHT = 88;
    private static final int FLOWN = 8;
    /** The cells of a map with a range of one chunk, in blocks. */
    private static final int CLOSE = 72;
    private static final int CLOSE_RANGE = 16;
    private static final int SHORTEST = 32;
    /** The bytes of each picture, and how far a cell's height is behind its first land. */
    private static final int BYTES = 4 * FogMap.SIDE * FogMap.SIDE;
    private static final int GROUND = BYTES + 3;
    /** Where a place in the swamp is looked for, and how many steps around it have to be swamp. */
    private static final int REACH = 4800;
    private static final int GRID = 16;
    private static final int SEEN = 3;
    private static final int BANK = 10;
    /** With such a short view, only lands within 40 blocks count for the air of a river. */
    private static final int SWAMP_VIEW = 4;
    private static final int DRAWN = 15;
    private static final int HURT = 10;

    private DistantFogCostTests() {
    }

    static void onlyWhereNeeded(QaContext q) throws ReflectiveOperationException {
        DistantFogTests.View view = q.server(() -> DistantFogTests.find(GielinorMap.level(q).getChunkSource().randomState().sampler()));
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            GielinorMap.Spot at = view.spot();
            double y = DistantFogTests.ground(q, at) + DistantFogTests.UP;
            visit.go(at.x() + 0.5, y, at.z() + 0.5, view.yaw(), 0);
            q.ticks(DistantFogTests.FADE);
            QaContext.check(q.client(DistantFog.INSTANCE::isDrawn), "no fog is drawn in front of a foggy land");
            q.client(() -> flight(q, at));
            q.client(() -> learn(q, at));
            q.client(() -> arrive(q, at));
            q.note(q.client(() -> time(q)));
            //? if >=26.1
            projection(q);
            visit.go(at.x() + 0.5, HIGH, at.z() + 0.5, view.yaw(), SKY);
            q.ticks(2);
            QaContext.check(!q.client(DistantFog.INSTANCE::isDrawn), "the fog is drawn with nothing but clear sky in view");
        }
        try (GielinorVisit visit = new GielinorVisit(q, SWAMP_VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            for (GielinorBiome middle : List.of(GielinorBiome.MORYTANIA_SWAMP, GielinorBiome.GIELINOR_RIVER)) {
                GielinorMap.Spot inside = q.server(() -> inSwamp(GielinorMap.level(q).getChunkSource().randomState().sampler(), middle));
                visit.go(inside.x() + 0.5, DistantFogTests.ground(q, inside) + 2, inside.z() + 0.5, view.yaw(), 0);
                q.ticks(READ);
                String where = " in the swamp, in " + middle.path() + " at " + inside;
                QaContext.check(q.client(() -> ((FogMap) QaReflect.get(DistantFog.INSTANCE, "map")).isFoggy()), "the map shows no fog" + where);
                QaContext.check(!q.client(DistantFog.INSTANCE::isDrawn), "the fog is drawn" + where);
            }
        }
    }

    /** The map forgets a land that the camera has left, also where no chunks are to replace it, and one beyond a shorter view. */
    private static void flight(QaContext q, GielinorMap.Spot at) {
        FogMap map = new FogMap();
        fill(q, map, at);
        QaContext.check(map.isFoggy() && map.highest() > 0, "the map shows no foggy land");
        for (int i = 1; i <= FLOWN; i++) {
            map.tick(q.mc.level, at.x() + i * FLIGHT, at.z(), RANGE);
        }
        QaContext.check(!map.isFoggy(), "the map still shows fog " + FLOWN * FLIGHT + " blocks away from it");
        for (int land = 0; land < FogMap.LANDS.size(); land++) {
            QaContext.check(!map.has(land), "the map still has " + FogMap.LANDS.get(land));
        }
        fill(q, map, at);
        QaContext.check(map.isFoggy(), "the map shows no foggy land after coming back");
        map.tick(q.mc.level, at.x(), at.z(), 16);
        QaContext.check(!map.isFoggy() || map.east() - map.west() <= CLOSE && map.south() - map.north() <= CLOSE,
                "with a short view the map still has fog from " + map.west() + " to " + map.east());
    }

    /** The place closest to the origin in a biome that has nothing but swamp and rivers close around it. */
    private static GielinorMap.Spot inSwamp(Climate.Sampler sampler, GielinorBiome middle) {
        GielinorMap.Spot best = null;
        for (int x = -REACH; x <= REACH; x += GRID) {
            for (int z = -REACH; z <= REACH; z += GRID) {
                GielinorMap.Spot spot = new GielinorMap.Spot(x, z);
                boolean closer = best == null || spot.distance() < best.distance();
                best = closer && GielinorMap.biome(x, z, sampler) == middle && isSwampAround(sampler, spot) ? spot : best;
            }
        }
        QaContext.check(best != null, "no " + middle.path() + " with nothing but swamp around it");
        return best;
    }

    /** Close to a bank, a river has all of its land's air. */
    private static boolean isSwampAround(Climate.Sampler sampler, GielinorMap.Spot spot) {
        boolean bank = false;
        for (int way = 0; way < 4; way++) {
            bank |= GielinorMap.biome(spot.x() + BANK * (way % 2) * (way - 2), spot.z() + BANK * ((way + 1) % 2) * (way - 1), sampler)
                    == GielinorBiome.MORYTANIA_SWAMP;
        }
        int side = 2 * SEEN + 1;
        for (int i = 0; i < side * side && bank; i++) {
            GielinorBiome biome = GielinorMap.biome(spot.x() + (i % side - SEEN) * GRID, spot.z() + (i / side - SEEN) * GRID, sampler);
            bank = biome == GielinorBiome.MORYTANIA_SWAMP || biome == GielinorBiome.GIELINOR_RIVER;
        }
        return bank;
    }

    /** What the map learns while nothing else on it changes shows as well, and what it no longer keeps up with is gone. */
    private static void learn(QaContext q, GielinorMap.Spot at) throws ReflectiveOperationException {
        FogMap map = new FogMap();
        ByteBuffer lands = ByteBuffer.allocateDirect(BYTES);
        ByteBuffer ground = ByteBuffer.allocateDirect(BYTES);
        fill(q, map, at);
        map.copy(lands, ground);
        map.tick(q.mc.level, at.x(), at.z(), RANGE);
        QaContext.check(!map.copy(lands, ground), "the map changes with nothing new around it");
        byte[] shown = (byte[]) QaReflect.get(map, "shown");
        byte[] goal = (byte[]) QaReflect.get(map, "goal");
        int cellX = Math.floorDiv(at.x(), FogMap.CELL);
        int cellZ = Math.floorDiv(at.z(), FogMap.CELL);
        int height = height(cellX, cellZ);
        byte known = shown[height];
        QaContext.check(known != 0, "the map does not know the ground at " + at);
        shown[height] = 0;
        goal[height] = 0;
        QaReflect.set(map, "lowest", 0F);
        fill(q, map, at);
        QaContext.equal(shown[height], known, "the ground at " + at);
        QaContext.check(map.copy(lands, ground), "the map does not show new ground while all else is known");
        QaContext.check(map.lowest() > 0, "the map does not count new ground while all else is known");

        int[] biomes = (int[]) QaReflect.get(map, "biome");
        int[] old = biomes.clone();
        Arrays.fill(biomes, -1);
        QaReflect.call(map, "aim", cellX, cellZ);
        System.arraycopy(old, 0, biomes, 0, old.length);
        QaContext.equal(shown[height], (byte) 0, "the ground at " + at + " after its chunk is gone");
        double far = at.x() + FogMap.SIDE * FogMap.CELL;
        QaContext.equal(QaReflect.call(map, "ground", far, (double) at.z()), 0F, "the ground of a place that has its cell in common with " + at);
        fill(q, map, at);

        int reach = CLOSE_RANGE / FogMap.CELL + 2;
        // Fog in one of the last rows only, whatever is there.
        int[] last = {height(cellX + reach, cellZ), height(cellX - reach, cellZ + reach - 1)};
        for (int cell : last) {
            shown[cell - GROUND] = (byte) 255;
            goal[cell - GROUND] = (byte) 255;
        }
        map.tick(q.mc.level, at.x(), at.z(), CLOSE_RANGE);
        for (int cell : last) {
            QaContext.equal(shown[cell], (byte) 0, "the ground in the last rows after the view has become shorter");
            QaContext.equal(shown[cell - GROUND], (byte) 0, "the fog in the last rows after the view has become shorter");
        }
    }

    /** Right after a jump, with the shortest view of the game, the map shows nothing in the rows that it does not keep up with. */
    private static void arrive(QaContext q, GielinorMap.Spot at) throws ReflectiveOperationException {
        FogMap map = new FogMap();
        map.tick(q.mc.level, at.x(), at.z(), SHORTEST);
        byte[] shown = (byte[]) QaReflect.get(map, "shown");
        int cellX = Math.floorDiv(at.x(), FogMap.CELL);
        int cellZ = Math.floorDiv(at.z(), FogMap.CELL);
        QaContext.check(shown[height(cellX, cellZ)] != 0, "the map does not know the ground at " + at + " after a jump");
        int reach = SHORTEST / FogMap.CELL + 2;
        for (int i = 0; i < 2 * (2 * reach + 1); i++) {
            int last = reach - i % 2;
            int along = i / 2 - reach;
            QaContext.equal(shown[height(cellX + last, cellZ + along)], (byte) 0, "the ground " + last + " cells east after a jump");
            QaContext.equal(shown[height(cellX + along, cellZ + last)], (byte) 0, "the ground " + last + " cells south after a jump");
        }
    }

    /** Where the arrays of the map have the height of a cell. The first of its lands is so many places before that. */
    private static int height(int cellX, int cellZ) {
        return GROUND + 4 * (Math.floorMod(cellZ, FogMap.SIDE) * FogMap.SIDE + Math.floorMod(cellX, FogMap.SIDE));
    }

    private static void fill(QaContext q, FogMap map, GielinorMap.Spot at) {
        for (int i = 0; i < READ; i++) {
            map.tick(q.mc.level, at.x(), at.z(), RANGE);
        }
    }

    /** Draws the fog of the last frame once more, by the graphics card's own clock. The depth is gone by then, so all of it is sky. */
    private static String time(QaContext q) throws ReflectiveOperationException {
        Object map = QaReflect.get(DistantFog.INSTANCE, "map");
        Object numbers = QaReflect.get(DistantFog.INSTANCE, "numbers");
        long[] times = new long[DRAWN];
        int query = GL33C.glGenQueries();
        for (int i = 0; i < DRAWN; i++) {
            GL33C.glFinish();
            GL33C.glBeginQuery(GL33C.GL_TIME_ELAPSED, query);
            QaReflect.call(DistantFog.INSTANCE.pass(), "draw", map, numbers, q.mc.getMainRenderTarget());
            GL33C.glEndQuery(GL33C.GL_TIME_ELAPSED);
            times[i] = GL33C.glGetQueryObjecti64(query, GL33C.GL_QUERY_RESULT);
        }
        GL33C.glDeleteQueries(query);
        //? if <26.1
        /*leftBehind(q);*/
        QaContext.equal(GL33C.glGetError(), GL33C.GL_NO_ERROR, "the graphics card's error after the fog");
        Arrays.sort(times);
        QaContext.check(times[DRAWN / 2] > 0, "drawing the fog took no time");
        return "the fog takes " + times[DRAWN / 2] / 1000 + " us at " + q.mc.getMainRenderTarget().width + "x"
                + q.mc.getMainRenderTarget().height + " with " + GL33C.glGetString(GL33C.GL_RENDERER);
    }

    //? if <26.1 {
    /*/^* The game goes on with its own frame buffer, and that of the fog keeps nothing that the game may delete. ^/
    private static void leftBehind(QaContext q) throws ReflectiveOperationException {
        QaContext.equal(GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING), q.mc.getMainRenderTarget().frameBufferId, "the frame buffer after the fog");
        int own = (int) QaReflect.get(QaReflect.get(DistantFog.INSTANCE.pass(), "pictures"), "frame");
        GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, own);
        int kind = GL33C.glGetFramebufferAttachmentParameteri(GL33C.GL_READ_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT0,
                GL33C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE);
        q.mc.getMainRenderTarget().bindWrite(true);
        QaContext.equal(kind, GL33C.GL_NONE, "what the frame buffer of the fog keeps");
    }

    *///?}
    //? if >=26.1 {
    /** The fog is where the world is on the screen, also while the view tilts from a hit. */
    private static void projection(QaContext q) throws ReflectiveOperationException {
        q.gameMode(GameType.CREATIVE);
        q.ticks(2);
        QaContext.check(q.client(() -> isCameras(q)), "the fog has another projection than a camera that stands still");
        q.client(() -> {
            q.mc.player.hurtDuration = HURT;
            q.mc.player.hurtTime = HURT;
        });
        q.ticks(3);
        QaContext.check(!q.client(() -> isCameras(q)), "the fog does not tilt with the world after a hit");
        q.gameMode(GameType.SPECTATOR);
    }

    private static boolean isCameras(QaContext q) throws ReflectiveOperationException {
        Matrix4f projection = (Matrix4f) QaReflect.get(DistantFog.INSTANCE, "projection");
        Object state = QaReflect.get(QaReflect.get(QaReflect.get(q.mc.gameRenderer, "gameRenderState"), "levelRenderState"), "cameraRenderState");
        return projection.equals((Matrix4f) QaReflect.get(state, "projectionMatrix"), 0.0001F);
    }
    //?}
}
