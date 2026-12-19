package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
//? if >=26.1 {
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.golem.IronGolem;
//?} else {
/*import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Milestone 2: equipment (PORTING.md, second milestone). */
final class M2Tests {
    private static final String[] SLOTS = {"head", "chest", "legs", "feet"};

    private M2Tests() {
    }

    /** Creative search for longswords, rune gear, godswords and dragon gear. */
    static void creative(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.input.openInventory();
        Object[][] searches = {{"longsword", "rune_longsword"}, {"rune", "rune_platebody_g"},
                {"godsword", "bandos_godsword"}, {"dragon", "dragon_platebody"}};
        List<String> counts = new ArrayList<>();
        for (Object[] search : searches) {
            String text = (String) search[0];
            List<String> results = q.input.creativeSearch(text);
            // Every Wildycraft item whose name contains the text must be found.
            List<String> expected = q.client(() -> BuiltInRegistries.ITEM.stream()
                    .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("wildycraft"))
                    .map(ItemStack::new)
                    .filter(stack -> stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(text))
                    .map(QaContext::id).filter(id -> !id.equals("wildycraft:gielinor_farmland")).toList());
            List<String> missing = new ArrayList<>(expected);
            missing.removeAll(results);
            QaContext.check(missing.isEmpty(), "search '" + text + "' misses " + missing);
            QaContext.check(results.contains("wildycraft:" + search[1]), "search '" + text + "' misses " + search[1]);
            counts.add(text + ": " + expected.size() + " Wildycraft items");
            q.screenshot("m2-search-" + text + ".png");
        }
        q.note(String.join(", ", counts));
    }

    /** Longsword damage on an unarmored target, the Bandos melee bonus and the Granite Maul launch. */
    static void weapons(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        List<String> notes = new ArrayList<>();
        String[][] swords = {{"mithril_longsword", "10"}, {"adamant_longsword", "17"}, {"rune_longsword", "35"}};
        for (String[] sword : swords) {
            q.input.hold("wildycraft:" + sword[0]);
            // The server applies a new held item's attribute modifiers on the player's next tick.
            double expected = Double.parseDouble(sword[1]);
            try {
                q.waitServer(sword[0] + " attack damage", 40,
                        () -> Math.abs(q.player().getAttributeValue(Attributes.ATTACK_DAMAGE) - expected) < 1.0E-4);
            } catch (QaContext.QaFailure e) {
                // Report the value the server settled on.
                QaContext.near(q.server(() -> q.player().getAttributeValue(Attributes.ATTACK_DAMAGE)), expected, 1.0E-4,
                        sword[0] + " attack damage");
            }
            float damage = hitGolem(q);
            QaContext.near(damage, Float.parseFloat(sword[1]), 0.01, sword[0] + " hit on an iron golem");
            notes.add(sword[0] + " " + damage);
        }

        // Bandos armor adds 5 + 15 + 10 + 8 = 38% to melee damage only.
        equip(q, "helm_of_neitiznot", "bandos_chestplate", "bandos_tassets", "bandos_boots");
        q.input.hold("wildycraft:mithril_longsword");
        float bandosHit = hitGolem(q);
        QaContext.near(bandosHit, 13.8, 0.01, "mithril longsword hit in Bandos armor");
        float arrow = damageGolem(q, "minecraft:arrow");
        QaContext.near(arrow, 10.0, 0.01, "10 arrow damage from a player in Bandos armor");
        float melee = damageGolem(q, "minecraft:player_attack");
        QaContext.near(melee, 13.8, 0.01, "10 player_attack damage from a player in Bandos armor");
        notes.add("Bandos: click " + bandosHit + ", arrow " + arrow + ", player_attack " + melee);
        unequip(q);

        double[] sword = launch(q, "wildycraft:rune_longsword");
        double[] maul = launch(q, "wildycraft:granite_maul");
        QaContext.check(maul[0] >= 2.5 && maul[0] > sword[0] + 1.0, String.format(Locale.ROOT,
                "Granite Maul knockback %.2f blocks vs rune longsword %.2f", maul[0], sword[0]));
        QaContext.check(maul[1] >= 1.0, String.format(Locale.ROOT, "Granite Maul lifted the cow only %.2f blocks", maul[1]));
        notes.add(String.format(Locale.ROOT, "cow pushed %.2f by rune longsword, %.2f (up %.2f) by Granite Maul",
                sword[0], maul[0], maul[1]));
        q.note(String.join("; ", notes));
    }

    private static IronGolem summonGolem(QaContext q) {
        q.discardMobs();
        q.cmd("summon minecraft:iron_golem 0.5 -60 2.5 {NoAI:1b,Silent:1b,Tags:[\"qa\"]}");
        List<IronGolem> golems = q.entities(IronGolem.class, 16, golem -> true);
        QaContext.equal(golems.size(), 1, "iron golems");
        return golems.get(0);
    }

    /** A fully charged click on a fresh iron golem; returns the health it lost. */
    private static float hitGolem(QaContext q) {
        IronGolem golem = summonGolem(q);
        float before = q.server(golem::getHealth);
        q.input.aim(golem);
        q.waitClient("full attack strength", 100, () -> q.mc.player.getAttackStrengthScale(0.5F) >= 1.0F);
        q.input.attack();
        q.waitServer("the golem to be hurt", 40, () -> golem.getHealth() < before);
        return before - q.server(golem::getHealth);
    }

    /** /damage from the player with the given damage type on a fresh iron golem; returns the health it lost. */
    private static float damageGolem(QaContext q, String type) {
        IronGolem golem = summonGolem(q);
        float before = q.server(golem::getHealth);
        q.cmd("damage @e[type=minecraft:iron_golem,tag=qa,limit=1] 10 " + type + " by @s");
        return before - q.server(golem::getHealth);
    }

    /** Hits a 500-health cow; returns its horizontal distance after a second and its greatest rise. */
    private static double[] launch(QaContext q, String weapon) {
        q.discardMobs();
        q.input.hold(weapon);
        // Charge the weapon before summoning the cow so it cannot wander off the crosshair during cooldown.
        q.waitClient("full attack strength", 100, () -> q.mc.player.getAttackStrengthScale(0.5F) >= 1.0F);
        q.cmd("summon minecraft:cow 0.5 -60 2.5 {Silent:1b,Tags:[\"qa\"]}",
                "attribute @e[type=minecraft:cow,tag=qa,limit=1] " + QaCompat.attribute("max_health") + " base set 500",
                "attribute @e[type=minecraft:cow,tag=qa,limit=1] " + QaCompat.attribute("movement_speed") + " base set 0");
        Cow cow = q.entities(Cow.class, 16, c -> true).get(0);
        q.server(() -> {
            cow.setHealth(500);
            cow.getNavigation().stop();
            cow.setDeltaMovement(0, 0, 0);
        });
        Vec3 start = q.server(cow::position);
        q.input.aim(cow);
        q.input.attack();
        q.waitServer("the cow to be hurt", 40, () -> cow.getHealth() < 500);
        double rise = 0;
        for (int i = 0; i < 20; i++) {
            rise = Math.max(rise, q.server(() -> cow.getY()) - start.y);
            q.ticks(1);
        }
        Vec3 end = q.server(cow::position);
        double distance = Math.sqrt((end.x - start.x) * (end.x - start.x) + (end.z - start.z) * (end.z - start.z));
        return new double[]{distance, rise};
    }

    static void equip(QaContext q, String... pieces) {
        for (int i = 0; i < SLOTS.length; i++) {
            q.cmd("item replace entity @s armor." + SLOTS[i] + " with "
                    + (pieces[i].contains(":") ? pieces[i] : "wildycraft:" + pieces[i]));
        }
    }

    static void unequip(QaContext q) {
        for (String slot : SLOTS) {
            q.cmd("item replace entity @s armor." + slot + " with minecraft:air");
        }
    }

    static void equipSet(QaContext q, String set) {
        if (set.equals("bandos")) {
            equip(q, "helm_of_neitiznot", "bandos_chestplate", "bandos_tassets", "bandos_boots");
        } else {
            String suffix = set.endsWith("_t") || set.endsWith("_g") ? set.substring(set.length() - 2) : "";
            String metal = suffix.isEmpty() ? set : set.substring(0, set.length() - 2);
            equip(q, metal + "_med_helm" + suffix, metal + "_platebody" + suffix, metal + "_platelegs" + suffix,
                    metal + "_boots" + suffix);
        }
    }

    private static float maxHealth(QaContext q) {
        return q.server(() -> q.player().getMaxHealth());
    }

    private static void waitMaxHealth(QaContext q, float expected, int ticks, String what) {
        q.waitServer(what + ": maximum health " + expected + " (now " + maxHealth(q) + ")", ticks,
                () -> Math.abs(q.player().getMaxHealth() - expected) < 0.01F);
    }

    /** Health boosts of full and mixed sets, damage absorption, and armor in first and third person. */
    static void armor(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.gameRule("naturalRegeneration", false);
        List<String> notes = new ArrayList<>();

        // Mithril and Adamant add no health; rune pieces add 1/2/1/1 boost levels of 4 health each.
        for (String set : new String[]{"mithril", "adamant"}) {
            equipSet(q, set);
            q.ticks(30);
            QaContext.near(maxHealth(q), 20.0, 0.01, "maximum health in full " + set);
        }
        for (String set : new String[]{"rune", "rune_t", "rune_g"}) {
            equipSet(q, set);
            waitMaxHealth(q, 40, 40, "full " + set);
        }
        equip(q, "rune_med_helm", "rune_platebody", "mithril_platelegs", "mithril_boots");
        waitMaxHealth(q, 32, 40, "rune helm and platebody with mithril legs and boots");
        q.cmd("item replace entity @s armor.head with wildycraft:mithril_med_helm");
        waitMaxHealth(q, 28, 40, "after swapping the rune helm for mithril");
        unequip(q);
        long removed = q.runtime.ticks();
        waitMaxHealth(q, 20, 260, "after removing all armor");
        notes.add("health 20/20/40/40/40 for mithril/adamant/rune/trimmed/gold, 32 mixed, 28 after swap, back to 20 "
                + (q.runtime.ticks() - removed) + " ticks after removal");

        // A hit of 20 that armor can absorb, and armor-bypassing magic damage.
        Object[][] hits = {{"adamant", "minecraft:mob_attack", 20, 2.0}, {"adamant", "minecraft:magic", 5, 5.0},
                {"dragon", "minecraft:mob_attack", 20, 0.4}, {"bandos", "minecraft:mob_attack", 20, 0.4}};
        for (Object[] hit : hits) {
            equipSet(q, (String) hit[0]);
            q.ticks(2);
            float lost = damagePlayer(q, (String) hit[1], (Integer) hit[2]);
            QaContext.near(lost, (Double) hit[3], 0.01, hit[2] + " " + hit[1] + " in " + hit[0]);
            notes.add(hit[0] + " " + hit[2] + " " + hit[1] + " -> " + lost);
        }
        unequip(q);

        // Rendering: worn armor and large weapons in third and first person.
        Object[][] looks = {{"rune", "wildycraft:rune_longsword", true}, {"bandos", "wildycraft:zamorakian_spear", false},
                {"dragon", "wildycraft:granite_maul", true}};
        for (Object[] look : looks) {
            String name = look[0] + (look[0].equals("rune") ? "" : look[0].equals("bandos") ? "-spear" : "-maul");
            equipSet(q, (String) look[0]);
            q.input.hold((String) look[1]);
            q.client(() -> {
                q.mc.player.setYRot(0);
                q.mc.player.setXRot(0);
            });
            q.view(CameraType.THIRD_PERSON_FRONT, true);
            q.screenshot("m2-3p-" + name + ".png");
            if ((Boolean) look[2]) {
                q.resetView();
                q.screenshot("m2-1p-" + name + ".png");
            }
            q.resetView();
        }
        unequip(q);
        q.note(String.join("; ", notes));
    }

    /** Sets full health, deals /damage to the player and returns the health lost. */
    private static float damagePlayer(QaContext q, String type, int amount) {
        float before = q.server(() -> {
            ServerPlayer player = q.player();
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            return player.getHealth();
        });
        q.cmd("damage @s " + amount + " " + type);
        return before - q.server(() -> q.player().getHealth());
    }

    /** Pickaxe tiers on the stage 1 ores, and digging, chopping and tilling with the other mithril tools. */
    static void tools(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        Object[][] cases = {{"mithril_pickaxe", "mithril_ore", true}, {"mithril_pickaxe", "adamantite_ore", false},
                {"adamant_pickaxe", "runite_ore", true}, {"rune_pickaxe", "runite_ore", true}};
        List<String> notes = new ArrayList<>();
        int[] runiteTicks = new int[2];
        for (Object[] c : cases) {
            String tool = (String) c[0];
            String ore = "wildycraft:" + c[1];
            q.setblock(0, -60, 2, ore);
            q.input.hold("wildycraft:" + tool);
            q.input.aim(0, -60, 2, Direction.NORTH);
            String shot = "m2-mine-" + tool + ".png";
            if (!q.screenshots().contains(shot)) {
                q.screenshot(shot);
            }
            int ticks = q.input.mine(0, -60, 2, Direction.NORTH, 400);
            boolean drops = (Boolean) c[2];
            QaContext.equal(q.droppedItems(0, -60, 2, 1.5), drops ? List.of("1x " + ore) : List.of(), c[1] + " mined with " + tool);
            if (c[1].equals("runite_ore")) {
                runiteTicks[tool.startsWith("rune") ? 1 : 0] = ticks;
            }
            notes.add(tool + " on " + c[1] + (drops ? " drops" : " nothing") + " (" + ticks + " ticks)");
            q.clearDrops();
        }
        QaContext.check(runiteTicks[1] < runiteTicks[0], "rune pickaxe (" + runiteTicks[1]
                + " ticks) must mine runite faster than adamant (" + runiteTicks[0] + ")");

        Object[][] digs = {{"mithril_shovel", "minecraft:dirt", Direction.NORTH}, {"mithril_hatchet", "minecraft:oak_log", Direction.NORTH}};
        for (Object[] dig : digs) {
            q.setblock(0, -60, 2, (String) dig[1]);
            q.input.hold("wildycraft:" + dig[0]);
            int ticks = q.input.mine(0, -60, 2, (Direction) dig[2], 200);
            QaContext.equal(q.droppedItems(0, -60, 2, 1.5), List.of("1x " + dig[1]), dig[1] + " dug with " + dig[0]);
            QaContext.equal(q.mainHand().getDamageValue(), 1, dig[0] + " wear");
            notes.add(dig[0] + " on " + dig[1] + " (" + ticks + " ticks)");
            q.clearDrops();
        }
        q.setblock(0, -61, 2, "minecraft:dirt");
        q.input.hold("wildycraft:mithril_hoe");
        q.input.aim(0, -61, 2, Direction.UP);
        q.input.use();
        QaContext.equal(q.block(0, -61, 2), "minecraft:farmland", "dirt tilled with a mithril hoe");
        notes.add("mithril_hoe tills dirt");
        q.note(String.join(", ", notes));
    }

    /** A rune block unpacked in the survival 2x2 grid, and a longsword and pickaxe crafted from bars. */
    static void crafting(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        // Inventory menu: result 0, grid 1-4, hotbar 36-44.
        q.cmd("item replace entity @s hotbar.7 with wildycraft:rune_block");
        q.input.openInventory();
        q.input.waitMenuItem(43, "wildycraft:rune_block", 1);
        q.input.distribute(43, 1);
        q.input.waitMenuItem(0, "wildycraft:rune_bar", 9);
        q.screenshot("m2-inv-craft.png");
        q.input.quickMove(0);
        q.input.closeScreen();
        QaContext.equal(q.count("wildycraft:rune_bar"), 9, "rune bars from the 2x2 grid");
        QaContext.equal(q.count("wildycraft:rune_block"), 0, "rune blocks left");

        q.clearInventory();
        q.setblock(0, -60, 2, "minecraft:crafting_table");
        q.cmd("item replace entity @s hotbar.0 with wildycraft:rune_bar 2",
                "item replace entity @s hotbar.1 with minecraft:stick 3",
                "item replace entity @s hotbar.2 with wildycraft:mithril_bar 3");
        q.input.aim(0, -60, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);
        int hotbar = M1Tests.CRAFT_HOTBAR;
        q.input.waitMenuItem(hotbar + 2, "wildycraft:mithril_bar", 3);
        q.input.distribute(hotbar, 2, 5);
        q.input.distribute(hotbar + 1, 8);
        q.input.waitMenuItem(0, "wildycraft:rune_longsword", 1);
        q.input.quickMove(0);
        q.input.distribute(hotbar + 2, 1, 2, 3);
        q.input.distribute(hotbar + 1, 5, 8);
        q.input.waitMenuItem(0, "wildycraft:mithril_pickaxe", 1);
        q.input.quickMove(0);
        q.input.closeScreen();
        QaContext.equal(q.count("wildycraft:rune_longsword"), 1, "rune longswords crafted");
        QaContext.equal(q.count("wildycraft:mithril_pickaxe"), 1, "mithril pickaxes crafted");
        QaContext.equal(q.count("minecraft:stick"), 0, "sticks left");
        q.note("rune block -> 9 bars in the 2x2 grid; 2 rune bars + stick -> rune longsword; 3 mithril bars + 2 sticks -> mithril pickaxe");
    }
}
