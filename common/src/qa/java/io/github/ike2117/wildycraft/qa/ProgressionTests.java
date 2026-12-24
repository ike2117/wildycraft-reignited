package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Ores, metals, scimitars and tools from Mithril to Dragon. */
final class ProgressionTests {
    static final List<String> TIERS = List.of("mithril", "adamant", "rune", "dragon");
    private static final List<String> TOOLS = List.of("pickaxe", "hatchet", "shovel", "hoe");
    private static final List<String> ORES = List.of("mithril_ore", "adamantite_ore", "runite_ore");
    private static final List<String> RAW = List.of("raw_mithril", "raw_adamantite", "raw_runite");
    private static final List<String> BARS = List.of("mithril_bar", "adamant_bar", "rune_bar");
    private static final List<String> STORAGE = List.of("raw_mithril_block", "raw_adamantite_block", "raw_runite_block",
            "mithril_block", "adamant_block", "rune_block");
    private static final List<String> ARMOR = List.of("med_helm", "platebody", "platelegs", "boots");
    private static final List<String> HIGHER_ARMOR = List.of("helm_of_neitiznot", "fighter_torso", "obsidian_platelegs",
            "neitiznot_faceguard", "bandos_chestplate", "bandos_tassets", "primordial_boots", "torva_full_helm",
            "torva_platebody", "torva_platelegs", "avernic_boots");
    /** Crafting shapes of three rows: B is a bar, S a stick. */
    private static final Map<String, String> SHAPES = Map.of("scimitar", " BB B S  ", "pickaxe", "BBB S  S ",
            "hatchet", "BB BS  S ", "shovel", " B  S  S ", "hoe", "BB  S  S ", "med_helm", "BBBB B   ",
            "platebody", "B BBBBBBB", "platelegs", "BBBB BB B", "boots", "B BB B   ");

    private ProgressionTests() {
    }

    static void miningAndRecipes(QaContext q) {
        q.server(() -> {
            miningTiers();
            oreDrops(q);
            for (int tier = 0; tier < BARS.size(); tier++) {
                crafting(q, tier);
            }
            recipeIds(q);
        });
        realMining(q);
        creativeTabs(q);
        for (int i = 0; i < ORES.size() + STORAGE.size(); i++) {
            String block = i < ORES.size() ? ORES.get(i) : STORAGE.get(i - ORES.size());
            q.setblock(i - 4, QaSuite.FLOOR + 1, 6, "wildycraft:" + block);
            QaContext.equal(q.block(i - 4, QaSuite.FLOOR + 1, 6), "wildycraft:" + block, "placed block");
        }
        q.view(net.minecraft.client.CameraType.FIRST_PERSON, true);
        q.client(() -> {
            q.mc.player.setXRot(12);
            q.mc.player.setYRot(0);
        });
        q.ticks(5);
        q.screenshot("progression-blocks.png");
        q.note("mining tiers, ore drops, 51 recipes and the Creative tabs checked");
    }

    /** How many of the three ores each pickaxe gets drops from, in order. Runite is past Diamond, but not past Netherite. */
    private static void miningTiers() {
        mines(Items.WOODEN_PICKAXE, 0, false);
        mines(Items.STONE_PICKAXE, 0, false);
        mines(Items.GOLDEN_PICKAXE, 0, false);
        //? if >=26.1 {
        mines(Items.COPPER_PICKAXE, 0, false);
        //?}
        mines(Items.IRON_PICKAXE, 1, false);
        mines(QaItems.item("mithril_pickaxe"), 2, false);
        mines(Items.DIAMOND_PICKAXE, 2, true);
        mines(QaItems.item("adamant_pickaxe"), 3, true);
        mines(Items.NETHERITE_PICKAXE, 3, true);
        mines(QaItems.item("rune_pickaxe"), 3, true);
        mines(QaItems.item("dragon_pickaxe"), 3, true);
    }

