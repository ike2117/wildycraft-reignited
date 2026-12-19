package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
//? if >=26.1 {
import net.minecraft.world.entity.animal.golem.IronGolem;
//?} else {
/*import net.minecraft.world.entity.animal.IronGolem;
*///?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** Milestone 4: magic materials, runes, staves, spell blasts, dispensers, Freeze Staff, and config-gated recipes. */
final class M4Tests {
    private static final int FLOOR = QaSuite.FLOOR;

    private static final List<String> RUNES = List.of(
            "air_rune", "water_rune", "earth_rune", "fire_rune", "body_rune", "blood_rune",
            "death_rune", "soul_rune", "cosmic_rune", "astral_rune", "mind_rune", "law_rune", "nature_rune");

    private static final List<String> COMBAT_STAVES = List.of(
            "fire_staff", "ice_staff", "air_staff", "earth_staff",
            "fire_battlestaff", "ice_battlestaff", "air_battlestaff", "earth_battlestaff",
            "mystic_fire_staff", "mystic_ice_staff", "mystic_air_staff", "mystic_earth_staff",
            "body_staff", "death_staff", "blood_staff",
            "ancient_death_staff", "ancient_blood_staff", "polypore_staff", "lunar_staff");

    private M4Tests() {
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.stream()
                .filter(i -> BuiltInRegistries.ITEM.getKey(i).toString().equals(id))
                .findFirst()
                .orElseThrow(() -> new QaContext.QaFailure("unknown item " + id));
    }

    /** All 35 new magic items exist and appear in their expected creative tabs. */
    static void creative(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.input.openInventory();

        List<String> ingredients = q.input.creativeTabItems("ingredients");
        for (String id : List.of("astral_shards", "ancient_staff_piece")) {
            QaContext.check(ingredients.contains("wildycraft:" + id), "ingredients tab misses wildycraft:" + id);
        }

        List<String> combat = q.input.creativeTabItems("combat");
        for (String id : RUNES) {
            QaContext.check(combat.contains("wildycraft:" + id), "combat tab misses wildycraft:" + id);
        }
        for (String id : COMBAT_STAVES) {
            QaContext.check(combat.contains("wildycraft:" + id), "combat tab misses wildycraft:" + id);
        }

        List<String> tools = q.input.creativeTabItems("tools_and_utilities");
        QaContext.check(tools.contains("wildycraft:freeze_staff"), "tools_and_utilities tab misses wildycraft:freeze_staff");

        q.input.creativeSearch("staff");
        q.screenshot("m4-creative.png");
        q.input.closeScreen();
        q.note("verified 35 M4 items across ingredients (2), combat (13 runes + 19 staves), tools_and_utilities (freeze_staff)");
    }

    /** Key M4 crafting recipes including knife remainder/breaking, both soul rune recipes, blood wood, and config toggles. */
    static void crafting(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, FLOOR + 1, 2, "minecraft:crafting_table");
        q.input.aim(0, FLOOR + 1, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);

