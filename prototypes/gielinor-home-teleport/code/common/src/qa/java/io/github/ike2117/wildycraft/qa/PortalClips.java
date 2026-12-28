package io.github.ike2117.wildycraft.qa;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.ike2117.wildycraft.prototype.PortalPrototypes;
import io.github.ike2117.wildycraft.prototype.ProtoClient;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * THROWAWAY. Plays each portal prototype like a player would, with the real keys, and records every drawn frame. See
 * tools/portal-prototypes/record.py, which starts this with PORTAL_PROTO set.
 */
final class PortalClips {
    static final boolean ON = System.getenv("PORTAL_PROTO") != null;
    static final long SEED = 20261227L;
    static final List<String> NAMES = List.of("scout", "1A", "1B", "1C", "2A", "2B", "2C", "3A", "3B", "3C", "4A0", "4AA", "4AB", "4AC");
    private static final int VIEW = 9;

    private PortalClips() {
    }

    // ---- Recording ----

    static final class Recorder {
        static volatile boolean on;
        private static File folder;
        private static int frames;
        private static ExecutorService writers;
        private static final Semaphore ROOM = new Semaphore(16);
        private static final List<String> SOUNDS = new ArrayList<>();

        static void start(Minecraft mc, File dir) {
            folder = new File(dir, "frames");
            if (!folder.mkdirs()) {
                throw new IllegalStateException("no folder " + folder);
            }
            writers = Executors.newFixedThreadPool(3);
            mc.getSoundManager().addListener((sound, events, range) -> heard(mc, sound, range));
            on = true;
        }

        private static void heard(Minecraft mc, SoundInstance sound, float range) {
            if (on && !ProtoClient.waiting && mc.player != null && !sound.isLooping()) {
                double away = sound.isRelative() || Float.isInfinite(range) ? 0 : mc.player.position().distanceTo(new Vec3(sound.getX(), sound.getY(), sound.getZ()));
                synchronized (SOUNDS) {
                    SOUNDS.add(String.format(Locale.ROOT, "%d %s %.3f %.3f %.1f %.2f", frames, sound.getSound().getPath(), sound.getVolume(), Mth.clamp(sound.getPitch(), 0.5F, 2F),
                            Float.isInfinite(range) ? 1000 : range, away));
                }
            }
        }

        /** Before a frame begins: takes the one before it. */
        static void frame(Minecraft mc, boolean skipped) {
            if (!on || skipped || PortalPrototypes.variant.startsWith("4") && !ProtoClient.posed() || ProtoClient.waiting || mc.screen != null || mc.level == null) {
                return;
            }
            File file = new File(folder, String.format("%05d.png", frames++));
            ROOM.acquireUninterruptibly();
            Screenshot.takeScreenshot(mc.getMainRenderTarget(), image -> writers.submit(() -> write(image, file)));
        }

        private static void write(NativeImage image, File file) {
            try (image) {
                image.writeToFile(file);
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                ROOM.release();
            }
        }

        /** Notes when something happens, for the encoder. */
        static void mark(String what) {
            synchronized (SOUNDS) {
                SOUNDS.add(frames + " mark:" + what + " 0 1 1 0");
            }
        }

        static void stop(QaContext q) throws Exception {
            on = false;
            q.ticks(10);
            writers.shutdown();
            QaContext.check(writers.awaitTermination(60, TimeUnit.SECONDS), "frames not written");
            java.nio.file.Files.write(new File(folder.getParentFile(), "sounds.txt").toPath(), SOUNDS);
        }
    }

    // ---- Camera ----

