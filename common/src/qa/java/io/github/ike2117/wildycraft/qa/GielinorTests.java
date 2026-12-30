package io.github.ike2117.wildycraft.qa;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Gielinor's real underground against what Minecraft 1.6.4's own code dug, plus a cave screenshot. */
final class GielinorTests {
    /** Half the width, in chunks, of the real underground that is inspected. */
    private static final int SAMPLE = 5;
    /** The first chunk to the west and the north of the origin that is inspected. No cave is dug below Lumbridge, so this is beyond its castle and bridge. */
    private static final int FROM = -24;
    private static final int LOWEST_AIR = 11;
    private static final int HIGHEST = 48;
    private static final int SLICE = 24;
    private static final int PIXELS = 3;

    private GielinorTests() {
    }

    /** What generated chunks look like underground, next to 1.6.4's caves for the same seed. */
    static void underground(QaContext q) throws Exception {
        int width = SAMPLE * 2 * 16;
        BufferedImage image = new BufferedImage(width * PIXELS, (width + 128) * PIXELS, BufferedImage.TYPE_INT_RGB);
        Tally tally = new Tally();
        for (int chunkX = FROM; chunkX < FROM + 2 * SAMPLE; chunkX++) {
            for (int chunkZ = FROM; chunkZ < FROM + 2 * SAMPLE; chunkZ++) {
                GielinorAtlasTests.StoneChunk classic = new GielinorAtlasTests.StoneChunk(chunkX, chunkZ);
                classic.caves(GielinorMap.SEED);
                // The game gives each carver of a biome its own seed. Ravines come second.
                classic.ravines(GielinorMap.SEED + 1);
                int x = chunkX;
                int z = chunkZ;
                q.server(() -> inspect(GielinorMap.level(q).getChunk(x, z), classic, tally, image));
            }
        }
        q.writeImage("gielinor-cave-slice.png", image);
        tally.check(q);
        cavePicture(q, tally.roomiest);
    }

    private static final class Tally {
        private int classicAir;
        private int stillOpen;
        private int stillDry;
        private int flooded;
        private int burning;
        private int classicSolid;
        private int newlyOpen;
        private int classicLava;
        private int stillLava;
        private int bedrockHoles;
        private int mostSpace;
        private BlockPos roomiest = BlockPos.ZERO;
        private final Map<String, Integer> blocks = new TreeMap<>();

        void check(QaContext q) {
            double open = 100.0 * stillOpen / classicAir;
            double extra = 100.0 * newlyOpen / classicSolid;
            double lava = 100.0 * stillLava / classicLava;
            double dry = 100.0 * stillDry / classicAir;
            double wet = 100.0 * flooded / classicAir;
            q.note(String.format(Locale.ROOT, "%.2f%% of 1.6.4's cave air is air, %.2f%% water and %.2f%% lava", dry, wet,
                    100.0 * burning / classicAir));
            QaContext.check(dry > 97, "only " + dry + "% of 1.6.4's caves for this seed are dry");
            QaContext.check(wet < 1, wet + "% of the caves are flooded");
            q.note(String.format(Locale.ROOT, "%.2f%% of 1.6.4's caves are there, and %.3f%% more of the rest is open; "
                    + "%.1f%% of the lava", open, extra, lava));
            QaContext.check(open > 97, "only " + open + "% of 1.6.4's caves for this seed are there");
            QaContext.check(extra < 1, extra + "% of what 1.6.4 left solid is open");
            QaContext.check(lava > 95, "only " + lava + "% of 1.6.4's cave lava is there");
            QaContext.equal(bedrockHoles, 0, "holes in the bottom of the world");
            for (String ore : List.of("minecraft:coal_ore", "minecraft:iron_ore", "minecraft:gold_ore", "minecraft:redstone_ore",
                    "minecraft:lapis_ore", "minecraft:diamond_ore", "minecraft:copper_ore", "wildycraft:mithril_ore",
                    "wildycraft:adamantite_ore", "wildycraft:runite_ore")) {
                QaContext.check(blocks.getOrDefault(ore, 0) > 0, "no " + ore + " underground");
            }
            QaContext.check(!blocks.containsKey("minecraft:deepslate"), "deepslate underground");
        }
    }

