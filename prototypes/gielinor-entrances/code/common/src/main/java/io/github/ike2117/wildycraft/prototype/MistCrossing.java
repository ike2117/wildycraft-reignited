package io.github.ike2117.wildycraft.prototype;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * THROWAWAY PROTOTYPE. Three circles rowed in any boat. A: a bright ring of water runes and rising mist. B: the wake winds inward and the
 * water becomes a window into a night sky that rises over the boat. C: lanterns in thick fog, with a lane of lights to row out along.
 */
final class MistCrossing extends Scene {
    private static final int RUNES = 8;
    private final List<Vec3> trail = new ArrayList<>();
    private Vec3 centre = Vec3.ZERO;
    private double radius;
    private double water;
    private double heading = Double.NaN;
    private double turned;
    private int straight;
    private int loopStart;
    private double startAngle;
    double exit;
    private int lit;
    int closed = -1;
    private Vec3 closedAt = Vec3.ZERO;

    MistCrossing(char look) {
        super(look);
    }

    private double loops() {
        return Math.abs(turned) / (2 * Math.PI);
    }

    private double way() {
        return Math.signum(turned);
    }

    @Override
    void tick(Minecraft mc) {
        Entity boat = mc.player.getVehicle();
        if (since >= 0) {
            trail.add(new Vec3(boat == null ? there.x : boat.getX(), water, boat == null ? there.z : boat.getZ()));
            over = since > 130;
            return;
        }
        if (boat == null || mc.level.dimension() != Level.OVERWORLD) {
            over = true;
            return;
        }
        follow(new Vec3(boat.getX(), Math.floor(boat.getY() + 0.3) + 0.92, boat.getZ()));
        if (closed < 0) {
            progress(boat);
        } else {
            closed++;
            finish();
        }
    }

    private void follow(Vec3 at) {
        water = at.y;
        Vec3 last = trail.isEmpty() ? at : trail.get(trail.size() - 1);
        double dx = at.x - last.x;
        double dz = at.z - last.z;
        trail.add(at);
        if (Math.hypot(dx, dz) < 0.05) {
            return;
        }
        double now = Math.atan2(dz, dx);
        if (!Double.isNaN(heading) && closed < 0) {
            double by = Math.IEEEremainder(now - heading, 2 * Math.PI);
            straight = Math.abs(by) < 0.02 ? straight + 1 : 0;
            turned += by;
            if (straight > 12 && loops() < 3) {
                turned = 0;
                lit = 0;
                radius = 0;
                loopStart = trail.size() - 1;
            }
        }
        heading = now;
    }