        // Astral Shards with Knife (durability drops by 1).
        q.clearInventory();
        q.cmd("item replace entity @s hotbar.0 with minecraft:nether_star 1",
                "item replace entity @s hotbar.1 with wildycraft:knife 1");
        q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR, "minecraft:nether_star", 1);
        q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR + 1, "wildycraft:knife", 1);
        q.input.distribute(M1Tests.CRAFT_HOTBAR, 1);
        q.input.distribute(M1Tests.CRAFT_HOTBAR + 1, 2);
        q.input.waitMenuItem(0, "wildycraft:astral_shards", 4);
        q.screenshot("m4-craft-shards.png");
        q.input.quickMove(0);
        q.input.settle();
        QaContext.equal(q.count("wildycraft:astral_shards"), 4, "astral shards crafted");
        ItemStack knifeLeft = q.input.menuItem(2);
        QaContext.check(QaContext.id(knifeLeft).equals("wildycraft:knife") && knifeLeft.getDamageValue() == 1,
                "knife should remain at damage 1, got " + QaContext.describe(knifeLeft));
        q.input.quickMove(1);
        q.input.quickMove(2);
        q.input.settle();

        // Astral Shards last-use breaks knife.
        q.clearInventory();
        q.server(() -> {
            ItemStack worn = new ItemStack(item("wildycraft:knife"));
            worn.setDamageValue(worn.getMaxDamage() - 1);
            q.player().getInventory().setItem(0, new ItemStack(Items.NETHER_STAR));
            q.player().getInventory().setItem(1, worn);
            q.player().containerMenu.broadcastChanges();
        });
        q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR, "minecraft:nether_star", 1);
        q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR + 1, "wildycraft:knife", 1);
        q.input.distribute(M1Tests.CRAFT_HOTBAR, 1);
        q.input.distribute(M1Tests.CRAFT_HOTBAR + 1, 2);
        q.input.waitMenuItem(0, "wildycraft:astral_shards", 4);
        q.input.quickMove(0);
        q.input.settle();
        QaContext.equal(q.count("wildycraft:knife"), 0, "knife should break on last use");

        // Soul Rune (16 from ghast tear, 32 from nether star).
        craft(q, "soul", "wildycraft:soul_rune", 16,
                new String[]{"minecraft:stone 8", "minecraft:ghast_tear 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}}, true);
        craft(q, "soul-star", "wildycraft:soul_rune", 32,
                new String[]{"minecraft:stone 8", "minecraft:nether_star 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}}, false);

        // Blood Rune (15 from blood wood; magic wood rejected).
        craft(q, "blood", "wildycraft:blood_rune", 15,
                new String[]{"minecraft:stone 8", "wildycraft:blood_wood 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}}, false);
        q.clearInventory();
        q.cmd("item replace entity @s hotbar.0 with minecraft:stone 8",
                "item replace entity @s hotbar.1 with wildycraft:magic_wood 1");
        q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR, "minecraft:stone", 8);
        q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR + 1, "wildycraft:magic_wood", 1);
        q.input.distribute(M1Tests.CRAFT_HOTBAR, 1, 2, 3, 4, 6, 7, 8, 9);
        q.input.distribute(M1Tests.CRAFT_HOTBAR + 1, 5);
        q.input.settle();
        QaContext.check(q.input.menuItem(0).isEmpty(), "magic_wood must not craft blood_rune");
        for (int s = 1; s <= 9; s++) {
            q.input.quickMove(s);
        }
        q.input.settle();

        // Nature Rune (oak sapling -> 4).
        craft(q, "nature", "wildycraft:nature_rune", 4,
                new String[]{"minecraft:stone 8", "minecraft:oak_sapling 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}}, false);

        // Staves & conversions.
        craft(q, "fire-staff", "wildycraft:fire_staff", 1,
                new String[]{"minecraft:ender_pearl 2", "wildycraft:fire_rune 1", "minecraft:stick 2"},
                new int[][]{{1, 3}, {2}, {5, 8}}, false);
        craft(q, "fire-battle", "wildycraft:fire_battlestaff", 1,
                new String[]{"wildycraft:fire_staff 1", "minecraft:blaze_rod 2"},
                new int[][]{{2}, {5, 8}}, false);
        craft(q, "mystic-fire", "wildycraft:mystic_fire_staff", 1,
                new String[]{"minecraft:diamond 2", "wildycraft:fire_battlestaff 1", "minecraft:gold_ingot 6"},
                new int[][]{{1, 3}, {2}, {4, 5, 6, 7, 8, 9}}, false);
        craft(q, "blood-to-death", "wildycraft:death_staff", 1,
                new String[]{"wildycraft:blood_staff 1", "wildycraft:death_rune 1"},
                new int[][]{{1}, {2}}, false);
        craft(q, "death-to-blood", "wildycraft:blood_staff", 1,
                new String[]{"wildycraft:death_staff 1", "wildycraft:blood_rune 1"},
                new int[][]{{1}, {2}}, false);
        craft(q, "ancient-death", "wildycraft:ancient_death_staff", 1,
                new String[]{"wildycraft:death_staff 1", "wildycraft:ancient_staff_piece 2"},
                new int[][]{{2}, {5, 8}}, false);
        craft(q, "polypore", "wildycraft:polypore_staff", 1,
                new String[]{"minecraft:ender_pearl 2", "wildycraft:fire_rune 1", "minecraft:brown_mushroom 4", "minecraft:diamond 1", "minecraft:stick 1"},
                new int[][]{{1, 3}, {2}, {4, 6, 7, 9}, {5}, {8}}, false);
        craft(q, "freeze", "wildycraft:freeze_staff", 1,
                new String[]{"wildycraft:water_rune 6", "wildycraft:ice_staff 1", "minecraft:diamond 1", "minecraft:blaze_rod 1"},
                new int[][]{{1, 3, 4, 6, 7, 9}, {2}, {5}, {8}}, false);

        // Config-gated recipes toggled live.
        Path cfg = PlatformServices.INSTANCE.configDir().resolve("wildycraft.properties");
        String prev = null;
        try {
            if (Files.exists(cfg)) {
                prev = Files.readString(cfg, StandardCharsets.UTF_8);
            }
            Files.writeString(cfg, "EnableAlternateCobbleRecipe=true\nuseQuartzRecipe=true\n", StandardCharsets.UTF_8);
            WildycraftConfig.load();
            craft(q, "dense-alt", "wildycraft:dense_stone", 1,
                    new String[]{"minecraft:cobblestone 8", "minecraft:iron_ingot 1"},
                    new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}}, false);
            craft(q, "astral-quartz", "wildycraft:astral_rune", 1,
                    new String[]{"minecraft:stone 8", "minecraft:quartz 1"},
                    new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}}, false);
        } catch (Exception e) {
            throw new QaContext.QaFailure("config toggle test failed: " + e.getMessage());
        } finally {
            try {
                if (prev != null) {
                    Files.writeString(cfg, prev, StandardCharsets.UTF_8);
                } else {
                    Files.deleteIfExists(cfg);
                }
            } catch (Exception ignored) {
            }
            WildycraftConfig.load();
        }
        q.input.closeScreen();
        q.note("verified astral shards + knife wear/break, soul/blood/nature runes, staves, conversions, and config-gated recipes");
    }

    private static void craft(QaContext q, String label, String resultId, int count, String[] inputs, int[][] slots, boolean shot) {
        q.clearInventory();
        for (int i = 0; i < inputs.length; i++) {
            q.cmd("item replace entity @s hotbar." + i + " with " + inputs[i]);
            String[] parts = inputs[i].split(" ");
            q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR + i, parts[0], Integer.parseInt(parts[1]));
        }
        for (int i = 0; i < inputs.length; i++) {
            q.input.distribute(M1Tests.CRAFT_HOTBAR + i, slots[i]);
        }
        q.input.waitMenuItem(0, resultId, count);
        if (shot) {
            q.screenshot("m4-craft-" + label + ".png");
        }
        q.input.quickMove(0);
        q.input.settle();
        QaContext.equal(q.count(resultId), count, label + " crafted count");
    }

    /** Four dispensers loaded with elemental runes fire corresponding SpellBlastEntity projectiles and consume 1 rune each. */
    static void dispensers(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.discardMobs();
        q.clearDrops();

        String[] runes = {"air_rune", "water_rune", "earth_rune", "fire_rune"};
        SpellElement[] elements = {SpellElement.AIR, SpellElement.ICE, SpellElement.EARTH, SpellElement.FIRE};
        for (int i = 0; i < 4; i++) {
            int x = -3 + i * 2;
            q.setblock(x, FLOOR + 1, 5, "minecraft:dispenser[facing=north]");
            q.setblock(x, FLOOR + 2, 5, "minecraft:air");
            q.cmd("item replace block " + x + " " + (FLOOR + 1) + " 5 container.0 with wildycraft:" + runes[i] + " 4");
        }

        // Aim camera towards dispensers and trigger all 4 with redstone blocks.
        q.input.moveTo(0.5, FLOOR + 1, 1.5);
        q.input.aim(-1, FLOOR + 1, 5, Direction.NORTH);
        for (int i = 0; i < 4; i++) {
            int x = -3 + i * 2;
            q.setblock(x, FLOOR + 2, 5, "minecraft:redstone_block");
        }
        // Dispensers have a 4-tick redstone trigger delay.
        q.waitServer("4 dispensed spell blasts", 20, () -> q.level().getEntitiesOfClass(
                SpellBlastEntity.class, new AABB(-10, FLOOR, -5, 10, FLOOR + 8, 10)).size() == 4);
        List<SpellBlastEntity> spawned = q.server(() -> q.level().getEntitiesOfClass(
                SpellBlastEntity.class, new AABB(-10, FLOOR, -5, 10, FLOOR + 8, 10)));
        q.screenshot("m4-dispensers.png");
        for (SpellElement el : elements) {
            boolean found = spawned.stream().anyMatch(b -> b.element() == el);
            QaContext.check(found, "dispenser did not spawn " + el + " blast; found=" + spawned.size());
        }
        SpellBlastEntity air = spawned.stream().filter(b -> b.element() == SpellElement.AIR).findFirst().orElseThrow();
        QaContext.equal(air.getSpellKnockback(), 3, "dispensed air blast knockback");
        for (int i = 0; i < 4; i++) {
            int x = -3 + i * 2;
            int remaining = q.server(() -> {
                var be = (net.minecraft.world.Container) q.level().getBlockEntity(new BlockPos(x, FLOOR + 1, 5));
                return be.getItem(0).getCount();
            });
            QaContext.equal(remaining, 3, runes[i] + " remaining in dispenser");
        }
        for (int i = 0; i < 4; i++) {
            int x = -3 + i * 2;
            q.setblock(x, FLOOR + 2, 5, "minecraft:air");
        }
        q.note("4 elemental dispensers each consumed 1 rune and spawned their SpellBlastEntity (air knockback=3)");
    }

    /** Casting, charges, bursts, multi-rune costs, Infinity bypass, effects, block discard, and Bandos non-boost. */
    static void staves(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.discardMobs();
        q.clearDrops();
        q.input.moveTo(0.5, FLOOR + 1, 0.5);

        // 1. Real client-side bow pull & release with Fire Staff (verifies client pulling animation and server sync).
        q.clearInventory();
        give(q, "wildycraft:fire_staff", 1);
        give(q, "wildycraft:fire_rune", 10);
        q.input.hold("wildycraft:fire_staff");
        q.client(() -> {
            q.mc.player.setYRot(0.0F);
            q.mc.player.setXRot(0.0F);
            q.mc.player.yRotO = 0.0F;
            q.mc.player.xRotO = 0.0F;
            KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), true);
            KeyMapping.click(q.mc.options.keyUse.getDefaultKey());
        });
        try {
            q.waitClient("client to start pulling fire staff", 20, () -> q.mc.player.isUsingItem());
            q.ticks(20);
            q.screenshot("m4-staff-draw.png");
        } finally {
            q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), false));
        }
        q.waitServer("fire staff blast to spawn", 20, () -> blasts(q.level()).size() == 1);
        List<SpellBlastEntity> fireBlasts = blasts(q);
        QaContext.equal(fireBlasts.size(), 1, "fire staff spawns 1 blast");
        QaContext.check(fireBlasts.get(0).isOnFire(), "fire blast must be ignited");
        QaContext.equal(q.count("wildycraft:fire_rune"), 9, "fire staff consumes 1 fire_rune");
        q.waitClient("client fire_rune count synced to 9", 20, () -> countClient(q, "wildycraft:fire_rune") == 9);
        QaContext.equal(q.server(() -> q.player().getMainHandItem().getDamageValue()), 1, "fire staff wear 1");
        q.ticks(2);
        q.screenshot("m4-blasts.png");

        // 2. Infinity does NOT waive rune consumption in Survival; Power increases base damage.
        q.discardMobs();
        q.server(() -> {
            ServerPlayer p = q.player();
            p.getInventory().clearContent();
            ItemStack s = new ItemStack(item("wildycraft:fire_battlestaff"));
            //? if >=1.21.2 {
            var ench = q.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            s.enchant(ench.getOrThrow(Enchantments.INFINITY), 1);
            s.enchant(ench.getOrThrow(Enchantments.POWER), 2);
            //?} elif >=1.20.5 {
            /*var ench = q.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            s.enchant(ench.getHolderOrThrow(Enchantments.INFINITY), 1);
            s.enchant(ench.getHolderOrThrow(Enchantments.POWER), 2);
            *///?} else {
            /*s.enchant(Enchantments.INFINITY_ARROWS, 1);
            s.enchant(Enchantments.POWER_ARROWS, 2);
            *///?}
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            p.getInventory().setItem(1, new ItemStack(item("wildycraft:fire_rune"), 3));
            s.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 25);
        });
        QaContext.equal(q.count("wildycraft:fire_rune"), 2, "Infinity must NOT prevent rune consumption");
        double poweredDmg = q.server(() -> blasts(q.level()).get(0).getSpellBaseDamage());
        // 2.0 base + 20.0 battlestaff + (2 * 0.5 + 0.5) = 23.5
        QaContext.check(Math.abs(poweredDmg - 23.5D) < 0.01D, "fire battlestaff Power II base damage expected 23.5, got " + poweredDmg);

        // 3. Mystic Fire Staff: below 0.8 charge fires nothing; full charge fires 15 for 5 runes; 2 runes fires 6 blasts.
        q.discardMobs();
        q.clearInventory();
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack s = new ItemStack(item("wildycraft:mystic_fire_staff"));
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            p.getInventory().setItem(1, new ItemStack(item("wildycraft:fire_rune"), 5));
            s.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 10); // charge < 0.8
        });
        QaContext.equal(q.server(() -> blasts(q.level()).size()), 0, "mystic below 0.8 charge fires nothing");
        QaContext.equal(q.count("wildycraft:fire_rune"), 5, "mystic below 0.8 charge consumes no rune");

        q.server(() -> {
            ServerPlayer p = q.player();
            p.getMainHandItem().releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 25);
        });
        QaContext.equal(q.server(() -> blasts(q.level()).size()), 15, "mystic full charge fires 15 blasts");
        QaContext.equal(q.count("wildycraft:fire_rune"), 0, "mystic 15 blasts consumes 5 runes");

        q.discardMobs();
        q.server(() -> {
            ServerPlayer p = q.player();
            p.getInventory().setItem(1, new ItemStack(item("wildycraft:fire_rune"), 2));
            p.getMainHandItem().releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 25);
        });
        QaContext.equal(q.server(() -> blasts(q.level()).size()), 6, "mystic with 2 runes fires 6 blasts");
        QaContext.equal(q.count("wildycraft:fire_rune"), 0, "mystic with 2 runes consumes both");

        // 4. Polypore Staff prefers brown mushroom over red mushroom, falls back to red.
        q.discardMobs();
        q.clearInventory();
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack s = new ItemStack(item("wildycraft:polypore_staff"));
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            p.getInventory().setItem(1, new ItemStack(item("wildycraft:fire_rune"), 2));
            p.getInventory().setItem(2, new ItemStack(Items.RED_MUSHROOM, 1));
            p.getInventory().setItem(3, new ItemStack(Items.BROWN_MUSHROOM, 1));
            s.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 25);
        });
        QaContext.equal(q.count("minecraft:brown_mushroom"), 0, "polypore prefers brown mushroom");
        QaContext.equal(q.count("minecraft:red_mushroom"), 1, "polypore leaves red mushroom when brown present");
        q.server(() -> q.player().getMainHandItem().releaseUsing(q.level(), q.player(), MagicStaffItem.MAX_USE_DURATION - 25));
        QaContext.equal(q.count("minecraft:red_mushroom"), 0, "polypore falls back to red mushroom");

        // 5. Lunar Staff fires 4 blasts for 1 astral rune and 1 durability.
        q.discardMobs();
        q.clearInventory();
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack s = new ItemStack(item("wildycraft:lunar_staff"));
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            p.getInventory().setItem(1, new ItemStack(item("wildycraft:astral_rune"), 2));
            s.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 25);
        });
        QaContext.equal(q.server(() -> blasts(q.level()).size()), 4, "lunar staff fires 4 blasts");
        QaContext.equal(q.count("wildycraft:astral_rune"), 1, "lunar staff consumes 1 astral rune");
        QaContext.equal(q.server(() -> q.player().getMainHandItem().getDamageValue()), 1, "lunar staff wear 1");

        // 6. Ancient Death Staff fires 15 blasts at minCharge 0.1 and consumes 5 soul + 5 death.
        q.discardMobs();
        q.clearInventory();
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack s = new ItemStack(item("wildycraft:ancient_death_staff"));
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            p.getInventory().setItem(1, new ItemStack(item("wildycraft:soul_rune"), 5));
            p.getInventory().setItem(2, new ItemStack(item("wildycraft:death_rune"), 5));
            s.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 4); // charge ~0.147 >= 0.1
        });
        QaContext.equal(q.server(() -> blasts(q.level()).size()), 15, "ancient death staff fires 15 blasts at low charge");
        QaContext.equal(q.count("wildycraft:soul_rune"), 0, "ancient death consumes 5 soul");
        QaContext.equal(q.count("wildycraft:death_rune"), 0, "ancient death consumes 5 death");

        // 7. Block impact discards cleanly with zero arrow drop.
        q.discardMobs();
        q.clearDrops();
        q.setblock(0, FLOOR + 2, 4, "minecraft:stone");
        q.server(() -> {
            ServerLevel level = q.level();
            SpellBlastEntity b = new SpellBlastEntity(level, 0.5, FLOOR + 2.5, 3.0, SpellElement.ICE);
            b.setDeltaMovement(0, 0, 1.5);
            level.addFreshEntity(b);
        });
        q.ticks(4);
        QaContext.equal(q.server(() -> blasts(q.level()).size()), 0, "blast discarded on block hit");
        QaContext.equal(q.server(() -> q.level().getEntitiesOfClass(ItemEntity.class, new AABB(-10, FLOOR, -5, 10, FLOOR + 8, 10)).size()),
                0, "no arrow item dropped on block hit");
        q.setblock(0, FLOOR + 2, 4, "minecraft:air");

        // 8. Hit effects: Body (Weakness), Death (Wither), Blood (heal), Ice (Slowness), Earth (explosion), Bandos no boost.
        // Iron Golems do not despawn in Peaceful or burn in daylight, and have ATTACK_DAMAGE = 15 for Weaken scaling.
        testEffect(q, SpellElement.ICE, 2.0D, z -> QaContext.check(z.hasEffect(slownessEffect()), "Ice blast must apply Slowness"));
        testEffect(q, SpellElement.WEAKEN, 2.0D, z -> QaContext.check(z.hasEffect(MobEffects.WEAKNESS), "Body blast must apply Weakness"));
        testEffect(q, SpellElement.DEATH, 2.0D, z -> QaContext.check(z.hasEffect(MobEffects.WITHER), "Death blast must apply Wither"));
        testEffect(q, SpellElement.POLYPORE, 2.0D, z -> QaContext.check(z.hasEffect(MobEffects.POISON), "Polypore blast must apply Poison"));

        float baseDmg = hitDamage(q, false);
        float bandosDmg = hitDamage(q, true);
        QaContext.check(baseDmg > 0.0F && Math.abs(baseDmg - bandosDmg) < 0.01F,
                "Bandos armor must NOT boost spell damage: base=" + baseDmg + " bandos=" + bandosDmg);

        q.discardMobs();
        int bloodBlastId = q.server(() -> {
            ServerLevel level = q.level();
            ServerPlayer p = q.player();
            p.setHealth(10.0F);
            IronGolem target = spawnTarget(level, 0.5, FLOOR + 1, 3.5);
            SpellBlastEntity blast = new SpellBlastEntity(level, p, SpellElement.BLOOD);
            blast.setBaseDamage(40.0D);
            blast.setPos(target.getX(), target.getY() + 1.0, target.getZ() - 1.5);
            blast.setDeltaMovement(0, 0, 1.0);
            level.addFreshEntity(blast);
            return blast.getId();
        });
        q.waitServer("blood blast to hit", 20, () -> q.level().getEntity(bloodBlastId) == null);
        float hpAfterBlood = q.server(() -> q.player().getHealth());
        QaContext.check(hpAfterBlood > 10.0F, "Blood blast should heal damaged player, hp=" + hpAfterBlood);

        // Earth blast explodes blocks near impact (radius 1.0F TNT explosion).
        // Dirt sits at (0, FLOOR + 1, 4), below the flight path (y = FLOOR + 2.0) and ~0.6 blocks from impact at z=4.8.
        q.setblock(0, FLOOR + 1, 4, "minecraft:dirt");
        int earthBlastId = q.server(() -> {
            ServerLevel level = q.level();
            IronGolem target = spawnTarget(level, 0.5, FLOOR + 1, 5.5);
            SpellBlastEntity earth = new SpellBlastEntity(level, q.player(), SpellElement.EARTH);
            earth.setBaseDamage(10.0D);
            earth.setPos(target.getX(), target.getY() + 1.0, target.getZ() - 1.5);
            earth.setDeltaMovement(0, 0, 1.0);
            level.addFreshEntity(earth);
            return earth.getId();
        });
        q.waitServer("earth blast to hit", 20, () -> q.level().getEntity(earthBlastId) == null);
        QaContext.check(q.block(0, FLOOR + 1, 4).equals("minecraft:air"), "Earth blast should explode nearby dirt");
        q.note("verified elemental/battlestaff/mystic/polypore/lunar/ancient staves, Infinity bypass, effects, blood heal, earth explosion, and Bandos non-boost");
    }

    private static void testEffect(QaContext q, SpellElement element, double baseDamage,
                                   java.util.function.Consumer<IronGolem> check) {
        q.discardMobs();
        int[] ids = q.server(() -> {
            ServerLevel level = q.level();
            IronGolem target = spawnTarget(level, 0.5, FLOOR + 1, 3.5);
            target.setHealth(target.getMaxHealth());
            SpellBlastEntity blast = new SpellBlastEntity(level, q.player(), element);
            blast.setBaseDamage(baseDamage);
            blast.setPos(target.getX(), target.getY() + 1.0, target.getZ() - 1.5);
            blast.setDeltaMovement(0, 0, 1.0);
            level.addFreshEntity(blast);
            return new int[]{target.getId(), blast.getId()};
        });
        q.waitServer(element + " blast to hit", 20, () -> q.level().getEntity(ids[1]) == null);
        q.server(() -> {
            Entity e = q.level().getEntity(ids[0]);
            QaContext.check(e instanceof IronGolem, "target died or vanished for " + element);
            check.accept((IronGolem) e);
        });
    }

    private static float hitDamage(QaContext q, boolean wearBandos) {
        q.discardMobs();
        int[] ids = q.server(() -> {
            ServerLevel level = q.level();
            ServerPlayer p = q.player();
            p.getInventory().clearContent();
            if (wearBandos) {
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(item("wildycraft:helm_of_neitiznot")));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(item("wildycraft:bandos_chestplate")));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(item("wildycraft:bandos_tassets")));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(item("wildycraft:bandos_boots")));
            }
            IronGolem target = spawnTarget(level, 0.5, FLOOR + 1, 3.5);
            SpellBlastEntity blast = new SpellBlastEntity(level, p, SpellElement.ICE);
            blast.setBaseDamage(5.0D);
            blast.setPos(target.getX(), target.getY() + 1.0, target.getZ() - 1.5);
            blast.setDeltaMovement(0, 0, 1.0);
            level.addFreshEntity(blast);
            return new int[]{target.getId(), blast.getId()};
        });
        q.waitServer("spell hit for bandos check", 20, () -> q.level().getEntity(ids[1]) == null);
        return q.server(() -> {
            IronGolem target = (IronGolem) q.level().getEntity(ids[0]);
            return target.getMaxHealth() - target.getHealth();
        });
    }

    private static IronGolem spawnTarget(ServerLevel level, double x, double y, double z) {
        //? if >=1.21.2 {
        IronGolem golem = EntityType.IRON_GOLEM.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        //?} else {
        /*IronGolem golem = EntityType.IRON_GOLEM.create(level);
        *///?}
        golem.setPos(x, y, z);
        golem.setNoAi(true);
        level.addFreshEntity(golem);
        return golem;
    }

    //? if >=1.21.2 {
    private static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> slownessEffect() {
        return MobEffects.SLOWNESS;
    }
    //?} elif >=1.20.5 {
    /*private static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> slownessEffect() {
        return MobEffects.MOVEMENT_SLOWDOWN;
    }
    *///?} else {
    /*private static net.minecraft.world.effect.MobEffect slownessEffect() {
        return MobEffects.MOVEMENT_SLOWDOWN;
    }
    *///?}

    /** Freeze Staff places ice in Survival when Water Runes exist, consumes 1 rune + 1 durability, fails without runes. */
    static void freezeStaff(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.clearInventory();
        q.setblock(0, FLOOR + 1, 3, "minecraft:stone");
        q.setblock(0, FLOOR + 2, 3, "minecraft:air");
        q.input.moveTo(0.5, FLOOR + 1, 0.5);
        give(q, "wildycraft:freeze_staff", 1);
        give(q, "wildycraft:water_rune", 2);
        q.input.hold("wildycraft:freeze_staff");
        q.input.aim(0, FLOOR + 1, 3, Direction.UP);
        q.input.use();
        q.ticks(2);
        QaContext.check(q.block(0, FLOOR + 2, 3).equals("minecraft:ice"), "freeze staff should place ice on top");
        QaContext.equal(q.count("wildycraft:water_rune"), 1, "freeze staff consumes 1 water_rune");
        QaContext.equal(q.server(() -> q.player().getMainHandItem().getDamageValue()), 1, "freeze staff wear 1");
        q.screenshot("m4-freeze-staff.png");

        // Without water runes: must place nothing.
        q.setblock(0, FLOOR + 2, 3, "minecraft:air");
        q.server(() -> {
            var inv = q.player().getInventory();
            for (int slot = 0; slot < inv.getContainerSize(); slot++) {
                if (inv.getItem(slot).is(item("wildycraft:water_rune"))) {
                    inv.setItem(slot, ItemStack.EMPTY);
                }
            }
            q.player().inventoryMenu.broadcastChanges();
        });
        q.ticks(2);
        q.input.aim(0, FLOOR + 1, 3, Direction.UP);
        q.input.use();
        q.ticks(2);
        QaContext.check(q.block(0, FLOOR + 2, 3).equals("minecraft:air"), "freeze staff without water runes must place nothing");
        q.note("verified Freeze Staff places ice with Water Rune (-1 rune, -1 durability) and fails without Water Runes");
    }

    private static void give(QaContext q, String id, int count) {
        q.cmd("give @s " + id + " " + count);
        q.ticks(2);
    }

    private static int countClient(QaContext q, String id) {
        int total = 0;
        var inv = q.mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && QaContext.id(s).equals(id)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static List<SpellBlastEntity> blasts(QaContext q) {
        return q.server(() -> blasts(q.level()));
    }

    private static List<SpellBlastEntity> blasts(ServerLevel level) {
        return level.getEntitiesOfClass(SpellBlastEntity.class, new AABB(-30, FLOOR - 5, -30, 30, FLOOR + 20, 30));
    }
}
