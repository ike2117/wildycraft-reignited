package io.github.ike2117.wildycraft.qa;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.client.prayer.PrayerBookScreen;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerProgression;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import io.github.ike2117.wildycraft.prayer.PrayerXp;
import io.github.ike2117.wildycraft.prayer.net.PrayerActionPayload;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Prayer progression, the book and orb UI, drain and its lifecycle, and the combat prayers. */
final class PrayerTests {
    private static final int ALTAR_Z = 2;

    private PrayerTests() {
    }

    // ---- Helpers (QA only: these set state directly instead of through survival play) ----

    /** Fresh prayer state at a level with some points, the book removed and prayers off. */
    private static void setup(QaContext q, int level, int points) {
        q.server(() -> {
            ServerPlayer player = q.player();
            PrayerData data = PrayerService.data(player);
            PrayerService.deactivate(player, data, PrayerService.Reason.TOGGLED);
            PrayerPlatform.unequipPrayerBook(player);
            data.copyFrom(PrayerData.createDefault());
            data.setXp(PrayerXp.xpForLevel(level));
            data.setPoints(points);
            PrayerService.onBookRemoved(player);
            PrayerService.refreshEffects(player, data);
            PrayerNetwork.sync(player);
        });
        q.waitClient("client prayer level " + level, 40, () -> {
            PrayerData data = PrayerPlatform.getPrayerData(q.mc.player);
            return data.level() == level && data.points() == points && !data.bookEquipped();
        });
    }

    private static void equipBook(QaContext q) {
        q.server(() -> {
            ServerPlayer player = q.player();
            QaContext.check(PrayerPlatform.tryEquipPrayerBook(player, new ItemStack(PrayerContent.PRAYER_BOOK.get())),
                    "could not equip the prayer book");
            PrayerService.onBookChanged(player);
        });
        q.waitClient("client to see the equipped book", 40, () -> PrayerPlatform.getPrayerData(q.mc.player).bookEquipped());
    }

    private static void setPreset(QaContext q, int index, int mask) {
        q.server(() -> {
            ServerPlayer player = q.player();
            PrayerData data = PrayerService.data(player);
            PrayerService.updatePreset(player, data, index, data.presetName(index), mask);
            PrayerService.selectPreset(player, data, index);
        });
    }

    /** Sends a toggle like the orb and keybind do, and waits for the server to reach the wanted state. */
    private static void toggle(QaContext q, boolean wanted) {
        q.client(() -> NetworkManager.sendToServer(PrayerActionPayload.toggle()));
        q.waitServer("prayers " + (wanted ? "on" : "off"), 40, () -> PrayerService.data(q.player()).active() == wanted);
    }

    private static PrayerData serverData(QaContext q) {
        return q.server(() -> {
            PrayerData copy = PrayerData.createDefault();
            PrayerData data = PrayerService.data(q.player());
            copy.copyFrom(data);
            copy.setActive(data.active());
            return copy;
        });
    }

    private static void lookUp(QaContext q) {
        q.client(() -> q.mc.player.setXRot(-90.0F));
        q.ticks(2);
    }

    // ---- Tests ----

