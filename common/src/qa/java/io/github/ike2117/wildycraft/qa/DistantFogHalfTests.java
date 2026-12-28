package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.world.DistantFog;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.minecraft.client.CameraType;
//? if >=26.1 {
import net.minecraft.server.level.ParticleStatus;
//?} else {
/*import net.minecraft.client.ParticleStatus;
*///?}
import net.minecraft.world.level.GameType;

/** The distant fog, which is worked out for every second pixel along both sides, looks as if it were worked out for all of them. */
final class DistantFogHalfTests {
    private static final int VIEW = 8;
    /** An odd size, for which the last column and row of the half picture lie at the edge of the screen. */
    private static final int WIDTH = 1003;
    private static final int HEIGHT = 621;
    private static final int PATIENCE = 400;
    /** Cobwebs so far in front of the camera, and so many to each side. Between their threads is the fog, but in front of them is none. */
    private static final int WEBS = 12;
    private static final int WEBS_SIDE = 3;
    /** How much a pixel may differ from the reference out of 255: on average, at most, and at most but for a few in a million. */
    private static final double MEAN = 0.6;
    private static final int WORST = 16;
    private static final int MOST = 8;
    private static final int FEW = 50;

    /** How many pixels of two pictures differ by how much. */
    private record Differences(double mean, int worst, double overMost) {
        static Differences of(BufferedImage one, BufferedImage other) {
            QaContext.equal(one.getWidth() + "x" + one.getHeight(), other.getWidth() + "x" + other.getHeight(), "the size of the pictures");
            long sum = 0;
            int worst = 0;
            int over = 0;
            for (int y = 0; y < one.getHeight(); y++) {
                for (int x = 0; x < one.getWidth(); x++) {
                    int difference = DistantFogTests.difference(one.getRGB(x, y), other.getRGB(x, y));
                    sum += difference;
                    worst = Math.max(worst, difference);
                    over += difference > MOST ? 1 : 0;
                }
            }
            double pixels = (double) one.getWidth() * one.getHeight();
            return new Differences(sum / pixels, worst, over / pixels * 1_000_000);
        }
    }

    private DistantFogHalfTests() {
    }

    static void looksLikeAllOfIt(QaContext q) throws IOException, ReflectiveOperationException {
        DistantFogTests.View view = q.server(() -> DistantFogTests.find(GielinorMap.level(q).getChunkSource().randomState().sampler()));
        GielinorMap.Spot at = view.spot();
        Object packs = QaReflect.get(DistantFog.INSTANCE, "packs");
        Object asked = QaReflect.get(packs, "inUse");
        ParticleStatus particles = q.client(() -> q.mc.options.particles().get());
        int width = q.client(() -> q.mc.getWindow().getScreenWidth());
        int height = q.client(() -> q.mc.getWindow().getScreenHeight());
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 6000");
            q.client(() -> q.mc.options.particles().set(ParticleStatus.MINIMAL));
            int y = DistantFogTests.ground(q, at) + DistantFogTests.UP;
            visit.go(at.x() + 0.5, y, at.z() + 0.5, view.yaw(), 0);
            String webs = webs(view.ahead(WEBS), y);
            q.cmd(webs + " minecraft:cobweb keep");
            q.ticks(DistantFogTests.FADE);
            compare(q, "distant_fog_half");
            resize(q, WIDTH, HEIGHT);
            compare(q, "distant_fog_half_resized");
            // The other packs end with the resources loaded as they were before.
            //? if >=26.1
            reload(q);
            //? if <26.1
            /*DistantFogShaderTests.otherPacks(q);*/
            visit.settle();
            compare(q, "distant_fog_half_reloaded");
            q.client(() -> QaReflect.set(packs, "inUse", MethodHandles.constant(boolean.class, true)));
            q.ticks(2);
            QaContext.check(q.client(() -> half() == null), "the half picture stays while there is no fog to draw");
            q.cmd(webs + " minecraft:air replace minecraft:cobweb");
        } finally {
            q.client(() -> {
                QaReflect.set(packs, "inUse", asked);
                q.mc.options.particles().set(particles);
            });
            resize(q, width, height);
        }
    }

    /** The start of a command for the blocks around a place. */
    private static String webs(GielinorMap.Spot at, int y) {
        return "execute in wildycraft:gielinor run fill " + (at.x() - WEBS_SIDE) + " " + (y - 1) + " " + (at.z() - WEBS_SIDE) + " "
                + (at.x() + WEBS_SIDE) + " " + (y + WEBS_SIDE) + " " + (at.z() + WEBS_SIDE);
    }

    private static Object half() throws ReflectiveOperationException {
        return QaReflect.get(DistantFog.INSTANCE.pass(), "half");
    }

    private static void resize(QaContext q, int width, int height) {
        q.client(() -> q.mc.getWindow().setWindowed(width, height));
        q.waitClient("a window of " + width + "x" + height, PATIENCE,
                () -> q.mc.getMainRenderTarget().width == width && q.mc.getMainRenderTarget().height == height);
        q.ticks(2);
    }

    static void reload(QaContext q) {
        CompletableFuture<Void> loaded = q.client(() -> q.mc.reloadResourcePacks());
        q.waitForResources(() -> loaded.isDone() && q.mc.getOverlay() == null);
        q.ticks(2);
    }

    /** Takes one moment three times: as the game draws it, with the reference, and as the game draws it again. */
    private static void compare(QaContext q, String name) throws IOException, ReflectiveOperationException {
        QaContext.check(q.client(DistantFog.INSTANCE::isDrawn), "no fog is drawn for " + name);
        Object half = q.client(DistantFogHalfTests::half);
        QaContext.check(half != null, "there is no half picture for " + name);
        int width = q.client(() -> q.mc.getMainRenderTarget().width);
        int height = q.client(() -> q.mc.getMainRenderTarget().height);
        QaContext.equal(QaReflect.get(half, "width") + "x" + QaReflect.get(half, "height"), (width + 1) / 2 + "x" + (height + 1) / 2,
                "the size of the half picture for " + name);
        QaClock clock = q.runtime.clock;
        clock.hold();
        try {
            q.captureFrame(name + ".png", 2);
            DistantFogReference reference = q.runtime.afterFrames(1, () -> new DistantFogReference(q.mc));
            try {
                q.captureFrame(name + "_reference.png", 2);
            } finally {
                q.runtime.afterFrames(1, () -> {
                    reference.close();
                    return null;
                });
            }
            q.captureFrame(name + "_again.png", 2);
        } finally {
            clock.release();
        }
        BufferedImage drawn = read(q, name);
        Differences same = Differences.of(drawn, read(q, name + "_again"));
        QaContext.check(same.worst() <= 1, "the game does not stand still for " + name + ": " + same);
        Differences found = Differences.of(drawn, read(q, name + "_reference"));
        q.note(name + " and its reference: " + found);
        QaContext.check(found.worst() > 0, "the reference for " + name + " was not drawn");
        QaContext.check(found.mean() < MEAN && found.worst() <= WORST && found.overMost() < FEW, name + " differs from its reference: " + found);
    }

    private static BufferedImage read(QaContext q, String name) throws IOException {
        return ImageIO.read(new File(q.spec.screenshotDir(), name + ".png"));
    }
}
