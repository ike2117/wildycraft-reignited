package io.github.ike2117.wildycraft.world;

/** The 1.7.10 layer chain. Each worker owns the mutable layer seeds and each call owns its output. */
public final class GielinorBiomeLayers {
    private final ThreadLocal<GenLayer[]> layers;

    public GielinorBiomeLayers(long seed) {
        layers = ThreadLocal.withInitial(() -> GenLayer.initializeAllBiomeGenerators(seed));
    }

    public int sampleQuarter(int x, int z) {
        return sampleQuarterArea(x, z, 1, 1)[0];
    }

    public int[] sampleQuarterArea(int x, int z, int width, int height) {
        return layers.get()[0].getInts(x, z, width, height);
    }

    public int[] sampleBlockArea(int x, int z, int width, int height) {
        return layers.get()[1].getInts(x, z, width, height);
    }

    // Vanilla layer IDs are the original 1.7.10 values. The six modded IDs are local to this
    // pipeline, in the same order as the codec and surface table, independent of registry order.
    static int index(int id) {
        return switch (id) {
            case 0, 10 -> 6;
            case 7, 11 -> 7;
            case 16 -> 8;
            case 14, 15 -> 9;
            default -> id - 30;
        };
    }

    private static final class GenLayerIsland extends GenLayer {
        GenLayerIsland(long salt) {
            super(salt);
        }

        public int[] getInts(int x, int z, int w, int h) {
            int[] out = new int[w * h];
            for (int j = 0; j < h; j++) {
                for (int i = 0; i < w; i++) {
                    initChunkSeed(x + i, z + j);
                    out[i + j * w] = nextInt(10) == 0 || x + i == 0 && z + j == 0 ? 1 : 0;
                }
            }
            return out;
        }
    }

    private static final class GenLayerAddMushroomIsland extends GenLayer {
        GenLayerAddMushroomIsland(long salt, GenLayer parent) {
            super(salt);
            this.parent = parent;
        }

        public int[] getInts(int x, int z, int w, int h) {
            int stride = w + 2;
            int[] in = parent.getInts(x - 1, z - 1, stride, h + 2);
            int[] out = new int[w * h];
            for (int j = 0; j < h; j++) {
                for (int i = 0; i < w; i++) {
                    int k = i + 1 + (j + 1) * stride;
                    initChunkSeed(x + i, z + j);
                    out[i + j * w] = in[k] == 0 && in[k - stride - 1] == 0 && in[k - stride + 1] == 0
                            && in[k + stride - 1] == 0 && in[k + stride + 1] == 0 && nextInt(100) == 0 ? 14 : in[k];
                }
            }
            return out;
        }
    }

    private static final class GenLayerSmooth extends GenLayer {
        GenLayerSmooth(long salt, GenLayer parent) {
            super(salt);
            this.parent = parent;
        }

        public int[] getInts(int x, int z, int w, int h) {
            int stride = w + 2;
            int[] in = parent.getInts(x - 1, z - 1, stride, h + 2);
            int[] out = new int[w * h];
            for (int j = 0; j < h; j++) {
                for (int i = 0; i < w; i++) {
                    int k = i + 1 + (j + 1) * stride;
                    boolean across = in[k - 1] == in[k + 1];
                    boolean down = in[k - stride] == in[k + stride];
                    initChunkSeed(x + i, z + j);
                    out[i + j * w] = across && (!down || nextInt(2) == 0) ? in[k - 1] : down ? in[k - stride] : in[k];
                }
            }
            return out;
        }
    }

    private static final class GenLayerAddIslandRS extends GenLayer {
        public GenLayerAddIslandRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            this.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int i1 = par1 - 1;
            int j1 = par2 - 1;
            int k1 = par3 + 2;
            int l1 = par4 + 2;
            int[] aint = this.parent.getInts(i1, j1, k1, l1);
            int[] aint1 = new int[par3 * par4];

