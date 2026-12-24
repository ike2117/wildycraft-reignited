package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.equipment.ScytheAnimations;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import io.github.ike2117.wildycraft.equipment.ScytheSwinger;
import io.github.ike2117.wildycraft.mixin.LivingEntityAccessor;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
//? if >=26.1 {
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/**
 * Attacks in the very tick of a swap, before the player's own tick has given them the new item's attributes and
 * restarted their cooldown. With a scythe on either side they must be what they would be one tick later.
 */
final class ScytheSwapTests {
    private static final int SCYTHE = 0;
    private static final int SWORD = 1;
    private static final int AXE = 2;
    private static final int SPEAR = 3;
    private static final int QUICK_SPEAR = 4;
    private static final int EMPTY = 5;
    /** How often a listener attacks before the test gives up on it: enough to tell a loop, without a stack overflow. */
    private static final int MAX_REACTIONS = 50;
    /** Damage with the item in each of the first slots. */
    private static final double SWORD_DAMAGE = 6.0;
    private static final double AXE_DAMAGE = 9.0;
    private static final double SCYTHE_DAMAGE = 40.0;
    /** The part of the damage that an attack with no charge deals, and the most that half a tick of charge adds. */
    private static final double WEAK = 0.2;
    private static final double WEAK_MARGIN = 0.02;
    /** The crit chance that Piety adds. */
    private static final double PIETY_CRIT = 0.25;

    private ScytheSwapTests() {
    }

    static void swapping(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        Difficulty original = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        double originalCrit = EquipmentTests.apothicCritBase(q, 0.0);
        q.cmd("item replace entity @s hotbar.0 with " + EquipmentTests.SCYTHE,
                "item replace entity @s hotbar.1 with minecraft:iron_sword",
                "item replace entity @s hotbar.2 with minecraft:iron_axe");
        q.server(() -> ScytheImpactTests.select(q.player(), SCYTHE));
        q.ticks(3);
        try {
            putAway(q);
            putAwayDuringSwing(q);
            takenOut(q);
            hands(q);
            dropped(q);
            backAndForth(q);
            enchantedAndPraying(q);
            missed(q);
            listener(q);
            spear(q);
            quickSpear(q);
            vanillaSwap(q);
            realKeys(q);
        } finally {
            EquipmentTests.apothicCritBase(q, originalCrit);
            q.discardMobs();
            EquipmentTests.difficulty(q, original);
        }
    }

    // ---- Helpers ----

    /** Settles on a slot, charges its item fully and runs the scenario in one server task. */
    private static void from(QaContext q, int slot, QaContext.Action scenario) {
        q.server(() -> ScytheImpactTests.select(q.player(), slot));
        q.ticks(EquipmentTests.CHARGE);
        q.server(() -> {
            ServerPlayer player = q.player();
            player.setYRot(0.0F);
            player.setXRot(0.0F);
            player.setSprinting(false);
            QaContext.check(player.getAttackStrengthScale(0.5F) > 0.99F, "slot " + slot + " is not charged");
            scenario.run();
        });
    }

