package io.github.ike2117.wildycraft.prototype;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * THROWAWAY PROTOTYPE. A walk around a 3x3 area and into its middle, along footprints. A: golden threads draw Misthalin in the air. B: a
 * small model of it is built of blocks and grows up around the player. C: at night, the steps weave a picture that comes alive.
 */
final class HomewardPath extends Scene {
    private static final int RING = 16;
    private static final int STEPS = RING + 1;
    private static final int GOLD = 0xFFAE2B;
    private static final int[] TUNE = {0, 2, 4, 7, 9, 12, 9, 7, 4, 7, 9, 12, 14, 16, 14, 12, 19};
    private final Vec3 centre;
    private final Vec3[] prints = new Vec3[STEPS];
    private final double[] facing = new double[STEPS];
    private final double[] done = new double[STEPS];
    private int next;
    private int still = -1;
    private double shown;
    private double shownBefore;

    HomewardPath(char look, Vec3 centre, Vec3 player) {
        super(look);
        this.centre = centre;
        int first = 0;
        double best = 1e9;
        for (int i = 0; i < RING; i++) {
            double d = corner(i).distanceToSqr(player);
            if (d < best) {
                best = d;
                first = i;
            }
        }
        for (int i = 0; i < RING; i++) {
            Vec3 at = corner(first + i);
            Vec3 on = corner(first + i + 1).subtract(corner(first + i - 1)).normalize();
            facing[i] = Math.atan2(on.z, on.x);
            int side = i % 2 == 0 ? 1 : -1;
            prints[i] = at.add(-on.z * 0.14 * side, 0.02, on.x * 0.14 * side);
        }
        prints[RING] = centre.add(0, 0.02, 0);
        Vec3 in = centre.subtract(prints[RING - 1]);
        facing[RING] = Math.atan2(in.z, in.x);
        sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8, tone(-5));
        sound(look == 'B' ? SoundEvents.BRUSH_GRAVEL : SoundEvents.BRUSH_GENERIC, 0.8, 1);
    }

    /** The path is the square of 4 by 4 around the middle, a block from print to print. */
    private Vec3 corner(int index) {
        int i = Math.floorMod(index, RING);
        int along = i % 4 - 2;
        return switch (i / 4) {
            case 0 -> centre.add(along, 0, 2);
            case 1 -> centre.add(2, 0, -along);
            case 2 -> centre.add(-along, 0, -2);
            default -> centre.add(-2, 0, along);
        };
    }

    /** Where to walk next, for the recorder's autopilot. */
    Vec3 goal() {
        return prints[Math.min(STEPS - 1, next)];
    }

    @Override
    void tick(Minecraft mc) {
        if (since >= 0) {
            over = since > 120;
            return;
        }
        shownBefore = shown;
        shown += (next / (double) STEPS - shown) * 0.16;
        Vec3 at = mc.player.position();
        if (next < STEPS) {
            for (int i = next; i < Math.min(STEPS, next + 2); i++) {
                double reach = i == RING ? 0.45 : 0.75;
                if (Math.hypot(at.x - prints[i].x, at.z - prints[i].z) < reach) {
                    step(i);
                    break;
                }
            }
            return;
        }
        still = mc.player.getDeltaMovement().horizontalDistance() < 0.02 || still > 12 ? still + 1 : 0;
        finish();
    }

    private void step(int to) {
        for (int i = next; i <= to; i++) {
            done[i] = age;
        }
        next = to + 1;
        int note = TUNE[to];
        switch (look) {
            case 'A' -> {
                sound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.7, tone(note - 12));
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7, tone(note - 9));
            }
            case 'B' -> {
                sound(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 0.8, tone(note - 12));
                sound(to < 6 ? SoundEvents.GRASS_PLACE : SoundEvents.STONE_PLACE, 0.9, 0.9 + 0.02 * to);
            }
            default -> {
                sound(SoundEvents.NOTE_BLOCK_HARP.value(), 1, tone(note - 9));
                sound(SoundEvents.UI_LOOM_SELECT_PATTERN, 0.5, 1.2);
            }
        }
    }

    private void finish() {
        switch (look) {
            case 'A' -> {
                if (still == 6 || still == 26) {
                    sound(SoundEvents.BELL_BLOCK, still == 6 ? 0.45 : 0.6, tone(-3));
                }
                if (still == 34) {
                    ProtoClient.travel(0xFFE9B8, 16, 26, false, centre);
                }
            }
            case 'B' -> {
                if (still == 8) {
                    sound(SoundEvents.BELL_BLOCK, 0.5, tone(2));
                    sound(SoundEvents.PISTON_EXTEND, 0.6, 0.5);
                }
                if (still > 8 && still < 44 && still % 5 == 0) {
                    sound(SoundEvents.STONE_PLACE, 1, 1.1 - still * 0.012);
                    sound(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 0.5, tone(still / 5 - 12));
                }
                if (still == 36) {
                    ProtoClient.travel(0xEAF3D6, 9, 12, false, centre);
                }
            }
            default -> {
                if (still == 10) {
                    sound(SoundEvents.BELL_BLOCK, 0.4, tone(-7));
                    sound(SoundEvents.UI_LOOM_TAKE_RESULT, 1, 0.7);
                }
                if (still == 44) {
                    sound(SoundEvents.WOOL_PLACE, 1, 0.6);
                    ProtoClient.travel(0xFBE3B4, 9, 22, false, centre);
                }
            }
        }
    }

    @Override
    void arrived(Minecraft mc) {
        sound(SoundEvents.BELL_BLOCK, look == 'B' ? 0.4 : 0.3, tone(look == 'C' ? -7 : 2));
        if (look == 'B') {
            sound(SoundEvents.GRASS_PLACE, 1, 0.7);
        }
    }

    // ---- Drawing ----

    @Override
    void draw(Fx fx, float t, float partial) {
        double grown = Mth.lerp(partial, shownBefore, shown) + (next == STEPS ? 0.002 : 0);
        double end = still < 0 ? -1 : still + partial;
        double s = since < 0 ? -1 : since + partial;
        if (s < 0) {
            footprints(fx, t, end);
        }
        switch (look) {
            case 'A' -> drawThreads(fx, t, grown, end, s);
            case 'B' -> drawModel(fx, t, end, s);
            default -> drawTapestry(fx, t, grown, end, s);
        }
    }

    private void footprints(Fx fx, float t, double end) {
        int rest = look == 'B' ? 0xF4F0E0 : look == 'C' ? 0xA9C4FF : 0xFFF1C4;
        int gold = look == 'C' ? 0xDCE8FF : GOLD;
        double fade = end < 0 ? 1 : 1 - Fx.ramp(end, 30, 50);
        // Whoever walks ahead: always a few prints before the player.
        double shine = look == 'C' ? 0.35 : 0.8;
        double ahead = look == 'B' ? Math.min(next + 3.5, t * 0.35) : next + 3.4;
        for (int i = 0; i < STEPS; i++) {
            double alpha;
            int rgb;
            double size = 0.34;
            if (i < next) {
                double fresh = 1 - Fx.ramp(t - done[i], 0, 12);
                rgb = gold;
                alpha = fade;
                size += 0.12 * fresh;
                fx.flat(Fx.Layer.GLOW, Fx.DOT, prints[i].add(0, 0.02, 0), 0.6 + 0.7 * fresh, 0, Fx.c(gold, shine * fade * (0.4 + 0.6 * fresh)));
                fx.stand(Fx.Layer.GLOW, Fx.COLUMN, prints[i], 0.3, 0.9 + fresh, Fx.c(gold, shine * fade * (0.15 + 0.7 * fresh)), Fx.c(gold, shine * fade * (0.15 + 0.7 * fresh)));
            } else {
                double near = Mth.clamp(ahead - i, 0, 1);
                rgb = rest;
                alpha = near * (0.6 + 0.35 * Math.sin(t * 0.3 - i));
                if (i == next) {
                    fx.flat(Fx.Layer.GLOW, Fx.RING, prints[i].add(0, 0.015, 0), 0.45 + 0.08 * Math.sin(t * 0.3), 0, Fx.c(gold, near * 0.7));
                }
            }
            if (alpha > 0.01) {
                foot(fx, i, size, rgb, alpha);
            }
        }
    }

    private void foot(Fx fx, int i, double size, int rgb, double alpha) {
        if (i == RING) {
            Vec3 side = new Vec3(-Math.sin(facing[i]), 0, Math.cos(facing[i])).scale(0.16);
            print(fx, Fx.FOOT, prints[i].subtract(side), size, facing[i], rgb, alpha);
            print(fx, Fx.FOOT + 1, prints[i].add(side), size, facing[i], rgb, alpha);
        } else {
            print(fx, Fx.FOOT + (i + 1) % 2, prints[i], size, facing[i], rgb, alpha);
        }
    }

    private static void print(Fx fx, int cell, Vec3 at, double size, double angle, int rgb, double alpha) {
        fx.flat(Fx.Layer.PAINT, cell, at, size, angle, Fx.c(rgb, alpha));
        fx.flat(Fx.Layer.RUNE, cell, at.add(0, 0.004, 0), size, angle, Fx.c(rgb, alpha * 0.5));
    }

    // -- A: threads --

    private static final List<List<Vec3>> RELIEF = relief();

    private static List<List<Vec3>> relief() {
        List<List<Vec3>> lines = new ArrayList<>();
        // Three lines of water
        for (int bank = -1; bank <= 1; bank++) {
            List<Vec3> line = new ArrayList<>();
            for (int i = 0; i <= 28; i++) {
                double x = -1.75 + i * 0.125;
                line.add(new Vec3(x, 0.06, 0.3 * Math.sin(x * 2.1) + 0.05 * bank * Math.sin(i * 0.9) + bank * 0.27));
            }
            lines.add(line);
        }
        // A bridge of two arches with rails and planks
        for (int side = -1; side <= 1; side += 2) {
            for (double rail = 0; rail <= 0.2; rail += 0.2) {
                List<Vec3> line = new ArrayList<>();
                for (int i = 0; i <= 14; i++) {
                    double z = -0.7 + i * 0.1;
                    line.add(new Vec3(side * 0.2, 0.08 + rail + 0.3 * Math.cos(z / 0.7 * Math.PI / 2), z));
                }
                lines.add(line);
            }
        }
        for (int i = 1; i < 7; i++) {
            double z = -0.7 + i * 0.2;
            double y = 0.08 + 0.3 * Math.cos(z / 0.7 * Math.PI / 2);
            lines.add(List.of(new Vec3(-0.2, y + 0.2, z), new Vec3(-0.2, y, z), new Vec3(0.2, y, z), new Vec3(0.2, y + 0.2, z)));
        }
        // The castle behind it
        wall(lines, -0.75, 0.75, -1.35, 0.75);
        tower(lines, -0.98, -1.35, 0.26, 1.35);
        tower(lines, 0.98, -1.35, 0.26, 1.35);
        tower(lines, 0, -1.65, 0.36, 2.1);
        List<Vec3> gate = new ArrayList<>();
        for (int i = 0; i <= 10; i++) {
            double a = Math.PI * i / 10;
            gate.add(new Vec3(-0.17 * Math.cos(a), 0.05 + 0.25 + 0.17 * Math.sin(a), -1.34));
        }
        gate.add(0, new Vec3(-0.17, 0.05, -1.34));
        gate.add(new Vec3(0.17, 0.05, -1.34));
        lines.add(gate);
        return lines;
    }

    private static void wall(List<List<Vec3>> lines, double x0, double x1, double z, double top) {
        List<Vec3> line = new ArrayList<>();
        int n = 15;
        for (int i = 0; i < n; i++) {
            double y = top + (i % 2 == 0 ? 0.1 : 0);
            line.add(new Vec3(Mth.lerp((double) i / n, x0, x1), y, z));
            line.add(new Vec3(Mth.lerp((double) (i + 1) / n, x0, x1), y, z));
        }
        lines.add(line);
        lines.add(List.of(new Vec3(x0, 0.05, z), new Vec3(-0.17, 0.05, z)));
        lines.add(List.of(new Vec3(0.17, 0.05, z), new Vec3(x1, 0.05, z)));
    }

    private static void tower(List<List<Vec3>> lines, double x, double z, double half, double top) {
        double[][] corners = {{-1, 1}, {1, 1}, {1, -1}, {-1, -1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            lines.add(List.of(new Vec3(x + corners[i][0] * half, 0.05, z + corners[i][1] * half), new Vec3(x + corners[i][0] * half, top, z + corners[i][1] * half)));
        }
        List<Vec3> crown = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 5; k++) {
                double y = top + (k % 2 == 0 ? 0.12 : 0);
                for (int e = 0; e < 2; e++) {
                    double f = (k + e) / 5.0;
                    crown.add(new Vec3(x + half * Mth.lerp(f, corners[i][0], corners[i + 1][0]), y, z + half * Mth.lerp(f, corners[i][1], corners[i + 1][1])));
                }
            }
        }
        lines.add(crown);
        lines.add(List.of(new Vec3(x, top, z), new Vec3(x, top + 0.45, z), new Vec3(x + 0.22, top + 0.38, z), new Vec3(x, top + 0.3, z)));
    }

    private void drawThreads(Fx fx, float t, double grown, double end, double s) {
        double lift = end < 0 ? 0 : Fx.ramp(end, 4, 48);
        double fade = 1;
        Vec3 at = centre;
        double scale = 1.3 + 0.35 * lift;
        double turn = 0;
        if (s >= 0) {
            at = there;
            lift = 1;
            scale = 1.4 + 0.9 * Fx.ramp(s, 0, 60);
            fade = 1 - Fx.ramp(s, 14, 60);
            grown = 1;
        }
        double total = RELIEF.size() * grown;
        double glow = 0.75 + 0.25 * lift;
        for (int i = 0; i < RELIEF.size(); i++) {
            double part = Mth.clamp(total - i, 0, 1);
            if (part <= 0) {
                break;
            }
            int rgb = i < 3 ? 0x8FD0FF : GOLD;
            wire(fx, RELIEF.get(i), part, at, scale, 0.15 + 0.35 * lift + 0.02 * Math.sin(t * 0.08), turn, rgb, fade * glow);
        }
        if (s >= 0) {
            return;
        }
        // Threads from the prints to where the drawing goes on.
        int at0 = Math.min(RELIEF.size() - 1, (int) total);
        List<Vec3> line = RELIEF.get(at0);
        Vec3 tip = line.get(line.size() / 2).scale(scale).add(centre).add(0, 0.15, 0);
        for (int i = 0; i < next; i++) {
            double fresh = 1 - Fx.ramp(t - done[i], 0, 30);
            Vec3 goal = i == next - 1 ? tip : RELIEF.get(Math.min(RELIEF.size() - 1, i * RELIEF.size() / STEPS)).get(0).scale(scale).add(centre).add(0, 0.15, 0);
            thread(fx, prints[i], goal, t - done[i], 0.2 + 0.7 * fresh, end < 0 ? 1 : 1 - Fx.ramp(end, 20, 45));
        }
        for (int i = 0; i < 26; i++) {
            double life = (t * 0.018 * (0.6 + rnd(i, 1)) + rnd(i, 2)) % 1;
            Vec3 spark = Fx.polar(centre, 2.3 * rnd(i, 3), rnd(i, 4) * 6.3, 0.1 + 2.6 * life);
            fx.bill(Fx.Layer.RUNE, Fx.STAR, spark, 0.07, 0, Fx.c(GOLD, grown * Math.sin(life * Math.PI)));
        }
        if (end >= 0) {
            fx.stand(Fx.Layer.GLOW, Fx.COLUMN, centre, 2.4, 5, Fx.c(0xFFC860, 0.5 * lift), Fx.c(0xFFC860, 0.5 * lift));
        }
    }

    private static void thread(Fx fx, Vec3 from, Vec3 to, double age, double alpha, double fade) {
        double reach = Fx.ramp(age, 0, 12);
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= 14; i++) {
            double f = i / 14.0 * reach;
            points.add(from.lerp(to, f).add(0, 1.1 * Math.sin(f * Math.PI), 0));
        }
        for (int i = 0; i < 14; i++) {
            fx.beam(points.get(i), points.get(i + 1), 0.05, GOLD, alpha * fade * 0.8);
        }
    }

    private static void wire(Fx fx, List<Vec3> line, double part, Vec3 at, double scale, double lift, double turn, int rgb, double alpha) {
        double to = part * (line.size() - 1);
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        Vec3 last = null;
        for (int i = 0; i < line.size(); i++) {
            if (i - 1 >= to) {
                break;
            }
            Vec3 p = i <= to ? line.get(i) : line.get(i - 1).lerp(line.get(i), to - i + 1);
            Vec3 now = at.add((p.x * cos - p.z * sin) * scale, p.y * scale + lift, (p.x * sin + p.z * cos) * scale);
            if (last != null && last.distanceToSqr(now) > 1e-6) {
                fx.beam(last, now, 0.06, rgb, alpha);
            }
            last = now;
        }
        if (part < 1 && last != null) {
            fx.bill(Fx.Layer.GLOW, Fx.DOT, last, 0.35, 0, Fx.c(0xFFF0C0, 1));
        }
    }

    // -- B: a model of blocks --

    private record Voxel(int x, int y, int z, String sprite, int tint, double order, int faces) { }

    private static final List<Voxel> MODEL = model();

    private static double stream(double x) {
        return 2.4 * Math.sin(x * 0.26);
    }

    private static List<Voxel> model() {
        java.util.Map<Long, Object[]> blocks = new java.util.HashMap<>();
        int white = 0xFFFFFF;
        int green = 0x7DBD4F;
        for (int x = -14; x <= 14; x++) {
            for (int z = -15; z <= 13; z++) {
                double edge = Math.hypot(x, z + 1);
                if (edge > 14.5 + 1.2 * Math.sin(Math.atan2(z, x) * 5)) {
                    continue;
                }
                double off = Math.abs(z - stream(x));
                double order = 0.02 + 0.3 * edge / 15;
                if (off < 2.1) {
                    put(blocks, x, 0, z, "water_still", 0x4A78E8, 0.25 + 0.15 * (x + 14) / 28);
                } else {
                    put(blocks, x, 0, z, Math.abs(x) <= 1 ? "dirt_path_top" : "grass_block_top", Math.abs(x) <= 1 ? white : green, order);
                }
            }
        }
        for (int z = -4; z <= 4; z++) {
            int y = Math.abs(z) >= 4 ? 1 : 2;
            for (int x = -2; x <= 2; x++) {
                put(blocks, x, Math.abs(z) >= 3 && y == 2 ? 1 : y, z, Math.abs(x) == 2 ? "stone_bricks" : "oak_planks", white, 0.42 + 0.01 * (z + 4));
            }
            if (z % 2 == 0) {
                put(blocks, -2, y + 1, z, "stone_bricks", white, 0.5);
                put(blocks, 2, y + 1, z, "stone_bricks", white, 0.5);
            }
        }
        castle(blocks);
        int[][] trees = {{-10, 6}, {-7, 9}, {12, -1}, {11, 3}, {-12, 1}, {-11, -5}, {11, -6}};
        for (int[] tree : trees) {
            for (int y = 1; y <= 2; y++) {
                put(blocks, tree[0], y, tree[1], "oak_log", white, 0.52);
            }
            for (int k = 0; k < 45; k++) {
                int x = k % 3 - 1;
                int z = k / 3 % 3 - 1;
                int y = k / 9;
                if (y < 3 && (y < 2 || x == 0 && z == 0)) {
                    put(blocks, tree[0] + x, 3 + y, tree[1] + z, "oak_leaves", 0x5FA03C, 0.56 + 0.02 * y);
                }
            }
        }
        List<Voxel> model = new ArrayList<>();
        blocks.forEach((key, b) -> {
            int x = (int) b[0];
            int y = (int) b[1];
            int z = (int) b[2];
            int faces = 0;
            int[][] sides = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
            for (int i = 0; i < 6; i++) {
                faces |= blocks.containsKey(key(x + sides[i][0], y + sides[i][1], z + sides[i][2])) ? 0 : 1 << i;
            }
            model.add(new Voxel(x, y, z, (String) b[3], (int) b[4], (double) b[5], faces));
        });
        return model;
    }

    private static void castle(java.util.Map<Long, Object[]> blocks) {
        int white = 0xFFFFFF;
        for (int x = -7; x <= 7; x++) {
            for (int z = -13; z <= -8; z++) {
                boolean wall = z == -8 || z == -13 || Math.abs(x) == 7;
                boolean gate = z == -8 && Math.abs(x) <= 1;
                for (int y = 1; y <= 5; y++) {
                    if (wall && !(gate && y <= 3) && (y < 5 || (x + z & 1) == 0)) {
                        put(blocks, x, y, z, "stone_bricks", white, 0.6 + 0.035 * y);
                    }
                }
            }
        }
        for (int[] tower : new int[][]{{-7, -8, 8, 1}, {7, -8, 8, 1}, {0, -12, 12, 2}}) {
            int half = tower[3];
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    for (int y = 1; y <= tower[2]; y++) {
                        boolean rim = Math.max(Math.abs(x), Math.abs(z)) == half;
                        if (rim && (y < tower[2] || (x + z & 1) == 0)) {
                            boolean window = y == tower[2] - 3 && (x == 0 || z == 0);
                            put(blocks, tower[0] + x, y, tower[1] + z, window ? "glowstone" : "stone_bricks", white, 0.6 + 0.028 * y);
                        } else if (y == tower[2] - 1) {
                            put(blocks, tower[0] + x, y, tower[1] + z, "oak_planks", white, 0.6 + 0.028 * y);
                        }
                    }
                }
            }
            for (int y = tower[2]; y <= tower[2] + 3; y++) {
                put(blocks, tower[0], y, tower[1], "oak_log", white, 0.96);
            }
            put(blocks, tower[0] + 1, tower[2] + 3, tower[1], "red_wool", white, 0.98);
            put(blocks, tower[0] + 2, tower[2] + 3, tower[1], "red_wool", white, 0.98);
            put(blocks, tower[0] + 1, tower[2] + 2, tower[1], "red_wool", white, 0.98);
        }
    }

    private static long key(int x, int y, int z) {
        return (x + 512L) << 40 | (y + 512L) << 20 | z + 512L;
    }

    private static void put(java.util.Map<Long, Object[]> blocks, int x, int y, int z, String sprite, int tint, double order) {
        blocks.put(key(x, y, z), new Object[]{x, y, z, sprite, tint, order});
    }

    private void drawModel(Fx fx, float t, double end, double s) {
        Minecraft mc = Minecraft.getInstance();
        TextureAtlas atlas = (TextureAtlas) mc.getTextureManager().getTexture(Fx.BLOCKS);
        java.util.Map<String, TextureAtlasSprite> sprites = new java.util.HashMap<>();
        double bigger = s >= 0 ? 1 : end < 0 ? 0 : Fx.ramp(end, 8, 46);
        double scale = 0.125 * Math.pow(8, bigger);
        Vec3 origin = (s >= 0 ? there : centre).add(-0.5 * scale, 0.02 - scale * 2.6 * bigger, -0.5 * scale);
        double latest = next == 0 ? -100 : done[next - 1];
        double before = Math.max(0, next - 1.0) / (STEPS - 1);
        double now = Math.min(1.01, next / (double) (STEPS - 1));
        for (int i = 0; i < MODEL.size(); i++) {
            Voxel v = MODEL.get(i);
            double jitter = rnd(i, 5);
            double size;
            if (s >= 0) {
                size = 1 - Fx.ramp(s, 2 + 14 * jitter + 0.8 * Math.hypot(v.x, v.z), 16 + 14 * jitter + 0.8 * Math.hypot(v.x, v.z));
            } else if (v.order <= before) {
                size = 1;
            } else if (v.order <= now) {
                size = Fx.pop((t - latest - 4 * jitter) / 6);
            } else {
                continue;
            }
            if (size <= 0.01) {
                continue;
            }
            TextureAtlasSprite sprite = sprites.computeIfAbsent(v.sprite, name -> atlas.getSprite(Identifier.withDefaultNamespace("block/" + name)));
            double drop = s >= 0 ? 0 : 1.5 * (1 - size) * 0.125;
            Vec3 low = origin.add((v.x + 0.5 - size / 2) * scale, (v.y + 0.5 - size / 2) * scale + drop, (v.z + 0.5 - size / 2) * scale);
            fx.cube(sprite, low, size * scale, v.tint, 1, size < 1 ? 63 : v.faces);
        }
        if (s < 0 && end >= 0) {
            fx.flat(Fx.Layer.GLOW, Fx.RING, centre.add(0, 0.4, 0), 2.6 + 9 * bigger, 0, Fx.c(GOLD, 0.8 * (1 - bigger)));
        }
    }

    // -- C: a picture woven of moonlight --

    private void drawTapestry(Fx fx, float t, double grown, double end, double s) {
        if (s >= 0) {
            Vec3 look = Vec3.directionFromRotation(0, thereYaw);
            Vec3 side = new Vec3(-look.z, 0, look.x);
            for (int i = 0; i < 46; i++) {
                double life = Fx.ramp(s, 4 * rnd(i, 1), 50 + 30 * rnd(i, 2));
                Vec3 at = there.add(look.scale(3 + 3 * rnd(i, 3))).add(side.scale((rnd(i, 4) - 0.5) * (7 + 5 * life))).add(0, 0.2 + 3.6 * rnd(i, 5) + 1.2 * life, 0);
                fx.bill(Fx.Layer.RUNE, Fx.STAR, at, 0.09, 0, Fx.c(0xFFE9B0, 0.9 * (1 - life)));
            }
            return;
        }
        int silver = 0xBFD2FF;
        // It hangs behind the last side of the walk, facing the middle.
        Vec3 away = new Vec3(Math.cos(facing[RING]), 0, Math.sin(facing[RING]));
        away = Math.abs(away.x) > Math.abs(away.z) ? new Vec3(Math.signum(away.x), 0, 0) : new Vec3(0, 0, Math.signum(away.z));
        Vec3 side = new Vec3(-away.z, 0, away.x);
        double come = end < 0 ? 0 : Fx.ramp(end, 14, 50);
        double half = Mth.lerp(come, 2.5, 3.5);
        double high = half * 40 / 32;
        Vec3 foot = centre.add(away.scale(Mth.lerp(come, 3.7, 1.9))).add(0, Mth.lerp(come, 0.35, 1.62 - high / 2), 0);
        double rows = 40 * Math.min(1, grown * 1.02);
        double bright = Mth.lerp(Fx.ramp(end, 6, 34), 0.62, 1);
        int whole = (int) rows;
        for (int row = 0; row <= Math.min(39, whole); row++) {
            double wide = row < whole ? 1 : rows - whole;
            boolean leftward = row % 2 == 0;
            double y0 = high * row / 40;
            double y1 = high * (row + 1) / 40;
            for (int part = 0; part < 8; part++) {
                double u0 = part / 8.0 * wide;
                double u1 = (part + 1) / 8.0 * wide;
                double a = leftward ? u0 : 1 - u1;
                double b = leftward ? u1 : 1 - u0;
                float[] uv = {(float) a, 1 - row / 40F, (float) b, 1 - row / 40F, (float) b, 1 - (row + 1) / 40F, (float) a, 1 - (row + 1) / 40F};
                int v = (int) (255 * bright * (0.93 + 0.07 * (row % 2)));
                int color = 0xF4000000 | v << 16 | v << 8 | (int) Math.min(255, v * 1.08);
                fx.raw(Fx.Layer.PICTURE, uv, cloth(foot, side, away, a, y0, half, t, come), cloth(foot, side, away, b, y0, half, t, come),
                        cloth(foot, side, away, b, y1, half, t, come), cloth(foot, side, away, a, y1, half, t, come), color, color, color, color);
            }
        }
        double frame = Math.min(1, next / 2.0) * (1 - come);
        if (frame > 0) {
            loom(fx, t, foot, side, away, half, high, frame, silver);
        }
        if (whole < 40 && next > 0) {
            boolean leftward = whole % 2 == 0;
            double u = leftward ? rows - whole : 1 - rows + whole;
            Vec3 shuttle = cloth(foot, side, away, u, high * (whole + 0.5) / 40, half, t, 0);
            fx.bill(Fx.Layer.GLOW, Fx.DOT, shuttle, 0.5, 0, Fx.c(0xEAF1FF, 1));
            List<Vec3> thread = new ArrayList<>();
            for (int i = 0; i <= 12; i++) {
                double f = i / 12.0;
                thread.add(prints[next - 1].lerp(shuttle, f).add(0, 0.7 * Math.sin(f * Math.PI), 0));
            }
            for (int i = 0; i < 12; i++) {
                fx.beam(thread.get(i), thread.get(i + 1), 0.05, silver, 0.8);
            }
        }
    }

    private static Vec3 cloth(Vec3 foot, Vec3 side, Vec3 away, double u, double y, double half, double t, double calm) {
        double wave = 0.07 * (1 - calm) * Math.sin(u * 7 + t * 0.12 + y);
        return foot.add(side.scale((u - 0.5) * 2 * half)).add(away.scale(wave)).add(0, y, 0);
    }

    private static void loom(Fx fx, float t, Vec3 foot, Vec3 side, Vec3 away, double half, double high, double alpha, int rgb) {
        Vec3 left = foot.subtract(side.scale(half + 0.1));
        Vec3 right = foot.add(side.scale(half + 0.1));
        fx.beam(left.add(0, -0.3, 0), left.add(0, high + 0.2, 0), 0.09, rgb, alpha);
        fx.beam(right.add(0, -0.3, 0), right.add(0, high + 0.2, 0), 0.09, rgb, alpha);
        fx.beam(left.add(0, high + 0.12, 0), right.add(0, high + 0.12, 0), 0.09, rgb, alpha);
        for (int i = 0; i <= 24; i++) {
            Vec3 low = cloth(foot, side, away, i / 24.0, 0, half, t, 0);
            fx.beam(low, low.add(0, high + 0.1, 0), 0.018, rgb, alpha * 0.45);
        }
    }
}