            for (int i2 = 0; i2 < par4; ++i2) {
                for (int j2 = 0; j2 < par3; ++j2) {
                    int k2 = aint[j2 + 0 + (i2 + 0) * k1];
                    int l2 = aint[j2 + 2 + (i2 + 0) * k1];
                    int i3 = aint[j2 + 0 + (i2 + 2) * k1];
                    int j3 = aint[j2 + 2 + (i2 + 2) * k1];
                    int k3 = aint[j2 + 1 + (i2 + 1) * k1];
                    this.initChunkSeed((long)(j2 + par1), (long)(i2 + par2));

                    if (k3 == 0 && (k2 != 0 || l2 != 0 || i3 != 0 || j3 != 0)) {
                        int l3 = 1;
                        int i4 = 1;

                        if (k2 != 0 && this.nextInt(l3++) == 0) {
                            i4 = k2;
                        }

                        if (l2 != 0 && this.nextInt(l3++) == 0) {
                            i4 = l2;
                        }

                        if (i3 != 0 && this.nextInt(l3++) == 0) {
                            i4 = i3;
                        }

                        if (j3 != 0 && this.nextInt(l3++) == 0) {
                            i4 = j3;
                        }

                        if (this.nextInt(3) == 0) {
                            aint1[j2 + i2 * par3] = i4;
                        }
                        else if (i4 == 12) {
                            aint1[j2 + i2 * par3] = 10;
                        }
                        else {
                            aint1[j2 + i2 * par3] = 0;
                        }
                    }
                    else if (k3 > 0 && (k2 == 0 || l2 == 0 || i3 == 0 || j3 == 0)) {
                        if (this.nextInt(5) == 0) {
                            if (k3 == 12) {
                                aint1[j2 + i2 * par3] = 10;
                            }
                            else {
                                aint1[j2 + i2 * par3] = 0;
                            }
                        }
                        else {
                            aint1[j2 + i2 * par3] = k3;
                        }
                    }
                    else {
                        aint1[j2 + i2 * par3] = k3;
                    }
                }
            }

