package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Milestone 3: terrain blocks, farming, trees, leaves, Bird's Nest, recipes and smelting (PORTING.md, third milestone). */
final class M3Tests {
    private static final int FLOOR = QaSuite.FLOOR;

    private static final Set<String> NEST_REWARDS = Set.of(
            "minecraft:egg", "minecraft:wheat_seeds", "minecraft:pumpkin_seeds", "minecraft:melon_seeds",
            "minecraft:gold_nugget", "wildycraft:sapphire_ring", "minecraft:golden_apple", "wildycraft:diamond_ring");

    private M3Tests() {
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.stream()
                .filter(i -> BuiltInRegistries.ITEM.getKey(i).toString().equals(id))
                .findFirst()
                .orElseThrow(() -> new QaContext.QaFailure("unknown item " + id));
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.stream()
                .filter(b -> BuiltInRegistries.BLOCK.getKey(b).toString().equals(id))
                .findFirst()
                .orElseThrow(() -> new QaContext.QaFailure("unknown block " + id));
    }

    private static int brokenIronHoes(QaContext q) {
        return q.server(() -> q.player().getStats().getValue(Stats.ITEM_BROKEN.get(Items.IRON_HOE)));
    }

    private static void holdDamaged(QaContext q, InteractionHand hand, Item tool, int damage) {
        q.server(() -> {
            ItemStack stack = new ItemStack(tool);
            stack.setDamageValue(damage);
            q.player().setItemInHand(hand, stack);
            q.player().containerMenu.broadcastChanges();
        });
        q.waitClient("client to hold " + BuiltInRegistries.ITEM.getKey(tool) + " at damage " + damage, 40, () -> {
            ItemStack stack = q.mc.player.getItemInHand(hand);
            return stack.is(tool) && stack.getDamageValue() == damage;
        });
    }

    private static ItemStack hand(QaContext q, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? q.mainHand() : q.offhand();
    }

