package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import net.minecraft.core.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/** The scythe never wears out, not even one saved nearly broken by a version in which it did. */
final class ScytheDurabilityTests {
    /** One use from breaking at the 2031 durability scythes used to have. */
    private static final int OLD_DAMAGE = 2030;
    //? if >=1.21 {
    private static final String OLD_SCYTHE = EquipmentTests.SCYTHE + "[damage=" + OLD_DAMAGE + "]";
    //?} else {
    /*private static final String OLD_SCYTHE = EquipmentTests.SCYTHE + "{Damage:" + OLD_DAMAGE + "}";
    *///?}

    private ScytheDurabilityTests() {
    }

    static void unbreakable(QaContext q) {
        Difficulty original = q.server(() -> q.level().getDifficulty());
        q.gameMode(GameType.SURVIVAL);
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        try {
            used(q, EquipmentTests.SCYTHE, 0);
            used(q, OLD_SCYTHE, OLD_DAMAGE);
        } finally {
            q.discardMobs();
            q.setblock(0, QaSuite.FLOOR + 1, 2, "air");
            EquipmentTests.difficulty(q, original);
        }
        q.server(() -> anvil(q));
        var lines = PrayerItemTests.tooltipLines(q, q.client(() -> q.mc.player.getMainHandItem().copy()));
        QaContext.equal(lines.stream().filter("Unbreakable"::equals).count(), 1L, "Unbreakable lines in " + lines);
        q.note("scythes new and nearly broken took no damage");
    }

    private static void used(QaContext q, String scythe, int damage) {
        q.cmd("item replace entity @s weapon.mainhand with minecraft:air");
        q.cmd("item replace entity @s weapon.mainhand with " + scythe);
        q.waitClient("the client to hold the scythe", 40,
                () -> QaContext.id(q.mc.player.getMainHandItem()).equals(EquipmentTests.SCYTHE));
        for (int i = 0; i < 3; i++) {
            EquipmentTests.charged(q, () -> {
                LivingEntity target = EquipmentTests.spawn(q, EntityType.RAVAGER, 0.5, 2.5);
                EquipmentTests.hit(q, target);
                QaContext.check(target.getHealth() < EquipmentTests.HEALTH, "the scythe should still hit");
                EquipmentTests.discard(target);
            });
        }
        q.setblock(0, QaSuite.FLOOR + 1, 2, "cobweb");
        q.input.mine(0, QaSuite.FLOOR + 1, 2, Direction.NORTH, 100);
        q.server(() -> intact(q.player().getMainHandItem(), damage, "server"));
        q.client(() -> intact(q.mc.player.getMainHandItem(), damage, "client"));
        q.clearDrops();
    }

    private static void intact(ItemStack stack, int damage, String side) {
        QaContext.equal(QaContext.id(stack), EquipmentTests.SCYTHE, "the item in hand on the " + side);
        QaContext.check(stack.getDamageValue() <= damage, "the scythe took damage on the " + side + ": " + stack.getDamageValue());
        QaContext.check(!stack.isDamageableItem() && !stack.isDamaged() && !stack.isBarVisible(),
                "the scythe should not count as damaged on the " + side);
    }

    /** Netherite has nothing to repair, but books still work, also on an old scythe. Call inside server(...). */
    private static void anvil(QaContext q) {
        ItemStack old = q.player().getMainHandItem().copy();
        QaContext.check(QaItems.anvil(q, old, new ItemStack(Items.NETHERITE_INGOT)).isEmpty(), "netherite should not repair a scythe");
        QaContext.check(old.isEnchantable(), "the enchanting table should take an old scythe");
        //? if >=1.21 {
        EquipmentTests.enchantable(q, old, PrayerItemTests.enchantment(q, Enchantments.SHARPNESS), true);
        EquipmentTests.enchantable(q, old, PrayerItemTests.enchantment(q, PrayerBonus.DEVOTION), true);
        //?} else {
        /*EquipmentTests.enchantable(q, old, Enchantments.SHARPNESS, true);
        EquipmentTests.enchantable(q, old, PrayerBonus.DEVOTION.get(), true);
        *///?}
    }
}