    private static LivingEntity husk(QaContext q) {
        return EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 2.5);
    }

    /** Close enough to the husk for a sword's sweep, and in the scythe's arc. */
    private static LivingEntity neighbor(QaContext q) {
        return EquipmentTests.spawn(q, EntityType.HUSK, 1.4, 2.5);
    }

    private static boolean pending(QaContext q) {
        return ((ScytheSwinger) q.player()).wildycraft$getSwing() != null;
    }

    private static int charge(QaContext q) {
        return ((LivingEntityAccessor) q.player()).wildycraft$getAttackCharge();
    }

    /** The target took one uncharged hit of an item with this attack damage, and nothing else. */
    private static void weak(LivingEntity target, double damage, String what) {
        double dealt = EquipmentTests.HEALTH - target.getHealth();
        QaContext.check(dealt >= damage * WEAK - 0.01 && dealt <= damage * (WEAK + WEAK_MARGIN),
                what + " should be a weak hit of about " + damage * WEAK + ", dealt " + dealt);
    }

    private static void attributes(QaContext q, double damage, String what) {
        QaContext.near(q.player().getAttributeValue(Attributes.ATTACK_DAMAGE), damage, 0.001, "attack damage with " + what);
    }

    // ---- Away from the scythe ----

    /** A charged scythe that is put away lends neither its damage, its charge nor its reach over a sword's sweep. */
    private static void putAway(QaContext q) {
        putAway(q, EMPTY, 1.0, "an empty hand");
        putAway(q, SWORD, SWORD_DAMAGE, "a sword");
        putAway(q, AXE, AXE_DAMAGE, "an axe");
    }

    private static void putAway(QaContext q, int slot, double damage, String what) {
        from(q, SCYTHE, () -> {
            LivingEntity husk = husk(q);
            LivingEntity neighbor = neighbor(q);
            ScytheImpactTests.select(q.player(), slot);
            q.player().attack(husk);
            attributes(q, damage, what);
            weak(husk, damage, "an attack with " + what + " in the tick the scythe is put away");
            EquipmentTests.lost(neighbor, 0.0, "neighbor of a target hit with " + what);
            QaContext.equal(charge(q), 0, "charge after an attack with " + what);
            QaContext.check(!pending(q), what + " should start no swing");
            EquipmentTests.connect(q, ScytheCombat.IMPACT_TICKS);
            weak(husk, damage, "the same attack, a swing later,");
            EquipmentTests.discard(husk, neighbor);
        });
    }

    /** Swinging the scythe and then swapping: the swing is over, and the next weapon starts from nothing. */
    private static void putAwayDuringSwing(QaContext q) {
        for (int ticks : new int[]{0, 1, ScytheCombat.IMPACT_TICKS - 1}) {
            from(q, SCYTHE, () -> {
                LivingEntity husk = husk(q);
                q.player().attack(husk);
                QaContext.check(pending(q), "the scythe should be swinging");
                EquipmentTests.connect(q, ticks);
                ScytheImpactTests.select(q.player(), SWORD);
                q.player().attack(husk);
                QaContext.check(!pending(q), "attacking with a sword should end the scythe's swing");
                EquipmentTests.connect(q, ScytheCombat.IMPACT_TICKS);
                weak(husk, SWORD_DAMAGE, "a sword " + ticks + " ticks into a scythe's swing");
                EquipmentTests.discard(husk);
            });
        }
    }

    // ---- To the scythe ----

    /** The scythe borrows neither the charge nor the speed of what was held before, so there is no instant full hit. */
    private static void takenOut(QaContext q) {
        for (int slot : new int[]{EMPTY, SWORD, AXE}) {
            from(q, slot, () -> {
                LivingEntity husk = husk(q);
                LivingEntity neighbor = neighbor(q);
                ScytheImpactTests.select(q.player(), SCYTHE);
                q.player().attack(husk);
                attributes(q, SCYTHE_DAMAGE, "the scythe just taken out");
                QaContext.equal(ScytheCombat.impactTicks(q.player()), ScytheCombat.IMPACT_TICKS, "impact delay after slot " + slot);
                EquipmentTests.connect(q, ScytheCombat.IMPACT_TICKS - 1);
                EquipmentTests.lost(husk, 0.0, "husk before the blade connects, after slot " + slot);
                EquipmentTests.connect(q, 1);
                weak(husk, SCYTHE_DAMAGE, "a scythe swung in the tick it replaced slot " + slot);
                EquipmentTests.lost(neighbor, 0.0, "neighbor of a weak scythe hit");
                EquipmentTests.discard(husk, neighbor);
            });
        }
    }

    // ---- Other ways to change the item ----

    /** The swap key: exchanges the hands as the server does for its packet. */
    private static void swapHands(ServerPlayer player) {
        ItemStack off = player.getOffhandItem();
        player.setItemInHand(InteractionHand.OFF_HAND, player.getMainHandItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, off);
    }

    private static void hands(QaContext q) {
        q.cmd("item replace entity @s weapon.offhand with minecraft:iron_sword");
        from(q, SCYTHE, () -> {
            LivingEntity husk = husk(q);
            swapHands(q.player());
            q.player().attack(husk);
            attributes(q, SWORD_DAMAGE, "a sword from the off hand");
            weak(husk, SWORD_DAMAGE, "a sword that traded hands with the scythe");
            EquipmentTests.discard(husk);
        });
        from(q, SCYTHE, () -> {
            LivingEntity husk = husk(q);
            swapHands(q.player());
            q.player().attack(husk);
            EquipmentTests.connect(q, ScytheCombat.IMPACT_TICKS);
            weak(husk, SCYTHE_DAMAGE, "a scythe that traded hands with a sword");
            EquipmentTests.discard(husk);
        });
        q.cmd("item replace entity @s weapon.offhand with minecraft:air");
    }

    private static void dropped(QaContext q) {
        from(q, SCYTHE, () -> {
            LivingEntity husk = husk(q);
            ItemStack scythe = q.player().getMainHandItem().copy();
            q.player().drop(true);
            QaContext.check(q.player().getMainHandItem().isEmpty(), "the scythe should be on the ground");
            q.player().attack(husk);
            weak(husk, 1.0, "a fist in the tick the scythe was dropped");
            q.player().getInventory().setItem(SCYTHE, scythe);
            EquipmentTests.discard(husk);
        });
        q.clearDrops();
    }

    /** However often the items trade places in one tick, every attack is a weak one of the item that dealt it. */
    private static void backAndForth(QaContext q) {
        from(q, SCYTHE, () -> {
            double dealt = 0.0;
            for (int i = 0; i < 5; i++) {
                LivingEntity husk = husk(q);
                ScytheImpactTests.select(q.player(), SWORD);
                q.player().attack(husk);
                weak(husk, SWORD_DAMAGE, "sword attack " + i + " between scythes");
                ScytheImpactTests.select(q.player(), SCYTHE);
                q.player().attack(husk);
                QaContext.check(pending(q), "the scythe should swing after sword attack " + i);
                dealt += EquipmentTests.HEALTH - husk.getHealth();
                EquipmentTests.discard(husk);
            }
            QaContext.check(dealt < 5 * SWORD_DAMAGE * (WEAK + WEAK_MARGIN), "all attacks together dealt " + dealt);
            q.note(String.format(Locale.ROOT, "5 swaps in a tick: %.2f damage", dealt));
        });
    }

    /**
     * The scythe's Sharpness and Fire Aspect stay with the scythe. Apothic rolls Piety's crits whatever the charge, so a
     * weak hit is checked with a crit chance of 0% and of 100%.
     */
    private static void enchantedAndPraying(QaContext q) {
        q.server(() -> {
            ItemStack scythe = q.player().getInventory().getItem(SCYTHE);
            //? if >=1.21 {
            scythe.enchant(PrayerItemTests.enchantment(q, Enchantments.SHARPNESS), 5);
            scythe.enchant(PrayerItemTests.enchantment(q, Enchantments.FIRE_ASPECT), 1);
            //?} else {
            /*scythe.enchant(Enchantments.SHARPNESS, 5);
            scythe.enchant(Enchantments.FIRE_ASPECT, 1);
            *///?}
        });
        PrayerTests.equipBook(q);
        PrayerTests.setPreset(q, 0, PrayerSlot.PIETY.bit());
        PrayerTests.toggle(q, true);
        for (double critChance : new double[] {0.0, 1.0, 0.0, 1.0}) {
            EquipmentTests.apothicCritBase(q, critChance - PIETY_CRIT);
            from(q, SCYTHE, () -> {
                QaContext.near(PrayerTests.apothicCritInstance(q).getValue(), critChance, 0.001, "crit chance with Piety");
                LivingEntity husk = husk(q);
                ScytheImpactTests.select(q.player(), SWORD);
                q.player().attack(husk);
                double damage = q.player().getAttributeValue(Attributes.ATTACK_DAMAGE);
                QaContext.check(damage > SWORD_DAMAGE && damage < 2 * SWORD_DAMAGE, "Piety with a sword gives " + damage);
                weak(husk, damage * (critChance > 0.0 ? 1.5 : 1.0), "a sword under Piety after an enchanted scythe, crit chance "
                        + critChance);
                QaContext.check(!husk.isOnFire(), "the scythe's Fire Aspect should stay with it");
                EquipmentTests.discard(husk);
            });
        }
        EquipmentTests.apothicCritBase(q, 0.0);
        PrayerTests.toggle(q, false);
        q.cmd("item replace entity @s hotbar.0 with " + EquipmentTests.SCYTHE);
    }

    /** A swing at the air in the tick of the swap goes out to other players with the scythe in hand and at its speed. */
    private static void missed(QaContext q) {
        from(q, EMPTY, () -> {
            ScytheImpactTests.select(q.player(), SCYTHE);
            ScytheCombat.miss(q.player());
            attributes(q, SCYTHE_DAMAGE, "the scythe just swung at the air");
            QaContext.equal(ScytheCombat.impactTicks(q.player()), ScytheCombat.IMPACT_TICKS, "impact delay of the miss");
            QaContext.equal(charge(q), 0, "charge after the miss");
        });
    }

    /** Forge and NeoForge post an event while the swap is settled. A mod that attacks in reaction must not loop. */
    private static void listener(QaContext q) {
        from(q, EMPTY, () -> {
            LivingEntity husk = husk(q);
            int[] reactions = {0};
            Runnable unregister = QaCompat.onEquipmentChange(() -> {
                if (reactions[0]++ < MAX_REACTIONS) {
                    q.player().attack(husk);
                }
            });
            try {
                ScytheImpactTests.select(q.player(), SCYTHE);
                q.player().attack(husk);
            } finally {
                unregister.run();
            }
            QaContext.equal(reactions[0], 1, "equipment events of one swap with a listener that attacks");
            EquipmentTests.connect(q, ScytheCombat.IMPACT_TICKS);
            weak(husk, SCYTHE_DAMAGE, "the scythe swung by an equipment event's listener");
            EquipmentTests.discard(husk);
        });
    }

    /** From 26.1 on, spears attack without {@code Player#attack}, and only when charged. */
    private static void spear(QaContext q) {
        //? if >=26.1 {
        q.cmd("item replace entity @s hotbar.3 with minecraft:iron_spear");
        from(q, SCYTHE, () -> {
            LivingEntity husk = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 3.5);
            ScytheImpactTests.select(q.player(), SPEAR);
            stab(q);
            EquipmentTests.lost(husk, 0.0, "husk stabbed in the tick the scythe is put away");
            EquipmentTests.discard(husk);
        });
        from(q, SPEAR, () -> {
            LivingEntity husk = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 3.5);
            stab(q);
            float dealt = EquipmentTests.HEALTH - husk.getHealth();
            QaContext.check(dealt > 1.0F && dealt < 8.0F, "a charged spear alone should hit, dealt " + dealt);
            EquipmentTests.discard(husk);
        });
        //?}
    }

    /** Another mod's spear may need no charge. Stabbing with it between two scythes ends the scythe's swing too. */
    private static void quickSpear(QaContext q) {
        //? if >=26.1 {
        q.cmd("item replace entity @s hotbar.4 with minecraft:iron_spear[!minecraft:minimum_attack_charge]");
        from(q, SCYTHE, () -> {
            LivingEntity husk = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 3.5);
            q.player().attack(husk);
            QaContext.check(pending(q), "the scythe should be swinging");
            ScytheImpactTests.select(q.player(), QUICK_SPEAR);
            stab(q);
            float health = husk.getHealth();
            QaContext.check(health < EquipmentTests.HEALTH, "a spear without a minimum charge should hit");
            ScytheImpactTests.select(q.player(), SCYTHE);
            QaContext.check(!pending(q), "a stab should end the scythe's swing");
            EquipmentTests.connect(q, ScytheCombat.IMPACT_TICKS);
            QaContext.equal(husk.getHealth(), health, "health a swing after the stab");
            EquipmentTests.discard(husk);
        });
        //?}
    }

    //? if >=26.1 {
    private static void stab(QaContext q) {
        q.player().connection.handlePlayerAction(new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.STAB, BlockPos.ZERO, Direction.DOWN));
    }
    //?}

    /** Swaps that involve no scythe stay exactly as vanilla has them. */
    private static void vanillaSwap(QaContext q) {
        from(q, AXE, () -> {
            LivingEntity husk = husk(q);
            ScytheImpactTests.select(q.player(), EMPTY);
            q.player().attack(husk);
            EquipmentTests.lost(husk, AXE_DAMAGE, "a fist in the tick an axe is put away, as in vanilla");
            EquipmentTests.discard(husk);
        });
    }

    // ---- Real keys: the client sends both packets in one tick ----

    private static void realKeys(QaContext q) {
        LivingEntity target = q.server(() -> EquipmentTests.spawn(q, EntityType.RAVAGER, 0.5, 3.0));
        try {
            q.input.aim(target);
            swapAndClick(q, SCYTHE, EMPTY);
            q.ticks(4);
            q.server(() -> weak(target, 1.0, "a click with the key of an empty slot"));
            q.server(() -> target.setHealth(EquipmentTests.HEALTH));
            swapAndClick(q, EMPTY, SCYTHE);
            q.ticks(2);
            q.client(() -> QaContext.check(ScytheAnimations.INSTANCE.isAttacking(q.mc.player),
                    "the client should show the scythe's swing at its own speed, not the fist's"));
            q.server(() -> EquipmentTests.lost(target, 0.0, "target two ticks after a click with the scythe's key"));
            q.ticks(ScytheCombat.IMPACT_TICKS + 4);
            q.server(() -> weak(target, SCYTHE_DAMAGE, "a click with the scythe's key"));
        } finally {
            q.server(() -> EquipmentTests.discard(target));
        }
    }

    private static void swapAndClick(QaContext q, int from, int to) {
        // The checks above changed slots on the server only; a key of the slot the client is on would send nothing.
        for (int slot : new int[]{AXE, from}) {
            q.client(() -> KeyMapping.click(q.mc.options.keyHotbarSlots[slot].getDefaultKey()));
            q.ticks(3);
        }
        q.ticks(EquipmentTests.CHARGE);
        q.server(() -> QaContext.equal(ScytheOfViturItem.isScythe(q.player().getMainHandItem()), from == SCYTHE, "scythe in hand"));
        q.client(() -> {
            KeyMapping.click(q.mc.options.keyHotbarSlots[to].getDefaultKey());
            KeyMapping.click(q.mc.options.keyAttack.getDefaultKey());
        });
    }
}
