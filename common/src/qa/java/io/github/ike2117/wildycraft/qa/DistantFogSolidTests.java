package io.github.ike2117.wildycraft.qa;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.FogMap;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import com.mojang.blaze3d.opengl.GlTexture;
//?}
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL33C;

/**
 * Inside a land with a shader pack, nothing beyond the end of its fog shows. This draws the fog in front of a wall that fills the screen
 * at a distance of its choice, by way of the depth alone, once over black and once over white. How much the two pictures still differ on
 * the finished screen says how much of the wall shows.
 */
final class DistantFogSolidTests {
    /** Eyes above the ground, about as when standing there. */
    private static final int UP = 2;
    /** The part of the picture's width and height around its middle that is looked at, one of so many. */
    private static final int PART = 12;
    private static final int STEP = 20;
    private static final int SOLID = 255;
    private static final int NEARLY_SOLID = 250;
    /** Halfway to its end the fog still shows what is there: it hides at most this much. */
    private static final int THIN = 200;
    private static final float SKY = 1;
    /** Where the fog of the Fremennik Peaks ends. It starts right at the camera, so nothing makes up for a distance that comes out short. */
    private static final float END_FROM_ZERO = 92;
    /** A top of the fog so high above the ground that hills on the way do not make it thinner. */
    private static final float HIGH = 1000;
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    /** The rows of {@link DistantFog}'s numbers with the height of the fog, and with the first land's end and rate. */
    private static final int LAYER = 6;
    private static final int ENDS = 8;
    private static final int RATES = ENDS + FogMap.LANDS.size();
    /** The row that also has the end of the fog of the camera's place. */
    private static final int PLACE = RATES + 2;

    private DistantFogSolidTests() {
    }

    /** Looks back over so many blocks of foggy land from a place so far ahead in a view. */
    static void solidAtItsEnd(QaContext q, GielinorVisit visit, DistantFogTests.View view, int from, int blocks) {
        GielinorMap.Spot at = view.ahead(from);
        visit.go(at.x() + 0.5, DistantFogTests.ground(q, at) + UP, at.z() + 0.5, view.yaw() + 180, 0);
        q.ticks(DistantFogTests.FADE);
        QaContext.check(q.client(DistantFog.INSTANCE::isDrawn), "no fog is drawn close to the ground with a shader pack");
        float end = end(q, view, from, blocks);
        int half = hidden(q, end / 2, false)[1];
        int least = hidden(q, end, false)[0];
        int beyond = hidden(q, 2 * end, false)[0];
        int sky = hidden(q, Float.POSITIVE_INFINITY, false)[0];
        int[] fromZero = hidden(q, END_FROM_ZERO, true);
        q.note("with a shader pack, the fog that ends after " + end + " blocks hides at most " + half + " of 255 halfway there, and at least "
                + least + " at its end, " + beyond + " far beyond it and " + sky + " of the sky at the horizon. Fog from 0 to "
                + END_FROM_ZERO + " blocks hides at least " + fromZero[0] + " at its end");
        QaContext.check(half > 0 && half < THIN, "with a shader pack, the fog hides " + half + " of 255 halfway to its end");
        QaContext.equal(least, SOLID, "how much the fog hides at its end with a shader pack");
        QaContext.equal(beyond, SOLID, "how much the fog hides far beyond its end with a shader pack");
        QaContext.equal(sky, SOLID, "how much the fog hides of the sky at the horizon with a shader pack");
        QaContext.check(fromZero[0] >= NEARLY_SOLID, "with a shader pack, fog that starts at the camera hides only " + fromZero[0] + " of 255 at its end");
    }

    /** Where the fog ends that reaches farthest of all lands on the way. */
    private static float end(QaContext q, DistantFogTests.View view, int from, int blocks) {
        // The client's own thread goes on changing these.
        float[] ends = q.client(() -> ((float[]) QaReflect.get(DistantFog.INSTANCE, "ends")).clone());
        return q.server(() -> {
            var sampler = GielinorMap.level(q).getChunkSource().randomState().sampler();
            float end = 0;
            for (int back = 0; back <= blocks; back += STEP) {
                GielinorMap.Spot there = view.ahead(from - back);
                int land = FogMap.LANDS.indexOf(GielinorMap.biome(there.x(), there.z(), sampler));
                end = land < 0 ? end : Math.max(end, ends[land]);
            }
            QaContext.check(end > 0, "no foggy land on the way");
            return end;
        });
    }