    private static int countBlocks(QaContext q, int x1, int y1, int z1, int x2, int y2, int z2, String id) {
        return q.server(() -> {
            int total = 0;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = x1; x <= x2; x++) {
                for (int y = y1; y <= y2; y++) {
                    for (int z = z1; z <= z2; z++) {
                        pos.set(x, y, z);
                        if (QaContext.id(q.level().getBlockState(pos)).equals(id)) {
                            total++;
                        }
                    }
                }
            }
            return total;
        });
    }

    /** Terrain blocks placed in a row (with tinted leaves and transparent sapling), hotbar, inventory and creative names. */
    static void scene(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        Map<String, String> names = new LinkedHashMap<>();
        names.put("dense_stone", "Dense Cobblestone");
        names.put("gielinor_soil", "Gielinor Soil");
        names.put("gielinor_sand", "Gielinor Sand");
        names.put("ash", "Ash");
        names.put("blood_wood", "Blood Wood");
        names.put("magic_wood", "Magic Wood");
        names.put("magic_leaves", "Magic Leaves");
        names.put("magic_sapling", "Magic Sapling");
        names.put("magic_planks", "Magic Wood Planks");
        names.put("magic_stick", "Magic Wood Stick");
        names.put("birds_nest", "Bird's Nest");
        names.put("sapphire_ring", "Sapphire Ring");
        names.put("diamond_ring", "Diamond Ring");

        q.input.openInventory();
        for (String term : new String[]{"gielinor", "magic", "blood", "dense", "ash", "nest", "ring"}) {
            List<String> results = q.input.creativeSearch(term);
            names.forEach((id, name) -> {
                if (name.toLowerCase(Locale.ROOT).contains(term)) {
                    QaContext.check(results.contains("wildycraft:" + id),
                            "creative search '" + term + "' misses wildycraft:" + id);
                }
            });
        }
        q.input.closeScreen();
        names.forEach((id, name) -> QaContext.equal(
                q.server(() -> new ItemStack(item("wildycraft:" + id)).getHoverName().getString()),
                name, "name of " + id));
        QaContext.equal(
                q.server(() -> new ItemStack(item("wildycraft:gielinor_farmland")).getHoverName().getString()),
                "Gielinor Farmland", "name of gielinor_farmland");

        String[] placed = {
                "wildycraft:magic_leaves[persistent=true]", "wildycraft:magic_sapling", "wildycraft:magic_wood",
                "wildycraft:blood_wood", "wildycraft:magic_planks", "wildycraft:gielinor_soil",
                "wildycraft:gielinor_sand", "wildycraft:gielinor_farmland[moisture=7]", "wildycraft:ash",
                "wildycraft:dense_stone"
        };
        for (int i = 0; i < placed.length; i++) {
            int x = -5 + i + (i >= 5 ? 1 : 0);
            if (placed[i].contains("sapling") || placed[i].contains("leaves")) {
                q.setblock(x, FLOOR, 4, "wildycraft:gielinor_soil");
            }
            q.setblock(x, FLOOR + 1, 4, placed[i]);
        }
        q.setblock(-5, FLOOR + 2, 4, "wildycraft:magic_leaves[persistent=true]");
        q.input.moveTo(0.5, -58, -1.5);
        q.client(() -> {
            q.mc.player.setYRot(0);
            q.mc.player.setXRot(20);
        });
        q.screenshot("m3-scene.png");

        String[] hotbar = {
                "magic_leaves", "magic_sapling", "magic_wood", "blood_wood", "magic_planks",
                "gielinor_soil", "gielinor_sand", "magic_stick", "birds_nest"
        };
        for (int i = 0; i < hotbar.length; i++) {
            q.cmd("item replace entity @s hotbar." + i + " with wildycraft:" + hotbar[i]);
        }
        q.cmd("item replace entity @s weapon.offhand with wildycraft:knife",
                "item replace entity @s inventory.0 with wildycraft:ash",
                "item replace entity @s inventory.1 with wildycraft:dense_stone");
        q.input.settle();
        q.screenshot("m3-hotbar.png");
        q.input.openInventory();
        q.screenshot("m3-inventory.png");
        q.input.closeScreen();
        q.note("13 creative M3 entries + gielinor_farmland names verified; scene, hotbar and inventory captured");
    }

    /** Hoe durability (2 on Gielinor Soil, 1 on dirt, 0 in Creative/blocked), last-use 1 & 2, offhand and Unbreaking III. */
    static void hoes(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.input.moveTo(0.5, -60, 0.5);
        List<String> notes = new ArrayList<>();

        for (String hoe : new String[]{"minecraft:iron_hoe", "wildycraft:mithril_hoe", "wildycraft:rune_hoe"}) {
            q.clearInventory();
            q.setblock(0, FLOOR, 2, "wildycraft:gielinor_soil");
            q.input.hold(hoe);
            q.input.aim(0, FLOOR, 2, Direction.UP);
            q.input.use();
            QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", hoe + " on gielinor_soil");
            QaContext.equal(q.mainHand().getDamageValue(), 2, hoe + " wear on gielinor_soil");

            q.clearInventory();
            q.setblock(0, FLOOR, 2, "minecraft:dirt");
            q.input.hold(hoe);
            q.input.aim(0, FLOOR, 2, Direction.UP);
            q.input.use();
            QaContext.equal(q.block(0, FLOOR, 2), "minecraft:farmland", hoe + " on dirt");
            QaContext.equal(q.mainHand().getDamageValue(), 1, hoe + " wear on dirt");
        }
        notes.add("iron/mithril/rune wear 2 on soil, 1 on dirt");

        for (String hoe : new String[]{"minecraft:iron_hoe", "wildycraft:mithril_hoe"}) {
            q.gameMode(GameType.CREATIVE);
            q.clearInventory();
            q.setblock(0, FLOOR, 2, "wildycraft:gielinor_soil");
            q.input.hold(hoe);
            q.input.aim(0, FLOOR, 2, Direction.UP);
            q.input.use();
            QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", "creative " + hoe + " on soil");
            QaContext.equal(q.mainHand().getDamageValue(), 0, "creative " + hoe + " wear");

            // Blocked by stone above; clear (0, FLOOR, 1) so the north face of the soil is directly clickable.
            q.gameMode(GameType.SURVIVAL);
            q.clearInventory();
            q.setblock(0, FLOOR, 1, "minecraft:air");
            q.setblock(0, FLOOR, 2, "wildycraft:gielinor_soil");
            q.setblock(0, FLOOR + 1, 2, "minecraft:stone");
            q.input.hold(hoe);
            q.input.aim(0, FLOOR, 2, Direction.NORTH);
            if (hoe.equals("minecraft:iron_hoe")) {
                q.screenshot("m3-blocked-till.png");
            }
            q.input.use();
            QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_soil", "blocked " + hoe + " leaves soil");
            QaContext.equal(q.mainHand().getDamageValue(), 0, "blocked " + hoe + " wear");

            // Control: same aim with stone removed tills and charges 2 durability.
            q.setblock(0, FLOOR + 1, 2, "minecraft:air");
            q.input.aim(0, FLOOR, 2, Direction.NORTH);
            q.input.use();
            QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", "unblocked control " + hoe);
            QaContext.equal(q.mainHand().getDamageValue(), 2, "unblocked control " + hoe + " wear");
            q.setblock(0, FLOOR, 1, "minecraft:grass_block");
        }
        notes.add("Creative and blocked wear 0, control wears 2");

        // Pick-block on Gielinor Farmland yields Gielinor Soil.
        q.gameMode(GameType.CREATIVE);
        q.clearInventory();
        q.setblock(0, FLOOR, 2, "wildycraft:gielinor_farmland");
        q.input.hold("minecraft:air");
        q.input.aim(0, FLOOR, 2, Direction.UP);
        q.input.pickBlock();
        QaContext.equal(QaContext.id(q.mainHand()), "wildycraft:gielinor_soil", "pick block on gielinor_farmland");

        // Last-use durability: 1 left (249) and 2 left (248) both till and break exactly once.
        q.gameMode(GameType.SURVIVAL);
        int baseBroken = brokenIronHoes(q);
        for (int i = 0; i < 2; i++) {
            int left = i + 1;
            q.clearInventory();
            q.setblock(0, FLOOR, 2, "wildycraft:gielinor_soil");
            holdDamaged(q, InteractionHand.MAIN_HAND, Items.IRON_HOE, 250 - left);
            q.input.aim(0, FLOOR, 2, Direction.UP);
            q.input.use();
            QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", "last-use " + left + " left tills");
            QaContext.check(q.mainHand().isEmpty(), "last-use " + left + " left breaks hoe, got " + QaContext.describe(q.mainHand()));
            QaContext.equal(brokenIronHoes(q), baseBroken + i + 1, "iron_hoe broken count after last-use " + left);
        }

        // Offhand normal and offhand last-use (1 durability left).
        q.clearInventory();
        q.setblock(0, FLOOR, 2, "wildycraft:gielinor_soil");
        holdDamaged(q, InteractionHand.OFF_HAND, Items.IRON_HOE, 0);
        q.input.aim(0, FLOOR, 2, Direction.UP);
        q.input.use();
        QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", "offhand iron_hoe tills");
        QaContext.equal(hand(q, InteractionHand.OFF_HAND).getDamageValue(), 2, "offhand iron_hoe wear");

        q.clearInventory();
        q.setblock(0, FLOOR, 2, "wildycraft:gielinor_soil");
        holdDamaged(q, InteractionHand.OFF_HAND, Items.IRON_HOE, 249);
        q.input.aim(0, FLOOR, 2, Direction.UP);
        q.input.use();
        QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", "offhand last-use tills");
        QaContext.check(hand(q, InteractionHand.OFF_HAND).isEmpty(), "offhand last-use breaks hoe");
        QaContext.equal(brokenIronHoes(q), baseBroken + 3, "iron_hoe broken count after offhand last-use");
        notes.add("last-use 1 & 2 and offhand normal & last-use each broke once");

        // Unbreaking III over 12 tills on Gielinor Soil.
        q.clearInventory();
        q.input.hold("minecraft:iron_hoe");
        q.cmd("enchant @s minecraft:unbreaking 3");
        List<Integer> damages = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            q.setblock(0, FLOOR, 2, "wildycraft:gielinor_soil");
            q.input.aim(0, FLOOR, 2, Direction.UP);
            q.input.use();
            QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", "unbreaking till " + (i + 1));
            damages.add(q.mainHand().getDamageValue());
        }
        int finalDamage = damages.get(damages.size() - 1);
        QaContext.check(finalDamage < 24, "Unbreaking III took full wear " + finalDamage + " over 12 tills: " + damages);
        notes.add("Unbreaking III 12 tills wear " + damages);
        q.note(String.join("; ", notes));
    }

    /** Survival planting, neighbor updates, cactus rejection, solid-above rule, crops and melon/pumpkin stems. */
    static void plants(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.input.moveTo(0.5, -60, 0.5);
        List<String> notes = new ArrayList<>();

        String[][] allowed = {
                {"minecraft:dandelion", "minecraft:dandelion"},
                {"minecraft:oak_sapling", "minecraft:oak_sapling"},
                {"minecraft:pitcher_pod", "minecraft:pitcher_crop"},
                {"minecraft:wheat_seeds", "minecraft:wheat"}
        };
        for (String[] entry : allowed) {
            q.clearInventory();
            q.setblock(0, FLOOR + 1, 2, "minecraft:air");
            q.setblock(0, FLOOR, 2, "wildycraft:gielinor_farmland[moisture=7]");
            q.input.hold(entry[0] + " 3");
            q.input.aim(0, FLOOR, 2, Direction.UP);
            q.input.use();
            QaContext.equal(q.block(0, FLOOR + 1, 2), entry[1], "planted " + entry[0]);
            QaContext.equal(q.mainHand().getCount(), 2, entry[0] + " count after planting");
            // Trigger neighbor updates beside plant and farmland.
            q.setblock(1, FLOOR + 1, 2, "minecraft:stone");
            q.setblock(1, FLOOR + 1, 2, "minecraft:air");
            q.setblock(0, FLOOR, 1, "minecraft:stone");
            q.setblock(0, FLOOR, 1, "minecraft:grass_block");
            QaContext.equal(q.block(0, FLOOR + 1, 2), entry[1], entry[0] + " survives neighbor update");
            QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", "farmland survives under " + entry[0]);
            if (entry[0].equals("minecraft:wheat_seeds")) {
                q.screenshot("m3-planted.png");
            }
        }

        // Cactus must be rejected on placement (leaving farmland intact) and pop off if forced.
        q.clearInventory();
        q.setblock(0, FLOOR + 1, 2, "minecraft:air");
        q.setblock(0, FLOOR, 2, "wildycraft:gielinor_farmland[moisture=7]");
        q.input.hold("minecraft:cactus 3");
        q.input.aim(0, FLOOR, 2, Direction.UP);
        q.input.use();
        QaContext.check(!q.block(0, FLOOR + 1, 2).equals("minecraft:cactus"), "cactus must not plant on gielinor_farmland");
        QaContext.equal(q.mainHand().getCount(), 3, "cactus count unchanged");
        QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_farmland", "farmland stays after cactus rejected");
        q.setblock(0, FLOOR + 1, 2, "minecraft:cactus");
        q.setblock(1, FLOOR + 1, 2, "minecraft:stone");
        q.setblock(1, FLOOR + 1, 2, "minecraft:air");
        q.input.settle();
        QaContext.check(!q.block(0, FLOOR + 1, 2).equals("minecraft:cactus"), "forced cactus pops off on update");
        // Cactus is solid, so force-placing it reverts gielinor_farmland beneath to gielinor_soil (canSurvive).
        QaContext.equal(q.block(0, FLOOR, 2), "wildycraft:gielinor_soil", "forced solid cactus reverts farmland to soil");
        q.clearDrops();
        notes.add("dandelion/oak_sapling/pitcher_pod/wheat survive, cactus rejected");

        // Air / solid-above rule on Gielinor Farmland.
        q.setblock(-8, FLOOR, 10, "wildycraft:gielinor_farmland");
        q.setblock(-8, FLOOR + 1, 10, "minecraft:stone");
        q.setblock(-6, FLOOR, 10, "wildycraft:gielinor_farmland");
        q.setblock(-6, FLOOR + 1, 10, "minecraft:torch");
        q.input.settle();
        QaContext.equal(q.block(-8, FLOOR, 10), "wildycraft:gielinor_soil", "stone above reverts farmland to soil");
        QaContext.equal(q.block(-6, FLOOR, 10), "wildycraft:gielinor_farmland", "torch above keeps farmland");

        // Crops + stems fruiting on adjacent Gielinor Soil (all targets).
        q.gameMode(GameType.CREATIVE);
        q.setblock(-10, FLOOR, 5, "minecraft:water");
        q.setblock(-2, FLOOR, 5, "minecraft:water");
        int[][] soilStems = {{-12, 2, 0}, {-8, 2, 1}}; // 0 = melon, 1 = pumpkin
        for (int[] s : soilStems) {
            int sx = s[0], sz = s[1];
            q.setblock(sx, FLOOR, sz, "wildycraft:gielinor_farmland[moisture=7]");
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                q.setblock(sx + dir.getStepX(), FLOOR, sz + dir.getStepZ(), "wildycraft:gielinor_soil");
            }
            q.setblock(sx, FLOOR + 1, sz, s[2] == 0 ? "minecraft:melon_stem[age=7]" : "minecraft:pumpkin_stem[age=7]");
        }
        String[] crops = {"wheat", "carrots", "potatoes", "beetroots"};
        for (int i = 0; i < crops.length; i++) {
            q.setblock(-4 + i, FLOOR, 2, "wildycraft:gielinor_farmland[moisture=7]");
            q.setblock(-4 + i, FLOOR + 1, 2, "minecraft:" + crops[i]);
        }

        // On forge:1.20.1, fabric:26.1.2 and neoforge:26.1.2, stems also fruit directly on adjacent Gielinor Farmland.
        boolean fruitOnFarmland = q.spec.loader().equals("forge") || q.spec.minecraftVersion().equals("26.1.2");
        int[][] farmStems = {{4, 2, 0}, {8, 2, 0}, {12, 2, 1}, {16, 2, 1}};
        if (fruitOnFarmland) {
            for (int[] s : farmStems) {
                int sx = s[0], sz = s[1];
                q.setblock(sx, FLOOR, 5, "minecraft:water");
                q.setblock(sx, FLOOR, sz, "wildycraft:gielinor_farmland[moisture=7]");
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    q.setblock(sx + dir.getStepX(), FLOOR, sz + dir.getStepZ(), "wildycraft:gielinor_farmland[moisture=7]");
                }
                q.setblock(sx, FLOOR + 1, sz, s[2] == 0 ? "minecraft:melon_stem[age=7]" : "minecraft:pumpkin_stem[age=7]");
            }
        }

        q.gameRule("randomTickSpeed", 1500);
        q.waitServer("crops and stems on adjacent soil to grow", 800, () -> {
            for (int i = 0; i < crops.length; i++) {
                BlockState state = q.level().getBlockState(new BlockPos(-4 + i, FLOOR + 1, 2));
                if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
                    return false;
                }
            }
            for (int[] s : soilStems) {
                String attached = s[2] == 0 ? "minecraft:attached_melon_stem" : "minecraft:attached_pumpkin_stem";
                if (!QaContext.id(q.level().getBlockState(new BlockPos(s[0], FLOOR + 1, s[1]))).equals(attached)) {
                    return false;
                }
            }
            if (fruitOnFarmland) {
                for (int[] s : farmStems) {
                    String attached = s[2] == 0 ? "minecraft:attached_melon_stem" : "minecraft:attached_pumpkin_stem";
                    if (!QaContext.id(q.level().getBlockState(new BlockPos(s[0], FLOOR + 1, s[1]))).equals(attached)) {
                        return false;
                    }
                }
            }
            return true;
        });
        q.gameRule("randomTickSpeed", 0);

        for (int i = 0; i < crops.length; i++) {
            QaContext.equal(q.block(-4 + i, FLOOR, 2), "wildycraft:gielinor_farmland", "farmland under mature " + crops[i]);
        }
        verifyStemFruit(q, soilStems, "adjacent soil");
        if (fruitOnFarmland) {
            verifyStemFruit(q, farmStems, "adjacent farmland");
            notes.add("crops mature; stems fruited on adjacent soil and farmland");
        } else {
            notes.add("crops mature; stems fruited on adjacent soil (adjacent farmland unsupported on "
                    + q.spec.target() + " per PORTING.md)");
        }

        q.input.moveTo(-4.0, -58, -4.5);
        q.client(() -> {
            q.mc.player.setYRot(-10);
            q.mc.player.setXRot(22);
        });
        q.screenshot("m3-farm.png");
        q.note(String.join("; ", notes));
    }

    private static void verifyStemFruit(QaContext q, int[][] stems, String label) {
        for (int[] s : stems) {
            String fruitId = s[2] == 0 ? "minecraft:melon" : "minecraft:pumpkin";
            boolean found = false;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int fx = s[0] + dir.getStepX(), fz = s[1] + dir.getStepZ();
                if (q.block(fx, FLOOR + 1, fz).equals(fruitId)) {
                    QaContext.equal(q.block(fx, FLOOR, fz), "wildycraft:gielinor_soil",
                            "block under " + fruitId + " at " + fx + "," + fz + " (" + label + ")");
                    found = true;
                }
            }
            QaContext.check(found, "no " + fruitId + " beside stem at " + s[0] + "," + s[1] + " (" + label + ")");
        }
    }

    /** Hydration range matrix (5, diag 5,5, up 2 vs 6, up 3, down 1) plus planted vs empty drying/reversion. */
    static void hydration(QaContext q) {
        // {x, z, dx, dy, dz, expectHydrated (1/0)} — spaced >= 6 horizontally from every other water source.
        int[][] plots = {
                {-18, -18, 5, 0, 0, 1},   // x+5
                {-18, -6, 6, 0, 0, 0},    // x+6 (out)
                {-18, 6, 5, 0, 5, 1},     // diag 5,5
                {0, -18, 5, 2, 0, 1},     // up 2
                {0, -6, 5, 3, 0, 0},      // up 3 (out)
                {0, 10, 0, 0, -5, 1},     // z-5
                {14, -18, 5, -1, 0, 0}    // down 1 (out)
        };
        for (int[] p : plots) {
            int wx = p[0] + p[2], wy = FLOOR + p[3], wz = p[1] + p[4];
            q.server(() -> {
                BlockState glass = Blocks.GLASS.defaultBlockState();
                for (int x = wx - 1; x <= wx + 1; x++) {
                    for (int y = wy - 1; y <= wy; y++) {
                        for (int z = wz - 1; z <= wz + 1; z++) {
                            q.level().setBlock(new BlockPos(x, y, z), glass, Block.UPDATE_CLIENTS);
                        }
                    }
                }
                q.level().setBlock(new BlockPos(wx, wy, wz), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            });
            q.setblock(p[0], FLOOR, p[1], "wildycraft:gielinor_farmland[moisture=" + (p[5] == 1 ? 0 : 7) + "]");
        }
        // Planted vs empty farmland with no water nearby.
        q.setblock(14, FLOOR, 10, "wildycraft:gielinor_farmland[moisture=7]");
        q.setblock(14, FLOOR + 1, 10, "minecraft:wheat");
        q.setblock(16, FLOOR, 10, "wildycraft:gielinor_farmland[moisture=7]");

        q.gameRule("randomTickSpeed", 2000);
        q.waitServer("hydration matrix and drying", 400, () -> {
            for (int[] p : plots) {
                BlockState state = q.level().getBlockState(new BlockPos(p[0], FLOOR, p[1]));
                if (p[5] == 1) {
                    if (!QaContext.id(state).equals("wildycraft:gielinor_farmland")
                            || state.getValue(BlockStateProperties.MOISTURE) != 7) {
                        return false;
                    }
                } else {
                    if (!QaContext.id(state).equals("wildycraft:gielinor_soil")) {
                        return false;
                    }
                }
            }
            BlockState plantedState = q.level().getBlockState(new BlockPos(14, FLOOR, 10));
            return QaContext.id(q.level().getBlockState(new BlockPos(16, FLOOR, 10))).equals("wildycraft:gielinor_soil")
                    && (!QaContext.id(plantedState).equals("wildycraft:gielinor_farmland")
                    || plantedState.getValue(BlockStateProperties.MOISTURE) == 0);
        });
        // Check planted farmland dried to 0 and survived.
        BlockState planted = q.state(14, FLOOR, 10);
        QaContext.equal(QaContext.id(planted), "wildycraft:gielinor_farmland", "planted farmland survived drying");
        QaContext.equal(planted.getValue(BlockStateProperties.MOISTURE), 0, "planted farmland dried to 0");
        QaContext.equal(q.block(14, FLOOR + 1, 10), "minecraft:wheat", "wheat survived on dry farmland");

        // Remove the 4 in-range water blocks and confirm they dry and revert to soil too.
        for (int[] p : plots) {
            if (p[5] == 1) {
                q.setblock(p[0] + p[2], FLOOR + p[3], p[1] + p[4], "minecraft:air");
            }
        }
        q.waitServer("hydrated plots to dry and revert", 400, () -> {
            for (int[] p : plots) {
                if (p[5] == 1 && !QaContext.id(q.level().getBlockState(new BlockPos(p[0], FLOOR, p[1])))
                        .equals("wildycraft:gielinor_soil")) {
                    return false;
                }
            }
            return true;
        });
        q.gameRule("randomTickSpeed", 0);
        q.note("hydrated: x5/diag55/up2/zm5 -> m7 then reverted; out-of-range x6/up3/down1 -> soil; planted survived at m0");
    }

    /** Magic Sapling growth via player and dispenser bone meal, blocked ceiling/dirt failures, Ash caveat per PORTING.md. */
    static void trees(QaContext q) {
        int z = 2;
        int clickX = -12, ceilX = -4, dirtX = 4, ashX = 12, dispX = 20;

        q.setblock(clickX, FLOOR, z, "wildycraft:gielinor_soil");
        q.setblock(clickX, FLOOR + 1, z, "wildycraft:magic_sapling");
        q.setblock(ceilX, FLOOR, z, "wildycraft:gielinor_soil");
        q.setblock(ceilX, FLOOR + 1, z, "wildycraft:magic_sapling");
        q.setblock(ceilX, FLOOR + 6, z, "minecraft:stone");
        q.setblock(dirtX, FLOOR, z, "minecraft:dirt");
        q.setblock(dirtX, FLOOR + 1, z, "wildycraft:magic_sapling");
        q.setblock(dispX, FLOOR, z, "wildycraft:gielinor_soil");
        q.setblock(dispX, FLOOR + 1, z, "wildycraft:magic_sapling");

        // Ash caveat (PORTING.md): Ash cannot support a sapling in normal play.
        q.gameMode(GameType.SURVIVAL);
        q.setblock(ashX, FLOOR, z, "wildycraft:ash");
        q.input.moveTo(ashX + 0.5, -60, z - 2.0);
        q.input.hold("wildycraft:magic_sapling 2");
        q.input.aim(ashX, FLOOR, z, Direction.UP);
        q.input.use();
        QaContext.equal(q.block(ashX, FLOOR + 1, z), "minecraft:air", "sapling must not place on ash");
        QaContext.equal(q.mainHand().getCount(), 2, "sapling count unchanged when placed on ash");
        // Replacing dirt under an existing sapling with ash pops the sapling off.
        q.setblock(ashX, FLOOR, z, "minecraft:dirt");
        q.setblock(ashX, FLOOR + 1, z, "wildycraft:magic_sapling");
        q.setblock(ashX, FLOOR, z, "wildycraft:ash");
        q.input.settle();
        QaContext.check(!q.block(ashX, FLOOR + 1, z).equals("wildycraft:magic_sapling"),
                "sapling pops off when ash replaces dirt below");
        q.clearDrops();

        // Player right-click bone meal on Magic Sapling over Gielinor Soil.
        q.clearInventory();
        q.input.moveTo(clickX + 0.5, -60, z - 2.5);
        q.input.hold("minecraft:bone_meal 2");
        q.input.aimInside(clickX, FLOOR + 1, z, 0.35);
        q.screenshot("m3-sapling.png");
        q.input.use();
        QaContext.equal(q.mainHand().getCount(), 1, "bone meal consumed on player sapling growth");
        q.screenshot("m3-tree.png");

        // Dispenser bone meal on blocked ceiling, vanilla dirt and Gielinor Soil.
        q.gameMode(GameType.CREATIVE);
        for (int x : new int[]{ceilX, dirtX, dispX}) {
            q.setblock(x, FLOOR + 1, z - 1, "minecraft:dispenser[facing=south]");
            q.cmd("item replace block " + x + " " + (FLOOR + 1) + " " + (z - 1) + " container.0 with minecraft:bone_meal 1");
            q.setblock(x, FLOOR + 1, z - 2, "minecraft:redstone_block");
        }
        // Dispensers fire on a 4-server-tick scheduled delay; wait for the valid soil dispenser to empty plus settle.
        q.waitServer("dispenser to fire bone meal", 40,
                () -> M1Tests.container(q, dispX, FLOOR + 1, z - 1).getItem(0).isEmpty());
        q.ticks(4);

        int hClick = verifyMagicTree(q, clickX, z, "player bone meal");
        int hDisp = verifyMagicTree(q, dispX, z, "dispenser bone meal");

        QaContext.equal(q.block(ceilX, FLOOR + 1, z), "wildycraft:magic_sapling", "blocked ceiling keeps sapling");
        QaContext.equal(countBlocks(q, ceilX - 2, FLOOR + 1, z - 2, ceilX + 2, FLOOR + 10, z + 2, "wildycraft:magic_wood"),
                0, "blocked ceiling grew wood");
        QaContext.equal(q.block(dirtX, FLOOR + 1, z), "wildycraft:magic_sapling", "vanilla dirt keeps sapling");
        QaContext.equal(countBlocks(q, dirtX - 2, FLOOR + 1, z - 2, dirtX + 2, FLOOR + 10, z + 2, "wildycraft:magic_wood"),
                0, "vanilla dirt grew wood");

        q.input.moveTo(4.0, -56, -12.0);
        q.client(() -> {
            q.mc.player.setYRot(0);
            q.mc.player.setXRot(12);
        });
        q.screenshot("m3-trees.png");
        q.note("player tree h=" + hClick + ", dispenser tree h=" + hDisp
                + ", blocked/dirt stayed saplings, ash rejected sapling (per PORTING.md)");
    }

    private static int verifyMagicTree(QaContext q, int x, int z, String label) {
        int height = countBlocks(q, x, FLOOR + 1, z, x, FLOOR + 10, z, "wildycraft:magic_wood");
        QaContext.check(height >= 6 && height <= 8, label + " trunk height " + height + " (expected 6-8)");
        int blood = countBlocks(q, x - 3, FLOOR + 1, z - 3, x + 3, FLOOR + 12, z + 3, "wildycraft:blood_wood");
        QaContext.equal(blood, 0, label + " blood_wood count");
        Set<Integer> layers = q.server(() -> {
            Set<Integer> ys = new HashSet<>();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int lx = x - 3; lx <= x + 3; lx++) {
                for (int ly = FLOOR + 1; ly <= FLOOR + 12; ly++) {
                    for (int lz = z - 3; lz <= z + 3; lz++) {
                        pos.set(lx, ly, lz);
                        if (QaContext.id(q.level().getBlockState(pos)).equals("wildycraft:magic_leaves")) {
                            ys.add(ly);
                        }
                    }
                }
            }
            return ys;
        });
        QaContext.equal(layers.size(), 4, label + " leaf layer count " + layers);
        return height;
    }

    /** Replacing trunk with Blood Wood decays natural leaves while persistent leaves remain; shearing drops leaves. */
    static void leaves(QaContext q) {
        int tx = 0, tz = 6;
        q.setblock(tx, FLOOR, tz, "wildycraft:gielinor_soil");
        q.setblock(tx, FLOOR + 1, tz, "wildycraft:magic_sapling");
        q.setblock(tx, FLOOR + 1, tz - 1, "minecraft:dispenser[facing=south]");
        q.cmd("item replace block " + tx + " " + (FLOOR + 1) + " " + (tz - 1) + " container.0 with minecraft:bone_meal 1");
        q.setblock(tx, FLOOR + 1, tz - 2, "minecraft:redstone_block");
        q.waitServer("setup dispenser to fire bone meal", 40,
                () -> M1Tests.container(q, tx, FLOOR + 1, tz - 1).getItem(0).isEmpty());
        int trunkHeight = countBlocks(q, tx, FLOOR + 1, tz, tx, FLOOR + 10, tz, "wildycraft:magic_wood");
        QaContext.check(trunkHeight >= 6 && trunkHeight <= 8, "setup tree trunk height " + trunkHeight);

        int beforeNatural = countNaturalLeaves(q, tx - 3, FLOOR + 1, tz - 3, tx + 3, FLOOR + 12, tz + 3);
        QaContext.check(beforeNatural > 0, "setup tree has natural leaves");

        // Replace Magic Wood trunk with Blood Wood and add a persistent leaf beside it.
        q.server(() -> {
            Block bloodWood = block("wildycraft:blood_wood");
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int y = FLOOR + 1; y <= FLOOR + 10; y++) {
                pos.set(tx, y, tz);
                if (QaContext.id(q.level().getBlockState(pos)).equals("wildycraft:magic_wood")) {
                    q.level().setBlock(pos, bloodWood.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        });
        q.setblock(tx + 1, FLOOR + 1, tz, "wildycraft:magic_leaves[persistent=true]");
        // Let scheduled leaf-distance ticks propagate before accelerating random ticks.
        q.ticks(8);
        q.gameRule("randomTickSpeed", 2000);
        q.waitServer("natural leaves to decay around blood_wood trunk", 400,
                () -> countNaturalLeaves(q, tx - 3, FLOOR + 1, tz - 3, tx + 3, FLOOR + 12, tz + 3) == 0);
        q.gameRule("randomTickSpeed", 0);
        QaContext.equal(q.block(tx + 1, FLOOR + 1, tz), "wildycraft:magic_leaves", "persistent leaf stayed");
        QaContext.equal(countBlocks(q, tx, FLOOR + 1, tz, tx, FLOOR + 10, tz, "wildycraft:blood_wood"),
                trunkHeight, "blood_wood trunk intact");

        // Survival shearing drops the leaf block and wears shears by 1.
        q.gameMode(GameType.SURVIVAL);
        q.clearInventory();
        q.clearDrops();
        q.input.moveTo(0.5, -60, 0.5);
        q.setblock(0, -59, 2, "wildycraft:magic_leaves[persistent=true]");
        q.input.hold("minecraft:shears");
        q.input.mine(0, -59, 2, Direction.NORTH, 100);
        QaContext.equal(q.block(0, -59, 2), "minecraft:air", "sheared leaf removed");
        QaContext.equal(q.mainHand().getDamageValue(), 1, "shears wear");
        int leafTotal = q.count("wildycraft:magic_leaves")
                + (int) q.droppedItems(0, -59, 2, 2.5).stream().filter(s -> s.equals("1x wildycraft:magic_leaves")).count();
        QaContext.equal(leafTotal, 1, "sheared magic_leaves recovered");

        // Loot table check with shears x3.
        q.clearInventory();
        q.setblock(0, -60, 5, "wildycraft:magic_leaves[persistent=true]");
        for (int i = 0; i < 3; i++) {
            q.cmd("loot give @s mine 0 -60 5 minecraft:shears");
        }
        QaContext.equal(q.count("wildycraft:magic_leaves"), 3, "loot shears x3");
        q.note(beforeNatural + " natural leaves decayed with blood_wood trunk, persistent stayed, shears dropped leaves (wear 1)");
    }

    private static int countNaturalLeaves(QaContext q, int x1, int y1, int z1, int x2, int y2, int z2) {
        return q.server(() -> {
            int total = 0;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = x1; x <= x2; x++) {
                for (int y = y1; y <= y2; y++) {
                    for (int z = z1; z <= z2; z++) {
                        pos.set(x, y, z);
                        BlockState state = q.level().getBlockState(pos);
                        if (QaContext.id(state).equals("wildycraft:magic_leaves")
                                && !state.getValue(LeavesBlock.PERSISTENT)) {
                            total++;
                        }
                    }
                }
            }
            return total;
        });
    }

    /** Bird's Nest Survival open (available space, full, partial egg stack), block drops and floating Gielinor Sand. */
    static void nestDrops(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.input.moveTo(0.5, -60, 0.5);
        q.client(() -> {
            q.mc.player.setYRot(0);
            q.mc.player.setXRot(-40);
        });

        // 6 opens with available space.
        List<String> opened = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            q.clearInventory();
            q.clearDrops();
            q.input.hold("wildycraft:birds_nest");
            q.input.use();
            QaContext.check(q.mainHand().isEmpty(), "nest not consumed on open #" + (i + 1));
            QaContext.equal(q.droppedItems(0, -60, 0, 3.0), List.of(), "nest dropped items on open #" + (i + 1));
            List<ItemStack> stacks = q.server(() -> {
                List<ItemStack> found = new ArrayList<>();
                for (int s = 0; s < q.player().getInventory().getContainerSize(); s++) {
                    ItemStack stack = q.player().getInventory().getItem(s);
                    if (!stack.isEmpty()) {
                        found.add(stack.copy());
                    }
                }
                return found;
            });
            QaContext.equal(stacks.size(), 1, "reward stack count on open #" + (i + 1) + " (inv " + q.inventory() + ")");
            ItemStack reward = stacks.get(0);
            QaContext.check(NEST_REWARDS.contains(QaContext.id(reward)),
                    "unexpected nest reward " + QaContext.describe(reward) + " (inv " + q.inventory() + ")");
            opened.add(QaContext.describe(reward));
        }

        // Full inventory: nest must stay intact and nothing drops.
        q.clearInventory();
        q.clearDrops();
        fillCobble(q, 1);
        q.input.hold("wildycraft:birds_nest");
        for (int i = 0; i < 4; i++) {
            q.input.use();
        }
        q.screenshot("m3-nest-full.png");
        QaContext.equal(QaContext.describe(q.mainHand()), "1x wildycraft:birds_nest", "nest kept when inventory full");
        QaContext.equal(q.droppedItems(0, -60, 0, 4.0), List.of(), "nothing dropped when nest opened full");

        // Partial-stack egg room edge case (PORTING.md): slot 1 has 15 eggs (1 slot of room), rest full of cobblestone.
        int consumedPartial = 0;
        for (int trial = 0; trial < 10; trial++) {
            q.clearInventory();
            q.clearDrops();
            fillCobble(q, 2);
            q.cmd("item replace entity @s hotbar.1 with minecraft:egg 15");
            q.input.hold("wildycraft:birds_nest");
            q.input.use();
            QaContext.equal(q.droppedItems(0, -60, 0, 4.0), List.of(), "partial-egg nest dropped item on trial " + trial);
            int eggs = q.slot(1).getCount();
            if (q.mainHand().isEmpty()) {
                QaContext.equal(eggs, 16, "partial-egg nest consumed must add exactly 1 egg");
                consumedPartial++;
                break;
            } else {
                QaContext.equal(QaContext.id(q.mainHand()), "wildycraft:birds_nest", "unconsumed nest intact");
                QaContext.equal(eggs, 15, "unconsumed partial-egg nest must leave eggs unchanged");
            }
        }

        // Block drops and floating Gielinor Sand.
        q.gameMode(GameType.CREATIVE);
        q.gameRule("doTileDrops", true);
        String[][] drops = {
                {"magic_wood", "magic_wood"}, {"blood_wood", "blood_wood"}, {"magic_planks", "magic_planks"},
                {"gielinor_soil", "gielinor_soil"}, {"gielinor_farmland", "gielinor_soil"},
                {"gielinor_sand", "gielinor_sand"}, {"ash", "ash"}, {"dense_stone", "dense_stone"},
                {"magic_sapling", "magic_sapling"}
        };
        for (String[] d : drops) {
            q.clearDrops();
            q.setblock(0, FLOOR, 4, "minecraft:grass_block");
            q.setblock(0, FLOOR + 1, 4, "wildycraft:" + d[0]);
            q.cmd("setblock 0 " + (FLOOR + 1) + " 4 minecraft:air destroy");
            q.input.settle();
            QaContext.equal(q.droppedItems(0, FLOOR + 1, 4, 2.0), List.of("1x wildycraft:" + d[1]),
                    d[0] + " drop");
        }
        q.clearDrops();
        q.setblock(6, -55, 4, "wildycraft:gielinor_sand");
        q.ticks(20);
        QaContext.equal(q.block(6, -55, 4), "wildycraft:gielinor_sand", "gielinor_sand floats over air");
        q.note("nest opened x6 " + opened + ", full kept nest, partial-egg invariant ok (consumed=" + consumedPartial
                + "), 9 block drops ok, sand floats");
    }

    private static void fillCobble(QaContext q, int firstHotbarSlot) {
        q.server(() -> {
            Item cobble = Items.COBBLESTONE;
            for (int i = firstHotbarSlot; i < 36; i++) {
                q.player().getInventory().setItem(i, new ItemStack(cobble, 64));
            }
            q.player().setItemInHand(InteractionHand.OFF_HAND, new ItemStack(cobble, 64));
            q.player().containerMenu.broadcastChanges();
        });
    }

    /** All M3 crafting table recipes (planks, sticks, coal/charcoal torches, knife, dense stone) and Blood Wood rejection. */
    static void crafting(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, -60, 2, "minecraft:crafting_table");
        q.input.aim(0, -60, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);

        craft(q, "planks", "wildycraft:magic_planks", 4,
                new String[]{"wildycraft:magic_wood 1"}, new int[][]{{1}});
        craft(q, "stick", "wildycraft:magic_stick", 4,
                new String[]{"wildycraft:magic_planks 2"}, new int[][]{{1, 4}});
        craft(q, "torch", "minecraft:torch", 8,
                new String[]{"minecraft:coal 1", "wildycraft:magic_stick 1"}, new int[][]{{1}, {4}});
        craft(q, "charcoal-torch", "minecraft:torch", 8,
                new String[]{"minecraft:charcoal 1", "wildycraft:magic_stick 1"}, new int[][]{{1}, {4}});
        craft(q, "knife", "wildycraft:knife", 1,
                new String[]{"minecraft:iron_ingot 2", "wildycraft:magic_stick 1"}, new int[][]{{2, 5}, {8}});

        // Blood Wood must not craft into Magic Wood Planks.
        q.clearInventory();
        q.cmd("item replace entity @s hotbar.0 with wildycraft:blood_wood 1");
        q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR, "wildycraft:blood_wood", 1);
        q.input.distribute(M1Tests.CRAFT_HOTBAR, 1);
        q.input.settle();
        QaContext.check(q.input.menuItem(0).isEmpty(), "blood_wood must not craft, got " + QaContext.describe(q.input.menuItem(0)));
        q.screenshot("m3-craft-bloodwood.png");
        q.input.quickMove(1);
        q.input.settle();

        craft(q, "dense", "wildycraft:dense_stone", 1,
                new String[]{"minecraft:cobblestone 9"}, new int[][]{{1, 2, 3, 4, 5, 6, 7, 8, 9}});

        q.input.closeScreen();
        q.note("crafted planks(4), stick(4), coal/charcoal torch(8), knife(1), dense_stone(1); blood_wood rejected");
    }

    private static void craft(QaContext q, String label, String resultId, int resultCount, String[] inputs, int[][] slots) {
        q.clearInventory();
        for (int i = 0; i < inputs.length; i++) {
            q.cmd("item replace entity @s hotbar." + i + " with " + inputs[i]);
            String[] parts = inputs[i].split(" ");
            q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR + i, parts[0], Integer.parseInt(parts[1]));
        }
        for (int i = 0; i < inputs.length; i++) {
            q.input.distribute(M1Tests.CRAFT_HOTBAR + i, slots[i]);
        }
        q.input.waitMenuItem(0, resultId, resultCount);
        q.screenshot("m3-craft-" + label + ".png");
        q.input.quickMove(0);
        q.input.settle();
        QaContext.equal(q.count(resultId), resultCount, label + " crafted count");
    }

    /** Eight furnaces in parallel: 2 sand -> 8 glass, 61 blocked -> 60 -> 64, vanilla 1 glass, 300-tick wood fuels. */
    static void smelting(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        String[][] specs = {
                {"two", "wildycraft:gielinor_sand 2", "minecraft:coal", null},
                {"full61", "wildycraft:gielinor_sand 1", "minecraft:coal", "minecraft:glass 61"},
                {"fill60", "wildycraft:gielinor_sand 1", "minecraft:coal", "minecraft:glass 60"},
                {"vanilla", "minecraft:sand 1", "minecraft:coal", null},
                {"mwood", "wildycraft:gielinor_sand 2", "wildycraft:magic_wood", null},
                {"bwood", "wildycraft:gielinor_sand 2", "wildycraft:blood_wood", null},
                {"planks", "wildycraft:gielinor_sand 2", "wildycraft:magic_planks", null},
                {"one", "wildycraft:gielinor_sand 1", "minecraft:coal", null}
        };
        for (int i = 0; i < specs.length; i++) {
            int x = -8 + 2 * i;
            q.setblock(x, -60, 6, "minecraft:furnace[facing=north]");
            q.cmd("item replace block " + x + " -60 6 container.0 with " + specs[i][1],
                    "item replace block " + x + " -60 6 container.1 with " + specs[i][2]);
            if (specs[i][3] != null) {
                q.cmd("item replace block " + x + " -60 6 container.2 with " + specs[i][3]);
            }
        }

        // Wait until 'two' finishes both smelts (400 ticks) and all wood-fuel furnaces are unlit (fuel spent at 300 ticks).
        q.waitServer("two sand to smelt to 8 glass and wood fuels to spend", 560, () -> {
            ItemStack twoOut = M1Tests.container(q, -8, -60, 6).getItem(2);
            if (!QaContext.id(twoOut).equals("minecraft:glass") || twoOut.getCount() != 8) {
                return false;
            }
            for (int x : new int[]{0, 2, 4}) { // mwood, bwood, planks
                if (q.level().getBlockState(new BlockPos(x, -60, 6)).getValue(AbstractFurnaceBlock.LIT)) {
                    return false;
                }
            }
            return true;
        });

        QaContext.check(M1Tests.containerItem(q, -8, -60, 6, 0).isEmpty(), "two: input empty");
        QaContext.equal(QaContext.describe(M1Tests.containerItem(q, -6, -60, 6, 0)), "1x wildycraft:gielinor_sand", "full61: input kept");
        QaContext.equal(QaContext.describe(M1Tests.containerItem(q, -6, -60, 6, 1)), "1x minecraft:coal", "full61: coal kept");
        QaContext.equal(QaContext.describe(M1Tests.containerItem(q, -6, -60, 6, 2)), "61x minecraft:glass", "full61: output stayed 61");
        QaContext.equal(QaContext.describe(M1Tests.containerItem(q, -4, -60, 6, 2)), "64x minecraft:glass", "fill60: reached 64");
        QaContext.check(M1Tests.containerItem(q, -4, -60, 6, 0).isEmpty(), "fill60: input empty");
        QaContext.equal(QaContext.describe(M1Tests.containerItem(q, -2, -60, 6, 2)), "1x minecraft:glass", "vanilla: 1 glass");
        for (int idx : new int[]{4, 5, 6}) {
            int x = -8 + 2 * idx;
            QaContext.equal(QaContext.describe(M1Tests.containerItem(q, x, -60, 6, 0)), "1x wildycraft:gielinor_sand",
                    specs[idx][0] + ": 1 sand left after 300-tick fuel");
            QaContext.equal(QaContext.describe(M1Tests.containerItem(q, x, -60, 6, 2)), "4x minecraft:glass",
                    specs[idx][0] + ": 4 glass");
        }
        QaContext.equal(QaContext.describe(M1Tests.containerItem(q, 6, -60, 6, 2)), "4x minecraft:glass", "one: 4 glass");

        // Remove 1 glass from full61 (61 -> 60) and confirm it completes to 64.
        q.cmd("item replace block -6 -60 6 container.2 with minecraft:glass 60");
        q.waitServer("full61 after removing 1 glass to reach 64", 320, () -> {
            ItemStack out = M1Tests.container(q, -6, -60, 6).getItem(2);
            return QaContext.id(out).equals("minecraft:glass") && out.getCount() == 64;
        });
        QaContext.check(M1Tests.containerItem(q, -6, -60, 6, 0).isEmpty(), "full61->60: input empty");
        q.note("two->8, one->4, vanilla->1, fill60->64, full61 blocked then 60->64, magic_wood/blood_wood/planks 300-tick fuels smelted 1->4");
    }
}
