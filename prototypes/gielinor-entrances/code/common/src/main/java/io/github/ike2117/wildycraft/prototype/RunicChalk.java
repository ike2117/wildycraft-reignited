package io.github.ike2117.wildycraft.prototype;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * THROWAWAY PROTOTYPE. A circle drawn with chalk held to the ground. A: one white circle around the player, stars and a column of light.
 * B: three coloured rings drawn ahead, which lift off as a clockwork once the player steps in. C: at night, a map of stars whose ground
 * opens into the sky and lifts everyone inside.
 */
final class RunicChalk extends Scene {
    private static final int[] RING_COLORS = {0x5FE0FF, 0xB08CFF, 0xFFC45E};
    private final Vec3 centre;
    private final int drawTicks;
    private int drawn;
    private int erased = -1;
    /** Since the drawing was done, and, for B, someone stepped in. */
    private int charged = -1;
    private double floor;

    RunicChalk(char look, Vec3 at) {
        super(look);
        centre = at.add(0, 0.02, 0);
        floor = at.y;
        drawTicks = look == 'A' ? 62 : look == 'B' ? 42 : 66;
    }

    @Override
    void tick(Minecraft mc) {
        if (since >= 0) {
            settle(mc);
            return;
        }
        if (erased >= 0) {
            over = ++erased > 15;
            return;
        }
        if (drawn < drawTicks) {
            if (!mc.player.isUsingItem()) {
                erased = 0;
                sound(SoundEvents.BRUSH_SAND_COMPLETED, 0.7, 0.8);
                return;
            }
            drawn++;
            scratch();
            return;
        }
        boolean inside = Math.hypot(mc.player.getX() - centre.x, mc.player.getZ() - centre.z) < (look == 'B' ? 0.55 : 2);
        if (charged >= 0 || inside) {
            charged++;
            charge(mc);
        }
    }

