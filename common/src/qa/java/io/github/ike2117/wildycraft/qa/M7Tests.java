package io.github.ike2117.wildycraft.qa;

import static io.github.ike2117.wildycraft.qa.QaContext.*;

import io.github.ike2117.wildycraft.block.RsPortalBlock;
import io.github.ike2117.wildycraft.config.WildycraftConfig;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import io.github.ike2117.wildycraft.world.GielinorBiomeLayers;
import io.github.ike2117.wildycraft.world.ModDimensions;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class M7Tests {
    static void creative(QaContext q) {
        q.input.openInventory();
        var natural = q.input.creativeTabItems("natural_blocks");
        check(natural.contains("wildycraft:tainted_earth") && natural.contains("wildycraft:basalt"), "terrain blocks");
        check(q.input.creativeTabItems("tools_and_utilities").contains("wildycraft:portal_activator"), "activator");
        q.input.creativeSearch("portal activator");
        q.screenshot("m7-creative.png");
        q.input.closeScreen();
    }

    static void portal(QaContext q) throws Exception {
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, QaSuite.FLOOR + 1, 2, "minecraft:crafting_table");
        q.input.aim(0, QaSuite.FLOOR + 1, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);
        M5Tests.craft(q, "m7-craft-activator.png", "wildycraft:portal_activator", 1,
                new String[]{"minecraft:paper 8", "minecraft:iron_sword 1"}, new int[][]{{1,2,3,4,6,7,8,9},{5}});
        q.input.closeScreen();
        q.gameMode(GameType.CREATIVE);
        var base = new BlockPos(0, QaSuite.FLOOR + 1, 4);
        q.server(() -> {
            var level = q.level();
            check(level.getServer().getLevel(ModDimensions.GIELINOR) != null, "Gielinor missing");
            for (Direction dir : new Direction[]{Direction.SOUTH, Direction.EAST}) {
                for (int i = -1; i <= 2; i++) for (int h = -1; h <= 3; h++) {
                    level.setBlockAndUpdate(base.relative(dir, i).above(h),
                            (i < 0 || i > 1 || h < 0 || h > 2 ? ModBlocks.DENSE_STONE.get() : Blocks.AIR).defaultBlockState());
                }
                var hand = InteractionHand.MAIN_HAND;
                var activator = ModItems.PORTAL_ACTIVATOR.get().getDefaultInstance();
                q.player().setItemInHand(hand, activator);
                var hit = new BlockHitResult(Vec3.atCenterOf(base.below()), Direction.UP, base.below(), false);
                check(activator.getItem().useOn(new UseOnContext(q.player(), hand, hit)).consumesAction(), "activate " + dir);
                check(activator.getCount() == 1 && activator.getDamageValue() == 0, "activator reusable");
                level.removeBlock(base.relative(dir, -1).above(3), false);
                check(level.getBlockState(base).getValue(BlockStateProperties.HORIZONTAL_AXIS) == dir.getAxis(), "corner");
                level.removeBlock(base.relative(dir, -1), false);
                for (int i = 0; i < 2; i++) for (int h = 0; h < 3; h++) {
                    check(level.isEmptyBlock(base.relative(dir, i).above(h)), "collapse " + dir);
                }
                if (dir == Direction.EAST) {
                    level.setBlockAndUpdate(base.west(), ModBlocks.DENSE_STONE.get().defaultBlockState());
                    check(RsPortalBlock.tryToCreatePortal(level, base), "reactivate");
                    level.removeBlock(base.east().above(), false);
                    check(level.isEmptyBlock(base) && level.isEmptyBlock(base.above(2)), "interior break");
                    check(RsPortalBlock.tryToCreatePortal(level, base), "reactivate after interior break");
                }
            }
        });
        q.cmd("tp @s 0.5 -60 0.5 0 0");
        q.ticks(12);
        q.screenshot("m7-portal-overworld.png");
        q.cmd("tp @s 0.5 -60 4.5");
        q.waitServer("portal entry", 600, () -> q.player().level().dimension() == ModDimensions.GIELINOR);
        q.ticks(25);
        var arrival = q.server(() -> q.player().blockPosition());
        var axis = q.server(() -> q.player().level().getBlockState(arrival).getValue(BlockStateProperties.HORIZONTAL_AXIS));
        q.gameMode(GameType.SPECTATOR);
        q.cmd(axis == Direction.Axis.X ? "tp @s ~ ~2 ~-5 0 23" : "tp @s ~-5 ~2 ~ -90 23");
        q.ticks(18);
        q.screenshot("m7-portal-gielinor.png");
        q.gameMode(GameType.CREATIVE);
        q.cmd("tp @s " + (arrival.getX() + 0.5) + " " + arrival.getY() + " " + (arrival.getZ() + 0.5));
        q.waitServer("portal return", 400, () -> q.player().level().dimension() == Level.OVERWORLD);
        var returned = q.server(() -> q.player().blockPosition());
        check(returned.distSqr(base) <= 1, "expected return to " + base + ", got " + returned);
    }

    // Use a different Overworld seed in focused runs so the same six sites also test the seed override.
    static void withCustomSeed(Runnable createWorld) throws java.io.IOException {
        var cfg = PlatformServices.INSTANCE.configDir().resolve("wildycraft.properties");
        String original = Files.readString(cfg);
        try {
            Files.writeString(cfg, "UseCustomSeed=true\nSeed=42\n");
            WildycraftConfig.load();
            createWorld.run();
        } finally {
            Files.writeString(cfg, original);
            WildycraftConfig.load();
        }
    }

    static void terrain(QaContext q) throws Exception {
        var cfg = PlatformServices.INSTANCE.configDir().resolve("wildycraft.properties");
        String original = Files.readString(cfg);
        try {
            Files.writeString(cfg, "UseCustomSeed=true\nSeed=Runescape\n");
            WildycraftConfig.load();
            var a = new GielinorBiomeLayers(WildycraftConfig.customSeed());
            var b = new GielinorBiomeLayers("Runescape".hashCode());
            var ids = new HashSet<Integer>();
            for (int i = -32; i <= 32; i++) {
                int[] first = a.sampleQuarterArea(i * 256, i * 81, 64, 64);
                check(Arrays.equals(first, b.sampleQuarterArea(i * 256, i * 81, 64, 64)), "fixed seed");
                for (int id : first) ids.add(id);
            }
            for (int i = 30; i < 36; i++) check(ids.contains(i), "missing biome " + i + " in " + ids);
        } finally {
            Files.writeString(cfg, original);
            WildycraftConfig.load();
        }
        generatedChunks(q);
        taint(q);
        q.gameMode(GameType.SPECTATOR);
        q.cmd("execute in wildycraft:gielinor run tp @s 0 87 0 0 42");
        q.ticks(40);
        q.screenshot("m7-biomes.png");
        q.cmd("execute in minecraft:overworld run tp @s 0.5 -60 0.5");
        q.gameMode(GameType.CREATIVE);
    }

    /** Interior samples located with the layer chain for the QA world's fixed seed 42. */
    private static void generatedChunks(QaContext q) {
        int[][] sites = {{0, 0}, {-11, -15}, {4, -34}, {-43, -2}, {-28, -29}, {0, -62}};
        var tops = java.util.List.of(ModBlocks.GIELINOR_SOIL.get(), ModBlocks.GIELINOR_SAND.get(), ModBlocks.ASH.get(),
                Blocks.SNOW_BLOCK, ModBlocks.TAINTED_EARTH.get(), ModBlocks.BASALT.get());
        var ores = java.util.Map.of(ModBlocks.ADAMANTITE_ORE.get(), 40, ModBlocks.MITHRIL_ORE.get(), 60,
                ModBlocks.RUNITE_ORE.get(), 20);
        var found = new HashSet<net.minecraft.world.level.block.Block>();
        for (int i = 0; i < sites.length; i++) {
            var site = sites[i];
            var top = tops.get(i);
            boolean forest = i == 0;
            boolean giant = i == 2 || i == 4 || i == 5;
            q.server(() -> {
                var level = q.level().getServer().getLevel(ModDimensions.GIELINOR);
                boolean surface = false, tree = false;
                var pos = new BlockPos.MutableBlockPos();
                for (int n = 0; n < 9; n++) {
                    int cx = site[0] + n % 3, cz = site[1] + n / 3;
                    var chunk = level.getChunk(cx, cz);
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 128; y++) {
                        var block = chunk.getBlockState(pos.set(cx * 16 + x, y, cz * 16 + z)).getBlock();
                        surface |= block == top;
                        tree |= forest ? block == Blocks.OAK_LOG || block == ModBlocks.MAGIC_WOOD.get()
                                : block == ModBlocks.BLOOD_WOOD.get();
                        var ceiling = ores.get(block);
                        if (ceiling != null) {
                            check(y < ceiling, block + " too high at " + pos);
                            found.add(block);
                        }
                    }
                    if (surface && (!(forest || giant) || tree)) break;
                }
                check(surface, "missing surface " + top);
                check(!(forest || giant) || tree, "missing tree on " + top);
            });
        }
        // ChunkProviderRS uses 16 octaves for surface thickness. The filler near spawn on seed 42
        // reaches bedrock. At (-120256, -3232) there is forest with stone for WorldGenRSMinable to replace.
        q.server(() -> {
            var level = q.level().getServer().getLevel(ModDimensions.GIELINOR);
            var pos = new BlockPos.MutableBlockPos();
            for (int cx = -7516; cx < -7512; cx++) {
                var chunk = level.getChunk(cx, -202);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 128; y++) {
                    var block = chunk.getBlockState(pos.set(cx * 16 + x, y, -3232 + z)).getBlock();
                    if (ores.containsKey(block)) {
                        check(y < ores.get(block), block + " too high at " + pos);
                        found.add(block);
                    }
                }
            }
        });
        check(found.containsAll(ores.keySet()), "missing ore, found " + found);
        q.server(() -> {
            for (var section : q.level().getChunk(0, 0).getSections()) {
                check(!section.maybeHas(state -> ores.containsKey(state.getBlock())), "Gielinor ore in Overworld");
            }
        });
    }

    private static void taint(QaContext q) {
        q.cmd("fill 1 -60 1 7 -57 6 minecraft:glass outline",
                "fill 2 -60 2 6 -60 5 minecraft:air",
                "fill 2 -61 2 6 -61 5 wildycraft:tainted_earth",
                "summon minecraft:cow 3.5 -60.0625 3.5",
                "summon minecraft:skeleton_horse 5.5 -60.0625 3.5 {Health:2.0f}");
        var mobs = q.server(() -> q.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(2, -62, 2, 7, -57, 6)));
        var cow = mobs.stream().filter(m -> m.getType() == net.minecraft.world.entity.EntityType.COW).findFirst().orElseThrow();
        var horse = mobs.stream().filter(m -> m.getType() == net.minecraft.world.entity.EntityType.SKELETON_HORSE).findFirst().orElseThrow();
        q.waitServer("taint damage", 30, () -> cow.getHealth() < cow.getMaxHealth());
        q.waitServer("taint healing", 300, () -> horse.getHealth() > 2);
        q.discardMobs();
    }

    private static long time(QaContext q) {
        //? if >=26.1 {
        return q.level().clockManager().getTotalTicks(q.level().dimensionType().defaultClock().orElseThrow()) % 24000;
        //?} else {
        /*return q.level().getDayTime() % 24000;
        *///?}
    }

    private static boolean hasSpawn(QaContext q) {
        //? if >=26.1 {
        var config = q.player().getRespawnConfig();
        return config != null && config.respawnData().dimension() == ModDimensions.GIELINOR;
        //?} else {
        /*return q.player().getRespawnPosition() != null && q.player().getRespawnDimension() == ModDimensions.GIELINOR;
        *///?}
    }

    private static void respawn(QaContext q, boolean atBed) {
        q.gameMode(GameType.SURVIVAL);
        q.ticks(65);
        var before = q.client(() -> q.mc.player);
        q.cmd("kill @s");
        q.waitClient("death", 100, () -> q.mc.player.isDeadOrDying());
        q.client(() -> q.mc.player.respawn());
        q.waitClient("respawn", 300, () -> q.mc.player != null && q.mc.player != before
                && q.mc.player.isAlive() && q.mc.screen == null);
        q.waitServer("respawn dimension", 100, () -> q.player().level().dimension()
                == (atBed ? ModDimensions.GIELINOR : Level.OVERWORLD));
        if (atBed) check(q.server(() -> q.player().blockPosition().distSqr(new BlockPos(0, 150, 3)) < 16), "bed position");
        q.gameMode(GameType.CREATIVE);
    }

    static void sleepSpawn(QaContext q) throws Exception {
        var cfg = PlatformServices.INSTANCE.configDir().resolve("wildycraft.properties");
        String original = Files.readString(cfg);
        try {
            q.server(() -> {
                var level = q.level().getServer().getLevel(ModDimensions.GIELINOR);
                for (int x = -4; x <= 4; x++) for (int z = -4; z <= 5; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, 149, z), Blocks.STONE.defaultBlockState());
                }
                var bed = Blocks.RED_BED.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                level.setBlock(new BlockPos(0, 150, 2), bed.setValue(BlockStateProperties.BED_PART,
                        net.minecraft.world.level.block.state.properties.BedPart.FOOT), 18);
                level.setBlockAndUpdate(new BlockPos(0, 150, 3), bed.setValue(BlockStateProperties.BED_PART,
                        net.minecraft.world.level.block.state.properties.BedPart.HEAD));
            });
            q.cmd("execute in wildycraft:gielinor run tp @s 0.5 150 0.5 0 0");
            q.ticks(25);
            q.gameRule("doDaylightCycle", true);
            for (boolean enabled : new boolean[]{false, true}) {
                Files.writeString(cfg, "EnableRunescapeSleeping=" + enabled + "\nEnableRunescapeSpawning=true\n");
                WildycraftConfig.load();
                q.cmd("time set 15000", "tp @s 0.5 150 0.5 0 0");
                q.ticks(8);
                q.input.aimInside(0, 150, 2, 0.3);
                q.input.use();
                q.waitServer("sleeping", 40, () -> q.player().isSleeping());
                check(q.server(() -> hasSpawn(q)), "bed sets Gielinor spawn");
                q.waitServer("wake up", 180, () -> !q.player().isSleeping());
                long day = q.server(() -> time(q));
                check(enabled ? day < 1000 : day >= 15000, "sleep=" + enabled + " time=" + day);
            }
            respawn(q, true);
            Files.writeString(cfg, "EnableRunescapeSpawning=false\n");
            WildycraftConfig.load();
            respawn(q, false);
            q.cmd("execute in wildycraft:gielinor run tp @s 0.5 150 0.5 0 0");
            q.ticks(20);
            q.cmd("spawnpoint @s 1 150 1");
            check(q.server(() -> !hasSpawn(q)), "disabled spawn rejected");
            q.ticks(10);
            q.input.aimInside(0, 150, 2, 0.3);
            q.input.use();
            check(q.server(() -> !q.player().level().getBlockState(new BlockPos(0, 150, 2)).is(Blocks.RED_BED)), "bed explosion");
        } finally {
            Files.writeString(cfg, original);
            WildycraftConfig.load();
            q.gameRule("doDaylightCycle", false);
            q.cmd("execute in minecraft:overworld run tp @s 0.5 -60 0.5");
        }
    }
}
