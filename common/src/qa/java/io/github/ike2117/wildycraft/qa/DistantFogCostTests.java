package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.FogMap;
import java.util.Arrays;
import net.minecraft.client.CameraType;
import net.minecraft.world.level.GameType;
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
            q.note(q.client(() -> time(q)));
            //? if >=26.1
            projection(q);
            visit.go(at.x() + 0.5, HIGH, at.z() + 0.5, view.yaw(), SKY);
            q.ticks(2);
            QaContext.check(!q.client(DistantFog.INSTANCE::isDrawn), "the fog is drawn with nothing but clear sky in view");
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
        QaContext.equal(GL33C.glGetError(), GL33C.GL_NO_ERROR, "the graphics card's error after the fog");
        Arrays.sort(times);
        QaContext.check(times[DRAWN / 2] > 0, "drawing the fog took no time");
        return "the fog takes " + times[DRAWN / 2] / 1000 + " us at " + q.mc.getMainRenderTarget().width + "x"
                + q.mc.getMainRenderTarget().height + " with " + GL33C.glGetString(GL33C.GL_RENDERER);
    }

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
