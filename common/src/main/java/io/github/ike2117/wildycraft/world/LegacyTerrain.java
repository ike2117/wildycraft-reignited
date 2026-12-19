package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import java.util.Random;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Per-worker scratch space for ChunkProviderRS's 16 x 16 x 128 column layout. */
public final class LegacyTerrain {
    record Surface(float rootHeight, float heightVariation, Block top, Block filler) {}

    private final Surface[] surfaces = {
            new Surface(0.1F, 0.03F, ModBlocks.GIELINOR_SOIL.get(), ModBlocks.DENSE_STONE.get()),
            new Surface(0.1F, 0.05F, ModBlocks.GIELINOR_SAND.get(), ModBlocks.DENSE_STONE.get()),
            new Surface(0.1F, 0.05F, ModBlocks.ASH.get(), Blocks.OBSIDIAN),
            new Surface(0.1F, 0.05F, Blocks.SNOW_BLOCK, ModBlocks.DENSE_STONE.get()),
            new Surface(-0.1F, 0.1F, ModBlocks.TAINTED_EARTH.get(), ModBlocks.DENSE_STONE.get()),
            new Surface(0.1F, 0.03F, ModBlocks.BASALT.get(), Blocks.OBSIDIAN),
            new Surface(-1, 0.1F, Blocks.GRASS_BLOCK, Blocks.DIRT),
            new Surface(-0.5F, 0, Blocks.GRASS_BLOCK, Blocks.DIRT),
            new Surface(0, 0.025F, Blocks.SAND, Blocks.SAND),
            new Surface(0.2F, 0.3F, Blocks.MYCELIUM, Blocks.DIRT)
    };
    public final long seed;
    private final GielinorBiomeLayers layers;
    private final LegacyNoiseGeneratorOctaves noiseGen1, noiseGen2, noiseGen3, noiseGen4, noiseGen5, noiseGen6, mobSpawnerNoise;
    private double[] noiseArray, noise1, noise2, noise3, noise5, noise6, stoneNoise;
    private float[] parabolicField;
    private final Surface[] biomesForGeneration = new Surface[100];
    private int[] biomeIds;

    public LegacyTerrain(long seed, GielinorBiomeLayers layers) {
        this.seed = seed;
        this.layers = layers;
        Random random = new Random(seed);
        noiseGen1 = new LegacyNoiseGeneratorOctaves(random, 16);
        noiseGen2 = new LegacyNoiseGeneratorOctaves(random, 16);
        noiseGen3 = new LegacyNoiseGeneratorOctaves(random, 8);
        noiseGen4 = new LegacyNoiseGeneratorOctaves(random, 4);
        noiseGen5 = new LegacyNoiseGeneratorOctaves(random, 10);
        noiseGen6 = new LegacyNoiseGeneratorOctaves(random, 16);
        mobSpawnerNoise = new LegacyNoiseGeneratorOctaves(random, 8);
    }

    /**
     * The chunk's blocks in ChunkProviderRS's (x * 16 + z) * 128 + y layout after terrain, surface and carvers, as
     * GielinorChunkGenerator builds them. Gielinor structure planning reads the 1.7.10 surface checks from this.
     */
    public Block[] carvedChunk(int cx, int cz) {
        Block[] blocks = new Block[32768];
        generateTerrain(cx, cz, blocks);
        replaceSurface(cx, cz, blocks);
        selectChunk(cx, cz);
        new MapGenCavesRS().generate(this, cx, cz, blocks);
        new MapGenRavineRS().generate(this, cx, cz, blocks);
        return blocks;
    }

    void selectChunk(int cx, int cz) {
        selectArea(cx * 16, cz * 16);
    }

    void selectArea(int x, int z) {
        biomeIds = layers.sampleBlockArea(x, z, 16, 16);
    }

    Surface surface(int x, int z) {
        return surfaces[GielinorBiomeLayers.index(biomeIds[x + z * 16])];
    }

