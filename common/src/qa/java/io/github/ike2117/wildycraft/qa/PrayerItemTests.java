package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerPotions;
import io.github.ike2117.wildycraft.prayer.PrayerRegenerationEffect;
import io.github.ike2117.wildycraft.prayer.PrayerRules;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import java.util.ArrayList;
import java.util.List;
//? if >=1.21 {
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
//?} else {
/*import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.item.enchantment.Enchantments;
*///?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;

/** The Prayer bonus attribute and Devotion enchantment, and the prayer restore potions with decanting. */
final class PrayerItemTests {
    private static final String POTION = "wildycraft:prayer_potion_";
    private static final String SUPER_RESTORE = "wildycraft:super_restore_";
    private static final String REGENERATION = "wildycraft:prayer_regeneration_potion_";

    private PrayerItemTests() {
    }

    // ---- Prayer bonus ----

    /**
     * Players have the synced attribute; Devotion III on a helmet with an intrinsic -2 totals +1 and shows in the
     * tooltip; Devotion goes exactly where Unbreaking goes; the bonus slows drain by 30 / (30 + bonus).
     */
    static void bonus(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        QaContext.check(q.server(PrayerBonus::isRegistered), "wildycraft:prayer_bonus is not registered");
        QaContext.check(q.server(() -> q.player().getAttribute(PrayerBonus.attribute()) != null),
                "the server player has no Prayer bonus attribute");
        QaContext.check(q.client(() -> q.mc.player.getAttribute(PrayerBonus.attribute()) != null),
                "the client player has no Prayer bonus attribute");
        QaContext.near(q.server(() -> PrayerBonus.value(q.player())), 0.0, 1.0E-9, "default Prayer bonus");
        devotionTargets(q);
        try {
            q.server(() -> q.player().setItemSlot(EquipmentSlot.HEAD, devotedHelmet(q)));
            q.waitServer("helmet bonus to apply", 40, () -> Math.abs(PrayerBonus.value(q.player()) - 1.0) < 1.0E-6);
            q.waitClient("client to see the +1 bonus", 40, () -> Math.abs(PrayerBonus.value(q.mc.player) - 1.0) < 1.0E-6);
            tooltip(q);
            offhand(q);
            drain(q);
        } finally {
            q.server(() -> {
                AttributeInstance instance = q.player().getAttribute(PrayerBonus.attribute());
                if (instance != null) {
                    instance.setBaseValue(0.0);
                }
                q.player().setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            });
        }
        q.note("intrinsic -2 + Devotion III = +1; +30 halves drain");
    }