    /** A slow move from one place to another while looking from one point to another, all relative to an anchor. */
    record Move(double seconds, Vec3 from, Vec3 to, Vec3 lookFrom, Vec3 lookTo) {
        double[] at(Vec3 anchor, double yaw, double time) {
            double f = Mth.clamp(time / seconds, 0, 1);
            f = f * f * (3 - 2 * f);
            Vec3 eye = turn(from.lerp(to, f), yaw).add(anchor);
            Vec3 look = turn(lookFrom.lerp(lookTo, f), yaw).add(anchor).subtract(eye);
            return new double[]{eye.x, eye.y, eye.z, Math.toDegrees(Math.atan2(look.z, look.x)) - 90,
                    -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()))};
        }

        /** z is ahead, x to the left. */
        private static Vec3 turn(Vec3 v, double yaw) {
            return v.yRot((float) Math.toRadians(-yaw));
        }
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static Move move(double seconds, Vec3 from, Vec3 to, Vec3 lookFrom, Vec3 lookTo) {
        return new Move(seconds, from, to, lookFrom, lookTo);
    }

    /** What the camera follows now; changed on the client thread. */
    private static Move shot;
    private static Vec3 anchor;
    private static double shotYaw;
    private static long shotTick;
    /** Whether the camera turns after the player instead. */
    private static boolean follow;
    private static long tick;

    private static void look(Move move, Vec3 at, double yaw) {
        shot = move;
        anchor = at;
        shotYaw = yaw;
        shotTick = tick;
        follow = false;
    }

    private static double[] camera(Minecraft mc, float partial) {
        if (path != null && !ProtoClient.waiting) {
            return along(tick - pathTick + partial);
        }
        if (shot == null || ProtoClient.waiting) {
            return null;
        }
        double time = (tick - shotTick + partial) / 20;
        double[] at = shot.at(anchor, shotYaw, time);
        if (follow && mc.player != null) {
            Vec3 to = mc.player.getPosition(partial).add(Move.turn(shot.lookTo, shotYaw)).subtract(at[0], at[1], at[2]);
            at[3] = Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
            at[4] = -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        }
        return at;
    }

    /** Rows of tick, eye and what it looks at, for a camera that flows through all of them. */
    private static double[][] path;
    private static long pathTick;

    private static void fly(Vec3 at, double yaw, double[][] keys) {
        path = keys;
        anchor = at;
        shotYaw = yaw;
        pathTick = tick;
    }

    private static double slope(int i, int c) {
        if (i == 0 || i == path.length - 1) {
            return 0;
        }
        double a = (path[i][c] - path[i - 1][c]) / (path[i][0] - path[i - 1][0]);
        double b = (path[i + 1][c] - path[i][c]) / (path[i + 1][0] - path[i][0]);
        return a * b <= 0 ? 0 : 2 * a * b / (a + b);
    }

    private static double[] along(double t) {
        int i = 0;
        while (i < path.length - 2 && t > path[i + 1][0]) {
            i++;
        }
        double h = path[i + 1][0] - path[i][0];
        double f = Mth.clamp((t - path[i][0]) / h, 0, 1);
        double[] p = new double[7];
        for (int c = 1; c < 7; c++) {
            p[c] = (1 + 2 * f) * (1 - f) * (1 - f) * path[i][c] + f * (1 - f) * (1 - f) * h * slope(i, c)
                    + f * f * (3 - 2 * f) * path[i + 1][c] - f * f * (1 - f) * h * slope(i + 1, c);
        }
        Vec3 eye = new Vec3(p[1], p[2], p[3]);
        Vec3 look = new Vec3(p[4], p[5], p[6]);
        return new Move(1, eye, eye, look, look).at(anchor, shotYaw, 0);
    }

    // ---- Keys ----

    private static void key(KeyMapping key, boolean down) {
        KeyMapping.set(key.getDefaultKey(), down);
    }

    private static void release(Minecraft mc) {
        for (KeyMapping key : List.of(mc.options.keyUp, mc.options.keyLeft, mc.options.keyRight, mc.options.keyDown, mc.options.keyShift, mc.options.keyUse)) {
            key(key, false);
        }
    }

    private static float lastYaw;

    /** Taps left or right while rowing, so that the boat turns by so many degrees per tick. */
    private static void steer(Minecraft mc, double wanted) {
        Entity boat = mc.player.getVehicle();
        if (boat == null) {
            return;
        }
        double turning = Mth.wrapDegrees(boat.getYRot() - lastYaw);
        lastYaw = boat.getYRot();
        key(mc.options.keyUp, true);
        key(mc.options.keyLeft, turning > wanted + 0.4);
        key(mc.options.keyRight, turning < wanted - 0.4);
    }

    private static void straight(Minecraft mc, double yaw) {
        Entity boat = mc.player.getVehicle();
        if (boat != null) {
            steer(mc, Mth.clamp(Mth.wrapDegrees(yaw - boat.getYRot()) * 0.12, -4, 4));
        }
    }

    private static void face(Minecraft mc, double yaw, double pitch, double quick) {
        mc.player.setYRot((float) (mc.player.getYRot() + Mth.wrapDegrees(yaw - mc.player.getYRot()) * quick));
        mc.player.setXRot((float) (mc.player.getXRot() + (pitch - mc.player.getXRot()) * quick));
    }

    private static double yawTo(Minecraft mc, Vec3 at) {
        return Math.toDegrees(Math.atan2(at.z - mc.player.getZ(), at.x - mc.player.getX())) - 90;
    }

    private static double pitchTo(Minecraft mc, Vec3 at) {
        Vec3 by = at.subtract(mc.player.getEyePosition());
        return -Math.toDegrees(Math.atan2(by.y, by.horizontalDistance()));
    }

    // ---- The clips ----

    @FunctionalInterface
    private interface Play {
        /** One tick, on the client; returns whether the clip is over. */
        boolean tick(int tick, int sinceArrival);
    }

    static void run(QaContext q, String clip) throws Exception {
        if ("scout".equals(clip)) {
            PortalScout.run(q);
            return;
        }
        PortalPrototypes.variant = clip;
        PortalPrototypes.river = PortalSpots.RIVER;
        PortalPrototypes.riverYaw = PortalSpots.RIVER_YAW;
        PortalPrototypes.meadow = PortalSpots.MEADOW;
        PortalPrototypes.meadowYaw = PortalSpots.MEADOW_YAW;
        boolean boat = clip.startsWith("1");
        Vec3 here = boat ? PortalSpots.LAKE : clip.startsWith("2") ? PortalSpots.PATH : PortalSpots.CHALK;
        Vec3 beyond = boat ? PortalSpots.RIVER : PortalSpots.MEADOW;
        q.client(() -> {
            q.mc.options.chunkSectionFadeInTime().set(0.0);
            q.mc.options.fov().set("2C".equals(clip) ? 70 : 48);
            q.mc.options.fovEffectScale().set(0.0);
            q.mc.options.autoJump().set(false);
            q.mc.options.gamma().set(List.of("1B", "1C", "2C", "3C").contains(clip) ? 1.0 : 0.5);
        });
        q.cmd("time set " + ("1B".equals(clip) ? 12250 : "2C".equals(clip) || "3C".equals(clip) ? 13000 : "1C".equals(clip) ? 23600 : 5000), "gamemode spectator");
        GielinorVisit.see(q, VIEW);
        PortalScout.go(q, true, beyond.add(0, 3, 0), 0, 20, VIEW - 1);
        if (clip.startsWith("4")) {
            // A bare patch to land on, or the flowers hide whoever sits there.
            for (int x = -2; x <= 2; x++) {
                int wide = Math.abs(x) == 2 ? 1 : 2;
                for (String block : List.of("glass", "air")) {
                    // Filling with what is there already counts as a failure.
                    q.cmd(String.format(Locale.ROOT, "execute in wildycraft:gielinor run fill %d %d %d %d %d %d " + block, (int) Math.floor(beyond.x) + x, (int) beyond.y,
                        (int) Math.floor(beyond.z) - wide, (int) Math.floor(beyond.x) + x, (int) beyond.y + 1, (int) Math.floor(beyond.z) + wide));
                }
            }
        }
        PortalScout.go(q, false, here.add(0, 3, 0), 0, 20, VIEW - 1);
        q.cmd("gamemode survival", "effect give @s saturation infinite 1 true");
        if (!boat) {
            // Long grass would hide what lies on the ground.
            for (String plant : List.of("short_grass", "tall_grass")) {
                q.server(() -> {
                    var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(plant));
                    for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed((int) here.x - 5, (int) here.y, (int) here.z - 5, (int) here.x + 5, (int) here.y + 1, (int) here.z + 5)) {
                        if (q.level().getBlockState(pos).is(block)) {
                            q.level().setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                });
            }
        }
        Play play = boat ? row(q, clip, here) : clip.startsWith("2") ? walk(q, clip, here) : clip.startsWith("4") ? home(q, here) : chalk(q, clip, here);
        q.unseen(() -> {
            q.ticks(20);
            q.waitClient("the land", 2000, () -> QaCompat.allSectionsRendered(q.mc));
        });
        q.client(() -> {
            QaCompat.clearToasts(q.mc);
            q.mc.options.hideGui = true;
            ProtoClient.rig = partial -> camera(q.mc, partial);
        });
        q.ticks(6);
        int before = ProtoClient.arrivals;
        q.client(() -> Recorder.start(q.mc, q.spec.outputDir()));
        int[] ticks = new int[2];
        q.waitClient("the clip", 6000, () -> {
            if (ProtoClient.waiting) {
                return false;
            }
            tick++;
            ticks[1] += ProtoClient.arrivals > before ? 1 : 0;
            QaContext.check(ticks[0] < 900, "the clip does not end; arrived " + (ProtoClient.arrivals > before) + ", scene " + ProtoClient.active());
            QaCompat.clearToasts(q.mc);
            return play.tick(ticks[0]++, ticks[1]);
        });
        q.client(() -> release(q.mc));
        Recorder.stop(q);
        q.client(() -> ProtoClient.rig = null);
        QaContext.check(ProtoClient.arrivals > before, "never arrived");
        q.note(ticks[0] + " ticks, " + ticks[1] + " of them there");
    }

    private static Play row(QaContext q, String clip, Vec3 lake) {
        double yaw = PortalSpots.LAKE_YAW - ("1C".equals(clip) ? 45 : 0);
        q.cmd(String.format(Locale.ROOT, "summon oak_boat %.2f %.2f %.2f {Rotation:[%.1ff,0f]}", lake.x, lake.y, lake.z, yaw),
                String.format(Locale.ROOT, "tp @s %.2f %.2f %.2f %.1f 5", lake.x, lake.y + 0.3, lake.z, yaw));
        q.ticks(5);
        q.cmd("ride @s mount @e[type=oak_boat,limit=1,sort=nearest]");
        q.waitClient("the boat", 60, () -> q.mc.player.getVehicle() != null);
        Minecraft mc = q.mc;
        q.view(CameraType.THIRD_PERSON_BACK, true);
        // The boat turns to the right around a point ahead of it to the right (-x).
        Vec3 middle = "1C".equals(clip) ? v(-3, 0, 4) : v(-2.6, 0, 4);
        q.client(() -> {
            lastYaw = mc.player.getVehicle().getYRot();
            look(switch (clip) {
                case "1A" -> move(13, v(-13, 8.2, -7), v(-14, 6.2, 1), middle, middle);
                case "1B" -> move(13, v(-15, 5.4, 2), v(-13.5, 6.6, 9), middle.add(0, 0.6, 0), middle.add(0, 1.2, 0));
                default -> move(12, v(-14, 3.2, -2), v(-12.5, 2.5, 2), middle.add(0, 0.7, 0), middle.add(0, 0.9, 0));
            }, lake, yaw);
        });
        double[] turned = {0, yaw, -1, yaw};
        return (t, there) -> {
            Entity boat = mc.player.getVehicle();
            if (there > 0) {
                if (there == 1) {
                    look("1C".equals(clip) ? null : "1A".equals(clip) ? move(4, v(-6, 1.6, 21), v(-7, 2.6, 24), v(0, 1, 0), v(0, 1, 0))
                            : move(4, v(-8.5, 5, -3), v(-7.5, 2.6, 14), v(0, 0.8, 0), v(0, 0.8, 0)), PortalSpots.RIVER, PortalSpots.RIVER_YAW);
                    follow = shot != null;
                }
                straight(mc, PortalSpots.RIVER_YAW);
                firstPerson(clip, mc, there);
                return there > ("1C".equals(clip) ? 92 : 72);
            }
            if (boat == null) {
                return false;
            }
            turned[0] += Mth.wrapDegrees(boat.getYRot() - turned[1]);
            turned[1] = boat.getYRot();
            if (t < 8) {
                straight(mc, yaw);
            } else if (turned[2] < 0 && ("1B".equals(clip) || !ProtoClient.closed())) {
                double loop = turned[0] / 360;
                steer(mc, switch (clip) {
                    case "1A" -> 7.2;
                    case "1B" -> 6.3 + 0.75 * loop;
                    default -> 7;
                });
            } else {
                if (turned[2] < 0) {
                    turned[2] = t;
                    turned[3] = boat.getYRot();
                }
                straight(mc, turned[3]);
                if ("1C".equals(clip) && t == (int) turned[2] + 12) {
                    shot = null;
                    mc.options.fov().set(70);
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    mc.player.setXRot(4);
                    mc.player.setYRot(boat.getYRot());
                }
                firstPerson(clip, mc, 0);
            }
            return false;
        };
    }

    private static void firstPerson(String clip, Minecraft mc, int there) {
        if ("1C".equals(clip) && shot == null && mc.player.getVehicle() != null) {
            face(mc, mc.player.getVehicle().getYRot(), 3, there == 1 ? 1 : 0.4);
        }
    }

    private static Play walk(QaContext q, String clip, Vec3 centre) {
        Minecraft mc = q.mc;
        Vec3 start = centre.add(2.7, 0, 3.0);
        q.cmd(String.format(Locale.ROOT, "tp @s %.2f %.2f %.2f 150 12", start.x, start.y, start.z), "item replace entity @s weapon.mainhand with stick");
        q.view("2C".equals(clip) ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK, true);
        q.client(() -> look(switch (clip) {
            case "2A" -> move(10, v(-5.2, 3.3, 4.8), v(-3.4, 2.5, 6.4), v(0, 0.6, 0), v(0.1, 1.15, -0.6));
            case "2B" -> move(9, v(5.2, 2.6, 4.8), v(2.2, 1.7, 5.4), v(0, 0.3, 0), v(0, 0.9, -0.6));
            default -> null;
        }, centre, 0));
        int[] arrivedStill = {0};
        return (t, there) -> {
            if (there > 0) {
                return walkOn(mc, clip, there);
            }
            Vec3 goal = ProtoClient.goal();
            key(mc.options.keyShift, t >= 4 && t < 20);
            if (goal == null || t < 20) {
                Vec3 ground = centre.add(0.4, 0, 0.4);
                face(mc, yawTo(mc, ground), pitchTo(mc, ground), 0.3);
                if (t == 13) {
                    KeyMapping.click(mc.options.keyUse.getDefaultKey());
                }
                QaContext.check(t < 40, "the stick did nothing; looking at " + mc.hitResult);
                return false;
            }
            double away = Math.hypot(goal.x - mc.player.getX(), goal.z - mc.player.getZ());
            boolean last = goal.distanceToSqr(centre) < 0.1;
            boolean stop = last && (away < 0.5 || arrivedStill[0] > 0);
            arrivedStill[0] += stop ? 1 : 0;
            key(mc.options.keyUp, !stop);
            if (stop && "2C".equals(clip)) {
                face(mc, 180, 1, 0.12);
            } else if (stop) {
                face(mc, 180, 2, 0.15);
            } else {
                face(mc, yawTo(mc, goal), "2C".equals(clip) ? 33 : 24, "2C".equals(clip) ? 0.33 : 0.5);
            }
            return false;
        };
    }

    /** A few steps into the new land. */
    private static boolean walkOn(Minecraft mc, String clip, int there) {
        if (there == 1) {
            look(switch (clip) {
                case "2A" -> move(4.5, v(2.6, 2.2, -5.2), v(3.2, 2.6, -2.6), v(0, 1.2, 2), v(-0.5, 1.7, 7));
                case "2B" -> move(4.5, v(4.5, 5.5, -9), v(3, 2.6, -2.6), v(0, 1, 3), v(-0.5, 1.6, 7));
                case "3A" -> move(4.5, v(-3.2, 1.9, -5.4), v(-2.8, 2.4, -2.8), v(0, 1.4, 1), v(0.5, 1.6, 7));
                case "3B" -> move(4.5, v(4.6, 1.7, 2.6), v(3.4, 2.4, -3.4), v(0, 1.1, 0), v(-0.3, 1.5, 6));
                case "3C" -> move(6, v(-5.5, 2, -6.5), v(-4, 2.4, -4.5), v(0, 2.9, 0), v(0, 1.5, 5));
                default -> null;
            }, PortalSpots.MEADOW, PortalSpots.MEADOW_YAW);
            mc.player.setYRot(PortalSpots.MEADOW_YAW);
            mc.player.setXRot(4);
        }
        boolean flying = !mc.player.onGround();
        key(mc.options.keyUp, there > 34 && !flying);
        double sway = "2C".equals(clip) ? 14 * Math.sin((there - 10) / 28.0) * Mth.clamp((there - 10) / 15.0, 0, 1) : 0;
        face(mc, PortalSpots.MEADOW_YAW + sway, 4, 0.25);
        return there > ("3C".equals(clip) ? 104 : 78);
    }

    private static Play home(QaContext q, Vec3 centre) {
        Minecraft mc = q.mc;
        q.cmd(String.format(Locale.ROOT, "tp @s %.2f %.2f %.2f 180 10", centre.x, centre.y, centre.z), "item replace entity @s weapon.mainhand with wildycraft:runic_chalk");
        q.view(CameraType.THIRD_PERSON_BACK, true);
        double[][] keys = {
                {0, -2.4, 2.1, 3.5, 0, 0.85, 0}, {30, -2.3, 2.2, 3.4, 0, 0.5, 0}, {84, -2.0, 2.3, 3.4, 0, 0.55, 0}, {118, -1.9, 2.1, 3.1, 0, 0.6, 0.1},
                {150, -1.3, 1.8, 2.35, 0, 0.55, 0.25}, {188, -0.95, 1.85, 2.3, 0, 0.55, 0.25}, {222, -2.5, 1.9, 4.2, 0, 0.95, 0}, {250, -3.0, 1.6, 5.2, 0, 1.35, 0}};
        int[] waits = ProtoClient.homeWaits();
        for (double[] key : keys) {
            key[0] += key[0] > waits[0] ? waits[1] : 0;
        }
        q.client(() -> fly(centre, 180, keys));
        return (t, there) -> {
            if (there == 1) {
                Recorder.mark("arrive");
                fly(PortalSpots.MEADOW, PortalSpots.MEADOW_YAW, new double[][]{
// From the same side as before, so that the open book shows and then shuts, then around behind them.
                        {0, -3.1, 1.6, 2.5, 0, 0.65, 0.1}, {46, -3.1, 1.6, 2.2, 0, 0.65, 0.1}, {76, -3.9, 1.9, -0.8, 0, 0.95, 0.4}, {102, -3.2, 2.3, -4.2, -0.1, 1.2, 2}, {134, -3.0, 2.7, -5.8, -0.3, 1.5, 5}});
            }
            if (there == 0) {
                key(mc.options.keyUse, t >= 2 && t < 8);
                if (t < 8) {
                    pathTick = tick;
                }
            }
            return there > 128;
        };
    }

    private static Play chalk(QaContext q, String clip, Vec3 centre) {
        Minecraft mc = q.mc;
        Vec3 start = "3B".equals(clip) ? centre.add(0, 0, 2.4) : centre;
        q.cmd(String.format(Locale.ROOT, "tp @s %.2f %.2f %.2f 180 10", start.x, start.y, start.z), "item replace entity @s weapon.mainhand with wildycraft:runic_chalk");
        if ("3C".equals(clip)) {
            q.cmd(String.format(Locale.ROOT, "summon sheep %.2f %.2f %.2f {NoAI:1b,Rotation:[215f,0f],Silent:1b}", centre.x - 1.35, centre.y, centre.z + 0.5));
        }
        q.view(CameraType.THIRD_PERSON_BACK, true);
        q.client(() -> look(switch (clip) {
            case "3A" -> move(6, v(-4, 2.8, -4.2), v(-3.2, 1.5, -5.2), v(0, 0.6, 0), v(0, 1.7, 0));
            case "3B" -> move(6.5, v(5.6, 2.7, 0.6), v(4.4, 2.3, -4.1), v(0, 0.5, 0.6), v(0, 1.2, 0));
            default -> move(7.5, v(-4.4, 3.6, -5), v(-5.8, 4, -6.8), v(0, 0.3, 0), v(0, 2.9, 0));
        }, centre, 0));
        int hold = "3A".equals(clip) ? 68 : "3B".equals(clip) ? 47 : 72;
        return (t, there) -> {
            if (there > 0) {
                return walkOn(mc, clip, there);
            }
            key(mc.options.keyUse, t >= 8 && t < 8 + hold);
            if (t < 8 + hold) {
                double sway = 14 * Math.sin(t * 0.35);
                if ("3B".equals(clip)) {
                    // Only until the chalk touches the ground; the circle lies where it did.
                    face(mc, 180 + (t > 10 ? sway : 0), t > 10 ? 34 : pitchTo(mc, centre), t > 10 ? 0.2 : 0.7);
                } else {
                    face(mc, 180 + sway, 62, 0.3);
                }
            } else if ("3B".equals(clip) && mc.player.getZ() > centre.z + 0.3) {
                face(mc, yawTo(mc, centre), 20, 0.5);
                key(mc.options.keyUp, true);
            } else {
                key(mc.options.keyUp, false);
                face(mc, "3B".equals(clip) ? 180 : 180, "3C".equals(clip) ? -28 : -8, 0.1);
            }
            return false;
        };
    }

    static boolean inGielinor(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == GielinorWorld.GIELINOR;
    }

    static boolean inOverworld(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.OVERWORLD;
    }
}
