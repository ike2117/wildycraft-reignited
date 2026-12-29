package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.EquipmentSettings;
import io.github.ike2117.wildycraft.equipment.MeleeCrit;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/** The melee armor: what sets add up to, what its crit chance does and does not apply to, tooltips and the setting. */
final class ProgressionArmorTests {
    static final List<EquipmentSlot> SLOTS =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    /** Vanilla protects a respawned player this long, which must not reach the next test. */
    private static final int SPAWN_PROTECTION = 60;
    /** An attack speed that charges every swing at once, for full damage and sweeps. */
    static final double ALWAYS_CHARGED = 1024.0;
    private static final float MELEE_DAMAGE = 10.0F;
    /** Without Sweeping Edge. */
    private static final double SWEEP_DAMAGE = 1.0;

    /** A full set, head to feet, and what it adds up to. Damage and crit chance are fractions. */
    private record ArmorSet(String name, List<String> pieces, double armor, double toughness, double knockback, double damage,
            double crit, double prayer, String scimitar) {
    }

    private static final ArmorSet TORVA = new ArmorSet("torva", List.of("torva_full_helm", "torva_platebody",
            "torva_platelegs", "avernic_boots"), 20, 12, 0.4, 0.20, 0.40, 4, "dragon");
    private static final List<ArmorSet> SETS = List.of(
            tier("mithril", 15, 0, 0.02, 0.04),
            tier("adamant", 17, 4, 0.04, 0.08),
            tier("rune", 20, 8, 0.06, 0.12),
            tier("dragon", 20, 8, 0.08, 0.16),
            new ArmorSet("fighter", List.of("helm_of_neitiznot", "fighter_torso", "obsidian_platelegs", "dragon_boots"),
                    18, 6, 0.0, 0.12, 0.24, 3, "dragon"),
            new ArmorSet("bandos", List.of("neitiznot_faceguard", "bandos_chestplate", "bandos_tassets", "primordial_boots"),
                    20, 10, 0.2, 0.15, 0.30, 5, "dragon"),
            TORVA);

    private ProgressionArmorTests() {
    }

    private static ArmorSet tier(String tier, double armor, double toughness, double damage, double crit) {
        return new ArmorSet(tier, List.of(tier + "_med_helm", tier + "_platebody", tier + "_platelegs", tier + "_boots"),
                armor, toughness, 0.0, damage, crit, 0, tier);
    }

    static void armorAndCrit(QaContext q) throws Exception {
        PrayerTests.setup(q, 99, 99);
        Difficulty original = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        q.gameMode(GameType.SURVIVAL);
        double originalCrit = EquipmentTests.apothicCritBase(q, 0.0);
        try {
            q.server(() -> QaContext.check(MeleeCrit.isRegistered(), "wildycraft:melee_crit_chance is not registered"));
            for (ArmorSet set : SETS) {
                totals(q, set);
                portrait(q, "progression-armor-" + set.name() + ".png");
            }
            q.resetView();
            prayerStacking(q);
            critScope(q, 0.40);
            q.server(() -> PrayerService.data(q.player()).setPoints(99));
            PrayerTests.toggle(q, true);
            critScope(q, 0.65);
            PrayerTests.toggle(q, false);
            q.server(() -> singlePieces(q));
            lifecycle(q);
        } finally {
            q.gameRule("keepInventory", false);
            wear(q, List.of("", "", "", ""));
            EquipmentTests.apothicCritBase(q, originalCrit);
            q.discardMobs();
            EquipmentTests.difficulty(q, original);
        }
        tooltips(q);
        settings();
        q.note("7 sets, melee-only crits, refreshes, tooltips and equipment.json checked");
    }

    /** Puts pieces on, head to feet; an empty name clears the slot. */
    static void wear(QaContext q, List<String> pieces) {
        q.server(() -> {
            for (int i = 0; i < SLOTS.size(); i++) {
                String piece = pieces.get(i);
                q.player().setItemSlot(SLOTS.get(i), piece.isEmpty() ? ItemStack.EMPTY : QaItems.stack(piece));
            }
        });
        q.ticks(3);
    }

    static void wearTorva(QaContext q) {
        wear(q, TORVA.pieces());
    }

