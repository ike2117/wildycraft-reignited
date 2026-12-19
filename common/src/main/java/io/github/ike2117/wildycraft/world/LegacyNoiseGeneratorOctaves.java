package io.github.ike2117.wildycraft.world;

import java.util.Arrays;
import java.util.Random;

/** Legacy octave order, coordinate wrapping and Y-cell interpolation cache. */
final class LegacyNoiseGeneratorOctaves {
    private final Improved[] octaves;

    LegacyNoiseGeneratorOctaves(Random random, int count) {
        octaves = new Improved[count];
        for (int i = 0; i < count; i++) octaves[i] = new Improved(random);
    }

    double[] generateNoiseOctaves(double[] out, int x, int z, int w, int d, double sx, double sz, double ignored) {
        return generateNoiseOctaves(out, x, 10, z, w, 1, d, sx, 1, sz);
    }

    double[] generateNoiseOctaves(double[] out, int x, int y, int z, int w, int h, int d, double sx, double sy, double sz) {
        if (out == null) out = new double[w * h * d];
        else Arrays.fill(out, 0);
        double scale = 1;
        for (Improved octave : octaves) {
            octave.add(out, wrap(x * scale * sx), y * scale * sy, wrap(z * scale * sz),
                    w, h, d, sx * scale, sy * scale, sz * scale, 1 / scale);
            scale *= 0.5;
        }
        return out;
    }

    private static double wrap(double value) {
        long floor = (long) Math.floor(value);
        return value - floor + floor % 16777216L;
    }

    private static final class Improved {
        private final int[] p = new int[512];
        private final double dx, dy, dz;

        Improved(Random random) {
            dx = random.nextDouble() * 256;
            dy = random.nextDouble() * 256;
            dz = random.nextDouble() * 256;
            for (int i = 0; i < 256; i++) p[i] = i;
            for (int i = 0; i < 256; i++) {
                int j = i + random.nextInt(256 - i);
                int tmp = p[i];
                p[i] = p[j];
                p[j] = tmp;
                p[i + 256] = p[i];
            }
        }

        private static double fade(double t) {
            return t * t * t * (t * (t * 6 - 15) + 10);
        }

        private static double lerp(double t, double a, double b) {
            return a + t * (b - a);
        }

        private static double grad(int hash, double x, double y, double z) {
            int h = hash & 15;
            double a = h < 8 ? x : y;
            double b = h < 4 ? y : h == 12 || h == 14 ? x : z;
            return ((h & 1) == 0 ? a : -a) + ((h & 2) == 0 ? b : -b);
        }

        void add(double[] out, double ox, double oy, double oz, int w, int h, int d,
                 double sx, double sy, double sz, double amplitude) {
            int index = 0;
            for (int i = 0; i < w; i++) {
                double x = ox + i * sx + dx;
                int ix = (int) Math.floor(x) & 255;
                x -= Math.floor(x);
                double u = fade(x);
                for (int j = 0; j < d; j++) {
                    double z = oz + j * sz + dz;
                    int iz = (int) Math.floor(z) & 255;
                    z -= Math.floor(z);
                    double v = fade(z);
                    int previous = -1;
                    double a = 0, b = 0, c = 0, e = 0;
                    for (int k = 0; k < h; k++) {
                        double y = h == 1 ? 0 : oy + k * sy + dy;
                        int iy = (int) Math.floor(y) & 255;
                        y -= Math.floor(y);
                        if (iy != previous) {
                            previous = iy;
                            int left = p[ix] + iy, right = p[ix + 1] + iy;
                            int aa = p[left] + iz, ab = p[left + 1] + iz;
                            int ba = p[right] + iz, bb = p[right + 1] + iz;
                            a = lerp(u, grad(p[aa], x, y, z), grad(p[ba], x - 1, y, z));
                            b = lerp(u, grad(p[ab], x, y - 1, z), grad(p[bb], x - 1, y - 1, z));
                            c = lerp(u, grad(p[aa + 1], x, y, z - 1), grad(p[ba + 1], x - 1, y, z - 1));
                            e = lerp(u, grad(p[ab + 1], x, y - 1, z - 1), grad(p[bb + 1], x - 1, y - 1, z - 1));
                        }
                        double t = fade(y);
                        out[index++] += lerp(v, lerp(t, a, b), lerp(t, c, e)) * amplitude;
                    }
                }
            }
        }
    }
}