    private void scratch() {
        if (drawn % 7 == 1) {
            sound(SoundEvents.BRUSH_GENERIC, 0.7, look == 'B' ? 1.5 : 1.15);
        }
        switch (look) {
            case 'A' -> {
                if (drawn >= 36 && drawn < 60 && drawn % 3 == 0) {
                    sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8, tone((drawn - 36) / 3 * 2 - 7));
                }
                if (drawn == 30) {
                    sound(SoundEvents.BEACON_AMBIENT, 1, 1.4);
                }
            }
            case 'B' -> {
                if (drawn % 14 == 0) {
                    sound(SoundEvents.LODESTONE_COMPASS_LOCK, 1, tone(drawn / 14 * 4 - 6));
                }
            }
            default -> {
                if (drawn % 6 == 0) {
                    sound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.5, tone(new int[]{0, 7, 3, 10, 5, 12, 7, 15, 10, 17, 12}[drawn / 6 - 1] - 10));
                }
            }
        }
    }

    private void charge(Minecraft mc) {
        switch (look) {
            case 'A' -> {
                if (charged == 0) {
                    sound(SoundEvents.BEACON_POWER_SELECT, 0.8, 1.2);
                }
                lift(mc, charged < 6 ? 0.06 : 0.032);
                if (charged == 30) {
                    sound(SoundEvents.BELL_BLOCK, 1.5, tone(7));
                    sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.25, 2);
                    ProtoClient.travel(0xFFFBEE, 3, 14, false, centre);
                }
            }
            case 'B' -> {
                if (charged < 46 && charged % Math.max(2, 8 - charged / 7) == 0) {
                    sound(SoundEvents.LEVER_CLICK, 0.6, 0.9 + charged * 0.015);
                }
                for (int k = 0; k < 3; k++) {
                    if (charged == lock(k)) {
                        sound(SoundEvents.VAULT_INSERT_ITEM, 1, tone(4 * k - 4));
                        sound(SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), 1, tone(5 * k - 7));
                    }
                }
                if (charged == 56) {
                    sound(SoundEvents.BELL_BLOCK, 1.5, tone(12));
                    sound(SoundEvents.ENDERMAN_TELEPORT, 0.35, 1.7);
                    ProtoClient.travel(0xDDF8FF, 4, 8, false, centre);
                }
            }
            default -> {
                if (charged == 0) {
                    sound(SoundEvents.CONDUIT_ACTIVATE, 1, 0.8);
                    sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.6);
                }
                lift(mc, 0.03 + 0.06 * Fx.ramp(charged, 5, 40));
                if (charged == 62) {
                    sound(SoundEvents.BELL_BLOCK, 1.5, tone(-1));
                    sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.7);
                    ProtoClient.travel(0xE8EEFF, 6, 18, false, centre);
                }
            }
        }
    }

    private static int lock(int ring) {
        return 16 + 13 * ring;
    }

    /** Whoever stands inside floats. */
    private void lift(Minecraft mc, double speed) {
        mc.player.setDeltaMovement(mc.player.getDeltaMovement().multiply(0.5, 0, 0.5).add(0, speed, 0));
        mc.player.resetFallDistance();
        mc.getSingleplayerServer().execute(() -> {
            for (var sheep : mc.getSingleplayerServer().overworld().getEntitiesOfClass(net.minecraft.world.entity.animal.sheep.Sheep.class,
                    new net.minecraft.world.phys.AABB(centre, centre).inflate(2.4, 9, 2.4))) {
                sheep.setNoGravity(true);
                sheep.setNoAi(false);
                sheep.setDeltaMovement(0, speed * 1.02, 0);
                sheep.fallDistance = 0;
            }
        });
    }

    private void settle(Minecraft mc) {
        over = since > 110;
        if (look == 'C' && !mc.player.onGround()) {
            mc.player.setDeltaMovement(0, Math.max(-0.12, mc.player.getDeltaMovement().y), 0);
            mc.player.resetFallDistance();
        }
        if (look == 'C') {
            var server = mc.getSingleplayerServer();
            Vec3 at = there;
            server.execute(() -> {
                for (var sheep : server.getPlayerList().getPlayers().get(0).level().getEntitiesOfClass(
                        net.minecraft.world.entity.animal.sheep.Sheep.class, new net.minecraft.world.phys.AABB(at, at).inflate(5, 12, 5))) {
                    sheep.setDeltaMovement(0, sheep.onGround() ? 0 : -0.1, 0);
                    sheep.setNoGravity(!sheep.onGround());
                    sheep.fallDistance = 0;
                }
            });
        }
    }

    @Override
    void arrived(Minecraft mc) {
        floor = look == 'C' ? PortalPrototypes.meadow.y : there.y;
        switch (look) {
            case 'A' -> sound(SoundEvents.BEACON_DEACTIVATE, 0.5, 1.5);
            case 'B' -> sound(SoundEvents.LODESTONE_COMPASS_LOCK, 1, 1.2);
            default -> sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.9);
        }
    }

    // ---- Drawing ----

    @Override
    void draw(Fx fx, float t, float partial) {
        double pen = (drawn + (drawn < drawTicks && erased < 0 ? partial : 0)) / drawTicks;
        double power = charged < 0 ? -1 : charged + partial;
        double s = since < 0 ? -1 : since + partial;
        double left = erased < 0 ? 1 : 1 - (erased + partial) / 15;
        switch (look) {
            case 'A' -> drawColumn(fx, t, pen, power, s, left);
            case 'B' -> drawClockwork(fx, t, pen, power, s, left);
            default -> drawStars(fx, t, pen, power, s, left);
        }
    }

    /** A line of chalk along points, as far as it is drawn, with a light at its end. */
    private static void stroke(Fx fx, List<Vec3> points, double part, double width, int rgb, double alpha, double glow) {
        if (part <= 0 || alpha <= 0) {
            return;
        }
        double to = Math.min(1, part) * (points.size() - 1);
        List<Vec3> now = new ArrayList<>(points.subList(0, (int) to + 1));
        if (to % 1 > 0.001) {
            now.add(points.get((int) to).lerp(points.get((int) to + 1), to % 1));
        }
        if (now.size() < 2) {
            return;
        }
        fx.ribbon(Fx.Layer.PAINT, Fx.CHALK, now, Fx.Y, width, i -> Fx.c(rgb, alpha));
        if (glow > 0) {
            fx.ribbon(Fx.Layer.GLOW, Fx.LINE, now, Fx.Y, width * 3.5, i -> Fx.c(rgb, alpha * glow));
        }
        if (part < 1) {
            Vec3 tip = now.get(now.size() - 1);
            fx.bill(Fx.Layer.GLOW, Fx.DOT, tip.add(0, 0.08, 0), 0.4, 0, Fx.c(0xFFFFFF, 0.9));
            for (int i = 0; i < 5; i++) {
                fx.bill(Fx.Layer.PAINT, Fx.BLOCK, tip.add((Math.random() - 0.5) * 0.35, Math.random() * 0.25, (Math.random() - 0.5) * 0.35), 0.016, 0, Fx.c(0xFFFFFF, 0.8));
            }
        }
    }

    private static List<Vec3> straight(Vec3 a, Vec3 b) {
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= 6; i++) {
            points.add(a.lerp(b, i / 6.0));
        }
        return points;
    }

    private static double part(double pen, double from, double to) {
        return (pen - from) / (to - from);
    }

    private void drawColumn(Fx fx, float t, double pen, double power, double s, double left) {
        Vec3 at = s < 0 ? centre : new Vec3(there.x, floor + 0.02, there.z);
        double hot = s >= 0 ? 1 - Fx.ramp(s, 10, 50) : Fx.ramp(pen, 0.55, 1);
        double alpha = s >= 0 ? 1 - Fx.ramp(s, 30, 95) : left;
        int rgb = Fx.mix(0xFFFFFF, 0xFFF3C0, hot);
        stroke(fx, Fx.arc(at, Fx.X, Fx.Z, 2.05, 0, 2 * Math.PI), part(pen, 0, 0.26), 0.16, rgb, alpha, hot * 0.9);
        stroke(fx, Fx.arc(at.add(0, 0.002, 0), Fx.X, Fx.Z, 1.45, Math.PI, 3 * Math.PI), part(pen, 0.2, 0.42), 0.11, rgb, alpha, hot * 0.9);
        for (int k = 0; k < 8; k++) {
            double a = k * 3 * Math.PI / 4;
            double b = (k + 1) * 3 * Math.PI / 4;
            stroke(fx, straight(Fx.polar(at, 1.42, a, 0.004), Fx.polar(at, 1.42, b, 0.004)), part(pen, 0.38 + k * 0.035, 0.43 + k * 0.035), 0.08, rgb, alpha, hot * 0.7);
            double on = Fx.pop(part(pen, 0.58 + k * 0.045, 0.66 + k * 0.045));
            if (on > 0) {
                double angle = k * Math.PI / 4 + Math.PI / 8;
                Vec3 v = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(0.27 * on);
                fx.glyph(k, Fx.polar(at, 1.75, angle, 0.006), new Vec3(-v.z, 0, v.x), v, 0xFFE08A, alpha);
            }
        }
        double stars = s >= 0 ? 1 - Fx.ramp(s, 0, 25) : Fx.ramp(pen, 0.5, 0.9) * left;
        for (int i = 0; i < 44; i++) {
            double life = (t * (0.016 + 0.016 * rnd(i, 1)) + rnd(i, 2)) % 1;
            Vec3 star = Fx.polar(at, 1.95 * Math.sqrt(rnd(i, 3)), rnd(i, 4) * 6.3 + t * 0.02, life * 3.4);
            fx.bill(Fx.Layer.RUNE, Fx.STAR, star, 0.05 + 0.07 * rnd(i, 5), 0, Fx.c(0xFFF0B0, stars * Math.sin(life * Math.PI)));
            fx.bill(Fx.Layer.GLOW, Fx.DOT, star, 0.2, 0, Fx.c(0xFFD870, 0.6 * stars * Math.sin(life * Math.PI)));
        }
        double light = s >= 0 ? 1 - Fx.ramp(s, 0, 22) : power < 0 ? 0 : Fx.ramp(power, 0, 12);
        if (light > 0) {
            double high = s >= 0 ? 7 : 7 * Fx.ramp(power, 0, 16);
            double wide = s >= 0 ? 1 : 1 - 0.1 * Math.sin(t * 0.5);
            int beam = Fx.c(0xFFEFB8, 0.7 * light);
            fx.curtain(Fx.Layer.GLOW, Fx.CURTAIN, at, 2.05 * wide, high, beam, Fx.c(0xFFEFB8, 0.1 * light), t * 0.03);
            fx.curtain(Fx.Layer.GLOW, Fx.CURTAIN, at, 1.45 * wide, high * 0.8, Fx.c(0xFFFFFF, 0.35 * light), Fx.c(0xFFFFFF, 0), -t * 0.04);
            fx.stand(Fx.Layer.INK, Fx.COLUMN, at, 2.6, high, Fx.c(0xFFF7DC, 0.5 * light), Fx.c(0xFFF7DC, 0.5 * light));
            fx.flat(Fx.Layer.GLOW, Fx.DOT, at.add(0, 0.01, 0), 3.4, 0, Fx.c(0xFFE9A8, 0.8 * light));
        }
    }

    private void drawClockwork(Fx fx, float t, double pen, double power, double s, double left) {
        Vec3 at = s < 0 ? centre : new Vec3(there.x, floor + 0.02, there.z);
        double[] radii = {2.0, 1.5, 1.0};
        double lift = s >= 0 ? 1 - Fx.ramp(s, 6, 26) : power < 0 ? 0 : Fx.ramp(power, 0, 12);
        double shut = s >= 0 ? 0 : power < 0 ? 0 : Fx.ramp(power, 48, 57);
        double alpha = s >= 0 ? 1 - Fx.ramp(s, 28, 60) : left;
        for (int k = 0; k < 3; k++) {
            double locked = s >= 0 ? 1 : power < 0 ? 0 : Fx.ramp(power, lock(k) - 3, lock(k));
            int way = k % 2 == 0 ? 1 : -1;
            // It spins ever faster until it locks.
            double run = s >= 0 ? way * 0.02 * (26 - Math.min(26, s)) * (26 - Math.min(26, s)) / 4
                    : power < 0 ? 0 : -way * 0.006 * Math.pow(Math.max(0, lock(k) - power), 2);
            double tilt = lift * (1 - locked) * way * (0.55 + 0.25 * k) + (s >= 0 ? lift * 0.4 * way : 0);
            double height = lift * (0.45 + 0.75 * k) * (1 - shut) + shut * 1.1;
            double r = (s >= 0 ? radii[k] * (0.15 + 0.85 * Fx.ramp(s, 0, 12)) : radii[k]) * (1 - 0.97 * shut);
            double axis = t * 0.05 * way + k * 2.1;
            Vec3 u0 = new Vec3(Math.cos(axis), 0, Math.sin(axis));
            Vec3 w0 = new Vec3(-Math.sin(axis), 0, Math.cos(axis));
            Vec3 v0 = w0.scale(Math.cos(tilt)).add(0, Math.sin(tilt), 0);
            Vec3 normal = u0.cross(v0).normalize();
            Vec3 u = u0.scale(Math.cos(run - axis)).add(v0.scale(Math.sin(run - axis)));
            Vec3 v = u0.scale(-Math.sin(run - axis)).add(v0.scale(Math.cos(run - axis)));
            Vec3 mid = at.add(0, height, 0);
            ring(fx, mid, u, v, normal, r, pen * 1.04 - k * 0.02, RING_COLORS[k], alpha, Math.max(lift, s >= 0 ? 1 - Fx.ramp(s, 0, 40) : 0.25), k,
                    power >= 0 ? 1 - Fx.ramp(Math.abs(power - lock(k)), 0, 6) : 0);
        }
        if (power > 44 && s < 0 || s >= 0 && s < 14) {
            double bright = s >= 0 ? 1 - s / 14 : Fx.ramp(power, 46, 56);
            fx.beam(at, at.add(0, 9, 0), 0.25 + 0.5 * bright, 0xBFF4FF, bright);
            fx.bill(Fx.Layer.GLOW, Fx.DOT, at.add(0, 1.1, 0), 3 * bright, 0, Fx.c(0xD8F8FF, bright));
        }
        if (power < 0 && pen >= 1 && s < 0) {
            // Step in here.
            double pulse = 0.5 + 0.5 * Math.sin(t * 0.35);
            fx.flat(Fx.Layer.GLOW, Fx.RING, at.add(0, 0.01, 0), 0.45 + 0.1 * pulse, 0, Fx.c(0xFFFFFF, 0.5 + 0.4 * pulse));
        }
    }

    private static void ring(Fx fx, Vec3 mid, Vec3 u, Vec3 v, Vec3 normal, double r, double pen, int rgb, double alpha, double glow, int k, double flash) {
        double to = 2 * Math.PI * Math.min(1, Math.max(0, pen));
        if (to < 0.01 || alpha <= 0) {
            return;
        }
        int pale = Fx.mix(rgb, 0xFFFFFF, 0.35 + 0.65 * flash);
        List<Vec3> line = Fx.arc(mid, u, v, r, 0, to);
        List<Vec3> inner = Fx.arc(mid, u, v, r * 0.8, 0, to);
        fx.ribbon(Fx.Layer.PAINT, Fx.CHALK, line, normal, 0.11 + 0.05 * flash, i -> Fx.c(pale, alpha));
        fx.ribbon(Fx.Layer.PAINT, Fx.CHALK, inner, normal, 0.06, i -> Fx.c(pale, alpha));
        fx.ribbon(Fx.Layer.GLOW, Fx.LINE, line, normal, 0.45 + 0.3 * flash, i -> Fx.c(rgb, alpha * (0.3 + 0.7 * glow)));
        int teeth = 24 - 6 * k;
        for (int i = 0; i < teeth; i++) {
            double a = i * 2 * Math.PI / teeth;
            if (a > to) {
                break;
            }
            Vec3 out = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            Vec3 along = out.cross(normal).normalize();
            fx.plane(Fx.Layer.PAINT, Fx.CHALK, mid.add(out.scale(r * 1.06)), along.scale(0.06), out.scale(0.07), Fx.c(pale, alpha));
            if (i % 4 == 0) {
                double half = 0.085 * r + 0.06;
                fx.glyph(i / 4 + 4 * k, mid.add(out.scale(r * 0.9)), along.scale(-half), out.scale(half), rgb, alpha);
            }
        }
        if (pen < 1) {
            fx.bill(Fx.Layer.GLOW, Fx.DOT, line.get(line.size() - 1).add(0, 0.06, 0), 0.4, 0, Fx.c(0xFFFFFF, 0.9));
        }
    }

    /** Points of the star map: angle in turns and distance. */
    private static final double[][] MAP = {{0.02, 1.7}, {0.1, 1.2}, {0.17, 1.85}, {0.25, 1.35}, {0.33, 1.8}, {0.41, 1.0}, {0.48, 1.75}, {0.57, 1.3},
            {0.65, 1.9}, {0.72, 1.15}, {0.8, 1.8}, {0.9, 1.4}};
    private static final int[][] LINKS = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 7}, {7, 8}, {8, 9}, {9, 10}, {10, 11}, {11, 0}, {1, 5}, {5, 9}, {9, 1}};

    private void drawStars(Fx fx, float t, double pen, double power, double s, double left) {
        int blue = 0x8FB4FF;
        if (s >= 0) {
            Vec3 at = new Vec3(there.x, floor + 0.02, there.z);
            double fade = 1 - Fx.ramp(s, 45, 100);
            window(fx, at, 2.6 * (1 - Fx.ramp(s, 30, 60)), 0.9, t);
            map(fx, at, 1, 0xDCE6FF, fade, 0.8, t);
            rain(fx, at, t, 1 - Fx.ramp(s, 20, 60), -1);
            return;
        }
        double open = power < 0 ? 0 : Fx.ramp(power, 0, 22);
        window(fx, centre, 2.75 * open, 0.95, t);
        map(fx, centre, pen, Fx.mix(0xFFFFFF, 0xCFDCFF, open), left, 0.35 + 0.65 * open, t);
        stroke(fx, Fx.arc(centre, Fx.X, Fx.Z, 2.75, 0, 2 * Math.PI), part(pen, 0.7, 1), 0.13, 0xE6EDFF, left, 0.6);
        if (open > 0) {
            rain(fx, centre, t, open, 1);
            for (int i = 0; i < MAP.length; i++) {
                Vec3 foot = Fx.polar(centre, MAP[i][1] * 1.3, MAP[i][0] * 2 * Math.PI, 0);
                double high = 26 * Fx.ramp(power, 4 + i * 2, 24 + i * 2);
                fx.beam(foot, foot.add(0, high + 0.01, 0), 0.05, blue, 0.65);
            }
            double fall = Fx.ramp(power, 30, 58);
            fx.stand(Fx.Layer.GLOW, Fx.FULL, centre.add(0, 24 - 24 * fall, 0), 0.3 + 1.6 * fall, 24 * fall + 0.01, Fx.c(0xBFD0FF, 0.25 * fall), Fx.c(0xEEF3FF, 0.6 * fall));
            fx.curtain(Fx.Layer.GLOW, Fx.CURTAIN, centre, 2.75, 5 * open, Fx.c(blue, 0.5 * open), Fx.c(blue, 0), t * 0.01);
        }
    }

    private static void window(Fx fx, Vec3 at, double r, double alpha, double t) {
        if (r < 0.05) {
            return;
        }
        fx.disc(at.add(0, 0.004, 0), r, Fx.c(0x070B2C, alpha), Fx.c(0x2A2C74, alpha));
        for (int i = 0; i < 170; i++) {
            Vec3 star = Fx.polar(at, 9 * Math.sqrt(rnd(i, 31)), rnd(i, 32) * 6.3 + t * 0.003, -1.5 - 8 * rnd(i, 33));
            fx.deepStar(at.add(0, 0.01, 0), r, star, 0.05 + 0.12 * rnd(i, 34) * rnd(i, 34), Fx.c(i % 4 == 0 ? 0xFFE6B8 : 0xD5E0FF, 0.7 + 0.3 * Math.sin(t * 0.2 + i)));
        }
    }

    private static void map(Fx fx, Vec3 at, double pen, int rgb, double alpha, double glow, double t) {
        for (int i = 0; i < LINKS.length; i++) {
            double[] a = MAP[LINKS[i][0]];
            double[] b = MAP[LINKS[i][1]];
            double from = 0.04 + 0.05 * i;
            stroke(fx, straight(Fx.polar(at, a[1] * 1.3, a[0] * 2 * Math.PI, 0.02), Fx.polar(at, b[1] * 1.3, b[0] * 2 * Math.PI, 0.02)), part(pen, from, from + 0.055), 0.07,
                    rgb, alpha, glow);
        }
        for (int i = 0; i < MAP.length; i++) {
            double on = Fx.pop(part(pen, 0.02 + 0.05 * i, 0.08 + 0.05 * i));
            if (on > 0) {
                Vec3 star = Fx.polar(at, MAP[i][1] * 1.3, MAP[i][0] * 2 * Math.PI, 0.03);
                double half = (i % 3 == 0 ? 0.3 : 0.2) * on;
                if (i % 3 == 0) {
                    fx.glyphFlat(i / 3 + 7, star, half, MAP[i][0] * 2 * Math.PI, 0xFFE3A0, alpha);
                } else {
                    fx.flat(Fx.Layer.PAINT, Fx.STAR, star, half, 0.4, Fx.c(0xFFFFFF, alpha));
                }
                fx.flat(Fx.Layer.GLOW, Fx.DOT, star, half * 2.2, 0, Fx.c(0xB9CCFF, alpha * (0.6 + 0.3 * Math.sin(t * 0.25 + i))));
            }
        }
    }

    /** Stars that rise with those who float, or come down with them. */
    private static void rain(Fx fx, Vec3 at, double t, double alpha, int way) {
        for (int i = 0; i < 60; i++) {
            double life = (t * (0.008 + 0.01 * rnd(i, 41)) + rnd(i, 42)) % 1;
            Vec3 star = Fx.polar(at, 2.6 * Math.sqrt(rnd(i, 43)), rnd(i, 44) * 6.3, 10 * (way > 0 ? life : 1 - life));
            fx.bill(Fx.Layer.RUNE, Fx.STAR, star, 0.05 + 0.08 * rnd(i, 45), 0, Fx.c(i % 4 == 0 ? 0xFFE6B8 : 0xCFDCFF, alpha * Math.sin(life * Math.PI)));
        }
    }
}