    /** Burying bones gives XP and uses the bone; levels raise max points; the altar restores points and the remainder. */
    static void progression(QaContext q) {
        setup(q, 1, 1);
        q.gameMode(GameType.SURVIVAL);
        q.input.hold("minecraft:bone 3");
        lookUp(q);
        q.input.use();
        q.waitServer("bone XP", 40, () -> PrayerService.data(q.player()).xp() >= 15.0);
        QaContext.equal(q.count("minecraft:bone"), 2, "bones after burying one");
        QaContext.near(serverData(q).xp(), 15.0, 0.001, "XP after one bone");
        q.server(() -> PrayerProgression.addXp(q.player(),
                PrayerXp.xpForLevel(10) - PrayerService.data(q.player()).xp()));
        PrayerData leveled = serverData(q);
        QaContext.equal(leveled.level(), 10, "level after XP");
        QaContext.check(leveled.points() > 1, "points should grow with levels, got " + leveled.points());

        q.setblock(0, QaSuite.FLOOR + 1, ALTAR_Z, "wildycraft:prayer_altar");
        q.ticks(10);
        q.input.aimInside(0, QaSuite.FLOOR + 1, ALTAR_Z, 0.75);
        q.input.use();
        q.waitServer("altar offering XP", 40, () -> PrayerService.data(q.player()).xp() >= PrayerXp.xpForLevel(10) + 37.0);
        QaContext.equal(q.count("minecraft:bone"), 1, "bones after offering one at the altar");

        q.server(() -> {
            PrayerData data = PrayerService.data(q.player());
            data.setPoints(3);
            data.setDrainAccumulator(0.5);
        });
        q.cmd("item replace entity @s weapon.mainhand with minecraft:air");
        q.ticks(2);
        q.input.use();
        q.waitServer("altar restore", 40, () -> PrayerService.data(q.player()).points() == PrayerService.data(q.player()).level());
        QaContext.near(serverData(q).drainAccumulator(), 0.0, 0.0001, "drain remainder after restoring");
        // All finishes share the same interactions. Inspect their silhouettes and book orientation together.
        q.setblock(-1, QaSuite.FLOOR + 1, ALTAR_Z, "wildycraft:oak_prayer_altar");
        q.setblock(1, QaSuite.FLOOR + 1, ALTAR_Z, "wildycraft:dark_prayer_altar");
        for (int x : new int[]{-1, 1}) {
            q.server(() -> PrayerService.data(q.player()).setPoints(1));
            q.input.aimInside(x, QaSuite.FLOOR + 1, ALTAR_Z, 0.7);
            q.input.use();
            q.waitServer("variant restores points", 40, () -> PrayerService.data(q.player()).points() == 10);
        }
        q.view(CameraType.FIRST_PERSON, true);
        q.input.moveTo(0.5, QaSuite.FLOOR + 1, 0.45);
        q.input.aimInside(0, QaSuite.FLOOR + 1, ALTAR_Z, 0.58);
        q.ticks(75);
        q.screenshot("prayer-altar.png");
        q.resetView();
        q.note("bury +15 XP, level 10, altar offering and restore");
    }

    /** Using the book equips it; the inventory orb appears; the book screen edits presets with the conflict rules. */
    static void bookAndUi(QaContext q) {
        setup(q, 70, 70);
        q.gameMode(GameType.SURVIVAL);
        q.input.hold("wildycraft:prayer_book");
        lookUp(q);
        q.input.use();
        q.waitServer("book in the Tome slot", 40, () -> PrayerPlatform.isPrayerBookEquipped(q.player()));
        QaContext.equal(QaContext.id(q.mainHand()), "minecraft:air", "main hand after equipping the book");
        q.waitClient("client book flag", 40, () -> PrayerPlatform.getPrayerData(q.mc.player).bookEquipped());

        q.input.openInventory();
        QaContext.check(q.client(() -> q.mc.screen instanceof InventoryScreen), "expected the survival inventory");
        q.screenshot("prayer-inventory-orb.png");

        q.client(() -> q.mc.setScreen(new PrayerBookScreen(q.mc.screen)));
        q.waitClient("prayer book screen", 40, () -> q.mc.screen instanceof PrayerBookScreen);
        q.client(() -> {
            PrayerBookScreen screen = (PrayerBookScreen) q.mc.screen;
            screen.clickSlot(PrayerSlot.ATTACK);
            screen.clickSlot(PrayerSlot.STRENGTH);
            screen.clickSlot(PrayerSlot.PIETY);
            screen.clickSlot(PrayerSlot.PROTECT_FROM_MELEE);
            screen.clickSlot(PrayerSlot.RAPID_HEAL);
        });
        int wanted = PrayerSlot.PIETY.bit() | PrayerSlot.PROTECT_FROM_MELEE.bit() | PrayerSlot.RAPID_HEAL.bit();
        q.waitServer("preset 1 mask " + Integer.toBinaryString(wanted), 40,
                () -> PrayerService.data(q.player()).presetMask(0) == wanted);
        q.client(() -> ((PrayerBookScreen) q.mc.screen).clickSlot(PrayerSlot.PROTECT_FROM_MAGIC));
        int swapped = PrayerSlot.PIETY.bit() | PrayerSlot.PROTECT_FROM_MAGIC.bit() | PrayerSlot.RAPID_HEAL.bit();
        q.waitServer("overhead swap", 40, () -> PrayerService.data(q.player()).presetMask(0) == swapped);
        q.ticks(5);
        q.screenshot("prayer-book-screen.png");

        q.client(() -> ((PrayerBookScreen) q.mc.screen).clickTab(1));
        q.waitServer("preset 2 selected", 40, () -> PrayerService.data(q.player()).selectedPreset() == 1);
        q.client(() -> ((PrayerBookScreen) q.mc.screen).clickSlot(PrayerSlot.AUGURY));
        q.waitServer("preset 2 mask", 40, () -> PrayerService.data(q.player()).presetMask(1) == 0);
        q.note("Augury stays locked at level 70; Piety cleared Attack and Strength; overheads swap");
        q.input.closeScreen();
    }