    void replaceSurface(int cx, int cz, Block[] blocks) {
        selectChunk(cx, cz);
        Random random = new Random(cx * 341873128712L + cz * 132897987541L);
        // WorldProviderRS leaves createChunkGenerator commented out and inherits vanilla 1.7.10
        // ChunkProviderGenerate, which uses four-octave surface noise rather than 16-octave noiseGen1.
        stoneNoise = noiseGen4.generateNoiseOctaves(stoneNoise, cx * 16, cz * 16, 16, 16, 0.0625, 0.0625, 1);
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                Surface biome = surface(x, z);
                Block top = biome.top, filler = biome.filler;
                int depth = -1;
                int thickness = (int) (stoneNoise[x + z * 16] / 3 + 3 + random.nextDouble() * 0.25);
                for (int y = 255; y >= 0; y--) {
                    boolean bedrock = y <= random.nextInt(5);
                    if (y >= 128) continue;
                    int index = (x * 16 + z) * 128 + y;
                    if (bedrock) blocks[index] = Blocks.BEDROCK;
                    else if (blocks[index] == Blocks.AIR) depth = -1;
                    else if (blocks[index] == Blocks.STONE) {
                        if (depth == -1) {
                            if (thickness <= 0) {
                                top = Blocks.AIR;
                                filler = Blocks.STONE;
                            } else if (y >= 59 && y <= 64) {
                                top = biome.top;
                                filler = biome.filler;
                            }
                            if (y < 63 && top == Blocks.AIR) top = biome.top == Blocks.SNOW_BLOCK ? Blocks.ICE : Blocks.WATER;
                            depth = thickness;
                            if (y >= 62) blocks[index] = top;
                            else if (y < 56 - thickness) {
                                top = Blocks.AIR;
                                filler = Blocks.STONE;
                                blocks[index] = Blocks.GRAVEL;
                            } else blocks[index] = filler;
                        } else if (depth > 0) {
                            blocks[index] = filler;
                            if (--depth == 0 && filler == Blocks.SAND) {
                                depth = random.nextInt(4) + Math.max(0, y - 63);
                                filler = Blocks.SANDSTONE;
                            }
                        }
                    }
                }
            }
        }
    }

    public void generateTerrain(int par1, int par2, Block[] par3ArrayOfByte) {
        byte var4 = 4;
        byte var5 = 16;
        byte var6 = 63;
        int var7 = var4 + 1;
        byte var8 = 17;
        int var9 = var4 + 1;
        int[] ids = layers.sampleQuarterArea(par1 * 4 - 2, par2 * 4 - 2, 10, 10);
        for (int i = 0; i < ids.length; i++) biomesForGeneration[i] = surfaces[GielinorBiomeLayers.index(ids[i])];
        this.noiseArray = this.initializeNoiseField(this.noiseArray, par1
                * var4, 0, par2 * var4, var7, var8, var9);

        for (int var10 = 0; var10 < var4; ++var10) {
            for (int var11 = 0; var11 < var4; ++var11) {
                for (int var12 = 0; var12 < var5; ++var12) {
                    double var13 = 0.125D;
                    double var15 = this.noiseArray[((var10 + 0) * var9 + var11 + 0)
                            * var8 + var12 + 0];
                    double var17 = this.noiseArray[((var10 + 0) * var9 + var11 + 1)
                            * var8 + var12 + 0];
                    double var19 = this.noiseArray[((var10 + 1) * var9 + var11 + 0)
                            * var8 + var12 + 0];
                    double var21 = this.noiseArray[((var10 + 1) * var9 + var11 + 1)
                            * var8 + var12 + 0];
                    double var23 = (this.noiseArray[((var10 + 0) * var9 + var11 + 0)
                            * var8 + var12 + 1] - var15)
                            * var13;
                    double var25 = (this.noiseArray[((var10 + 0) * var9 + var11 + 1)
                            * var8 + var12 + 1] - var17)
                            * var13;
                    double var27 = (this.noiseArray[((var10 + 1) * var9 + var11 + 0)
                            * var8 + var12 + 1] - var19)
                            * var13;
                    double var29 = (this.noiseArray[((var10 + 1) * var9 + var11 + 1)
                            * var8 + var12 + 1] - var21)
                            * var13;

                    for (int var31 = 0; var31 < 8; ++var31) {
                        double var32 = 0.25D;
                        double var34 = var15;
                        double var36 = var17;
                        double var38 = (var19 - var15) * var32;
                        double var40 = (var21 - var17) * var32;

                        for (int var42 = 0; var42 < 4; ++var42) {
                            int var43 = var42 + var10 * 4 << 11
                                    | 0 + var11 * 4 << 7 | var12 * 8 + var31;
                            short var44 = 128;
                            var43 -= var44;
                            double var45 = 0.25D;
                            double var49 = (var36 - var34) * var45;
                            double var47 = var34 - var49;

                            for (int var51 = 0; var51 < 4; ++var51) {
                                if ((var47 += var49) > 0.0D) {
                                    par3ArrayOfByte[var43 += var44] = Blocks.STONE;
                                } else if (var12 * 8 + var31 < var6) {
                                    par3ArrayOfByte[var43 += var44] = Blocks.WATER;
                                } else {
                                    par3ArrayOfByte[var43 += var44] = Blocks.AIR;
                                }
                            }

                            var34 += var38;
                            var36 += var40;
                        }

                        var15 += var23;
                        var17 += var25;
                        var19 += var27;
                        var21 += var29;
                    }
                }
            }
        }
    }

    private double[] initializeNoiseField(double[] par1ArrayOfDouble, int par2,
            int par3, int par4, int par5, int par6, int par7) {
        if (par1ArrayOfDouble == null) {
            par1ArrayOfDouble = new double[par5 * par6 * par7];
        }

        if (this.parabolicField == null) {
            this.parabolicField = new float[25];

            for (int var8 = -2; var8 <= 2; ++var8) {
                for (int var9 = -2; var9 <= 2; ++var9) {
                    float var10 = 10.0F / (float) Math.sqrt((float) (var8
                            * var8 + var9 * var9) + 0.2F);
                    this.parabolicField[var8 + 2 + (var9 + 2) * 5] = var10;
                }
            }
        }

        double var44 = 684.412D;
        double var45 = 684.412D;
        this.noise5 = this.noiseGen5.generateNoiseOctaves(this.noise5, par2,
                par4, par5, par7, 1.121D, 1.121D, 0.5D);
        this.noise6 = this.noiseGen6.generateNoiseOctaves(this.noise6, par2,
                par4, par5, par7, 200.0D, 200.0D, 0.5D);
        this.noise3 = this.noiseGen3.generateNoiseOctaves(this.noise3, par2,
                par3, par4, par5, par6, par7, var44 / 80.0D, var45 / 160.0D,
                var44 / 80.0D);
        this.noise1 = this.noiseGen1.generateNoiseOctaves(this.noise1, par2,
                par3, par4, par5, par6, par7, var44, var45, var44);
        this.noise2 = this.noiseGen2.generateNoiseOctaves(this.noise2, par2,
                par3, par4, par5, par6, par7, var44, var45, var44);
        int var12 = 0;
        int var13 = 0;

        for (int var14 = 0; var14 < par5; ++var14) {
            for (int var15 = 0; var15 < par7; ++var15) {
                float var16 = 0.0F;
                float var17 = 0.0F;
                float var18 = 0.0F;
                byte var19 = 2;
                Surface var20 = this.biomesForGeneration[var14 + 2
                        + (var15 + 2) * (par5 + 5)];

                for (int var21 = -var19; var21 <= var19; ++var21) {
                    for (int var22 = -var19; var22 <= var19; ++var22) {
                        Surface var23 = this.biomesForGeneration[var14
                                + var21 + 2 + (var15 + var22 + 2) * (par5 + 5)];
                        float var24 = this.parabolicField[var21 + 2
                                + (var22 + 2) * 5]
                                / (var23.rootHeight + 2.0F);

                        if (var23.rootHeight > var20.rootHeight) {
                            var24 /= 2.0F;
                        }

                        // Vanilla 1.7.10 ChunkProviderGenerate (used by WorldProviderRS): var16 is
                        // heightVariation (positive scale divisor) and var17 is rootHeight (base elevation).
                        var16 += var23.heightVariation * var24;
                        var17 += var23.rootHeight * var24;
                        var18 += var24;
                    }
                }

                var16 /= var18;
                var17 /= var18;
                var16 = var16 * 0.9F + 0.1F;
                var17 = (var17 * 4.0F - 1.0F) / 8.0F;
                double var47 = this.noise6[var13] / 8000.0D;

                if (var47 < 0.0D) {
                    var47 = -var47 * 0.3D;
                }

                var47 = var47 * 3.0D - 2.0D;

                if (var47 < 0.0D) {
                    var47 /= 2.0D;

                    if (var47 < -1.0D) {
                        var47 = -1.0D;
                    }

                    var47 /= 1.4D;
                    var47 /= 2.0D;
                } else {
                    if (var47 > 1.0D) {
                        var47 = 1.0D;
                    }

                    var47 /= 8.0D;
                }

                ++var13;

                for (int var46 = 0; var46 < par6; ++var46) {
                    double var48 = (double) var17;
                    double var26 = (double) var16;
                    var48 += var47 * 0.2D;
                    var48 = var48 * (double) par6 / 16.0D;
                    double var28 = (double) par6 / 2.0D + var48 * 4.0D;
                    double var30 = 0.0D;
                    double var32 = ((double) var46 - var28) * 12.0D * 128.0D
                            / 128.0D / var26;

                    if (var32 < 0.0D) {
                        var32 *= 4.0D;
                    }

                    double var34 = this.noise1[var12] / 512.0D;
                    double var36 = this.noise2[var12] / 512.0D;
                    double var38 = (this.noise3[var12] / 10.0D + 1.0D) / 2.0D;

                    if (var38 < 0.0D) {
                        var30 = var34;
                    } else if (var38 > 1.0D) {
                        var30 = var36;
                    } else {
                        var30 = var34 + (var36 - var34) * var38;
                    }

                    var30 -= var32;

                    if (var46 > par6 - 4) {
                        double var40 = (double) ((float) (var46 - (par6 - 4)) / 3.0F);
                        var30 = var30 * (1.0D - var40) + -10.0D * var40;
                    }

                    par1ArrayOfDouble[var12] = var30;
                    ++var12;
                }
            }
        }

        return par1ArrayOfDouble;
    }
}
