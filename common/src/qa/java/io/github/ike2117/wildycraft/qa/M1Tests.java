package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Milestone 1: core metals (PORTING.md, first milestone). */
final class M1Tests {
    static final String[] METALS = {"mithril", "adamant", "rune"};
    static final Map<String, String> ORES = Map.of("mithril", "mithril_ore", "adamant", "adamantite_ore", "rune", "runite_ore");
    /** Crafting table menu: result 0, grid 1-9, hotbar 37-45. */
    static final int CRAFT_HOTBAR = 37;

    private M1Tests() {
    }

    /** The nine metal items in the Wildycraft creative tab and in search, with their names. */
    static void creative(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.input.openInventory();
        Map<String, String> names = Map.of("mithril_ore", "Mithril Ore", "adamantite_ore", "Adamantite Ore",
                "runite_ore", "Runite Ore", "mithril_block", "Block of Mithril", "adamant_block", "Block of Adamant",
                "rune_block", "Block of Rune", "mithril_bar", "Mithril Bar", "adamant_bar", "Adamant Bar",
                "rune_bar", "Rune Bar");
        List<String> found = new ArrayList<>();
        for (String text : new String[]{"mithril", "adamant", "rune", "runite"}) {
            List<String> results = q.input.creativeSearch(text);
            names.forEach((id, name) -> {
                if (name.toLowerCase().contains(text) && results.contains("wildycraft:" + id) && !found.contains(id)) {
                    found.add(id);
                }
            });
        }
        QaContext.equal(found.size(), 9, "metal items found by name search (" + found + ")");
        names.forEach((id, name) -> QaContext.equal(q.server(() -> new ItemStack(BuiltInRegistries.ITEM.stream()
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).toString().equals("wildycraft:" + id))
                .findFirst().orElseThrow()).getHoverName().getString()), name, "name of " + id));
        // The mod adds them to the vanilla tabs closest to their 1.7.10 tabs.
        Map<String, List<String>> tabs = Map.of("natural_blocks", List.of("mithril_ore", "adamantite_ore", "runite_ore"),
                "building_blocks", List.of("mithril_block", "adamant_block", "rune_block"),
                "ingredients", List.of("mithril_bar", "adamant_bar", "rune_bar"));
        tabs.forEach((tab, ids) -> {
            List<String> items = q.input.creativeTabItems(tab);
            for (String id : ids) {
                QaContext.check(items.contains("wildycraft:" + id), "creative tab " + tab + " lacks " + id);
            }
        });
        q.input.creativeSearch("mithril");
        q.note("9 metal items found by name search, with their names, and listed in their creative tabs");
        q.screenshot("m1-creative.png");
    }

    /** Places the six blocks with right clicks and shows them. */
    static void blocks(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        String[] blocks = {"mithril_ore", "adamantite_ore", "runite_ore", "mithril_block", "adamant_block", "rune_block"};
        for (int i = 0; i < blocks.length; i++) {
            int x = -3 + i;
            q.input.hold("wildycraft:" + blocks[i]);
            q.input.aim(x, QaSuite.FLOOR, 3, Direction.UP);
            q.input.use();
            QaContext.equal(q.block(x, QaSuite.FLOOR + 1, 3), "wildycraft:" + blocks[i], "block placed at x=" + x);
        }
        q.input.hold("minecraft:air");
        q.input.moveTo(0.0, -60, -1.5);
        q.client(() -> {
            q.mc.player.setYRot(0);
            q.mc.player.setXRot(25);
        });
        q.note("placed " + String.join(", ", blocks) + " by right click");
        q.screenshot("m1-blocks.png");
    }

    /** Survival mining below and at each ore's minimum pickaxe, and storage blocks with a wooden pickaxe. */
    static void mining(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        Object[][] cases = {
                {"mithril_ore", "stone_pickaxe", false}, {"mithril_ore", "iron_pickaxe", true},
                {"adamantite_ore", "iron_pickaxe", false}, {"adamantite_ore", "diamond_pickaxe", true},
                {"runite_ore", "iron_pickaxe", false}, {"runite_ore", "diamond_pickaxe", true},
                {"mithril_block", "wooden_pickaxe", true}, {"adamant_block", "wooden_pickaxe", true},
                {"rune_block", "wooden_pickaxe", true}};
        List<String> results = new ArrayList<>();
        for (Object[] c : cases) {
            String block = "wildycraft:" + c[0];
            String tool = "minecraft:" + c[1];
            boolean drops = (Boolean) c[2];
            q.setblock(0, -60, 2, block);
            q.input.hold(tool);
            // Efficiency V only shortens the hold; whether the tool can harvest is unchanged.
            q.cmd("enchant @s minecraft:efficiency 5");
            int ticks = q.input.mine(0, -60, 2, Direction.NORTH, 400);
            List<String> dropped = q.droppedItems(0, -60, 2, 1.5);
            QaContext.equal(dropped, drops ? List.of("1x " + block) : List.of(), c[0] + " mined with " + c[1]);
            results.add(c[0] + "/" + c[1] + (drops ? " drops" : " nothing") + " (" + ticks + " ticks)");
            q.clearDrops();
        }
        q.note(String.join(", ", results));
    }

    /** Each ore smelts into one bar and 1 XP in a furnace; a blast furnace rejects it. */
    static void smelting(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        for (int i = 0; i < METALS.length; i++) {
            int x = 2 * i;
            q.setblock(x, -60, 2, "minecraft:furnace[facing=north]");
            q.cmd("item replace block " + x + " -60 2 container.0 with wildycraft:" + ORES.get(METALS[i]),
                    "item replace block " + x + " -60 2 container.1 with minecraft:coal");
        }
        q.setblock(-2, -60, 2, "minecraft:blast_furnace[facing=north]");
        q.cmd("item replace block -2 -60 2 container.0 with wildycraft:mithril_ore",
                "item replace block -2 -60 2 container.1 with minecraft:coal");
        for (int i = 0; i < METALS.length; i++) {
            int x = 2 * i;
            String bar = "wildycraft:" + METALS[i] + "_bar";
            q.waitServer(bar + " from the furnace", 300, () -> QaContext.id(container(q, x, -60, 2).getItem(2)).equals(bar));
            QaContext.equal(containerItem(q, x, -60, 2, 2).getCount(), 1, bar + " count");
            QaContext.check(containerItem(q, x, -60, 2, 0).isEmpty(), ORES.get(METALS[i]) + " left in the furnace");
        }
        ItemStack blastInput = containerItem(q, -2, -60, 2, 0);
        ItemStack blastOutput = containerItem(q, -2, -60, 2, 2);
        QaContext.equal(QaContext.describe(blastInput), "1x wildycraft:mithril_ore", "blast furnace input after 200+ ticks");
        QaContext.check(blastOutput.isEmpty(), "blast furnace produced " + QaContext.describe(blastOutput));

        // Take the mithril bar out by shift-clicking the result slot; the furnace pays out the recipe's experience.
        q.input.aim(0, -60, 2, Direction.NORTH);
        q.input.openContainer(FurnaceScreen.class);
        q.input.quickMove(2);
        q.input.closeScreen();
        q.waitServer("1 experience point", 100, () -> q.player().totalExperience == 1);
        QaContext.equal(q.count("wildycraft:mithril_bar"), 1, "mithril bars taken (inventory " + q.inventory()
                + ", furnace output " + QaContext.describe(containerItem(q, 0, -60, 2, 2)) + ")");
        q.note("3 ores smelted into 1 bar each, mithril paid 1 XP, blast furnace kept the ore");
    }

    /** A container block entity's live contents; call on the server thread or through a server(...) wrapper. */
    static Container container(QaContext q, int x, int y, int z) {
        return (Container) q.level().getBlockEntity(new BlockPos(x, y, z));
    }

    /** A copy of a container slot, read on the server. */
    static ItemStack containerItem(QaContext q, int x, int y, int z, int slot) {
        return q.server(() -> container(q, x, y, z).getItem(slot).copy());
    }

    /** Packs nine bars into a storage block and unpacks it in a crafting table; mixed metals do not craft. */
    static void crafting(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, -60, 2, "minecraft:crafting_table");
        q.input.aim(0, -60, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);
        for (String metal : METALS) {
            String bar = "wildycraft:" + metal + "_bar";
            String block = "wildycraft:" + metal + "_block";
            q.clearInventory();
            q.cmd("item replace entity @s hotbar.0 with " + bar + " 9");
            q.input.waitMenuItem(CRAFT_HOTBAR, bar, 9);
            q.input.distribute(CRAFT_HOTBAR, 1, 2, 3, 4, 5, 6, 7, 8, 9);
            q.input.waitMenuItem(0, block, 1);
            q.screenshot("m1-" + metal + "-storage.png");
            q.input.quickMove(0);
            q.input.settle();
            QaContext.equal(q.count(block), 1, metal + " blocks after packing");
            QaContext.equal(q.count(bar), 0, metal + " bars after packing");

            q.cmd("item replace entity @s hotbar.1 with " + block);
            q.input.waitMenuItem(CRAFT_HOTBAR + 1, block, 1);
            q.input.distribute(CRAFT_HOTBAR + 1, 5);
            q.input.waitMenuItem(0, bar, 9);
            q.screenshot("m1-" + metal + "-bars.png");
            q.input.quickMove(0);
            q.input.settle();
            QaContext.equal(q.count(bar), 9, metal + " bars after unpacking");
            QaContext.equal(q.count(block), 1, metal + " blocks after unpacking");
        }
        // Eight mithril bars and one adamant bar fill the grid but make nothing.
        q.clearInventory();
        q.cmd("item replace entity @s hotbar.0 with wildycraft:mithril_bar 8",
                "item replace entity @s hotbar.1 with wildycraft:adamant_bar");
        q.input.waitMenuItem(CRAFT_HOTBAR + 1, "wildycraft:adamant_bar", 1);
        q.input.distribute(CRAFT_HOTBAR, 1, 2, 3, 4, 6, 7, 8, 9);
        q.input.distribute(CRAFT_HOTBAR + 1, 5);
        q.input.waitMenuItem(5, "wildycraft:adamant_bar", 1);
        q.input.settle();
        QaContext.check(q.input.menuItem(0).isEmpty(), "mixed bars crafted " + QaContext.describe(q.input.menuItem(0)));
        q.input.closeScreen();
        QaContext.equal(q.count("wildycraft:mithril_bar"), 8, "mithril bars returned from the grid");
        QaContext.equal(q.count("wildycraft:adamant_bar"), 1, "adamant bar returned from the grid");
        QaContext.equal(q.count("wildycraft:mithril_block"), 0, "mithril blocks from mixed bars");
        q.note("packed and unpacked mithril, adamant and rune; 8 mithril + 1 adamant made nothing");
    }

    /** Placed blocks, a chest and the player's inventory survive leaving and reopening the world. */
    static void persistence(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        String[] blocks = {"mithril_ore", "adamantite_ore", "runite_ore", "mithril_block", "adamant_block", "rune_block"};
        for (int i = 0; i < blocks.length; i++) {
            q.setblock(-3 + i, -60, 4, "wildycraft:" + blocks[i]);
        }
        q.setblock(-4, -60, 4, "minecraft:chest");
        q.cmd("item replace block -4 -60 4 container.0 with wildycraft:rune_bar 64",
                "item replace block -4 -60 4 container.1 with wildycraft:mithril_bar 9",
                "item replace entity @s hotbar.0 with wildycraft:adamant_bar 32",
                "item replace entity @s hotbar.1 with wildycraft:runite_ore 5");
        q.input.settle();

        q.client(() -> QaCompat.leaveWorld(q.mc));
        q.waitClient("title screen", 1200, () -> q.mc.level == null && q.mc.getSingleplayerServer() == null
                && q.mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen);
        q.client(() -> QaCompat.openWorld(q.mc, QaSuite.WORLD));
        q.waitClient("the world to load again", 1200, () -> q.mc.player != null && q.mc.level != null
                && q.mc.getSingleplayerServer() != null && q.mc.screen == null);

        for (int i = 0; i < blocks.length; i++) {
            QaContext.equal(q.block(-3 + i, -60, 4), "wildycraft:" + blocks[i], "block after reload");
        }
        QaContext.equal(QaContext.describe(containerItem(q, -4, -60, 4, 0)), "64x wildycraft:rune_bar", "chest slot 0");
        QaContext.equal(QaContext.describe(containerItem(q, -4, -60, 4, 1)), "9x wildycraft:mithril_bar", "chest slot 1");
        QaContext.equal(QaContext.describe(q.slot(0)), "32x wildycraft:adamant_bar", "hotbar 0");
        QaContext.equal(QaContext.describe(q.slot(1)), "5x wildycraft:runite_ore", "hotbar 1");
        q.input.moveTo(-0.5, -60, 0.5);
        q.client(() -> {
            q.mc.player.setYRot(0);
            q.mc.player.setXRot(30);
        });
        q.note("6 blocks, chest stacks and hotbar stacks survived leaving and reopening the world");
        q.screenshot("m1-restored.png");
    }
}