    private static void mines(Item pickaxe, int ores, boolean obsidian) {
        ItemStack stack = new ItemStack(pickaxe);
        for (int i = 0; i < ORES.size(); i++) {
            boolean drops = i < ores;
            for (String block : List.of(ORES.get(i), STORAGE.get(i), STORAGE.get(i + 3))) {
                QaContext.equal(stack.isCorrectToolForDrops(QaItems.block(block).defaultBlockState()), drops,
                        pickaxe + " gets drops from " + block);
            }
        }
        QaContext.equal(stack.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), obsidian,
                pickaxe + " gets drops from obsidian");
        QaContext.check(stack.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), pickaxe + " should mine stone");
    }

    /** One raw ore, more with Fortune, the ore itself with Silk Touch; storage blocks drop themselves. */
    private static void oreDrops(QaContext q) {
        for (int i = 0; i < ORES.size(); i++) {
            Block ore = QaItems.block(ORES.get(i));
            String raw = "wildycraft:" + RAW.get(i);
            QaContext.equal(drops(q, ore, QaItems.stack("rune_pickaxe")), List.of("1 " + raw), "drops of " + ore);
            ItemStack silk = QaItems.enchant(q, QaItems.stack("rune_pickaxe"), Enchantments.SILK_TOUCH, 1);
            QaContext.equal(drops(q, ore, silk), List.of("1 wildycraft:" + ORES.get(i)), "Silk Touch drops of " + ore);
            //? if >=1.21 {
            ItemStack fortune = QaItems.enchant(q, QaItems.stack("rune_pickaxe"), Enchantments.FORTUNE, 3);
            //?} else {
            /*ItemStack fortune = QaItems.enchant(q, QaItems.stack("rune_pickaxe"), Enchantments.BLOCK_FORTUNE, 3);
            *///?}
            int most = 0;
            for (int roll = 0; roll < 60; roll++) {
                List<ItemStack> dropped = Block.getDrops(ore.defaultBlockState(), q.level(), BlockPos.ZERO, null, q.player(), fortune);
                QaContext.check(dropped.size() == 1 && QaContext.id(dropped.get(0)).equals(raw), "Fortune drops " + dropped);
                most = Math.max(most, dropped.get(0).getCount());
            }
            QaContext.check(most > 1 && most <= 4, "Fortune III should drop up to 4 of " + raw + ", got at most " + most);
        }
        for (String block : STORAGE) {
            QaContext.equal(drops(q, QaItems.block(block), QaItems.stack("rune_pickaxe")), List.of("1 wildycraft:" + block),
                    "drops of " + block);
        }
    }

    private static List<String> drops(QaContext q, Block block, ItemStack tool) {
        return Block.getDrops(block.defaultBlockState(), q.level(), BlockPos.ZERO, null, q.player(), tool).stream()
                .map(QaItems::label).toList();
    }

    /** Every shape of one craftable tier, and packing and unpacking its bars and raw ore. */
    private static void crafting(QaContext q, int tier) {
        ItemStack bar = QaItems.stack(BARS.get(tier));
        SHAPES.forEach((item, shape) -> {
            List<ItemStack> grid = new ArrayList<>();
            for (char slot : shape.toCharArray()) {
                grid.add(slot == 'B' ? bar.copy() : slot == 'S' ? new ItemStack(Items.STICK) : ItemStack.EMPTY);
            }
            crafts(q, 3, grid, "1 wildycraft:" + TIERS.get(tier) + "_" + item);
        });
        packs(q, RAW.get(tier), STORAGE.get(tier));
        packs(q, BARS.get(tier), STORAGE.get(tier + 3));
    }

    private static void packs(QaContext q, String item, String block) {
        crafts(q, 3, java.util.Collections.nCopies(9, QaItems.stack(item)), "1 wildycraft:" + block);
        crafts(q, 1, List.of(QaItems.stack(block)), "9 wildycraft:" + item);
    }

    private static void crafts(QaContext q, int size, List<ItemStack> grid, String expected) {
        QaContext.equal(QaItems.label(QaItems.craft(q, size, size, grid)), expected, "crafted from " + grid);
    }

    /** All 51 recipes loaded, and nothing past Rune has one. Smelting is played for real in {@link #realMining}. */
    private static void recipeIds(QaContext q) {
        List<String> ids = QaItems.recipes(q);
        List<String> wanted = new ArrayList<>();
        for (int i = 0; i < BARS.size(); i++) {
            for (String kind : List.of("smelting", "blasting")) {
                wanted.add(BARS.get(i) + "_from_" + kind + "_" + ORES.get(i));
                wanted.add(BARS.get(i) + "_from_" + kind + "_" + RAW.get(i));
            }
            wanted.addAll(List.of(STORAGE.get(i), STORAGE.get(i + 3), RAW.get(i) + "_from_" + STORAGE.get(i),
                    BARS.get(i) + "_from_" + STORAGE.get(i + 3)));
            for (String item : SHAPES.keySet()) {
                wanted.add(TIERS.get(i) + "_" + item);
            }
        }
        QaContext.equal(wanted.size(), 51, "number of recipes");
        wanted.removeAll(ids);
        QaContext.check(wanted.isEmpty(), "missing recipes " + wanted);
        for (String id : ids) {
            QaContext.check(!id.startsWith("dragon_") && HIGHER_ARMOR.stream().noneMatch(id::contains), id + " should have no recipe");
        }
        QaContext.check(QaItems.anyNamed("bandos_boots").isEmpty() && QaItems.anyNamed("longsword").isEmpty(),
                "Bandos boots and longswords should not exist");
    }

    /** A survival player gets nothing from Runite with Diamond, raw ore but no experience with Adamant, and smelts it. */
    private static void realMining(QaContext q) {
        int y = QaSuite.FLOOR + 1;
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, y, 2, "wildycraft:runite_ore");
        q.input.hold("minecraft:diamond_pickaxe");
        q.input.mine(0, y, 2, Direction.NORTH, 400);
        QaContext.equal(q.droppedItems(0, y, 2, 3.0), List.of(), "drops of Runite mined with Diamond");
        q.setblock(0, y, 2, "wildycraft:runite_ore");
        q.input.hold("wildycraft:adamant_pickaxe");
        q.input.mine(0, y, 2, Direction.NORTH, 400);
        q.waitServer("the raw Runite", 60, () -> q.count("wildycraft:raw_runite") == 1
                || q.droppedItems(0, y, 2, 3.0).equals(List.of("1x wildycraft:raw_runite")));
        QaContext.equal(q.server(() -> q.entities(ExperienceOrb.class, 8.0, orb -> true).size()), 0, "experience orbs from ore");
        q.setblock(2, y, 2, "minecraft:blast_furnace");
        q.cmd("item replace block 2 " + y + " 2 container.0 with wildycraft:raw_runite",
                "item replace block 2 " + y + " 2 container.1 with minecraft:coal");
        q.waitServer("the furnace to make a Rune bar", 160, () -> q.level().getBlockEntity(new BlockPos(2, y, 2))
                instanceof net.minecraft.world.Container furnace && QaItems.label(furnace.getItem(2)).equals("1 wildycraft:rune_bar"));
        q.setblock(2, y, 2, "air");
        q.clearInventory();
        q.clearDrops();
        q.gameMode(GameType.CREATIVE);
    }

    private static void creativeTabs(QaContext q) {
        List<String> tools = new ArrayList<>();
        List<String> combat = new ArrayList<>(HIGHER_ARMOR);
        for (String tier : TIERS) {
            combat.add(tier + "_scimitar");
            TOOLS.forEach(tool -> tools.add(tier + "_" + tool));
            ARMOR.forEach(piece -> combat.add(tier + "_" + piece));
        }
        List<String> materials = new ArrayList<>(RAW);
        materials.addAll(BARS);
        QaContext.equal(tools.size() + combat.size() + materials.size(), 53, "number of items");
        q.input.openInventory();
        listed(q, "ingredients", materials);
        listed(q, "combat", combat);
        listed(q, "tools_and_utilities", tools);
        listed(q, "natural_blocks", ORES);
        listed(q, "building_blocks", STORAGE);
        q.input.closeScreen();
    }

    static void listed(QaContext q, String tab, List<String> items) {
        List<String> shown = q.input.creativeTabItems(tab);
        for (String item : items) {
            QaContext.equal(shown.stream().filter(("wildycraft:" + item)::equals).count(), 1L, item + " in the tab " + tab);
        }
    }

    static void scimitarsAndTools(QaContext q) {
        Difficulty original = q.server(() -> q.level().getDifficulty());
        q.gameMode(GameType.SURVIVAL);
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        double originalCrit = EquipmentTests.apothicCritBase(q, 0.0);
        try {
            q.server(() -> {
                stats("mithril", 500, 12, 5.5, 4.0, 9.0, 0.95, 4.5, 3.5);
                stats("adamant", 1750, 13, 6.25, 5.0, 9.5, 1.0, 5.5, 4.0);
                stats("rune", 2250, 14, 7.0, 6.0, 10.5, 1.0, 6.5, 4.0);
                stats("dragon", 2600, 15, 7.75, 7.0, 11.0, 1.0, 7.5, 4.0);
                scimitarEnchantments(q);
                repairs(q);
            });
            sweeps(q, "mithril", 5.5);
            sweeps(q, "dragon", 7.75);
        } finally {
            EquipmentTests.apothicCritBase(q, originalCrit);
            q.discardMobs();
            EquipmentTests.difficulty(q, original);
        }
        q.note("scimitars and tools checked, scimitars sweep");
    }

    private static void stats(String tier, int uses, int enchantability, double scimitar, double pickaxe, double hatchet,
            double hatchetSpeed, double shovel, double hoeSpeed) {
        weapon(tier + "_scimitar", uses, enchantability, scimitar, 1.8);
        weapon(tier + "_pickaxe", uses, enchantability, pickaxe, 1.2);
        weapon(tier + "_hatchet", uses, enchantability, hatchet, hatchetSpeed);
        weapon(tier + "_shovel", uses, enchantability, shovel, 1.0);
        weapon(tier + "_hoe", uses, enchantability, 1.0, hoeSpeed);
    }

    /** An item's attack damage and speed as its tooltip shows them, with the player's own 1 and 4. */
    static void weapon(String item, int uses, int enchantability, double damage, double speed) {
        ItemStack stack = QaItems.stack(item);
        QaContext.near(1.0 + QaItems.modifier(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE), damage, 0.001, item + " damage");
        QaContext.near(4.0 + QaItems.modifier(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_SPEED), speed, 0.001, item + " speed");
        QaContext.equal(stack.getMaxDamage(), uses, item + " durability");
        QaContext.equal(QaItems.enchantability(stack), enchantability, item + " enchantability");
    }

    private static void scimitarEnchantments(QaContext q) {
        for (String tier : TIERS) {
            ItemStack stack = QaItems.stack(tier + "_scimitar");
            //? if >=1.21 {
            for (var key : List.of(Enchantments.SHARPNESS, Enchantments.LOOTING, Enchantments.FIRE_ASPECT,
                    Enchantments.SWEEPING_EDGE, Enchantments.UNBREAKING, PrayerBonus.DEVOTION)) {
                EquipmentTests.enchantable(q, stack, PrayerItemTests.enchantment(q, key), true);
            }
            //?} else {
            /*for (var enchantment : List.of(Enchantments.SHARPNESS, Enchantments.MOB_LOOTING, Enchantments.FIRE_ASPECT,
                    Enchantments.SWEEPING_EDGE, Enchantments.UNBREAKING, PrayerBonus.DEVOTION.get())) {
                EquipmentTests.enchantable(q, stack, enchantment, true);
            }
            *///?}
        }
    }

    private static void repairs(QaContext q) {
        for (int i = 0; i < TIERS.size(); i++) {
            ItemStack scimitar = QaItems.stack(TIERS.get(i) + "_scimitar");
            scimitar.setDamageValue(400);
            ItemStack material = i < BARS.size() ? QaItems.stack(BARS.get(i)) : new ItemStack(Items.NETHERITE_INGOT);
            ItemStack repaired = QaItems.anvil(q, scimitar, material);
            QaContext.check(!repaired.isEmpty() && repaired.getDamageValue() < 400, material + " should repair " + scimitar);
            QaContext.check(QaItems.anvil(q, scimitar, new ItemStack(Items.IRON_INGOT)).isEmpty(), "iron should not repair " + scimitar);
        }
    }

    /** A full swing on the ground also hits the mob next to the target, as any vanilla sword's does. */
    private static void sweeps(QaContext q, String tier, double damage) {
        q.input.hold("wildycraft:" + tier + "_scimitar");
        swing(q, (target, bystander) -> {
            EquipmentTests.lost(target, damage, "target of the " + tier + " scimitar");
            EquipmentTests.lost(bystander, 1.0, "bystander swept by the " + tier + " scimitar");
        });
    }

    interface Aftermath {
        void check(LivingEntity target, LivingEntity bystander);
    }

    /** One charged swing at a husk with another right beside it. */
    static void swing(QaContext q, Aftermath aftermath) {
        q.ticks(25);
        q.server(() -> {
            q.player().setYRot(0.0F);
            q.player().setXRot(0.0F);
            q.player().setSprinting(false);
            QaContext.check(q.player().getAttackStrengthScale(0.5F) > 0.99F, "the swing is not charged");
            LivingEntity target = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 2.5);
            LivingEntity bystander = EquipmentTests.spawn(q, EntityType.HUSK, 1.3, 2.5);
            q.player().attack(target);
            aftermath.check(target, bystander);
            EquipmentTests.discard(target, bystander);
        });
    }
}