    /** Check the orb alongside vanilla widgets while an overhead prayer is active. */
    private static void orbLayouts(QaContext q) {
        q.cmd("effect give @s minecraft:speed 30 0 true");
        q.waitClient("active effect", 40, () -> !q.mc.player.getActiveEffects().isEmpty());
        q.input.openInventory();
        q.screenshot("prayer-inventory-active.png");
        q.input.closeScreen();
        q.cmd("effect clear @s minecraft:speed");
        q.cmd("item replace entity @s weapon.offhand with minecraft:shield");
        HumanoidArm original = q.client(() -> q.mc.player.getMainArm());
        AttackIndicatorStatus indicator = q.client(() -> q.mc.options.attackIndicator().get());
        try {
            q.client(() -> q.mc.player.setMainArm(HumanoidArm.LEFT));
            q.waitClient("right-side shield", 40, () -> !q.mc.player.getOffhandItem().isEmpty()
                    && q.mc.player.getMainArm() == HumanoidArm.LEFT);
            q.screenshot("prayer-left-handed.png");
            q.input.hold("minecraft:iron_axe");
            q.client(() -> {
                q.mc.player.setMainArm(HumanoidArm.RIGHT);
                q.mc.options.attackIndicator().set(AttackIndicatorStatus.HOTBAR);
                q.mc.player.resetAttackStrengthTicker();
            });
            q.screenshot("prayer-attack-indicator.png");
        } finally {
            q.client(() -> {
                q.mc.player.setMainArm(original);
                q.mc.options.attackIndicator().set(indicator);
            });
            q.cmd("item replace entity @s weapon.offhand with minecraft:air");
        }
    }

    /** Points drain while active, depletion turns prayers off, removing the book turns them off. */
    static void drainAndLifecycle(QaContext q) {
        setup(q, 43, 43);
        q.gameMode(GameType.SURVIVAL);
        equipBook(q);
        setPreset(q, 0, PrayerSlot.PROTECT_FROM_MELEE.bit() | PrayerSlot.DEFENCE.bit() | PrayerSlot.ATTACK.bit());
        toggle(q, true);
        q.waitServer("a point to drain", 120, () -> PrayerService.data(q.player()).points() < 43);
        q.waitClient("client overhead", 40, () -> PrayerPlatform.getPrayerData(q.mc.player).overhead() == 3);
        boolean modifier = q.server(() -> {
            AttributeInstance attack = q.player().getAttribute(Attributes.ATTACK_DAMAGE);
            return attack != null && attack.getModifier(PrayerService.MELEE_MODIFIER) != null;
        });
        QaContext.check(modifier, "Attack prayer should add the melee damage modifier");

        q.view(CameraType.THIRD_PERSON_FRONT, false);
        q.ticks(5);
        q.screenshot("prayer-hud-overhead.png");
        q.resetView();
        orbLayouts(q);

        q.server(() -> {
            PrayerData data = PrayerService.data(q.player());
            double before = data.drainAccumulator();
            PrayerService.toggle(q.player(), data);
            PrayerService.toggle(q.player(), data);
            QaContext.near(data.drainAccumulator(), before, 0.000001, "toggling must preserve fractional drain");
        });
        q.server(() -> {
            PrayerData data = PrayerService.data(q.player());
            data.setPoints(1);
            data.setDrainAccumulator(0.99);
        });
        q.waitServer("depletion", 60, () -> !PrayerService.data(q.player()).active());
        QaContext.equal(serverData(q).points(), 0, "points after depleting");
        boolean refused = q.server(() -> !PrayerService.tryActivate(q.player(), PrayerService.data(q.player())));
        QaContext.check(refused && !serverData(q).active(), "prayers must not turn on with 0 points");

        q.server(() -> PrayerService.data(q.player()).setPoints(20));
        toggle(q, true);
        q.server(() -> {
            PrayerPlatform.unequipPrayerBook(q.player());
        });
        q.waitServer("book removal to end prayers", 40, () -> !PrayerService.data(q.player()).active());
        boolean leftover = q.server(() -> {
            AttributeInstance attack = q.player().getAttribute(Attributes.ATTACK_DAMAGE);
            return attack != null && attack.getModifier(PrayerService.MELEE_MODIFIER) != null;
        });
        QaContext.check(!leftover, "melee modifier left behind after the book was removed");
        q.note("drained, depleted, refused at 0 points, removed with the book");
    }

