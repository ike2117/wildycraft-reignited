package io.github.ike2117.wildycraft.prototype;

import io.github.ike2117.wildycraft.prototype.Figure.Pose;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * THROWAWAY PROTOTYPE. The player draws a circle around themself with Runic Chalk, sits down in it and reads from a book. Each rune they read
 * leaves the page and lights up on the ground; then the circle lifts them away with the book open. They arrive
 * still seated and reading, close the book, put it away and stand up.
 */
final class HomeTeleport extends Scene {
    private static final int RUNES = 8;
    private static final int TEAL = 0x2CBCF2;
    private static final int BRIGHT = 0x6FE6FF;
    private static final int PALE = 0xCDF6FF;
    /** Lies under all light on the ground: on 1A's dark water it shone cyan, on bare grass it would turn green. */
    private static final int DEEP = 0x0A3C78;
    private static final double RING = HomeMotion.REACH * Figure.PIXEL;
    private static final double INNER = 0.84;
    private static final double RUNE_RING = (RING + INNER) / 2;
    private static final int[] SCALE = {0, 3, 5, 7, 10, 12, 15, 17};
    private static final Vector3d[] SUNS = {new Vector3d(0.2, 1, -0.7).normalize(), new Vector3d(-0.2, 1, 0.7).normalize()};
    private final Vec3 centre;
    private final float yaw;
    private final boolean slim;

    HomeTeleport(char look, Vec3 at, float yaw) {
        super(look);
        centre = at;
        this.yaw = yaw;
        slim = Minecraft.getInstance().player.getSkin().model() == PlayerModelType.SLIM;
    }

    private static int lights(int rune) {
        return HomeMotion.RUNES + rune * HomeMotion.PER_RUNE;
    }

    // ---- What happens when ----