    private static void inspect(LevelChunk chunk, GielinorAtlasTests.StoneChunk classic, Tally tally, BufferedImage image) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int blockX = classic.minBlockX() + x;
                int blockZ = classic.minBlockZ() + z;
                tally.bedrockHoles += chunk.getBlockState(pos.set(blockX, 0, blockZ)).is(Blocks.BEDROCK) ? 0 : 1;
                for (int y = 5; y < HIGHEST; y++) {
                    compare(chunk.getBlockState(pos.set(blockX, y, blockZ)), classic.at(x, y, z), y, tally);
                }
                draw(chunk, classic, x, z, image);
            }
        }
        int space = 0;
        for (BlockPos near : BlockPos.betweenClosed(5, 20, 5, 11, 25, 11)) {
            space += chunk.getBlockState(near).isAir() ? 1 : 0;
        }
        if (space > tally.mostSpace) {
            tally.mostSpace = space;
            tally.roomiest = new BlockPos(classic.minBlockX() + 8, 22, classic.minBlockZ() + 8);
        }
    }

    private static void compare(BlockState state, byte classic, int y, Tally tally) {
        tally.blocks.merge(QaContext.id(state), 1, Integer::sum);
        if (classic == GielinorAtlasTests.LAVA) {
            tally.classicLava++;
            tally.stillLava += state.is(Blocks.LAVA) || state.is(Blocks.OBSIDIAN) ? 1 : 0;
        }
        if (y < LOWEST_AIR) {
            return;
        }
        // Springs and lakes run into caves after they were dug.
        boolean open = state.isAir() || !state.getFluidState().isEmpty();
        if (classic == 0) {
            tally.classicAir++;
            tally.stillOpen += open ? 1 : 0;
            tally.stillDry += state.isAir() ? 1 : 0;
            tally.flooded += state.is(Blocks.WATER) ? 1 : 0;
            tally.burning += state.is(Blocks.LAVA) ? 1 : 0;
        } else {
            tally.classicSolid++;
            tally.newlyOpen += open ? 1 : 0;
        }
    }

    /** Above, the layer at {@link #SLICE} from above. Below, a cut from west to east through its middle. */
    private static void draw(LevelChunk chunk, GielinorAtlasTests.StoneChunk classic, int x, int z, BufferedImage image) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int blockX = classic.minBlockX() + x;
        int blockZ = classic.minBlockZ() + z;
        int width = SAMPLE * 2 * 16;
        int column = blockX - FROM * 16;
        int row = blockZ - FROM * 16;
        dot(image, column, row, color(chunk.getBlockState(pos.set(blockX, SLICE, blockZ))));
        if (row == width / 2) {
            for (int y = 0; y < 128; y++) {
                dot(image, column, width + 127 - y, color(chunk.getBlockState(pos.set(blockX, y, blockZ))));
            }
        }
    }

    private static int color(BlockState state) {
        if (state.isAir()) {
            return 0x101010;
        }
        if (state.is(Blocks.LAVA)) {
            return 0xFF6010;
        }
        if (state.is(Blocks.WATER)) {
            return 0x3060FF;
        }
        String id = QaContext.id(state);
        if (id.endsWith("_ore")) {
            return id.startsWith("wildycraft") ? 0x40C0C0 : 0xE0C040;
        }
        return state.is(Blocks.STONE) ? 0x808080 : state.is(Blocks.BEDROCK) ? 0x303030 : 0x9A7A5A;
    }

    private static void dot(BufferedImage image, int x, int y, int color) {
        for (int dx = 0; dx < PIXELS; dx++) {
            for (int dy = 0; dy < PIXELS; dy++) {
                image.setRGB(x * PIXELS + dx, y * PIXELS + dy, color);
            }
        }
    }

    private static void cavePicture(QaContext q, BlockPos room) {
        // A ravine can be over 100 blocks long, and where its end is not loaded the sky shows.
        try (GielinorVisit visit = new GielinorVisit(q, 7)) {
            q.gameMode(GameType.SPECTATOR);
            visit.go(room.getX() + 0.5, room.getY(), room.getZ() + 0.5, 30, 5);
            // After the journey, on which 1.20.1 loses effects on the client.
            q.cmd("effect give @s minecraft:night_vision 600 0 true");
            q.waitClient("Night Vision", 40, () -> q.mc.player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION));
            q.ticks(3);
            q.screenshot("gielinor-cave.png");
        }
    }
}