    private static void offhand(QaContext q) {
        try {
            q.server(() -> {
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
                //? if >=1.21 {
                sword.enchant(enchantment(q, PrayerBonus.DEVOTION), 2);
                //?} else {
                /*sword.enchant(PrayerBonus.DEVOTION.get(), 2);
                *///?}
                q.player().setItemSlot(EquipmentSlot.OFFHAND, sword);
            });
            q.waitServer("offhand Devotion II plus helmet", 40, () -> PrayerBonus.value(q.player()) == 3.0);
        } finally {
            q.server(() -> q.player().setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY));
        }
        q.waitServer("offhand bonus removed", 40, () -> PrayerBonus.value(q.player()) == 1.0);
    }

    /** A diamond helmet with an intrinsic -2 Prayer bonus on the head and Devotion III. */
    private static ItemStack devotedHelmet(QaContext q) {
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        //? if >=1.21 {
        helmet.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(PrayerBonus.attribute(), new AttributeModifier(WildycraftMod.id("qa_intrinsic"), -2.0,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD).build());
        helmet.enchant(enchantment(q, PrayerBonus.DEVOTION), 3);
        //?} else {
        /*UUID id = UUID.nameUUIDFromBytes("wildycraft:qa_intrinsic".getBytes(StandardCharsets.UTF_8));
        helmet.addAttributeModifier(PrayerBonus.attribute(), new AttributeModifier(id, "QA intrinsic", -2.0,
                AttributeModifier.Operation.ADDITION), EquipmentSlot.HEAD);
        helmet.enchant(PrayerBonus.DEVOTION.get(), 3);
        *///?}
        return helmet;
    }

    //? if >=1.21 {
    private static Holder<Enchantment> enchantment(QaContext q, net.minecraft.resources.ResourceKey<Enchantment> key) {
        return q.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
    //?}

    /** Devotion has max level III and accepts exactly the items Unbreaking accepts. */
    private static void devotionTargets(QaContext q) {
        String mismatch = q.server(() -> {
            //? if >=1.21 {
            Enchantment devotion = enchantment(q, PrayerBonus.DEVOTION).value();
            Enchantment unbreaking = enchantment(q, Enchantments.UNBREAKING).value();
            //?} else {
            /*net.minecraft.world.item.enchantment.Enchantment devotion = PrayerBonus.DEVOTION.get();
            net.minecraft.world.item.enchantment.Enchantment unbreaking = Enchantments.UNBREAKING;
            *///?}
            QaContext.equal(devotion.getMaxLevel(), PrayerBonus.DEVOTION_MAX_LEVEL, "Devotion max level");
            List<String> wrong = new ArrayList<>();
            for (net.minecraft.world.item.Item item : new net.minecraft.world.item.Item[] {Items.DIAMOND_SWORD,
                    Items.IRON_PICKAXE, Items.ELYTRA, Items.SHIELD, Items.FISHING_ROD, Items.BOW, Items.TRIDENT,
                    Items.LEATHER_BOOTS, Items.SHEARS, Items.FLINT_AND_STEEL, Items.STICK, Items.BONE, Items.DIRT}) {
                ItemStack stack = new ItemStack(item);
                if (devotion.canEnchant(stack) != unbreaking.canEnchant(stack)) {
                    wrong.add(BuiltInRegistries.ITEM.getKey(item) + "=" + devotion.canEnchant(stack));
                }
            }
            QaContext.check(devotion.canEnchant(new ItemStack(Items.DIAMOND_SWORD)), "Devotion should enchant a sword");
            QaContext.check(!devotion.canEnchant(new ItemStack(Items.STICK)), "Devotion must not enchant a stick");
            return String.join(", ", wrong);
        });
        QaContext.equal(mismatch, "", "items where Devotion and Unbreaking disagree");
    }

    /**
     * Devotion folds into the item's own Prayer bonus line: the -2 + III helmet shows one "+1 Prayer Bonus" under
     * "When on Head:", and a Devotion III sword one "+3 Prayer Bonus" under "When in Main Hand:" (1.20.1 also lists the
     * off hand, where it applies too). With Apothic Attributes on 1.20.1 its own merged lines must read the same.
     */
    private static void tooltip(QaContext q) {
        List<String> helmet = tooltipLines(q, q.client(() -> q.mc.player.getItemBySlot(EquipmentSlot.HEAD).copy()));
        q.note("helmet tooltip: " + helmet);
        QaContext.check(helmet.stream().anyMatch(line -> line.startsWith("Devotion")), "tooltip should name Devotion, got " + helmet);
        assertPrayerSection(helmet, "When on Head:", "+1 Prayer Bonus", 1);
        ItemStack sword = q.server(() -> {
            ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
            //? if >=1.21 {
            stack.enchant(enchantment(q, PrayerBonus.DEVOTION), 3);
            //?} else {
            /*stack.enchant(PrayerBonus.DEVOTION.get(), 3);
            *///?}
            return stack;
        });
        List<String> lines = tooltipLines(q, sword);
        q.note("sword tooltip: " + lines);
        //? if >=1.21 {
        assertPrayerSection(lines, "When in Main Hand:", "+3 Prayer Bonus", 1);
        //?} else {
        /*assertPrayerSection(lines, "When in Main Hand:", "+3 Prayer Bonus", 2);
        assertPrayerSection(lines, "When in Off Hand:", "+3 Prayer Bonus", 2);
        *///?}
    }

    private static List<String> tooltipLines(QaContext q, ItemStack stack) {
        return q.client(() -> {
            //? if >=1.21 {
            List<Component> components = stack.getTooltipLines(Item.TooltipContext.of(q.mc.level), q.mc.player,
                    TooltipFlag.NORMAL);
            //?} else {
            /*List<Component> components = stack.getTooltipLines(q.mc.player, TooltipFlag.NORMAL);
            *///?}
            return components.stream().map(Component::getString).toList();
        });
    }

    /**
     * The tooltip has no "When equipped:" section, {@code total} Prayer Bonus lines in all, and the one in the
     * {@code heading} section reads {@code expected}.
     */
    private static void assertPrayerSection(List<String> lines, String heading, String expected, int total) {
        QaContext.check(!lines.contains("When equipped:"), "Devotion should not have its own section, got " + lines);
        QaContext.equal(lines.stream().filter(line -> line.endsWith(" Prayer Bonus")).count(), (long) total,
                "Prayer Bonus lines in " + lines);
        int start = lines.indexOf(heading);
        QaContext.check(start >= 0, "tooltip should have " + heading + " got " + lines);
        List<String> section = new ArrayList<>();
        for (int i = start + 1; i < Math.min(lines.size(), start + 16) && !lines.get(i).isEmpty(); i++) {
            section.add(lines.get(i));
        }
        QaContext.check(section.contains(expected), heading + " should list " + expected + ", got " + lines);
    }

    /** +30 total (base 29 plus the helmet's +1) halves the drain of the same prayers. */
    private static void drain(QaContext q) {
        int mask = PrayerSlot.PIETY.bit() | PrayerSlot.PROTECT_FROM_MELEE.bit();
        double base = q.server(() -> PrayerService.drainPerTick(q.player(), mask, 99) * 31.0 / 30.0);
        QaContext.near(base, PrayerRules.drainPerMinute(mask, 99) / 1200.0, 1.0E-9, "drain per tick at +1 bonus");
        q.server(() -> {
            AttributeInstance instance = q.player().getAttribute(PrayerBonus.attribute());
            QaContext.check(instance != null, "no Prayer bonus attribute");
            instance.setBaseValue(29.0);
        });
        double halved = q.server(() -> PrayerService.drainPerTick(q.player(), mask, 99));
        QaContext.near(halved, base / 2.0, 1.0E-9, "drain per tick at +30 bonus");
        QaContext.near(PrayerRules.drainMultiplier(-1000.0), 2.0, 1.0E-9, "drain multiplier at the -15 floor");

        PrayerTests.equipBook(q);
        PrayerTests.setPreset(q, 0, mask);
        PrayerTests.toggle(q, true);
        PrayerData start = PrayerTests.serverData(q);
        int ticks = 240;
        q.ticks(ticks);
        PrayerData end = PrayerTests.serverData(q);
        PrayerTests.toggle(q, false);
        double used = (start.points() - start.drainAccumulator()) - (end.points() - end.drainAccumulator());
        double expected = halved * ticks;
        QaContext.near(used, expected, expected * 0.15 + 0.05, "points drained in " + ticks + " ticks at +30 bonus");
    }

    // ---- Potions ----

    /** Each potion restores its amount and leaves the next lower dose; regeneration restores over time. */
    static void potions(QaContext q) {
        checkTables(q);
        PrayerTests.setup(q, 40, 5);
        q.gameMode(GameType.SURVIVAL);
        PrayerTests.lookUp(q);
        drink(q, POTION + 4, POTION + 3);
        QaContext.equal(PrayerTests.serverData(q).points(), 5 + 7 + 10, "points after a prayer potion at level 40");
        drink(q, POTION + 1, "minecraft:glass_bottle");
        QaContext.equal(PrayerTests.serverData(q).points(), 39, "points after the last dose (capped at the level)");

        q.server(() -> PrayerService.data(q.player()).setPoints(1));
        q.cmd("effect give @s minecraft:weakness 60 0", "effect give @s minecraft:slowness 60 0",
                "effect give @s minecraft:mining_fatigue 60 0", "effect give @s minecraft:poison 60 0",
                "effect give @s minecraft:hunger 60 0", "effect give @s minecraft:speed 60 0");
        drink(q, SUPER_RESTORE + 2, SUPER_RESTORE + 1);
        QaContext.equal(PrayerTests.serverData(q).points(), 1 + 8 + 10, "points after a super restore at level 40");
        int effects = q.server(() -> q.player().getActiveEffects().size());
        QaContext.equal(effects, 1, "only the beneficial effect left after a super restore");
        q.cmd("effect clear @s");

        q.server(() -> PrayerService.data(q.player()).setPoints(1));
        drink(q, REGENERATION + 4, REGENERATION + 3);
        int after = PrayerTests.serverData(q).points();
        boolean regenerating = q.server(() -> !q.player().getActiveEffects().isEmpty());
        QaContext.check(regenerating, "Prayer Regeneration should be active after drinking");
        q.waitServer("Prayer Regeneration to restore two more points", PrayerRegenerationEffect.INTERVAL * 2 + 20,
                () -> PrayerService.data(q.player()).points() >= after + 2);

        q.cmd("effect clear @s");
        q.gameMode(GameType.CREATIVE);
        q.server(() -> PrayerService.data(q.player()).setPoints(1));
        q.input.hold(POTION + 2);
        q.input.holdUseUntil("creative drink", 80, () -> PrayerService.data(q.player()).points() > 1);
        QaContext.equal(QaContext.id(q.mainHand()), POTION + 2, "a creative drink keeps the potion");
        QaContext.equal(PrayerTests.serverData(q).points(), 18, "creative drink restores one dose");
        q.note("prayer potion +17, super restore +18 and cures, regeneration ticks, creative keeps the potion");
        decanting(q);
    }

    private static void drink(QaContext q, String potion, String left) {
        q.input.hold(potion);
        q.input.holdUseUntil("drinking " + potion, 80, () -> QaContext.id(q.player().getMainHandItem()).equals(left));
    }

    /** Partial potions decant in the inventory crafting grid, keeping doses and vials; full grids and mixed kinds do not. */
    private static void decanting(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.clearInventory();
        q.cmd("item replace entity @s hotbar.0 with " + POTION + 3, "item replace entity @s hotbar.1 with " + POTION + 3,
                "item replace entity @s hotbar.2 with " + POTION + 3, "item replace entity @s hotbar.3 with " + SUPER_RESTORE + 2);
        q.input.openInventory();
        // Three (3)s: a (4) as the result, then a (4) and a (1) left in the grid. Inventory menu: 0 result, 1-4 grid,
        // 36-44 hotbar.
        place(q, 36, 1);
        place(q, 37, 2);
        place(q, 38, 3);
        q.input.waitMenuItem(0, POTION + 4, 1);
        q.input.click(0, 0);
        q.input.waitMenuItem(1, "minecraft:air", 0);
        q.input.waitMenuItem(2, POTION + 4, 1);
        q.input.waitMenuItem(3, POTION + 1, 1);
        q.input.click(9, 0);
        q.input.waitMenuItem(9, POTION + 4, 1);
        q.input.waitMenuItem(0, "minecraft:air", 0);
        q.screenshot("prayer-potions-decant.png");
        // A (1) beside a Super restore (2) is two kinds: nothing to decant.
        place(q, 39, 1);
        q.ticks(5);
        QaContext.equal(QaContext.id(q.input.menuItem(0)), "minecraft:air", "result for mixed potion kinds");
        q.input.closeScreen();
        QaContext.equal(q.count(POTION + 4), 2, "full prayer potions after decanting " + q.inventory());
        QaContext.equal(q.count(POTION + 1), 1, "one-dose prayer potions after decanting " + q.inventory());
        fourOnes(q);
    }

    /** Four (1)s shift-click into one (4) and three glass bottles. */
    private static void fourOnes(QaContext q) {
        q.clearInventory();
        q.cmd("item replace entity @s hotbar.0 with " + REGENERATION + 1, "item replace entity @s hotbar.1 with " + REGENERATION + 1,
                "item replace entity @s hotbar.2 with " + REGENERATION + 1, "item replace entity @s hotbar.3 with " + REGENERATION + 1);
        q.input.openInventory();
        for (int i = 0; i < 4; i++) {
            place(q, 36 + i, 1 + i);
        }
        q.input.waitMenuItem(0, REGENERATION + 4, 1);
        q.input.quickMove(0);
        q.input.waitMenuItem(0, "minecraft:air", 0);
        q.input.closeScreen();
        QaContext.equal(q.count(REGENERATION + 4), 1, "full potions from four (1)s " + q.inventory());
        QaContext.equal(q.count(REGENERATION + 1), 0, "one-dose potions left " + q.inventory());
        QaContext.equal(q.count("minecraft:glass_bottle"), 3, "glass bottles from four (1)s " + q.inventory());
        q.note("decanted 3x(3) -> (4)+(4)+(1), 4x(1) -> (4) + 3 bottles; mixed kinds refused");
    }

    private static void place(QaContext q, int from, int to) {
        q.input.click(from, 0);
        q.input.click(to, 0);
        q.ticks(2);
    }

    /** Every kind and dose maps to the item registered under its id. */
    private static void checkTables(QaContext q) {
        for (PrayerPotions.Kind kind : PrayerPotions.Kind.values()) {
            for (int doses = 1; doses <= PrayerPotions.DOSES; doses++) {
                String id = BuiltInRegistries.ITEM.getKey(PrayerPotions.item(kind, doses)).toString();
                QaContext.equal(id, "wildycraft:" + kind.path() + "_" + doses, "potion item id");
            }
        }
        QaContext.equal(PrayerPotions.Kind.PRAYER.restoreAmount(99), 31, "prayer potion restore at level 99");
        QaContext.equal(PrayerPotions.Kind.SUPER_RESTORE.restoreAmount(99), 32, "super restore at level 99");
        q.note("potion tables checked");
    }
}