    @Override
    void tick(Minecraft mc) {
        if (since >= 0) {
            there(since);
            over = since > 160;
            return;
        }
        reveals(age);
        int t = (int) HomeMotion.script(age, look);
        if (t >= HomeMotion.DRAW && t < HomeMotion.DRAWN - 3 && (t - HomeMotion.DRAW) % 7 == 0) {
            sound(SoundEvents.BRUSH_GENERIC, 1.7, 1.05 + 0.04 * ((t / 7) % 3));
        }
        if (look == '0' && (t == HomeMotion.DRAWN + 2 || t == HomeMotion.DRAWN + 16)) {
            // The rest of the pattern draws itself.
            sound(SoundEvents.BRUSH_SAND, 0.8, 1.5);
        }
        if (look != 'B' && t == HomeMotion.DRAWN + 17) {
            sound(SoundEvents.WOOL_FALL, 0.8, 0.9);
        }
        if (t == HomeMotion.BOOK_OUT) {
            sound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.5, 1.3);
        }
        if (t == HomeMotion.OPENED - 7 || t == 157 || t == 185) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1, t == 157 ? 1.1 : 0.95);
        }
        for (int k = 0; k < RUNES; k++) {
            if (t == lights(k)) {
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, 3.2, tone(SCALE[k] - 5));
            }
        }
        if (t == HomeMotion.RUNES + 6) {
            sound(SoundEvents.BEACON_AMBIENT, 1, 1.4);
        }
        if (t == HomeMotion.CHARGE) {
            sound(SoundEvents.BEACON_POWER_SELECT, 0.8, 1.2);
        }
        if (t == HomeMotion.CHARGE + 8 || t == HomeMotion.CHARGE + 15 || t == HomeMotion.CHARGE + 21 || t == HomeMotion.CHARGE + 26) {
            sound(SoundEvents.BOOK_PAGE_TURN, 0.6, 1.2 + 0.02 * (t - HomeMotion.CHARGE));
        }
        if (t == HomeMotion.GONE) {
            ProtoClient.travel(0xDDFBF7, 5, 14, false, centre);
        }
    }

    /** The sounds of the inner design where something brings it out. */
    private void reveals(int t) {
        if (look == 'A' && t == HomeMotion.SPILL + 1) {
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.45, 0.75);
        }
        if (look == 'B' && t == HomeMotion.HIT) {
            sound(SoundEvents.WOOL_FALL, 1, 0.65);
            sound(SoundEvents.SAND_FALL, 0.5, 0.8);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.35, 0.9);
        }
        for (int i = 0; look == 'C' && i < HomeRose.STROKES.length; i++) {
            if (HomeRose.STROKES[i] == 3 && t == (int) Math.ceil(HomeMotion.DRAWN + HomeRose.REACH + HomeRose.begins(i))) {
                sound(SoundEvents.BRUSH_GENERIC, 1.1, 1.3 + 0.05 * (i % 4));
            }
        }
    }

    private static void there(int s) {
        if (s == 7) {
            sound(SoundEvents.BOOK_PAGE_TURN, 0.4, 0.95);
        }
        if (s == HomeMotion.SHUT - 2) {
            sound(SoundEvents.BOOK_PUT, 1, 0.9);
        }
        if (s == HomeMotion.AWAY + 11) {
            sound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.4, 1.2);
        }
        if (s == HomeMotion.AWAY + 21 || s == HomeMotion.AWAY + 29) {
            sound(SoundEvents.GRASS_STEP, 0.4, 0.9);
        }
    }

    // ---- Drawing ----

    /** The place and directions of the scene in the world. */
    private record Place(Vec3 at, Vec3 left, Vec3 ahead) {
        Vec3 out(double angle, double radius, double height) {
            return at.add(left.scale(Math.sin(angle) * radius)).add(ahead.scale(Math.cos(angle) * radius)).add(0, height, 0);
        }

        Vec3 world(Vector3d p) {
            return at.add(left.scale(p.x * Figure.PIXEL)).add(ahead.scale(p.z * Figure.PIXEL)).add(0, p.y * Figure.PIXEL, 0);
        }

        List<Vec3> arc(double height, double radius, double from, double to) {
            return Fx.arc(at.add(0, height, 0), ahead, left, radius, from, to);
        }
    }

    @Override
    void draw(Fx fx, float real, float partial) {
        double t = since < 0 ? HomeMotion.script(real, look) : real;
        boolean here = since < 0;
        double s = since + partial;
        double turn = Math.toRadians(here ? yaw : thereYaw);
        Place place = new Place(here ? centre : new Vec3(there.x, there.y, there.z), new Vec3(Math.cos(turn), 0, Math.sin(turn)), new Vec3(-Math.sin(turn), 0, Math.cos(turn)));
        Pose pose = here ? HomeMotion.before(real, look) : HomeMotion.after(s);
        double lit = here ? HomeMotion.smooth(t, HomeMotion.RUNES, lights(RUNES)) * 0.55 + 0.45 * HomeMotion.smooth(t, HomeMotion.CHARGE, HomeMotion.CHARGE + 14) : 1 - HomeMotion.smooth(s, 4, 60);
        double flare = here ? HomeMotion.smooth(t, HomeMotion.CLAP, HomeMotion.GONE + 3) : 1 - HomeMotion.smooth(s, 0, 16);
        Figure figure = figure(fx, place, pose, lit, flare);
        figure.pages = here ? HomeMotion.pages(t) : HomeMotion.settling(s);
        figure.draw(pose);
        Vec3 book = place.world(turned(figure.bookAt, pose.v[Pose.TURN]));
        Vec3 body = place.world(turned(figure.chest, pose.v[Pose.TURN]));
        fx.flat(Fx.Layer.INK, Fx.DOT, new Vec3(body.x, place.at.y + 0.012, body.z), 0.75, 0, Fx.c(0, 0.6 - 0.02 * pose.v[Pose.LIFT]));
        if (here) {
            Vec3 tip = place.world(turned(figure.chalkTip, pose.v[Pose.TURN]));
            before(fx, place, t, real, tip, book, lit);
        } else {
            after(fx, place, t, s, body);
        }
    }

    private static Vector3d turned(Vector3d p, double turn) {
        return new Vector3d(p).rotateY(turn);
    }

    /** Draws the player's skin in daylight, with the light of the circle from below and of the book from in front. */
    private Figure figure(Fx fx, Place place, Pose pose, double lit, double flare) {
        double turn = pose.v[Pose.TURN];
        Vector3d lamp = pose.at(Pose.BOOK).add(0, pose.v[Pose.LIFT] + 1, 0);
        double reading = pose.v[Pose.BOOK_OPEN] * pose.v[Pose.BOOK_SIZE] * lit;
        return new Figure((texture, at, uv, n) -> {
            Vector3d m = turned(n, turn);
            Vec3 normal = place.left.scale(m.x).add(place.ahead.scale(m.z)).add(0, m.y, 0);
            Vec3[] w = new Vec3[4];
            for (int i = 0; i < 4; i++) {
                w[i] = place.world(turned(at[i], turn));
            }
            if (w[0].add(w[2]).scale(0.5).subtract(fx.cam).dot(normal) > 0) {
                return;
            }
            double sun = 0;
            for (Vector3d from : SUNS) {
                sun += Math.max(0, from.x * normal.x + from.y * normal.y + from.z * normal.z);
            }
            int shade = Fx.c(Fx.mix(0, 0xFFFFFF, Math.min(1, 0.4 + 0.6 * sun)), 1);
            float[] places = new float[8];
            double size = texture == Figure.SKIN || uv.length == 0 ? 64 : 32;
            for (int i = 0; i < 4; i++) {
                places[2 * i] = (float) (uv[2 * i] / 64);
                places[2 * i + 1] = (float) (uv[2 * i + 1] / size);
            }
            fx.raw(texture == Figure.SKIN ? Fx.Layer.SKIN : Fx.Layer.PROPS, places, w[0], w[1], w[2], w[3], shade, shade, shade, shade);
            int[] glow = new int[4];
            for (int i = 0; i < 4; i++) {
                double low = Math.max(0, 1 - at[i].y / 26) * (0.55 - 0.45 * normal.y);
                Vector3d to = new Vector3d(lamp).sub(at[i]);
                double far = to.length();
                double page = far < 0.1 ? 1 : Math.max(0, to.dot(n) / far) / (1 + far * far / 60);
                double onPages = texture == Figure.PROPS ? 0.35 * reading : 0;
                glow[i] = Fx.c(Fx.mix(BRIGHT, 0xFFFFFF, flare), 0.75 * lit * low + 0.9 * reading * page + onPages + 1.0 * flare);
            }
            fx.raw(texture == Figure.SKIN ? Fx.Layer.SKIN_LIT : Fx.Layer.PROPS_LIT, places, w[0], w[1], w[2], w[3], glow[0], glow[1], glow[2], glow[3]);
            if (flare > 0.02) {
                int pure = Fx.c(PALE, flare * flare);
                fx.quad(Fx.Layer.GLOW, Fx.FULL, w[0], w[1], w[2], w[3], pure, pure);
            }
        }, slim);
    }

    /** A line of chalk that turns to light. */
    private static void chalk(Fx fx, List<Vec3> points, double width, double hot, double alpha) {
        fx.ribbon(Fx.Layer.PAINT, Fx.CHALK, points, Fx.Y, width, i -> Fx.c(Fx.mix(0xFFFFFF, 0xB4F2FF, hot), alpha));
        if (hot > 0) {
            fx.ribbon(Fx.Layer.INK, Fx.LINE, points, Fx.Y, width * 6, i -> Fx.c(DEEP, 0.75 * alpha * hot));
            fx.ribbon(Fx.Layer.GLOW, Fx.LINE, points, Fx.Y, width * 4.5, i -> Fx.c(TEAL, alpha * hot));
        }
    }

    /** The straight lines between the inner points of the circle, as far as they are drawn. */
    private static void star(Fx fx, Place place, double part, double hot, double alpha) {
        for (int k = 0; k < RUNES; k++) {
            double f = Math.min(1, part * RUNES - k);
            if (f > 0.02) {
                Vec3 a = place.out(k * 3 * Math.PI / 4, INNER - 0.02, 0.024);
                Vec3 b = place.out((k + 1) * 3 * Math.PI / 4, INNER - 0.02, 0.024);
                chalk(fx, List.of(a, a.lerp(b, f / 2), a.lerp(b, f)), 0.05, hot * 0.6, alpha);
            }
        }
    }

    private static void rune(Fx fx, Place place, int k, double angle, double radius, double height, double half, double on, double alpha) {
        Vec3 up = place.left.scale(Math.sin(angle)).add(place.ahead.scale(Math.cos(angle))).scale(half);
        fx.flat(Fx.Layer.INK, Fx.DOT, place.out(angle, radius, 0.016), 0.42, 0, Fx.c(DEEP, 0.95 * on * alpha));
        fx.glyph(k, place.out(angle, radius, height), new Vec3(-up.z, 0, up.x), up, Fx.mix(0xDDE8EA, TEAL, on), alpha);
    }

    private static double slot(int k) {
        return (k + 0.5) * 2 * Math.PI / RUNES;
    }

    private void before(Fx fx, Place place, double t, double real, Vec3 tip, Vec3 book, double lit) {
        double fade = 1 - HomeMotion.smooth(t, HomeMotion.GONE, HomeMotion.GONE + 5);
        // The circle begins where the chalk first touches the ground, a little to the player's right.
        double start = Math.atan2(-4.1, 21.1);
        double drawn = HomeMotion.drawn(t);
        if (drawn > 0.01) {
            chalk(fx, place.arc(0.02, RING, start, start + drawn), 0.085, Math.max(lit, heat(real) * shown(real, RING)), 1);
        }
        double rose = look == 'C' ? HomeMotion.rose(real) : -1;
        if (drawn > 0.01 && drawn < 2 * Math.PI - 0.02 || rose >= 0 && rose < HomeRose.DRAWING) {
            for (int i = 0; i < 14; i++) {
                double life = (real * 0.09 + rnd(i, 1)) % 1;
                Vec3 puff = tip.add((rnd(i, 2) - 0.5) * 0.3 * life, 0.02 + 0.22 * life * (1 - life) * 4 * rnd(i, 3), (rnd(i, 4) - 0.5) * 0.3 * life);
                fx.bill(Fx.Layer.PAINT, Fx.BLOCK, puff, 0.013, 0, Fx.c(0xFFFFFF, 0.9 * (1 - life)));
            }
            fx.bill(Fx.Layer.INK, Fx.PUFF, tip.add(0, 0.05, 0), 0.16, t, Fx.c(0xFFFFFF, 0.35));
            fx.bill(Fx.Layer.GLOW, Fx.DOT, tip, 0.14, 0, Fx.c(PALE, 0.7));
        }
        fx.disc(place.at.add(0, 0.014, 0), RING + 0.02, Fx.c(DEEP, 0.4 * lit * fade), Fx.c(DEEP, 0.6 * lit * fade));
        if (look == '0') {
            double inner = HomeMotion.smooth(t, HomeMotion.DRAWN + 2, HomeMotion.DRAWN + 20);
            if (inner > 0.01) {
                chalk(fx, place.arc(0.022, INNER, start + Math.PI, start + Math.PI + 2 * Math.PI * inner), 0.065, lit, 1);
            }
            star(fx, place, HomeMotion.smooth(t, HomeMotion.DRAWN + 14, HomeMotion.DRAWN + 38), lit, 1);
        } else if (look == 'C') {
            rose(fx, place, rose, lit);
        } else {
            brought(fx, place, real, lit);
            if (look == 'A') {
                spill(fx, place, real, book);
            } else {
                dust(fx, place, real);
            }
        }
        runes(fx, place, t, real, book, fade);
        rings(fx, place, t, start);
        stars(fx, place, t, HomeMotion.smooth(t, lights(3), lights(RUNES)) * fade, 1);
        column(fx, place, t, book);
    }

    // ---- The inner design in looks A, B and C ----

    /** How far from the middle the design shows by now. */
    private double front(double real) {
        if (look == 'A') {
            return 1.5 * HomeMotion.smooth(real, HomeMotion.SPILL, HomeMotion.SPILL + 24);
        }
        double f = Math.min(1, Math.max(0, (real - HomeMotion.HIT + 0.5) / 8));
        return look == 'B' ? 1.6 * (1 - (1 - f) * (1 - f)) : 0;
    }

    private double shown(double real, double radius) {
        return HomeMotion.smooth(front(real) - radius, 0, 0.2);
    }

    /** How much the new lines glow. Those from the book keep a little of its light, those from the ground turn to plain chalk. */
    private double heat(double real) {
        return switch (look) {
            case 'A' -> 1 - 0.65 * HomeMotion.smooth(real, HomeMotion.SPILL + 20, HomeMotion.SPILL + 36);
            case 'B' -> 1 - HomeMotion.smooth(real, HomeMotion.HIT + 5, HomeMotion.HIT + 20);
            default -> 0;
        };
    }

    private void brought(Fx fx, Place place, double real, double lit) {
        double front = front(real);
        if (front <= 0) {
            return;
        }
        double heat = heat(real);
        double hot = Math.max(lit, heat);
        double ring = shown(real, INNER);
        if (ring > 0) {
            chalk(fx, place.arc(0.022, INNER, 0, 2 * Math.PI), 0.065, hot, ring);
        }
        for (int k = 0; k < RUNES; k++) {
            List<Vec3> line = chord(place, k * 3, 1);
            double[] alpha = line.stream().mapToDouble(p -> shown(real, p.subtract(place.at).horizontalDistance())).toArray();
            fx.ribbon(Fx.Layer.PAINT, Fx.CHALK, line, Fx.Y, 0.05, i -> Fx.c(Fx.mix(0xFFFFFF, 0xB4F2FF, hot), alpha[i]));
            fx.ribbon(Fx.Layer.INK, Fx.LINE, line, Fx.Y, 0.3, i -> Fx.c(DEEP, 0.45 * alpha[i] * hot));
            fx.ribbon(Fx.Layer.GLOW, Fx.LINE, line, Fx.Y, 0.225, i -> Fx.c(TEAL, 0.8 * alpha[i] * hot));
        }
        // From the ground it is a flash through dust, from the book a pool of light.
        double glow = Math.max(0, heat - 0.35) / 0.65 * (look == 'B' ? 0.4 : 1);
        double wide = Math.min(front, RING);
        fx.disc(place.at.add(0, 0.013, 0), wide, Fx.c(DEEP, 0.55 * glow), Fx.c(DEEP, 0.35 * glow));
        fx.flat(Fx.Layer.GLOW, Fx.DOT, place.at.add(0, 0.025, 0), 1.5 * wide, 0, Fx.c(TEAL, 0.7 * glow));
        // The edge of the light as it runs outwards.
        double edge = 1 - HomeMotion.smooth(front, RING - 0.1, 1.5);
        fx.glowRibbon(place.arc(0.03, Math.max(0.05, front), 0, 2 * Math.PI), Fx.Y, 0.12, BRIGHT, 0.8 * edge);
    }

    /** A line of the star from one corner to the third after it, as far as it is drawn. */
    private static List<Vec3> chord(Place place, int corner, double part) {
        Vec3 a = place.out(corner * Math.PI / 4, HomeRose.POINTS, 0.024);
        Vec3 b = place.out((corner + 3) * Math.PI / 4, HomeRose.POINTS, 0.024);
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i < 14 && i / 14.0 < part; i++) {
            points.add(a.lerp(b, i / 14.0));
        }
        points.add(a.lerp(b, part));
        return points;
    }

    /** What the chalk has drawn in look C. */
    private static void rose(Fx fx, Place place, double time, double lit) {
        for (int i = 0; i < HomeRose.STROKES.length; i++) {
            double part = HomeRose.done(i, time);
            if (part < 0.02) {
                return;
            }
            int corner = HomeRose.corner(i);
            if (HomeRose.STROKES[i] == 3) {
                chalk(fx, chord(place, corner, part), 0.05, lit * 0.6, 1);
            } else {
                double from = corner * Math.PI / 4;
                chalk(fx, place.arc(0.022, INNER, from, from - part * Math.PI / 4), 0.065, lit, 1);
            }
        }
    }

    /** Light that runs over the edges of the open book and down to the ground. */
    private void spill(Fx fx, Place place, double real, Vec3 book) {
        double s = real - HomeMotion.SPILL;
        if (s <= 0 || s > 44) {
            return;
        }
        double much = HomeMotion.smooth(s, 0, 8) * (1 - HomeMotion.smooth(s, 20, 40));
        fx.bill(Fx.Layer.GLOW, Fx.DOT, book.add(0, 0.1, 0), 0.55, 0, Fx.c(BRIGHT, 0.8 * much));
        fx.stand(Fx.Layer.GLOW, Fx.COLUMN, book.add(0, 0.05, 0), 0.4, 1.1 * much, Fx.c(BRIGHT, 0.55 * much), Fx.c(TEAL, 0.4 * much));
        // A sheet of light from the pages to the edge of what shows.
        float[] uv = {0.1F, 0.6F, 0.1F, 0.6F, 0.1F, 0.6F, 0.1F, 0.6F};
        double fall = HomeMotion.smooth(s, 1, 9);
        double foot = Math.min(front(real), RING);
        Vec3 heart = book.add(0, 0.06, 0);
        for (int i = 0; i < 32; i++) {
            Vec3 a = heart.lerp(place.out(i * Math.PI / 16, foot, 0.03), fall);
            Vec3 b = heart.lerp(place.out((i + 1) * Math.PI / 16, foot, 0.03), fall);
            int high = Fx.c(BRIGHT, 0.3 * much);
            int low = Fx.c(TEAL, 0.07 * much);
            fx.quad(Fx.Layer.GLOW, Fx.FULL, heart, heart, b, a, high, low);
        }
        for (int i = 0; i < 70; i++) {
            double life = (s - 1 - 22 * rnd(i, 71)) / (8 + 4 * rnd(i, 72));
            if (life <= 0 || life >= 1) {
                continue;
            }
            Vec3 to = place.out(rnd(i, 73) * 6.3, RING * Math.sqrt(0.1 + 0.9 * rnd(i, 74)), 0.03);
            Vec3 at = heart.lerp(to, life).add(0, 0.42 * Math.sin(Math.PI * Math.pow(life, 0.75)), 0);
            double shine = Math.min(1, 5 * life) * Math.min(1, 4 * (1 - life));
            fx.bill(Fx.Layer.RUNE, Fx.STAR, at, 0.03 + 0.03 * rnd(i, 75), 0, Fx.c(PALE, shine));
            fx.bill(Fx.Layer.GLOW, Fx.DOT, at, 0.11, 0, Fx.c(TEAL, 0.7 * shine));
        }
    }

    /** Chalk dust that the landing blows out from under them. */
    private static void dust(Fx fx, Place place, double real) {
        double s = real - HomeMotion.HIT + 0.5;
        if (s <= 0 || s > 26) {
            return;
        }
        for (int i = 0; i < 46; i++) {
            double life = s / (17 + 10 * rnd(i, 81));
            if (life >= 1) {
                continue;
            }
            double out = 0.4 + (0.6 + 0.6 * rnd(i, 82)) * (1 - Math.pow(1 - life, 3));
            Vec3 at = place.out(i * 0.185 + 0.2 * rnd(i, 83), out, 0.1 + (0.12 + 0.34 * rnd(i, 84)) * Math.sqrt(life));
            fx.bill(Fx.Layer.INK, Fx.PUFF, at, 0.18 + 0.24 * life, i + 0.03 * real, Fx.c(0xFFFFFF, 0.95 * (1 - life) * Math.min(1, s)));
        }
        for (int i = 0; i < 44; i++) {
            double life = s / (8 + 7 * rnd(i, 91));
            if (life < 1) {
                Vec3 at = place.out(rnd(i, 92) * 6.3, 0.3 + (0.5 + 0.9 * rnd(i, 93)) * life, 0.03 + (0.2 + 0.5 * rnd(i, 94)) * 4 * life * (1 - life));
                fx.bill(Fx.Layer.PAINT, Fx.BLOCK, at, 0.018, 0, Fx.c(0xFFFFFF, 1 - life * life));
            }
        }
    }

    // ---- Runes and light ----

    private double faint(double t, double real, int k) {
        return switch (look) {
            case 'A', 'B' -> shown(real, RUNE_RING);
            // Nobody drew these: here the book alone puts them there.
            case 'C' -> 0;
            default -> HomeMotion.smooth(t, HomeMotion.DRAWN + 30 + k, HomeMotion.DRAWN + 40 + k);
        };
    }

    private void runes(Fx fx, Place place, double t, double real, Vec3 book, double fade) {
        double rise = HomeMotion.smooth(t, HomeMotion.CHARGE + 6, HomeMotion.CLAP - 4);
        double shut = HomeMotion.smooth(t, HomeMotion.CLAP - 6, HomeMotion.CLAP + 1);
        double run = Math.max(0, t - HomeMotion.CHARGE - 6);
        for (int k = 0; k < RUNES; k++) {
            double on = Fx.pop((t - lights(k)) / 8);
            double shown = 0.35 * faint(t, real, k);
            double flash = Math.max(0, 1 - Math.abs(t - lights(k) - 3) / 7) + (t > HomeMotion.CHARGE ? Math.max(0, 1 - (t - HomeMotion.CHARGE) / 12) : 0);
            double angle = slot(k) + run * run * 0.0045;
            double height = 0.03 + 0.05 * Math.min(1, on) + 1.15 * rise;
            double radius = (RUNE_RING + 0.5 * rise) * (1 - 0.92 * shut);
            double half = 0.17 + 0.05 * Math.min(1, on) + 0.06 * flash + 0.05 * rise;
            double alpha = (shown + 0.65 * Math.min(1, on)) * fade;
            if (rise > 0.02) {
                // Off the ground they stand up and face outwards.
                Vec3 at = place.out(angle, radius, height);
                Vec3 out = place.out(angle, 1, 0).subtract(place.at);
                double lean = rise * Math.PI / 2;
                Vec3 up = out.scale(Math.cos(lean)).add(0, Math.sin(lean), 0).scale(half * (1 - 0.6 * shut));
                fx.bill(Fx.Layer.INK, Fx.DOT, at, 0.4 * (1 - 0.6 * shut), 0, Fx.c(DEEP, 0.7 * alpha * rise));
                fx.glyph(k, at, new Vec3(-out.z, 0, out.x).scale(half * (1 - 0.6 * shut)), up, TEAL, alpha);
                fx.bill(Fx.Layer.GLOW, Fx.DOT, at, 0.3, 0, Fx.c(TEAL, 0.5 * alpha));
            } else {
                rune(fx, place, k, slot(k), RUNE_RING, height, half, Math.min(1, Math.max(0, on)), alpha);
            }
            if (on > 0) {
                fx.stand(Fx.Layer.GLOW, Fx.COLUMN, place.out(slot(k), RUNE_RING, 0.02), 0.2, 0.55 + 0.7 * flash, Fx.c(TEAL, 0.5 * Math.min(1, on) * (1 - rise)), Fx.c(TEAL, 0.5 * Math.min(1, on) * (1 - rise)));
            }
            flight(fx, place, t, book, k);
        }
    }

    /** A rune on its way from the page to its place in the circle. */
    private void flight(Fx fx, Place place, double t, Vec3 book, int k) {
        double f = (t - lights(k) + 9) / 9;
        if (f <= 0 || f >= 1) {
            return;
        }
        Vec3 to = place.out(slot(k), RUNE_RING, 0.05);
        Vec3 side = fx.right.scale(0.1);
        for (int i = 0; i < 7; i++) {
            double g = Math.max(0, f - i * 0.045);
            double e = g * g * (3 - 2 * g);
            Vec3 at = book.add(0, 0.08, 0).lerp(to, e).add(0, 0.55 * Math.sin(Math.PI * Math.pow(e, 0.7)), 0);
            if (i == 0) {
                fx.glyph(k, at, side, fx.up.scale(0.1), TEAL, Math.min(1, f * 4));
            }
            fx.bill(Fx.Layer.GLOW, Fx.DOT, at, 0.13 - 0.013 * i, 0, Fx.c(BRIGHT, 0.6 - 0.07 * i));
        }
    }

    /** Rings of light that run around once more runes are lit, and a wave when all are. */
    private static void rings(Fx fx, Place place, double t, double start) {
        double leave = 1 - HomeMotion.smooth(t, HomeMotion.GONE, HomeMotion.GONE + 5);
        double first = HomeMotion.smooth(t, lights(2), lights(RUNES) - 3);
        double flash = t < HomeMotion.CHARGE ? 0 : Math.max(0, 1 - (t - HomeMotion.CHARGE) / 14);
        if (first > 0.01) {
            fx.glowRibbon(place.arc(0.03, RING, start, start + 2 * Math.PI * first), Fx.Y, 0.09 + 0.07 * flash, BRIGHT, 0.9 * leave);
        }
        double second = HomeMotion.smooth(t, lights(4), HomeMotion.CHARGE);
        if (second > 0.01) {
            fx.glowRibbon(place.arc(0.03, RING + 0.3, start, start - 2 * Math.PI * second), Fx.Y, 0.07 + 0.07 * flash, BRIGHT, 0.85 * leave);
        }
        for (double from : new double[]{HomeMotion.CHARGE, HomeMotion.CLAP}) {
            double wave = HomeMotion.smooth(t, from, from + 16);
            if (wave > 0 && wave < 1) {
                fx.glowRibbon(place.arc(0.05, RING + 0.3 + 4.5 * wave, 0, 2 * Math.PI), Fx.Y, 0.25, PALE, 1 - wave);
            }
        }
    }

    /** Small stars that rise inside the circle, or come down. */
    private static void stars(Fx fx, Place place, double t, double alpha, int way) {
        if (alpha <= 0) {
            return;
        }
        for (int i = 0; i < 46; i++) {
            double life = (t * (0.012 + 0.014 * rnd(i, 1)) + rnd(i, 2)) % 1;
            Vec3 at = place.out(rnd(i, 4) * 6.3 + t * 0.02, RING * (0.35 + 0.65 * Math.sqrt(rnd(i, 3))), 2.9 * (way > 0 ? life : 1 - life));
            double shine = alpha * Math.sin(life * Math.PI);
            fx.bill(Fx.Layer.RUNE, Fx.STAR, at, 0.035 + 0.045 * rnd(i, 5), 0, Fx.c(PALE, shine));
            fx.bill(Fx.Layer.GLOW, Fx.DOT, at, 0.12, 0, Fx.c(TEAL, 0.6 * shine));
        }
    }

    private static void column(Fx fx, Place place, double t, Vec3 book) {
        double light = HomeMotion.smooth(t, HomeMotion.CHARGE, HomeMotion.CHARGE + 16);
        if (light <= 0) {
            return;
        }
        double end = HomeMotion.smooth(t, HomeMotion.CLAP - 1, HomeMotion.GONE + 3);
        double high = 7 * HomeMotion.smooth(t, HomeMotion.CHARGE, HomeMotion.CHARGE + 20);
        double wide = 1 - 0.03 * Math.sin(t * 0.5) - 0.75 * end;
        // Its near side stays thin, so that the reader shows.
        fx.curtain(Fx.Layer.GLOW, Fx.CURTAIN, place.at.add(0, 0.02, 0), RING * wide, high, Fx.c(TEAL, 0.62 * light), Fx.c(TEAL, 0.05 * light), t * 0.03);
        fx.curtain(Fx.Layer.GLOW, Fx.CURTAIN, place.at.add(0, 0.02, 0), INNER * wide, high * 0.8, Fx.c(PALE, 0.22 * light), Fx.c(PALE, 0), -t * 0.04);
        fx.flat(Fx.Layer.GLOW, Fx.DOT, place.at.add(0, 0.025, 0), 2.2, 0, Fx.c(TEAL, 0.75 * light));
        if (end > 0) {
            // All of it closes in on the reader and shoots up.
            Vec3 foot = new Vec3(book.x, place.at.y, book.z).lerp(place.at, 0.7);
            fx.beam(foot, foot.add(0, 9, 0), 0.12 + 0.6 * end, BRIGHT, end);
            fx.bill(Fx.Layer.GLOW, Fx.DOT, book.lerp(place.at.add(0, 1.2, 0), 0.5), 0.3 + 2.8 * end, 0, Fx.c(PALE, end));
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + t * 0.02;
                Vec3 mid = book.lerp(place.at.add(0, 1.2, 0), 0.5);
                Vec3 dir = fx.right.scale(Math.cos(a)).add(fx.up.scale(Math.sin(a)));
                double far = (0.8 + 1.3 * rnd(i, 60)) * end;
                fx.line(Fx.Layer.GLOW, Fx.LINE, mid.add(dir.scale(0.15)), mid.add(dir.scale(0.2 + far)), 0.12, Fx.c(PALE, end), Fx.c(TEAL, 0));
            }
        }
    }

    private void after(Fx fx, Place place, double t, double s, Vec3 body) {
        double left = 1 - HomeMotion.smooth(s, 58, 100);
        double hot = 1 - HomeMotion.smooth(s, 10, 60);
        double spread = 1 - Math.pow(1 - Math.min(1, s / 13), 3);
        fx.disc(place.at.add(0, 0.014, 0), RING * spread + 0.02, Fx.c(DEEP, 0.4 * hot), Fx.c(DEEP, 0.6 * hot));
        if (left > 0) {
            chalk(fx, place.arc(0.02, RING * spread + 0.01, 0, 2 * Math.PI), 0.1, hot, left);
            chalk(fx, place.arc(0.022, INNER * spread + 0.01, 0, 2 * Math.PI), 0.065, hot, left);
            // The second ring of light, which left with them.
            fx.glowRibbon(place.arc(0.03, (RING + 0.3) * spread + 0.01, 0, 2 * Math.PI), Fx.Y, 0.07, BRIGHT, 0.85 * (1 - HomeMotion.smooth(s, 6, 36)));
            if (spread > 0.95) {
                star(fx, place, 1, hot, left * HomeMotion.smooth(s, 8, 14));
            }
        }
        for (int k = 0; k < RUNES; k++) {
            // They go out one by one, the way they were lit.
            double on = 1 - HomeMotion.smooth(s, 18 + 5 * k, 30 + 5 * k);
            rune(fx, place, k, slot(k) - (1 - spread) * 2.5, RUNE_RING * spread, 0.03 + 0.05 * on, 0.17 + 0.05 * on, on, (0.35 + 0.65 * on) * left);
            fx.stand(Fx.Layer.GLOW, Fx.COLUMN, place.out(slot(k), RUNE_RING * spread, 0.02), 0.2, 0.6, Fx.c(TEAL, 0.5 * on), Fx.c(TEAL, 0.5 * on));
        }
        for (int i = 0; i < 2; i++) {
            double wave = HomeMotion.smooth(s, 1 + 7 * i, 26 + 7 * i);
            if (wave > 0 && wave < 1) {
                fx.glowRibbon(place.arc(0.06, 0.4 + 6 * wave, 0, 2 * Math.PI), Fx.Y, 0.25, PALE, 0.9 * (1 - wave));
            }
        }
        double beam = 1 - HomeMotion.smooth(s, 0, 15);
        if (beam > 0) {
            fx.beam(place.at, place.at.add(0, 9, 0), 0.7 * beam + 0.02, BRIGHT, beam);
            fx.bill(Fx.Layer.GLOW, Fx.DOT, body, 2.6 * beam, 0, Fx.c(PALE, beam));
        }
        double column = 1 - HomeMotion.smooth(s, 0, 26);
        fx.curtain(Fx.Layer.GLOW, Fx.CURTAIN, place.at.add(0, 0.02, 0), RING, 5 * column + 0.01, Fx.c(TEAL, 0.5 * column), Fx.c(TEAL, 0), t * 0.03);
        fx.flat(Fx.Layer.GLOW, Fx.DOT, place.at.add(0, 0.025, 0), 2.2, 0, Fx.c(TEAL, 0.6 * hot));
        stars(fx, place, t, 1 - HomeMotion.smooth(s, 20, 90), -1);
    }
}