    /** Defence and Protect reduce damage, Redemption saves a low-health player once, Retribution hits nearby mobs. */
    static void combat(QaContext q) {
        setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        q.cmd("difficulty normal");
        equipBook(q);
        setPreset(q, 0, PrayerSlot.PIETY.bit() | PrayerSlot.PROTECT_FROM_MAGIC.bit());
        toggle(q, true);
        float health = q.server(() -> {
            ServerPlayer player = q.player();
            player.setHealth(20.0F);
            player.invulnerableTime = 0;
            player.hurtServer(q.level(), q.level().damageSources().magic(), 10.0F);
            return player.getHealth();
        });
        QaContext.near(health, 20.0 - 10.0 * 0.85 * 0.6, 0.05, "health after a 10-damage magic hit with Piety + Protect from Magic");

        int zombieId = q.server(() -> {
            Zombie zombie = EntityType.ZOMBIE.create(q.level(), EntitySpawnReason.COMMAND);
            QaContext.check(zombie != null, "could not create a zombie");
            zombie.setPos(2.5, QaSuite.FLOOR + 1, 2.5);
            zombie.setNoAi(true);
            // Keep the crit target alive in daylight while the healing test advances the clock.
            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
            q.level().addFreshEntity(zombie);
            return zombie.getId();
        });
        float zombieBefore = q.server(() -> ((Zombie) q.level().getEntity(zombieId)).getHealth());
        int hit = q.server(() -> PrayerCombat.retribution(q.player(), 99));
        float zombieAfter = q.server(() -> ((Zombie) q.level().getEntity(zombieId)).getHealth());
        QaContext.check(hit == 1 && zombieAfter < zombieBefore,
                "Retribution should hit the zombie once (hit " + hit + ", health " + zombieBefore + " -> " + zombieAfter + ")");

        q.view(CameraType.THIRD_PERSON_FRONT, false);
        q.ticks(5);
        q.screenshot("prayer-combat.png");
        q.resetView();

        setPreset(q, 0, PrayerSlot.REDEMPTION.bit());
        float saved = q.server(() -> {
            ServerPlayer player = q.player();
            player.setHealth(20.0F);
            player.invulnerableTime = 0;
            player.hurtServer(q.level(), q.level().damageSources().magic(), 19.0F);
            return player.getHealth();
        });
        PrayerData after = serverData(q);
        QaContext.near(saved, 1.0 + PrayerCombat.redemptionHeal(20.0F), 0.05, "health after Redemption");
        QaContext.check(!after.active() && after.points() == 0, "Redemption should use every point and end prayers, got "
                + after.points() + " points, active " + after.active());

        q.server(() -> PrayerService.data(q.player()).setPoints(99));
        setPreset(q, 0, PrayerSlot.RAPID_HEAL.bit());
        q.gameRule("naturalRegeneration", false);
        toggle(q, true);
        q.server(() -> q.player().setHealth(10.0F));
        q.ticks(PrayerCombat.RAPID_HEAL_INTERVAL + 20);
        float noRegen = q.server(() -> q.player().getHealth());
        QaContext.near(noRegen, 10.0, 0.01, "Rapid Heal must respect naturalRegeneration=false");
        q.gameRule("naturalRegeneration", true);
        toggle(q, false);
        q.note("magic hit " + health + " HP left, Retribution hit, Redemption saved at " + saved);
        magicDamage(q, zombieId);
        apothicSwing(q, zombieId);
    }