            return aint1;
        }
    }

    private static final class GenLayerAddSnowRS extends GenLayer {
        public GenLayerAddSnowRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            this.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int i1 = par1 - 1;
            int j1 = par2 - 1;
            int k1 = par3 + 2;
            int l1 = par4 + 2;
            int[] aint = this.parent.getInts(i1, j1, k1, l1);
            int[] aint1 = new int[par3 * par4];

            for (int i2 = 0; i2 < par4; ++i2) {
                for (int j2 = 0; j2 < par3; ++j2) {
                    int k2 = aint[j2 + 1 + (i2 + 1) * k1];
                    this.initChunkSeed((long)(j2 + par1), (long)(i2 + par2));

                    if (k2 == 0) {
                        aint1[j2 + i2 * par3] = 0;
                    }
                    else {
                        int l2 = this.nextInt(5);

                        if (l2 == 0) {
                            l2 = 12;
                        }
                        else {
                            l2 = 1;
                        }

                        aint1[j2 + i2 * par3] = l2;
                    }
                }
            }

            return aint1;
        }
    }

    private static final class GenLayerFuzzyZoomRS extends GenLayer {
        public GenLayerFuzzyZoomRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            super.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int i1 = par1 >> 1;
            int j1 = par2 >> 1;
            int k1 = (par3 >> 1) + 3;
            int l1 = (par4 >> 1) + 3;
            int[] aint = this.parent.getInts(i1, j1, k1, l1);
            int[] aint1 = new int[k1 * 2 * l1 * 2];
            int i2 = k1 << 1;
            int j2;

            for (int k2 = 0; k2 < l1 - 1; ++k2) {
                j2 = k2 << 1;
                int l2 = j2 * i2;
                int i3 = aint[0 + (k2 + 0) * k1];
                int j3 = aint[0 + (k2 + 1) * k1];

                for (int k3 = 0; k3 < k1 - 1; ++k3) {
                    this.initChunkSeed((long)(k3 + i1 << 1), (long)(k2 + j1 << 1));
                    int l3 = aint[k3 + 1 + (k2 + 0) * k1];
                    int i4 = aint[k3 + 1 + (k2 + 1) * k1];
                    aint1[l2] = i3;
                    aint1[l2++ + i2] = this.choose(i3, j3);
                    aint1[l2] = this.choose(i3, l3);
                    aint1[l2++ + i2] = this.choose(i3, l3, j3, i4);
                    i3 = l3;
                    j3 = i4;
                }
            }

            int[] aint2 = new int[par3 * par4];

            for (j2 = 0; j2 < par4; ++j2) {
                System.arraycopy(aint1, (j2 + (par2 & 1)) * (k1 << 1) + (par1 & 1), aint2, j2 * par3, par3);
            }

            return aint2;
        }

        protected int choose(int par1, int par2) {
            return this.nextInt(2) == 0 ? par1 : par2;
        }

        protected int choose(int par1, int par2, int par3, int par4) {
            int i1 = this.nextInt(4);
            return i1 == 0 ? par1 : (i1 == 1 ? par2 : (i1 == 2 ? par3 : par4));
        }
    }

    private static final class GenLayerHillsRS extends GenLayer {
        public GenLayerHillsRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            this.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int[] aint = this.parent.getInts(par1 - 1, par2 - 1, par3 + 2, par4 + 2);
            int[] aint1 = new int[par3 * par4];

            for (int i1 = 0; i1 < par4; ++i1) {
                for (int j1 = 0; j1 < par3; ++j1) {
                    this.initChunkSeed((long)(j1 + par1), (long)(i1 + par2));
                    int k1 = aint[j1 + 1 + (i1 + 1) * (par3 + 2)];

                    if (this.nextInt(3) == 0) {
                        int l1 = k1;

                        if (k1 == 2) {
                            l1 = 17;
                        }
                        else if (k1 == 4) {
                            l1 = 18;
                        }
                        else if (k1 == 5) {
                            l1 = 19;
                        }
                        else if (k1 == 1) {
                            l1 = 4;
                        }
                        else if (k1 == 12) {
                            l1 = 13;
                        }
                        else if (k1 == 21) {
                            l1 = 22;
                        }

                        if (l1 == k1) {
                            aint1[j1 + i1 * par3] = k1;
                        }
                        else {
                            int i2 = aint[j1 + 1 + (i1 + 1 - 1) * (par3 + 2)];
                            int j2 = aint[j1 + 1 + 1 + (i1 + 1) * (par3 + 2)];
                            int k2 = aint[j1 + 1 - 1 + (i1 + 1) * (par3 + 2)];
                            int l2 = aint[j1 + 1 + (i1 + 1 + 1) * (par3 + 2)];

                            if (i2 == k1 && j2 == k1 && k2 == k1 && l2 == k1) {
                                aint1[j1 + i1 * par3] = l1;
                            }
                            else {
                                aint1[j1 + i1 * par3] = k1;
                            }
                        }
                    }
                    else {
                        aint1[j1 + i1 * par3] = k1;
                    }
                }
            }

            return aint1;
        }
    }

    private static abstract class GenLayer {

        private long worldGenSeed;

        protected GenLayer parent;

        private long chunkSeed;

        private long baseSeed;

        static GenLayer[] initializeAllBiomeGenerators(long seed) {
            GenLayer land = new GenLayerIsland(1L);
            land = new GenLayerFuzzyZoomRS(2000L, land);
            land = new GenLayerAddIslandRS(1L, land);
            land = new GenLayerZoomRS(2001L, land);
            land = new GenLayerAddIslandRS(2L, land);
            land = new GenLayerAddSnowRS(2L, land);
            land = new GenLayerZoomRS(2002L, land);
            land = new GenLayerAddIslandRS(3L, land);
            land = new GenLayerZoomRS(2003L, land);
            land = new GenLayerAddIslandRS(4L, land);
            land = new GenLayerAddMushroomIsland(5L, land);

            GenLayer rivers = new GenLayerRiverInitRS(100L, land);
            rivers = GenLayerZoomRS.magnify(1000L, rivers, 6);
            rivers = new GenLayerRiverRS(1L, rivers);
            rivers = new GenLayerSmooth(1000L, rivers);

            GenLayer biomes = new GenLayerRSBiome(200L, land);
            biomes = GenLayerZoomRS.magnify(1000L, biomes, 2);
            biomes = new GenLayerHillsRS(1000L, biomes);
            for (int zoom = 0; zoom < 4; zoom++) {
                biomes = new GenLayerZoomRS(1000L + zoom, biomes);
                if (zoom == 0) biomes = new GenLayerAddIslandRS(3L, biomes);
                if (zoom == 1) {
                    biomes = new GenLayerShoreRS(1000L, biomes);
                    biomes = new GenLayerSwampRivers(1000L, biomes);
                }
            }
            biomes = new GenLayerSmooth(1000L, biomes);
            var quarter = new GenLayerRiverMixRS(100L, biomes, rivers);
            var blocks = new GenLayerVoronoiZoomRS(10L, quarter);
            blocks.initWorldGenSeed(seed);
            return new GenLayer[] {quarter, blocks};
        }

        public GenLayer(long par1) {
            this.baseSeed = par1;
            this.baseSeed *= this.baseSeed * 6364136223846793005L + 1442695040888963407L;
            this.baseSeed += par1;
            this.baseSeed *= this.baseSeed * 6364136223846793005L + 1442695040888963407L;
            this.baseSeed += par1;
            this.baseSeed *= this.baseSeed * 6364136223846793005L + 1442695040888963407L;
            this.baseSeed += par1;
        }

        public void initWorldGenSeed(long par1) {
            this.worldGenSeed = par1;

            if (this.parent != null) {
                this.parent.initWorldGenSeed(par1);
            }

            this.worldGenSeed *= this.worldGenSeed * 6364136223846793005L + 1442695040888963407L;
            this.worldGenSeed += this.baseSeed;
            this.worldGenSeed *= this.worldGenSeed * 6364136223846793005L + 1442695040888963407L;
            this.worldGenSeed += this.baseSeed;
            this.worldGenSeed *= this.worldGenSeed * 6364136223846793005L + 1442695040888963407L;
            this.worldGenSeed += this.baseSeed;
        }

        public void initChunkSeed(long par1, long par3) {
            this.chunkSeed = this.worldGenSeed;
            this.chunkSeed *= this.chunkSeed * 6364136223846793005L + 1442695040888963407L;
            this.chunkSeed += par1;
            this.chunkSeed *= this.chunkSeed * 6364136223846793005L + 1442695040888963407L;
            this.chunkSeed += par3;
            this.chunkSeed *= this.chunkSeed * 6364136223846793005L + 1442695040888963407L;
            this.chunkSeed += par1;
            this.chunkSeed *= this.chunkSeed * 6364136223846793005L + 1442695040888963407L;
            this.chunkSeed += par3;
        }

        protected int nextInt(int par1) {
            int var2 = (int)((this.chunkSeed >> 24) % (long)par1);

            if (var2 < 0) {
                var2 += par1;
            }

            this.chunkSeed *= this.chunkSeed * 6364136223846793005L + 1442695040888963407L;
            this.chunkSeed += this.worldGenSeed;
            return var2;
        }

        public abstract int[] getInts(int var1, int var2, int var3, int var4);

        }

    private static final class GenLayerRSBiome extends GenLayer {

        private static final int[] ALLOWED_BIOMES = {31, 30, 32, 33, 34, 35};

        GenLayerRSBiome(long salt, GenLayer parent) {
            super(salt);
            this.parent = parent;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int[] var5 = this.parent.getInts(par1, par2, par3, par4);
            int[] var6 = new int[par3 * par4];

            for (int var7 = 0; var7 < par4; ++var7) {
                for (int var8 = 0; var8 < par3; ++var8) {
                    this.initChunkSeed((long)(var8 + par1), (long)(var7 + par2));
                    int var9 = var5[var8 + var7 * par3];

                    if (var9 == 0) {
                        var6[var8 + var7 * par3] = 0;
                    }
                    else if (var9 == 14) {
                        var6[var8 + var7 * par3] = var9;
                    }
                    else if (var9 == 1) {
                        var6[var8 + var7 * par3] = ALLOWED_BIOMES[this.nextInt(ALLOWED_BIOMES.length)];
                    }
                    else {
                        int var10 = ALLOWED_BIOMES[this.nextInt(ALLOWED_BIOMES.length)];

                        if (var10 == 5) {
                            var6[var8 + var7 * par3] = var10;
                        }
                        else {
                            var6[var8 + var7 * par3] = 30;
                        }
                    }
                }
            }

            return var6;
        }

    }

    private static final class GenLayerRiverInitRS extends GenLayer {
        public GenLayerRiverInitRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            this.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int[] aint = this.parent.getInts(par1, par2, par3, par4);
            int[] aint1 = new int[par3 * par4];

            for (int i1 = 0; i1 < par4; ++i1) {
                for (int j1 = 0; j1 < par3; ++j1) {
                    this.initChunkSeed((long)(j1 + par1), (long)(i1 + par2));
                    aint1[j1 + i1 * par3] = aint[j1 + i1 * par3] > 0 ? this.nextInt(2) + 2 : 0;
                }
            }

            return aint1;
        }
    }

    private static final class GenLayerRiverMixRS extends GenLayer {
        private GenLayer biomePatternGeneratorChain;
        private GenLayer riverPatternGeneratorChain;

        public GenLayerRiverMixRS(long par1, GenLayer par3GenLayer, GenLayer par4GenLayer) {
            super(par1);
            this.biomePatternGeneratorChain = par3GenLayer;
            this.riverPatternGeneratorChain = par4GenLayer;
        }

        public void initWorldGenSeed(long par1) {
            this.biomePatternGeneratorChain.initWorldGenSeed(par1);
            this.riverPatternGeneratorChain.initWorldGenSeed(par1);
            super.initWorldGenSeed(par1);
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int[] aint = this.biomePatternGeneratorChain.getInts(par1, par2, par3, par4);
            int[] aint1 = this.riverPatternGeneratorChain.getInts(par1, par2, par3, par4);
            int[] aint2 = new int[par3 * par4];

            for (int i1 = 0; i1 < par3 * par4; ++i1) {
                if (aint[i1] == 0) {
                    aint2[i1] = aint[i1];
                }
                else if (aint1[i1] >= 0) {
                    if (aint[i1] == 12) {
                        aint2[i1] = 11;
                    }
                    else if (aint[i1] != 14 && aint[i1] != 15) {
                        aint2[i1] = aint1[i1];
                    }
                    else {
                        aint2[i1] = 15;
                    }
                }
                else {
                    aint2[i1] = aint[i1];
                }
            }

            return aint2;
        }
    }

    private static final class GenLayerRiverRS extends GenLayer {
        public GenLayerRiverRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            super.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int i1 = par1 - 1;
            int j1 = par2 - 1;
            int k1 = par3 + 2;
            int l1 = par4 + 2;
            int[] aint = this.parent.getInts(i1, j1, k1, l1);
            int[] aint1 = new int[par3 * par4];

            for (int i2 = 0; i2 < par4; ++i2) {
                for (int j2 = 0; j2 < par3; ++j2) {
                    int k2 = aint[j2 + 0 + (i2 + 1) * k1];
                    int l2 = aint[j2 + 2 + (i2 + 1) * k1];
                    int i3 = aint[j2 + 1 + (i2 + 0) * k1];
                    int j3 = aint[j2 + 1 + (i2 + 2) * k1];
                    int k3 = aint[j2 + 1 + (i2 + 1) * k1];

                    if (k3 != 0 && k2 != 0 && l2 != 0 && i3 != 0 && j3 != 0 && k3 == k2 && k3 == i3 && k3 == l2 && k3 == j3) {
                        aint1[j2 + i2 * par3] = -1;
                    }
                    else {
                        aint1[j2 + i2 * par3] = 7;
                    }
                }
            }

            return aint1;
        }
    }

    private static final class GenLayerShoreRS extends GenLayer {
        public GenLayerShoreRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            this.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int[] aint = this.parent.getInts(par1 - 1, par2 - 1, par3 + 2, par4 + 2);
            int[] aint1 = new int[par3 * par4];

            for (int i1 = 0; i1 < par4; ++i1) {
                for (int j1 = 0; j1 < par3; ++j1) {
                    this.initChunkSeed((long)(j1 + par1), (long)(i1 + par2));
                    int k1 = aint[j1 + 1 + (i1 + 1) * (par3 + 2)];
                    int l1;
                    int i2;
                    int j2;
                    int k2;

                    if (k1 == 14) {
                        l1 = aint[j1 + 1 + (i1 + 1 - 1) * (par3 + 2)];
                        i2 = aint[j1 + 1 + 1 + (i1 + 1) * (par3 + 2)];
                        j2 = aint[j1 + 1 - 1 + (i1 + 1) * (par3 + 2)];
                        k2 = aint[j1 + 1 + (i1 + 1 + 1) * (par3 + 2)];

                        if (l1 != 0 && i2 != 0 && j2 != 0 && k2 != 0) {
                            aint1[j1 + i1 * par3] = k1;
                        }
                        else {
                            aint1[j1 + i1 * par3] = 15;
                        }
                    }
                    else if (k1 != 0 && k1 != 7 && k1 != 6 && k1 != 3) {
                        l1 = aint[j1 + 1 + (i1 + 1 - 1) * (par3 + 2)];
                        i2 = aint[j1 + 1 + 1 + (i1 + 1) * (par3 + 2)];
                        j2 = aint[j1 + 1 - 1 + (i1 + 1) * (par3 + 2)];
                        k2 = aint[j1 + 1 + (i1 + 1 + 1) * (par3 + 2)];

                        if (l1 != 0 && i2 != 0 && j2 != 0 && k2 != 0) {
                            aint1[j1 + i1 * par3] = k1;
                        }
                        else {
                            aint1[j1 + i1 * par3] = 16;
                        }
                    }
                    else if (k1 == 3) {
                        l1 = aint[j1 + 1 + (i1 + 1 - 1) * (par3 + 2)];
                        i2 = aint[j1 + 1 + 1 + (i1 + 1) * (par3 + 2)];
                        j2 = aint[j1 + 1 - 1 + (i1 + 1) * (par3 + 2)];
                        k2 = aint[j1 + 1 + (i1 + 1 + 1) * (par3 + 2)];

                        if (l1 == 3 && i2 == 3 && j2 == 3 && k2 == 3) {
                            aint1[j1 + i1 * par3] = k1;
                        }
                        else {
                            aint1[j1 + i1 * par3] = 20;
                        }
                    }
                    else {
                        aint1[j1 + i1 * par3] = k1;
                    }
                }
            }

            return aint1;
        }
    }

    private static final class GenLayerSwampRivers extends GenLayer {
        public GenLayerSwampRivers(long par1, GenLayer par3GenLayer) {
            super(par1);
            this.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int[] var5 = this.parent.getInts(par1 - 1, par2 - 1, par3 + 2, par4 + 2);
            int[] var6 = new int[par3 * par4];

            for (int var7 = 0; var7 < par4; ++var7) {
                for (int var8 = 0; var8 < par3; ++var8) {
                    this.initChunkSeed((long)(var8 + par1), (long)(var7 + par2));
                    int var9 = var5[var8 + 1 + (var7 + 1) * (par3 + 2)];

                    if ((var9 != 6 || this.nextInt(6) != 0) && (var9 != 21 && var9 != 22 || this.nextInt(8) != 0)) {
                        var6[var8 + var7 * par3] = var9;
                    }
                    else {
                        var6[var8 + var7 * par3] = 7;
                    }
                }
            }

            return var6;
        }
    }

    private static final class GenLayerVoronoiZoomRS extends GenLayer {
        public GenLayerVoronoiZoomRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            super.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            par1 -= 2;
            par2 -= 2;
            byte b0 = 2;
            int i1 = 1 << b0;
            int j1 = par1 >> b0;
            int k1 = par2 >> b0;
            int l1 = (par3 >> b0) + 3;
            int i2 = (par4 >> b0) + 3;
            int[] aint = this.parent.getInts(j1, k1, l1, i2);
            int j2 = l1 << b0;
            int k2 = i2 << b0;
            int[] aint1 = new int[j2 * k2];
            int l2;

            for (int i3 = 0; i3 < i2 - 1; ++i3) {
                l2 = aint[0 + (i3 + 0) * l1];
                int j3 = aint[0 + (i3 + 1) * l1];

                for (int k3 = 0; k3 < l1 - 1; ++k3) {
                    double d0 = (double)i1 * 0.9D;
                    this.initChunkSeed((long)(k3 + j1 << b0), (long)(i3 + k1 << b0));
                    double d1 = ((double)this.nextInt(1024) / 1024.0D - 0.5D) * d0;
                    double d2 = ((double)this.nextInt(1024) / 1024.0D - 0.5D) * d0;
                    this.initChunkSeed((long)(k3 + j1 + 1 << b0), (long)(i3 + k1 << b0));
                    double d3 = ((double)this.nextInt(1024) / 1024.0D - 0.5D) * d0 + (double)i1;
                    double d4 = ((double)this.nextInt(1024) / 1024.0D - 0.5D) * d0;
                    this.initChunkSeed((long)(k3 + j1 << b0), (long)(i3 + k1 + 1 << b0));
                    double d5 = ((double)this.nextInt(1024) / 1024.0D - 0.5D) * d0;
                    double d6 = ((double)this.nextInt(1024) / 1024.0D - 0.5D) * d0 + (double)i1;
                    this.initChunkSeed((long)(k3 + j1 + 1 << b0), (long)(i3 + k1 + 1 << b0));
                    double d7 = ((double)this.nextInt(1024) / 1024.0D - 0.5D) * d0 + (double)i1;
                    double d8 = ((double)this.nextInt(1024) / 1024.0D - 0.5D) * d0 + (double)i1;
                    int l3 = aint[k3 + 1 + (i3 + 0) * l1];
                    int i4 = aint[k3 + 1 + (i3 + 1) * l1];

                    for (int j4 = 0; j4 < i1; ++j4) {
                        int k4 = ((i3 << b0) + j4) * j2 + (k3 << b0);

                        for (int l4 = 0; l4 < i1; ++l4) {
                            double d9 = ((double)j4 - d2) * ((double)j4 - d2) + ((double)l4 - d1) * ((double)l4 - d1);
                            double d10 = ((double)j4 - d4) * ((double)j4 - d4) + ((double)l4 - d3) * ((double)l4 - d3);
                            double d11 = ((double)j4 - d6) * ((double)j4 - d6) + ((double)l4 - d5) * ((double)l4 - d5);
                            double d12 = ((double)j4 - d8) * ((double)j4 - d8) + ((double)l4 - d7) * ((double)l4 - d7);

                            if (d9 < d10 && d9 < d11 && d9 < d12) {
                                aint1[k4++] = l2;
                            }
                            else if (d10 < d9 && d10 < d11 && d10 < d12) {
                                aint1[k4++] = l3;
                            }
                            else if (d11 < d9 && d11 < d10 && d11 < d12) {
                                aint1[k4++] = j3;
                            }
                            else {
                                aint1[k4++] = i4;
                            }
                        }
                    }

                    l2 = l3;
                    j3 = i4;
                }
            }

            int[] aint2 = new int[par3 * par4];

            for (l2 = 0; l2 < par4; ++l2) {
                System.arraycopy(aint1, (l2 + (par2 & i1 - 1)) * (l1 << b0) + (par1 & i1 - 1), aint2, l2 * par3, par3);
            }

            return aint2;
        }
    }

    private static final class GenLayerZoomRS extends GenLayer {
        public GenLayerZoomRS(long par1, GenLayer par3GenLayer) {
            super(par1);
            super.parent = par3GenLayer;
        }

        public int[] getInts(int par1, int par2, int par3, int par4) {
            int i1 = par1 >> 1;
            int j1 = par2 >> 1;
            int k1 = (par3 >> 1) + 3;
            int l1 = (par4 >> 1) + 3;
            int[] aint = this.parent.getInts(i1, j1, k1, l1);
            int[] aint1 = new int[k1 * 2 * l1 * 2];
            int i2 = k1 << 1;
            int j2;

            for (int k2 = 0; k2 < l1 - 1; ++k2) {
                j2 = k2 << 1;
                int l2 = j2 * i2;
                int i3 = aint[0 + (k2 + 0) * k1];
                int j3 = aint[0 + (k2 + 1) * k1];

                for (int k3 = 0; k3 < k1 - 1; ++k3) {
                    this.initChunkSeed((long)(k3 + i1 << 1), (long)(k2 + j1 << 1));
                    int l3 = aint[k3 + 1 + (k2 + 0) * k1];
                    int i4 = aint[k3 + 1 + (k2 + 1) * k1];
                    aint1[l2] = i3;
                    aint1[l2++ + i2] = this.choose(i3, j3);
                    aint1[l2] = this.choose(i3, l3);
                    aint1[l2++ + i2] = this.modeOrRandom(i3, l3, j3, i4);
                    i3 = l3;
                    j3 = i4;
                }
            }

            int[] aint2 = new int[par3 * par4];

            for (j2 = 0; j2 < par4; ++j2) {
                System.arraycopy(aint1, (j2 + (par2 & 1)) * (k1 << 1) + (par1 & 1), aint2, j2 * par3, par3);
            }

            return aint2;
        }

        protected int choose(int par1, int par2) {
            return this.nextInt(2) == 0 ? par1 : par2;
        }

        protected int modeOrRandom(int par1, int par2, int par3, int par4) {
            if (par2 == par3 && par3 == par4) {
                return par2;
            }
            else if (par1 == par2 && par1 == par3) {
                return par1;
            }
            else if (par1 == par2 && par1 == par4) {
                return par1;
            }
            else if (par1 == par3 && par1 == par4) {
                return par1;
            }
            else if (par1 == par2 && par3 != par4) {
                return par1;
            }
            else if (par1 == par3 && par2 != par4) {
                return par1;
            }
            else if (par1 == par4 && par2 != par3) {
                return par1;
            }
            else if (par2 == par1 && par3 != par4) {
                return par2;
            }
            else if (par2 == par3 && par1 != par4) {
                return par2;
            }
            else if (par2 == par4 && par1 != par3) {
                return par2;
            }
            else if (par3 == par1 && par2 != par4) {
                return par3;
            }
            else if (par3 == par2 && par1 != par4) {
                return par3;
            }
            else if (par3 == par4 && par1 != par2) {
                return par3;
            }
            else if (par4 == par1 && par2 != par3) {
                return par3;
            }
            else if (par4 == par2 && par1 != par3) {
                return par3;
            }
            else if (par4 == par3 && par1 != par2) {
                return par3;
            }
            else {
                int i1 = this.nextInt(4);
                return i1 == 0 ? par1 : (i1 == 1 ? par2 : (i1 == 2 ? par3 : par4));
            }
        }

        public static GenLayer magnify(long par0, GenLayer par2GenLayer, int par3) {
            Object object = par2GenLayer;

            for (int k = 0; k < par3; ++k) {
                object = new GenLayerZoomRS(par0 + (long)k, (GenLayer)object);
            }

            return (GenLayer)object;
        }
    }
}