    private void progress(Entity boat) {
        if (loops() >= 1 && radius == 0) {
            // The last part of the first circle is steady: its speed and its turning give the middle.
            int n = trail.size();
            int from = Math.max(loopStart + 2, n - 22);
            double way = 0;
            double angle = 0;
            for (int i = from; i < n; i++) {
                Vec3 step = trail.get(i).subtract(trail.get(i - 1));
                Vec3 before = trail.get(i - 1).subtract(trail.get(i - 2));
                way += step.horizontalDistance();
                angle += Math.IEEEremainder(Math.atan2(step.z, step.x) - Math.atan2(before.z, before.x), 2 * Math.PI);
            }
            radius = way / Math.abs(angle);
            Vec3 sum = Vec3.ZERO;
            for (int i = from; i < n; i++) {
                Vec3 step = trail.get(i).subtract(trail.get(i - 1)).normalize().scale(radius * Math.signum(angle));
                sum = sum.add(trail.get(i).add(trail.get(i - 1)).scale(0.5).add(-step.z, 0, step.x));
            }
            centre = sum.scale(1.0 / (n - from));
            Vec3 at = trail.get(trail.size() - 1).subtract(centre);
            startAngle = Math.atan2(at.z, at.x);
        }
        int due = radius == 0 ? 0 : Math.min(RUNES, (int) ((loops() - 1) * RUNES + 0.35));
        while (lit < due) {
            int[] scale = {0, 3, 5, 7, 10, 12, 15, 17};
            switch (look) {
                case 'A' -> {
                    sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, tone(scale[lit] - 5));
                    sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5, tone(scale[lit] - 10));
                }
                case 'B' -> sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1, tone(lit / 2 - 8));
                default -> sound(SoundEvents.COPPER_BULB_TURN_ON, 0.9, tone(-lit));
            }
            lit++;
        }
        if (loops() >= 3) {
            closed = 0;
            // Where the boat comes to go once it no longer turns: it still drifts sideways for a while.
            exit = Math.toRadians(boat.getYRot() + 90);
            Vec3 last = trail.get(trail.size() - 1);
            closedAt = last.add(last.subtract(trail.get(trail.size() - 2)).scale(9));
            switch (look) {
                case 'A' -> {
                    sound(SoundEvents.BELL_BLOCK, 1.4, tone(5));
                    sound(SoundEvents.BELL_RESONATE, 0.8, tone(5));
                }
                case 'B' -> {
                    sound(SoundEvents.BELL_BLOCK, 1.4, tone(-12));
                    sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.5, tone(-12));
                    sound(SoundEvents.CONDUIT_ACTIVATE, 1, tone(-5));
                }
                default -> sound(SoundEvents.BELL_BLOCK, 0.5, tone(-4));
            }
        }
    }

    private void finish() {
        switch (look) {
            case 'A' -> {
                if (closed == 34) {
                    ProtoClient.travel(0xE9F2F4, 16, 30, true, closedAt);
                }
            }
            case 'B' -> {
                if (closed == 30) {
                    ProtoClient.travel(0x0B1136, 10, 14, true, closedAt);
                }
            }
            default -> {
                if (closed == 42) {
                    ProtoClient.travel(0xC9D3D8, 18, 34, true, closedAt);
                }
            }
        }
    }

    @Override
    void arrived(Minecraft mc) {
        trail.clear();
        water = Math.floor(there.y + 0.3) + 0.92;
        switch (look) {
            case 'A' -> sound(SoundEvents.BELL_RESONATE, 0.4, tone(12));
            case 'B' -> sound(SoundEvents.AMBIENT_UNDERWATER_EXIT, 0.8, 0.9);
            default -> sound(SoundEvents.BELL_BLOCK, 0.25, tone(3));
        }
    }

    // ---- Drawing ----

    @Override
    void draw(Fx fx, float t, float partial) {
        switch (look) {
            case 'A' -> drawRing(fx, t, partial);
            case 'B' -> drawMirror(fx, t, partial);
            default -> drawLanterns(fx, t, partial);
        }
    }

    private double at(int k) {
        return startAngle + way() * k * 2 * Math.PI / RUNES;
    }

    private void wake(Fx fx, int rgb, double width, double alpha, double lift) {
        int first = since >= 0 ? 0 : loopStart;
        int n = trail.size();
        List<Vec3> points = new ArrayList<>();
        for (int i = first; i < n; i++) {
            points.add(trail.get(i).add(0, lift + 0.0004 * (i - first), 0));
        }
        if (points.size() < 2 || since < 0 && loops() < 0.06) {
            return;
        }
        int m = points.size();
        // The newest part widens out from the boat; what is under older loops stays dimmer.
        fx.ribbon(Fx.Layer.INK, Fx.LINE, points, Fx.Y, width, i -> Fx.c(Fx.mix(rgb, 0xFFFFFF, 0.6), alpha * fade(m - 1 - i, m)));
        fx.ribbon(Fx.Layer.GLOW, Fx.LINE, points, Fx.Y, width * 2.6, i -> Fx.c(rgb, alpha * 0.8 * fade(m - 1 - i, m)));
    }

    private double fade(int age, int all) {
        double fresh = Math.min(1, age / 4.0);
        if (since >= 0) {
            return fresh * Math.max(0, 1 - age / 45.0) * (1 - since / 130.0);
        }
        return fresh * (age < 60 ? 1 : 0.4) * Math.min(1, (all - age) / 10.0);
    }

    private double after(float partial) {
        return closed < 0 ? -1 : closed + partial;
    }

    /** Mist around a place: it rises from a ring, or lies in a bank. */
    private void mist(Fx fx, Vec3 middle, int count, double inner, double outer, double high, double size, int rgb, double strength, double t, double spread) {
        for (int i = 0; i < count; i++) {
            double r = Math.sqrt(rnd(i, 1)) * (outer - inner) + inner;
            double a = rnd(i, 2) * 2 * Math.PI + t * 0.006 * (0.5 + rnd(i, 3));
            double y = high * Math.pow(rnd(i, 4), 1.5) * (0.5 + 0.5 * spread) + 0.3;
            double half = size * (0.7 + 0.7 * rnd(i, 5));
            Vec3 at = Fx.polar(middle, r, a, y);
            double near = Math.min(1, at.distanceTo(fx.cam) / (half * 1.6));
            fx.bill(Fx.Layer.INK, Fx.PUFF + i % 4, at, half, rnd(i, 6) * 6 + t * 0.004 * (rnd(i, 7) - 0.5), Fx.c(rgb, strength * near * (0.6 + 0.4 * rnd(i, 8))));
        }
    }

    private void drawRing(Fx fx, float t, float partial) {
        int teal = 0x4FE3D6;
        wake(fx, teal, 0.55, 0.9, 0);
        if (since >= 0) {
            double s = since + partial;
            mist(fx, there.add(0, 0.6, 0), 90, 0, 13, 4.5, 3, 0xEDF4F5, 0.6 * (1 - Fx.ramp(s, 5, 75)), t, 1);
            return;
        }
        if (radius == 0) {
            return;
        }
        double end = after(partial);
        double loop = loops();
        double flash = end < 0 ? 0 : 1 - Fx.ramp(end, 0, 14);
        for (int k = 0; k < RUNES; k++) {
            double shown = Fx.ramp(loop, 1 + k * 0.012, 1.1 + k * 0.012) * 0.3;
            double on = Fx.pop((loop - 1 - (k - 0.35) / RUNES) * 7);
            Vec3 at = Fx.polar(centre, radius + 1.75, at(k), 0.03 + 0.1 * on + 0.04 * Math.sin(t * 0.12 + k));
            fx.glyphFlat(k, at, 0.62 + 0.18 * on + 0.15 * flash, at(k), Fx.mix(0xBFD8E0, teal, on), shown + 0.7 * on);
            if (on > 0) {
                fx.stand(Fx.Layer.GLOW, Fx.COLUMN, at, 0.55, 1.6 + 1.4 * flash, Fx.c(teal, 0.45 * on), Fx.c(teal, 0.45 * on));
            }
        }
        if (loop > 2) {
            double to = startAngle + turned - way() * 4 * Math.PI;
            double done = end < 0 ? to : startAngle + way() * 2 * Math.PI;
            double from = startAngle;
            fx.glowRibbon(Fx.arc(centre.add(0, 0.02, 0), Fx.X, Fx.Z, radius + 0.95, from, done), Fx.Y, 0.22 + 0.2 * flash, 0x8CFFE9, 0.95);
            fx.glowRibbon(Fx.arc(centre.add(0, 0.02, 0), Fx.X, Fx.Z, radius + 2.6, from, done), Fx.Y, 0.22 + 0.2 * flash, 0x8CFFE9, 0.95);
        }
        if (end >= 0) {
            double wave = Fx.ramp(end, 0, 26);
            fx.glowRibbon(Fx.arc(centre.add(0, 0.05, 0), Fx.X, Fx.Z, radius + 2.6 + 9 * wave, 0, 2 * Math.PI), Fx.Y, 0.5, 0xCFFFF6, 1 - wave);
            fx.curtain(Fx.Layer.GLOW, Fx.CURTAIN, centre, radius + 1.75, 3.2, Fx.c(teal, 0.55 * Fx.ramp(end, 0, 8) * (1 - Fx.ramp(end, 25, 50))), Fx.c(teal, 0), t * 0.01);
        }
        double rise = Fx.ramp(loop, 2.1, 3) * 0.18 + (end < 0 ? 0 : 0.55 * Fx.ramp(end, 2, 32));
        mist(fx, centre, 130, 0, radius + 7, end < 0 ? 0.8 : 0.8 + 4.5 * Fx.ramp(end, 0, 40), 2.4, 0xEDF4F5, rise, t, 1);
    }

    private void window(Fx fx, Vec3 middle, double r, double alpha, double t, int stars) {
        fx.disc(middle, r, Fx.c(0x0A1038, alpha), Fx.c(0x1B2160, alpha * 0.96));
        for (int i = 0; i < stars; i++) {
            double deep = 2 + 9 * rnd(i, 21);
            Vec3 star = Fx.polar(middle, 15 * Math.sqrt(rnd(i, 22)), rnd(i, 23) * 2 * Math.PI + t * 0.004, -deep);
            double twinkle = 0.65 + 0.35 * Math.sin(t * 0.2 + i);
            int rgb = i % 5 == 0 ? 0xFFE2A8 : i % 3 == 0 ? 0xB9A4FF : 0xDDE8FF;
            fx.deepStar(middle, r, star, 0.1 + 0.2 * rnd(i, 24) * rnd(i, 24), Fx.c(rgb, alpha * twinkle));
        }
        fx.glowRibbon(Fx.arc(middle.add(0, 0.02, 0), Fx.X, Fx.Z, r, 0, 2 * Math.PI), Fx.Y, 0.2, 0xA99BFF, alpha);
    }

    private void drawMirror(Fx fx, float t, float partial) {
        int violet = 0x9C8CFF;
        double r = radius + 1.2;
        if (since >= 0) {
            double s = since + partial;
            double sink = Fx.ramp(s, 4, 26);
            Vec3 middle = new Vec3(there.x, water, there.z).add(0, 3.4 * (1 - sink), 0);
            double size = 5.5 + 2 * sink;
            double left = 1 - Fx.ramp(s, 24, 48);
            window(fx, middle, size, 0.92 * left, t, 160);
            fx.curtain(Fx.Layer.INK, Fx.FULL, middle.add(0, -3.4 * (1 - sink), 0), size, 3.4 * (1 - sink), Fx.c(0x141A52, 0.55), Fx.c(0x141A52, 0.55), 0);
            for (int k = 0; k < 3; k++) {
                double wave = Fx.ramp(s, 22 + 7 * k, 60 + 7 * k);
                if (wave > 0) {
                    fx.glowRibbon(Fx.arc(new Vec3(there.x, water + 0.02, there.z), Fx.X, Fx.Z, 5 + 13 * wave, 0, 2 * Math.PI), Fx.Y, 0.35, violet, 0.9 * (1 - wave));
                }
            }
            wake(fx, violet, 0.4, 0.7, 0);
            return;
        }
        wake(fx, 0xCFC8FF, 0.45, 0.95, 0.02);
        if (radius == 0) {
            return;
        }
        double end = after(partial);
        double loop = loops();
        double grow = Fx.ramp(loop, 1, 2.9);
        double lift = end < 0 ? 0 : 3.6 * Fx.ramp(end, 6, 36);
        Vec3 middle = centre.add(0, 0.01 + lift, 0);
        window(fx, middle, 0.4 + (r + 0.4) * grow, 0.25 + 0.67 * grow, t, 200);
        if (lift > 0) {
            fx.curtain(Fx.Layer.INK, Fx.FULL, centre, r + 0.8, lift, Fx.c(0x0B1136, 0.95), Fx.c(0x141A52, 0.88), 0);
            fx.curtain(Fx.Layer.GLOW, Fx.CURTAIN, centre, r + 0.85, lift, Fx.c(violet, 0.5), Fx.c(violet, 0.2), t * 0.02);
        }
        for (int k = 0; k < RUNES; k++) {
            double on = Fx.pop((loop - 1 - (k - 0.35) / RUNES) * 6);
            if (on > 0) {
                Vec3 foot = Fx.polar(centre, r + 1.8, at(k), 0);
                double high = 1.5 * on + 0.12 * Math.sin(t * 0.1 + k * 2) + lift * 0.6;
                Vec3 side = new Vec3(fx.right.x, 0, fx.right.z).normalize().scale(0.62);
                fx.glyph(k + 3, foot.add(0, high, 0), side, new Vec3(0, 0.62, 0), 0xC2B2FF, on);
                fx.stand(Fx.Layer.GLOW, Fx.CURTAIN, foot, 0.12, high, Fx.c(violet, 0.7 * on), Fx.c(violet, 0.7 * on));
                fx.flat(Fx.Layer.GLOW, Fx.RING, foot.add(0, 0.02, 0), 0.7 + 0.1 * Math.sin(t * 0.2 + k), 0, Fx.c(violet, 0.6 * on));
            }
        }
    }

    private void lantern(Fx fx, int glyph, Vec3 foot, double on, double t, int k) {
        double high = 1.55 + 0.08 * Math.sin(t * 0.09 + k);
        Vec3 side = new Vec3(fx.right.x, 0, fx.right.z).normalize().scale(0.4);
        int rgb = Fx.mix(0x8FA3AE, 0xFFB650, on);
        Vec3 at = foot.add(0, high, 0);
        fx.glyph(glyph, at, side, new Vec3(0, 0.4, 0), rgb, 0.35 + 0.65 * on);
        fx.bill(Fx.Layer.INK, Fx.DOT, at, 0.75 * on + 0.01, 0, Fx.c(0xFFD9A0, 0.4 * on));
        fx.bill(Fx.Layer.GLOW, Fx.DOT, at, 1.15 * on + 0.01, 0, Fx.c(0xFFA63C, 0.42 * on));
        fx.stand(Fx.Layer.INK, Fx.FULL, foot, 0.035, high - 0.45, Fx.c(0x3B4046, 0.9), Fx.c(0x3B4046, 0.9));
        // What the water gives back of it.
        fx.flat(Fx.Layer.GLOW, Fx.DOT, foot.add(0, 0.03, 0), 1.3, 0, Fx.c(0xFFA63C, 0.5 * on));
    }

    private void drawLanterns(Fx fx, float t, float partial) {
        int amber = 0xFFC46B;
        wake(fx, amber, 0.4, 0.75, 0);
        int fog = 0xC9D3D8;
        if (since >= 0) {
            double s = since + partial;
            Vec3 ahead = Vec3.directionFromRotation(0, thereYaw);
            lane(fx, new Vec3(there.x, water, there.z).add(ahead.scale(4)), Math.atan2(ahead.z, ahead.x), 1 - Fx.ramp(s, 70, 115), t, 4);
            double thin = 1 - Fx.ramp(s, 10, 95);
            mist(fx, fx.cam.add(0, -1.5, 0), 150, 2, 22, 7, 3.6, fog, 0.6 * thin, t, 1);
            return;
        }
        double loop = loops();
        double end = after(partial);
        double thick = 0.14 * Fx.ramp(loop, 0.1, 1) + 0.17 * Fx.ramp(loop, 1, 2) + 0.17 * Fx.ramp(loop, 2, 3) + (end < 0 ? 0 : 0.35 * Fx.ramp(end, 0, 45));
        Vec3 middle = radius == 0 ? trail.get(trail.size() - 1) : centre;
        mist(fx, middle, 170, 0, 21, 5, 3.4, fog, thick, t, 1);
        if (radius == 0) {
            return;
        }
        for (int k = 0; k < RUNES; k++) {
            double shown = Fx.ramp(loop, 1, 1.1);
            double on = shown * Fx.pop((loop - 1 - (k - 0.35) / RUNES) * 6);
            Vec3 foot = Fx.polar(centre, radius + 2.1, at(k), 0);
            Vec3 off = foot.subtract(closedAt);
            boolean gate = end >= 0 && Math.abs(off.x * -Math.sin(exit) + off.z * Math.cos(exit)) < 2 && off.x * Math.cos(exit) + off.z * Math.sin(exit) > -2;
            if (shown > 0 && !gate) {
                lantern(fx, k, foot, on, t, k);
            }
        }
        if (end >= 0) {
            mist(fx, fx.cam.add(0, -1.5, 0), 90, 3, 22, 6, 3.6, fog, 0.5 * Fx.ramp(end, 6, 45), t, 1);
            lane(fx, closedAt.add(Math.cos(exit) * 2, 0, Math.sin(exit) * 2), exit, Fx.ramp(end, 2, 10), t, Math.min(6, end / 4));
        }
    }

    private void lane(Fx fx, Vec3 from, double direction, double on, double t, double pairs) {
        for (int i = 0; i < 6; i++) {
            double lit = Math.min(on, Fx.ramp(pairs, i, i + 1));
            if (lit > 0) {
                for (int side = -1; side <= 1; side += 2) {
                    lantern(fx, 2 * i + (side + 1) / 2, Fx.polar(Fx.polar(from, 5.0 * i, direction, 0), 2.6 * side, direction + Math.PI / 2, 0), lit, t, i);
                }
            }
        }
    }
}