    private static void totals(QaContext q, ArmorSet set) {
        q.cmd("item replace entity @s weapon.mainhand with minecraft:air");
        wear(q, set.pieces());
        q.server(() -> {
            ServerPlayer player = q.player();
            String name = set.name();
            QaContext.near(player.getAttributeValue(Attributes.ARMOR), set.armor(), 0.001, name + " armor");
            QaContext.near(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS), set.toughness(), 0.001, name + " toughness");
            QaContext.near(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), set.knockback(), 0.001, name + " knockback resistance");
            QaContext.near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 1.0 + set.damage(), 0.001, name + " damage with fists");
            QaContext.near(MeleeCrit.value(player), set.crit(), 0.001, name + " melee crit chance");
            QaContext.near(PrayerTests.apothicCritInstance(q).getValue(), set.crit(), 0.001, name + " copied to Apothic's crit chance");
            QaContext.near(PrayerBonus.value(player), set.prayer(), 0.001, name + " Prayer bonus");
        });
        q.waitClient("the client to see the " + set.name() + " bonuses", 40,
                () -> Math.abs(MeleeCrit.value(q.mc.player) - set.crit()) < 0.001);
        q.input.hold("wildycraft:" + set.scimitar() + "_scimitar");
    }

    /** The player from the front, with whatever is held and worn. */
    static void portrait(QaContext q, String file) {
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        q.client(() -> {
            q.mc.player.setXRot(4);
            q.mc.player.setYRot(-55);
        });
        q.ticks(5);
        q.screenshot(file);
    }

    /** Armor counts towards the base and Piety multiplies that, also with a two-handed weapon. Leaves Torva on. */
    private static void prayerStacking(QaContext q) {
        PrayerTests.equipBook(q);
        PrayerTests.setPreset(q, 0, PrayerSlot.PIETY.bit());
        PrayerTests.toggle(q, true);
        q.input.hold("wildycraft:dragon_scimitar");
        q.ticks(3);
        double scimitar = q.server(() -> q.player().getAttributeValue(Attributes.ATTACK_DAMAGE));
        QaContext.near(scimitar, 7.75 * 1.20 * 1.15, 0.001, "Dragon scimitar with Torva and Piety");
        q.input.hold(EquipmentTests.SCYTHE);
        q.ticks(3);
        double scythe = q.server(() -> q.player().getAttributeValue(Attributes.ATTACK_DAMAGE));
        QaContext.near(scythe, 40.0 * 1.20 * 1.15, 0.001, "scythe with Torva and Piety");
        QaContext.near(q.server(() -> PrayerTests.apothicCritInstance(q).getValue()), 0.65, 0.001, "crit chance with a scythe");
        PrayerTests.toggle(q, false);
    }

    /** 80 real hits of each kind with no crit chance but the armor's and prayers'. */
    private static void critScope(QaContext q, double chance) {
        q.input.hold("wildycraft:dragon_scimitar");
        q.ticks(3);
        q.server(() -> {
            LivingEntity target = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 2.5);
            LivingEntity bystander = EquipmentTests.spawn(q, EntityType.HUSK, 1.3, 2.5);
            ServerPlayer player = q.player();
            QaContext.near(PrayerTests.apothicCritInstance(q).getValue(), chance, 0.001, "crit chance before the hits");
            double originalSpeed = attackSpeed(player, ALWAYS_CHARGED);
            player.setYRot(0.0F);
            player.setSprinting(false);
            List<String> report = new ArrayList<>();
            try {
                crits(q, target, report, "scimitar", chance, player.getAttributeValue(Attributes.ATTACK_DAMAGE), () -> player.attack(target));
                crits(q, bystander, report, "sweep", chance, SWEEP_DAMAGE, () -> {
                    target.setHealth(100.0F);
                    target.invulnerableTime = 0;
                    player.attack(target);
                });
                otherDamage(q, player, target, report, chance);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                crits(q, target, report, "fist", chance, MELEE_DAMAGE, () -> melee(q, target));
            } finally {
                attackSpeed(player, originalSpeed);
                EquipmentTests.discard(target, bystander);
            }
            q.note("crit chance " + chance + ": " + String.join(", ", report));
        });
    }

    /** Sets the player's base attack speed and returns the one before. */
    static double attackSpeed(ServerPlayer player, double value) {
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        QaContext.check(speed != null, "the player has no attack speed");
        double original = speed.getBaseValue();
        speed.setBaseValue(value);
        return original;
    }

    private static void melee(QaContext q, LivingEntity target) {
        ServerCompat.hurt(target, q.level(), q.level().damageSources().playerAttack(q.player()), MELEE_DAMAGE);
    }

    private static void otherDamage(QaContext q, ServerPlayer player, LivingEntity target, List<String> report, double chance) {
        var sources = q.level().damageSources();
        var arrow = PrayerTests.create(q, EntityType.ARROW);
        QaContext.check(arrow != null, "could not create an arrow");
        plain(q, target, report, "arrow", chance, () -> ServerCompat.hurt(target, q.level(), sources.arrow(arrow, player), 10.0F));
        plain(q, target, report, "thrown trident", chance,
                () -> ServerCompat.hurt(target, q.level(), sources.trident(arrow, player), 10.0F));
        plain(q, target, report, "spell", chance,
                () -> ServerCompat.hurt(target, q.level(), sources.indirectMagic(player, player), 10.0F));
        plain(q, target, report, "thorns", chance, () -> ServerCompat.hurt(target, q.level(), sources.thorns(player), 10.0F));
        plain(q, target, report, "Retribution", chance, () -> PrayerCombat.retribution(player, 99));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        plain(q, target, report, "bow punch", chance, () -> melee(q, target));
    }

    /** Hits for {@code damage}, and for that times Apothic's crit damage, but for nothing else. */
    static void crits(QaContext q, LivingEntity target, List<String> report, String name, double chance, double damage, Runnable hit) {
        int normal = PrayerTests.critsBy(q, hits(q, target, report, name, chance, hit), name);
        QaContext.near(normal, damage * 100.0, 1.0, name + " damage without a crit, in hundredths");
    }

    private static void plain(QaContext q, LivingEntity target, List<String> report, String name, double chance, Runnable hit) {
        QaContext.equal(hits(q, target, report, name, chance, hit).size(), 1, "damage values, as it must not crit, of " + name + report);
    }

    private static Set<Integer> hits(QaContext q, LivingEntity target, List<String> report, String name, double chance, Runnable hit) {
        Set<Integer> dealt = PrayerTests.damageDealt(target, hit);
        report.add(name + " " + dealt);
        QaContext.check(!dealt.contains(0), name + " did no damage: " + dealt);
        QaContext.near(PrayerTests.apothicCritInstance(q).getValue(), chance, 0.001, "crit chance on the attribute after " + name);
        return dealt;
    }

    /** One piece on, swapped and off, each seen as soon as the game compares the equipment. */
    private static void singlePieces(QaContext q) throws ReflectiveOperationException {
        ServerPlayer player = q.player();
        changed(q, "", 0.28);
        changed(q, "bandos_chestplate", 0.38);
        changed(q, "torva_platebody", 0.40);
        AttributeInstance crit = PrayerTests.apothicCritInstance(q);
        crit.removeModifier(PrayerCombat.ARMOR_CRIT_MODIFIER);
        QaContext.near(crit.getValue(), 0.0, 0.001, "crit chance without the copy");
        PrayerService.resync(player);
        QaContext.near(crit.getValue(), 0.40, 0.001, "crit chance after a resync");
    }

    private static void changed(QaContext q, String chest, double expected) throws ReflectiveOperationException {
        q.player().setItemSlot(EquipmentSlot.CHEST, chest.isEmpty() ? ItemStack.EMPTY : QaItems.stack(chest));
        QaReflect.call(q.player(), "detectEquipmentUpdates");
        QaContext.near(PrayerTests.apothicCritInstance(q).getValue(), expected, 0.001, "crit chance with chest \"" + chest + "\"");
    }

    /** The new player after a death and the same one in another dimension, then without armor. */
    private static void lifecycle(QaContext q) {
        q.gameRule("keepInventory", true);
        q.cmd("kill @s");
        q.waitClient("the death screen", 40, () -> q.mc.screen instanceof DeathScreen);
        q.client(() -> q.mc.player.respawn());
        q.waitServer("the respawn", 100, () -> q.player().isAlive());
        q.ticks(SPAWN_PROTECTION);
        EquipmentTests.apothicCritBase(q, 0.0);
        critNow(q, 0.40, "after a respawn");
        q.cmd("execute in minecraft:the_nether run tp @s 0.5 200 0.5");
        q.waitServer("the Nether", 200, () -> q.player().level().dimension() == Level.NETHER);
        q.ticks(5);
        critNow(q, 0.40, "in the Nether");
        q.cmd("execute in minecraft:overworld run tp @s 0.5 -60 0.5");
        q.waitServer("the Overworld", 200, () -> q.player().level().dimension() == Level.OVERWORLD);
        q.ticks(20);
        critNow(q, 0.40, "back in the Overworld");
        wear(q, List.of("", "", "", ""));
        critNow(q, 0.0, "without armor");
    }

    private static void critNow(QaContext q, double expected, String when) {
        QaContext.near(q.server(() -> PrayerTests.apothicCritInstance(q).getValue()), expected, 0.001, "crit chance " + when);
    }

    private static void tooltips(QaContext q) {
        tooltip(q, q.server(() -> QaItems.stack("helm_of_neitiznot")), "+6% Melee Crit Chance", "+3% Attack Damage", "+3 Prayer Bonus");
        tooltip(q, q.server(() -> devoted(q, QaItems.stack("helm_of_neitiznot"))),
                "+6% Melee Crit Chance", "+3% Attack Damage", "+6 Prayer Bonus");
        tooltip(q, q.server(() -> QaItems.stack("bandos_chestplate")), "+10% Melee Crit Chance", "+5% Attack Damage", "+1 Prayer Bonus");
        tooltip(q, q.server(() -> QaItems.stack("torva_platebody")), "+12% Melee Crit Chance", "+6% Attack Damage", "+1 Prayer Bonus");
    }

    private static ItemStack devoted(QaContext q, ItemStack stack) {
        //? if >=1.21 {
        return QaItems.enchant(q, stack, PrayerBonus.DEVOTION, 3);
        //?} else {
        /*return QaItems.enchant(q, stack, PrayerBonus.DEVOTION.get(), 3);
        *///?}
    }

    private static void tooltip(QaContext q, ItemStack stack, String crit, String damage, String prayer) {
        List<String> lines = PrayerItemTests.tooltipLines(q, stack);
        QaContext.check(lines.containsAll(List.of(crit, damage, prayer)), "tooltip should have " + crit + ", " + damage + " and "
                + prayer + ", got " + lines);
        QaContext.equal(lines.stream().filter(line -> line.endsWith(" Prayer Bonus")).count(), 1L, "Prayer Bonus lines in " + lines);
        QaContext.check(lines.stream().noneMatch(line -> line.endsWith("% Crit Chance")), "crit chance should be melee only, got " + lines);
    }

    private static void settings() throws Exception {
        Path file = Files.createTempFile("wildycraft-equipment", ".json");
        try {
            Files.delete(file);
            scale(file, 1.0, false);
            QaContext.check(!Files.exists(file), "reading should not create the file");
            for (String content : List.of("{\"armorDamageScale\": 0.5}", "{\"armorDamageScale\": 0.0}", "{}")) {
                Files.writeString(file, content);
                scale(file, content.contains("0.5") ? 0.5 : content.contains("0.0") ? 0.0 : 1.0, false);
            }
            for (String content : List.of("{\"armorDamageScale\": -1}", "{\"armorDamageScale\": 99}",
                    "{\"armorDamageScale\": \"2\"}", "[]", "{\"armorDamageScale\": ")) {
                Files.writeString(file, content);
                scale(file, 1.0, true);
                QaContext.equal(Files.readString(file), content, "an invalid file after reading it");
            }
            List<String> saveProblems = new ArrayList<>();
            Files.deleteIfExists(file);
            QaContext.check(EquipmentSettings.save(file, 2.5, saveProblems::add), "saving a valid armorDamageScale should succeed");
            QaContext.equal(saveProblems.size(), 0, "no save problems expected: " + saveProblems);
            scale(file, 2.5, false);
            QaContext.check(!EquipmentSettings.save(file, -0.5, saveProblems::add), "saving negative armorDamageScale should fail");
            QaContext.check(!EquipmentSettings.save(file, 11.0, saveProblems::add), "saving oversized armorDamageScale should fail");
            QaContext.equal(saveProblems.size(), 2, "rejected save problems: " + saveProblems);
            scale(file, 2.5, false);
            Files.writeString(file, "{broken");
            saveProblems.clear();
            QaContext.check(!EquipmentSettings.save(file, 1.5, saveProblems::add), "saving over a corrupt file should fail");
            QaContext.equal(saveProblems.size(), 1, "corrupt file save problems: " + saveProblems);
            QaContext.equal(Files.readString(file), "{broken", "corrupt equipment file must not be overwritten");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void scale(Path file, double expected, boolean problem) {
        List<String> problems = new ArrayList<>();
        QaContext.near(EquipmentSettings.read(file, problems::add), expected, 1.0E-9, "armor damage scale");
        QaContext.equal(problems.size(), problem ? 1 : 0, "problems reported: " + problems);
    }
}