    /**
     * The least and the most that the fog hides, out of 255, of a wall so many blocks ahead, around the middle of the screen. The fog is
     * that of the place, or for all lands one that starts at the camera.
     */
    private static int[] hidden(QaContext q, float ahead, boolean fromZero) {
        return q.runtime.afterFrames(1, () -> {
            float[] numbers = ((float[]) QaReflect.get(DistantFog.INSTANCE, "numbers")).clone();
            if (fromZero) {
                startAtCamera(numbers);
            }
            float depth = Float.isInfinite(ahead) ? SKY : (1 / ahead - numbers[15]) / numbers[11];
            QaContext.check(depth > 0 && depth <= SKY, "the depth " + ahead + " blocks ahead is " + depth);
            ByteBuffer black = drawn(q.mc, numbers, depth, BLACK);
            ByteBuffer white = drawn(q.mc, numbers, depth, WHITE);
            return around(black, white, q.mc.getMainRenderTarget().width, q.mc.getMainRenderTarget().height);
        });
    }

    private static void startAtCamera(float[] numbers) {
        for (int land = 0; land < FogMap.LANDS.size(); land++) {
            numbers[4 * (ENDS + land) + 3] = END_FROM_ZERO;
            numbers[4 * (RATES + land)] = 1 / END_FROM_ZERO;
            numbers[4 * (RATES + land) + 1] = 0;
        }
        numbers[4 * PLACE + 3] = END_FROM_ZERO;
        numbers[4 * LAYER + 1] = HIGH;
    }

    /** The finished screen with the fog in front of a wall of one colour. */
    private static ByteBuffer drawn(Minecraft mc, float[] numbers, float depth, int colour) throws ReflectiveOperationException {
        RenderTarget screen = mc.getMainRenderTarget();
        fill(screen, depth, colour);
        Object done = QaReflect.call(DistantFog.INSTANCE.pass(), "draw", QaReflect.get(DistantFog.INSTANCE, "map"), numbers, screen);
        QaContext.equal(done, true, "the fog could be drawn over the wall");
        ByteBuffer pixels = BufferUtils.createByteBuffer(4 * screen.width * screen.height);
        int bound = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture(screen));
        GL33C.glPixelStorei(GL33C.GL_PACK_ROW_LENGTH, 0);
        GL33C.glGetTexImage(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, pixels);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, bound);
        QaContext.equal(GL33C.glGetError(), GL33C.GL_NO_ERROR, "the graphics card's error after reading the fog");
        return pixels;
    }

    private static int[] around(ByteBuffer black, ByteBuffer white, int width, int height) {
        int least = SOLID;
        int most = 0;
        for (int y = height / 2 - height / PART / 2; y <= height / 2 + height / PART / 2; y++) {
            for (int x = width / 2 - width / PART / 2; x <= width / 2 + width / PART / 2; x++) {
                int red = 4 * (y * width + x);
                int hides = SOLID - ((white.get(red) & 0xFF) - (black.get(red) & 0xFF));
                least = Math.min(least, hides);
                most = Math.max(most, hides);
            }
        }
        return new int[] {least, most};
    }

    //? if >=26.1 {
    private static void fill(RenderTarget screen, float depth, int colour) {
        RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(screen.getColorTexture(), colour, screen.getDepthTexture(), depth);
    }

    private static int texture(RenderTarget screen) {
        return ((GlTexture) screen.getColorTexture()).glId();
    }
    //?} else {
    /*private static void fill(RenderTarget screen, float depth, int colour) {
        float grey = (colour & 0xFF) / 255F;
        screen.bindWrite(true);
        // By way of the game, which remembers what it has set.
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.clearColor(grey, grey, grey, 1);
        RenderSystem.clearDepth(depth);
        GL33C.glClear(GL33C.GL_COLOR_BUFFER_BIT | GL33C.GL_DEPTH_BUFFER_BIT);
        RenderSystem.clearDepth(1);
        RenderSystem.clearColor(0, 0, 0, 0);
    }

    private static int texture(RenderTarget screen) {
        return screen.getColorTextureId();
    }
    *///?}
}
