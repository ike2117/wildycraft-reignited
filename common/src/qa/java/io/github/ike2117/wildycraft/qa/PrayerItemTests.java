package io.github.ike2117.wildycraft.qa;

import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerData;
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

/** The Prayer bonus attribute and Devotion enchantment. */
final class PrayerItemTests {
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

    /** The helmet's tooltip lists the Prayer bonus with the other attribute modifiers. */
    private static void tooltip(QaContext q) {
        List<String> lines = q.client(() -> {
            ItemStack helmet = q.mc.player.getItemBySlot(EquipmentSlot.HEAD);
            //? if >=1.21 {
            List<Component> components = helmet.getTooltipLines(Item.TooltipContext.of(q.mc.level), q.mc.player,
                    TooltipFlag.NORMAL);
            //?} else {
            /*List<Component> components = helmet.getTooltipLines(q.mc.player, TooltipFlag.NORMAL);
            *///?}
            return components.stream().map(Component::getString).toList();
        });
        q.note("helmet tooltip: " + lines);
        boolean merged = lines.contains("+1 Prayer Bonus");
        boolean separate = lines.contains("+3 Prayer Bonus") && lines.contains("-2 Prayer Bonus");
        QaContext.check(separate || merged && Platform.isModLoaded(PrayerCombat.APOTHIC_ID),
                "tooltip should list +3 and -2 Prayer Bonus, got " + lines);
        QaContext.check(lines.stream().anyMatch(line -> line.startsWith("Devotion")), "tooltip should name Devotion, got " + lines);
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
}