    /** Simulates a mod spell with a player owner, using a vanilla damage type in the magic tag. */
    private static void magicDamage(QaContext q, int zombieId) {
        setPreset(q, 0, PrayerSlot.AUGURY.bit());
        toggle(q, true);
        q.server(() -> {
            ServerPlayer player = q.player();
            Zombie target = (Zombie) q.level().getEntity(zombieId);
            QaContext.check(target != null && target.isAlive(), "spell target disappeared");
            var sources = q.level().damageSources();
            float spell = PrayerCombat.modifyIncomingDamage(target, sources.indirectMagic(player, player), 10.0F);
            QaContext.near(spell, 12.0, 0.001, "Augury should boost a player-owned magic hit");
            float melee = PrayerCombat.modifyIncomingDamage(target, sources.playerAttack(player), 10.0F);
            QaContext.near(melee, 10.0, 0.001, "Augury should leave melee alone");
        });
        toggle(q, false);
    }

    /** With Apothic Attributes loaded, Piety's crit chance is a transient modifier that lasts for one swing only. */
    private static void apothicSwing(QaContext q, int zombieId) {
        if (!Platform.isModLoaded(PrayerCombat.APOTHIC_ID)) {
            q.note("Apothic Attributes not loaded: vanilla grounded-crit path");
            return;
        }
        q.server(() -> PrayerService.data(q.player()).setPoints(99));
        setPreset(q, 0, PrayerSlot.PIETY.bit());
        toggle(q, true);
        q.ticks(30);
        String result = q.server(() -> {
            ServerPlayer player = q.player();
            Holder.Reference<Attribute> crit = BuiltInRegistries.ATTRIBUTE.get(
                    Identifier.fromNamespaceAndPath(PrayerCombat.APOTHIC_ID, "crit_chance")).orElse(null);
            QaContext.check(crit != null, "apothic_attributes:crit_chance is not registered");
            AttributeInstance instance = player.getAttribute(crit);
            QaContext.check(instance != null, "player has no Apothic crit chance attribute");
            double base = instance.getValue();
            QaContext.check(q.level().getEntity(zombieId) instanceof Zombie, "Apothic swing target disappeared");
            QaContext.check(player.onGround() && player.getAttackStrengthScale(0.5F) > 0.9F, "expected a charged grounded swing");
            PrayerCombat.beginApothicSwing(player, q.level().getEntity(zombieId));
            AttributeModifier during = instance.getModifier(PrayerCombat.APOTHIC_SWING_MODIFIER);
            double boosted = instance.getValue();
            PrayerCombat.endApothicSwing(player, PrayerService.data(player));
            AttributeModifier afterSwing = instance.getModifier(PrayerCombat.APOTHIC_SWING_MODIFIER);
            return (during == null ? "none" : Double.toString(during.amount())) + "|" + base + "|" + boosted + "|"
                    + (afterSwing == null ? "removed" : "left");
        });
        String[] parts = result.split("\\|");
        QaContext.equal(parts[0], "0.25", "Piety's per-swing crit modifier (" + result + ")");
        QaContext.near(Double.parseDouble(parts[2]) - Double.parseDouble(parts[1]), 0.25, 0.001, "crit chance during the swing");
        QaContext.equal(parts[3], "removed", "per-swing modifier after the swing");
        toggle(q, false);
        q.note("Apothic: +25% crit chance for one swing, then removed");
    }
}
