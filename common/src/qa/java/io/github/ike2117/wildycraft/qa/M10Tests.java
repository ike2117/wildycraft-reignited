package io.github.ike2117.wildycraft.qa;

import static io.github.ike2117.wildycraft.qa.QaContext.*;
import static io.github.ike2117.wildycraft.qa.QaSuite.FLOOR;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import io.github.ike2117.wildycraft.config.WildycraftConfig;
import io.github.ike2117.wildycraft.entity.mob.BlackKnightEntity;
import io.github.ike2117.wildycraft.entity.mob.DagannothEntity;
import io.github.ike2117.wildycraft.entity.mob.DarkArcherEntity;
import io.github.ike2117.wildycraft.entity.mob.DarkMageEntity;
import io.github.ike2117.wildycraft.entity.mob.MaxedPlayerEntity;
import io.github.ike2117.wildycraft.entity.mob.PlayerKillerEntity;
import io.github.ike2117.wildycraft.entity.mob.RSGhastEntity;
import io.github.ike2117.wildycraft.entity.mob.RogueArcherEntity;
import io.github.ike2117.wildycraft.entity.mob.WhiteKnightEntity;
import io.github.ike2117.wildycraft.entity.mob.WildyMonster;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.world.GielinorTeleporter;
import io.github.ike2117.wildycraft.world.ModDimensions;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/** Milestone 10: the achievements as advancements earned through play, and the remaining configuration parity. */
final class M10Tests {
    private static final int MOB_X = 6;

    /** Every advancement of the Wildycraft tab earned in Survival through the hooks the original achievements used. */
    static void advancements(QaContext q) throws Exception {
        // Earlier scenarios of a full run already earned some; reset the Wildycraft tab cleanly via save+reload so the
        // client receives a full reset packet instead of a bulk revoke that triggers vanilla AdvancementTree warnings.
        resetWildyAdvancements(q);
        q.gameMode(GameType.SURVIVAL);
        q.waitServer("the root advancement on the next tick", 40, () -> done(q, "root"));

        // Crafting: the parent rule of 1.7.10 achievements holds back Expert Smith 1-5 until Expert Smelter.
        q.setblock(0, FLOOR + 1, 2, "minecraft:crafting_table");
        q.input.aim(0, FLOOR + 1, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);
        craft(q, "wildycraft:dense_stone", 1, new String[]{"minecraft:cobblestone 9"}, new int[][]{{1, 2, 3, 4, 5, 6, 7, 8, 9}});
        craft(q, "wildycraft:portal_activator", 1, new String[]{"minecraft:paper 8", "minecraft:iron_sword 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}});
        craft(q, "wildycraft:rune_med_helm", 1, new String[]{"wildycraft:rune_bar 5"}, new int[][]{{1, 2, 3, 4, 6}});
        expect(q, List.of("artisan", "portal_magic"), List.of("traveler", "expert_smith_1"));
        q.input.closeScreen();

        // Travel: Traveler on the transfer in either direction.
        q.cmd("tp @s 12.5 " + (FLOOR + 1) + " 12.5");
        q.server(() -> GielinorTeleporter.transferPlayer(q.player()));
        q.waitServer("arrival in Gielinor", 200, () -> q.player().level().dimension() == ModDimensions.GIELINOR);
        expect(q, List.of("traveler"), List.of());
        q.ticks(20);
        q.server(() -> GielinorTeleporter.transferPlayer(q.player()));
        q.waitServer("return to the Overworld", 200, () -> q.player().level().dimension() == Level.OVERWORLD);
        // Clear the arrival portal from the arena and start again from its centre.
        QaSuite.reset(q);
        q.gameMode(GameType.SURVIVAL);

        // Mining and smelting.
        q.setblock(0, FLOOR + 1, 2, "wildycraft:runite_ore");
        q.input.hold("minecraft:diamond_pickaxe");
        q.input.mine(0, FLOOR + 1, 2, Direction.NORTH, 300);
        expect(q, List.of("expert_miner"), List.of("expert_smith"));
        q.setblock(0, FLOOR + 1, 2, "minecraft:furnace[facing=north]");
        q.cmd("item replace block 0 " + (FLOOR + 1) + " 2 container.0 with wildycraft:runite_ore",
                "item replace block 0 " + (FLOOR + 1) + " 2 container.1 with minecraft:coal");
        q.waitServer("a rune bar in the furnace", 300,
                () -> id(M1Tests.container(q, 0, FLOOR + 1, 2).getItem(2)).equals("wildycraft:rune_bar"));
        q.input.aim(0, FLOOR + 1, 2, Direction.NORTH);
        q.input.openContainer(FurnaceScreen.class);
        q.input.quickMove(2);
        q.input.closeScreen();
        equal(q.count("wildycraft:rune_bar"), 1, "rune bar taken from the furnace");
        expect(q, List.of("expert_smith"), List.of());

        // Smithing, runecrafting and staves.
        q.setblock(0, FLOOR + 1, 2, "minecraft:crafting_table");
        q.input.aim(0, FLOOR + 1, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);
        craft(q, "wildycraft:rune_med_helm", 1, new String[]{"wildycraft:rune_bar 5"}, new int[][]{{1, 2, 3, 4, 6}});
        craft(q, "wildycraft:rune_platebody", 1, new String[]{"wildycraft:rune_bar 8"}, new int[][]{{1, 3, 4, 5, 6, 7, 8, 9}});
        craft(q, "wildycraft:rune_platelegs", 1, new String[]{"wildycraft:rune_bar 7"}, new int[][]{{1, 2, 3, 4, 6, 7, 9}});
        craft(q, "wildycraft:rune_boots", 1, new String[]{"wildycraft:rune_bar 4"}, new int[][]{{1, 3, 4, 6}});
        craft(q, "wildycraft:rune_longsword", 1, new String[]{"wildycraft:rune_bar 2", "minecraft:stick 1"}, new int[][]{{2, 5}, {8}});
        expect(q, List.of("expert_smith_1", "expert_smith_2", "expert_smith_3", "expert_smith_4", "expert_smith_5"), List.of());

        // A body rune before any rune: Experienced Runecrafter waits for Runecrafter, as in 1.7.10.
        craft(q, "wildycraft:body_rune", 20, new String[]{"minecraft:stone 8", "minecraft:chicken 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}});
        expect(q, List.of(), List.of("runecrafter", "experienced_runecrafter"));
        craft(q, "wildycraft:air_rune", 20, new String[]{"minecraft:stone 8", "minecraft:feather 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}});
        craft(q, "wildycraft:body_rune", 20, new String[]{"minecraft:stone 8", "minecraft:chicken 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}});
        craft(q, "wildycraft:blood_rune", 15, new String[]{"minecraft:stone 8", "wildycraft:blood_wood 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}});
        craft(q, "wildycraft:air_staff", 1, new String[]{"minecraft:ender_pearl 2", "wildycraft:air_rune 1", "minecraft:stick 2"},
                new int[][]{{1, 3}, {2}, {5, 8}});
        craft(q, "wildycraft:air_battlestaff", 1, new String[]{"wildycraft:air_staff 1", "minecraft:blaze_rod 2"},
                new int[][]{{2}, {5, 8}});
        craft(q, "wildycraft:mystic_air_staff", 1,
                new String[]{"minecraft:diamond 2", "wildycraft:air_battlestaff 1", "minecraft:gold_ingot 6"},
                new int[][]{{1, 3}, {2}, {4, 5, 6, 7, 8, 9}});
        craft(q, "wildycraft:death_staff", 1,
                new String[]{"minecraft:ender_pearl 2", "wildycraft:death_rune 1", "minecraft:diamond 1", "minecraft:stick 1"},
                new int[][]{{1, 3}, {2}, {5}, {8}});
        craft(q, "wildycraft:freeze_staff", 1,
                new String[]{"wildycraft:water_rune 6", "wildycraft:ice_staff 1", "minecraft:diamond 1", "minecraft:blaze_rod 1"},
                new int[][]{{1, 3, 4, 6, 7, 9}, {2}, {5}, {8}});
        q.input.closeScreen();
        expect(q, List.of("runecrafter", "experienced_runecrafter", "expert_runecrafter", "staff_maker", "battle_staff_maker",
                "mystic_staff_maker", "custom_staff", "freeze_wizard"), List.of());

        // Spells cast in Survival with the runes they need.
        cast(q, ModItems.FIRE_STAFF, "fire_wizard", ModItems.FIRE_RUNE);
        cast(q, ModItems.AIR_STAFF, "air_wizard", ModItems.AIR_RUNE);
        cast(q, ModItems.ICE_STAFF, "water_wizard", ModItems.WATER_RUNE);
        cast(q, ModItems.EARTH_STAFF, "earth_wizard", ModItems.EARTH_RUNE);
        cast(q, ModItems.BODY_STAFF, "support_wizard", ModItems.BODY_RUNE, ModItems.WATER_RUNE, ModItems.EARTH_RUNE);
        cast(q, ModItems.BLOOD_STAFF, "blood_wizard", ModItems.SOUL_RUNE, ModItems.BLOOD_RUNE);
        cast(q, ModItems.DEATH_STAFF, "smoke_wizard", ModItems.DEATH_RUNE, ModItems.SOUL_RUNE);
        cast(q, ModItems.POLYPORE_STAFF, "polypore_wizard", ModItems.FIRE_RUNE, () -> net.minecraft.world.item.Items.BROWN_MUSHROOM);

        // Kills by the player, then each rare drop of those mobs, on Normal difficulty: Peaceful discards monsters.
        M8Tests.withMonsters(q, () -> killsAndDrops(q));

        List<String> missing = q.server(() -> {
            List<String> left = new ArrayList<>();
            for (String path : WildyAdvancements.ALL_IDS) {
                if (!done(q, path)) left.add(path);
            }
            return left;
        });
        check(missing.isEmpty(), "advancements not earned: " + missing);
        q.note("all " + WildyAdvancements.ALL_IDS.size() + " advancements earned in Survival");

        // The Wildycraft tab of the advancements screen.
        q.discardMobs();
        q.client(() -> KeyMapping.click(q.mc.options.keyAdvancements.getDefaultKey()));
        q.waitClient("advancements screen", 60, () -> q.mc.screen instanceof AdvancementsScreen);
        q.waitClient("the Wildycraft tab", 60, () -> {
            var advancements = q.mc.player.connection.getAdvancements();
            //? if >=1.21 {
            var root = advancements.get(WildycraftMod.id("root"));
            //?} else {
            /*var root = advancements.getAdvancements().get(WildycraftMod.id("root"));
            *///?}
            if (root == null) return false;
            advancements.setSelectedTab(root, true);
            try {
                return QaReflect.get(q.mc.screen, "selectedTab") != null;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        q.ticks(5);
        q.screenshot("m10-advancements.png");
        q.input.closeScreen();
    }

    /** The Freezing Aura particles, the new configuration defaults and the player death messages. */
    static void parity(QaContext q) throws Exception {
        check(WildycraftConfig.enableRunescapeParticleEffects(), "EnableRunescapeParticleEffects default");
        check(!WildycraftConfig.overrideVanillaSpawnCaps(), "OverrideVanillaSpawnCaps default");
        equal(WildycraftConfig.animalSpawnCap(), 10, "Animal Spawn Cap default");
        equal(MobCategory.CREATURE.getMaxInstancesPerChunk(), 10, "vanilla animal cap");

        var cfg = PlatformServices.INSTANCE.configDir().resolve("wildycraft.properties");
        String original = Files.readString(cfg);
        try {
            Files.writeString(cfg, original + "\nOverrideVanillaSpawnCaps=true\nAnimal\\ Spawn\\ Cap=4\n");
            WildycraftConfig.load();
            equal(q.server(() -> MobCategory.CREATURE.getMaxInstancesPerChunk()), 4, "overridden animal cap");
            equal(MobCategory.MONSTER.getMaxInstancesPerChunk(), 70, "monster cap");
        } finally {
            Files.writeString(cfg, original);
            WildycraftConfig.load();
        }
        equal(MobCategory.CREATURE.getMaxInstancesPerChunk(), 10, "restored animal cap");

        q.gameMode(GameType.SURVIVAL);
        q.discardMobs();
        for (String piece : List.of("head with wildycraft:blue_dhide_coif", "chest with wildycraft:blue_dhide_body",
                "legs with wildycraft:blue_dhide_chaps", "feet with wildycraft:blue_dhide_boots")) {
            q.cmd("item replace entity @s armor." + piece);
        }
        q.waitClient("blue d'hide worn on the client", 40,
                () -> q.mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(ModItems.BLUE_DHIDE_BOOTS.get()));
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        try {
            Files.writeString(cfg, original + "\nEnableRunescapeParticleEffects=false\n");
            WildycraftConfig.load();
            q.ticks(40);
            int disabled = particles(q);
            Files.writeString(cfg, original);
            WildycraftConfig.load();
            q.ticks(20);
            int enabled = particles(q);
            check(enabled >= disabled + 5, "freezing aura particles: " + disabled + " with the option off, " + enabled + " on");
            q.note("particles " + disabled + " off, " + enabled + " on");
            q.screenshot("m10-freezing-aura.png");
        } finally {
            Files.writeString(cfg, original);
            WildycraftConfig.load();
            q.resetView();
        }

        for (String type : List.of("recoil", "vengeance", "taint", "super_poison", "dragonfire")) {
            String key = "death.attack.wildycraft." + type + ".player";
            boolean translated = q.client(() -> Language.getInstance().has(key)
                    && !Component.translatable(key, "Steve", "Zezima").getString().equals(key));
            check(translated, "untranslated " + key);
        }
    }

    private static int particles(QaContext q) {
        return q.client(() -> Integer.parseInt(q.mc.particleEngine.countParticles().trim()));
    }

    private static void craft(QaContext q, String result, int count, String[] inputs, int[][] slots) {
        M5Tests.craft(q, null, result, count, inputs, slots);
    }

    /** Draws and releases a staff in Survival, as M4's staff checks do, with one of each rune it needs. */
    @SafeVarargs
    private static void cast(QaContext q, Supplier<? extends Item> staff, String advancement, Supplier<? extends Item>... runes) {
        q.discardMobs();
        q.server(() -> {
            var player = q.player();
            player.getInventory().clearContent();
            ItemStack stack = new ItemStack(staff.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            for (int i = 0; i < runes.length; i++) {
                player.getInventory().setItem(i + 1, new ItemStack(runes[i].get(), 5));
            }
            stack.releaseUsing(q.level(), player, MagicStaffItem.MAX_USE_DURATION - 25);
        });
        expect(q, List.of(advancement), List.of());
    }

    private static void killsAndDrops(QaContext q) throws Exception {
        WildyMonster dagannoth = kill(q, "dagannoth", DagannothEntity.class, "dagannoth_slayer");
        kill(q, "black_knight", BlackKnightEntity.class, "white_knight");
        kill(q, "white_knight", WhiteKnightEntity.class, "black_knight");
        // 1.7.10 dropped the loot before awarding the kill, so the rare drop of a first kill stays locked.
        WildyMonster pker = summon(q, "player_killer", PlayerKillerEntity.class);
        drop(q, pker, ModItems.DRAGON_BOOTS, null, "good_boots");
        kill(q, pker, "pker");
        WildyMonster maxed = kill(q, "maxed_player", MaxedPlayerEntity.class, "maxed_player_get");
        WildyMonster ghast = kill(q, "rs_ghast", RSGhastEntity.class, "ghoul_slayer");
        kill(q, "dark_archer", DarkArcherEntity.class, "master_archer");
        kill(q, "dark_mage", DarkMageEntity.class, "battle_master");
        WildyMonster rogue = summon(q, "rogue_archer", RogueArcherEntity.class);

        // Rare drops are 1-8% rolls, so their hook is driven directly with the mobs and the player's killing blow.
        drop(q, pker, ModItems.DRAGON_HATCHET, null, "good_axe");
        drop(q, dagannoth, ModItems.DRAGON_HATCHET, "good_axe", null);
        drop(q, pker, ModItems.DRAGON_BOOTS, "good_boots", null);
        drop(q, maxed, ModItems.ZARYTE_BOW, "zaryte_get", null);
        drop(q, maxed, ModItems.DRAGON_PLATEBODY, "good_chestplate", null);
        drop(q, ghast, ModItems.DRAGON_PLATELEGS, "good_legs", null);
        q.server(() -> WildyAdvancements.onMobDrop(rogue, rogue.damageSources().generic(), new ItemStack(ModItems.DRAGON_MED_HELM.get())));
        expect(q, List.of(), List.of("good_helmet"));
        drop(q, rogue, ModItems.DRAGON_MED_HELM, "good_helmet", null);
    }

    private static <E extends WildyMonster> E summon(QaContext q, String type, Class<E> mobClass) {
        q.discardMobs();
        // Without AI, so bosses cannot strike the Survival player first; death and loot are unaffected.
        q.cmd("summon wildycraft:" + type + " " + MOB_X + " " + (FLOOR + 1) + " 0 {NoAI:1b}");
        List<E> found = q.entities(mobClass, 16, e -> true);
        equal(found.size(), 1, type + " summoned");
        return found.get(0);
    }

    private static <E extends WildyMonster> E kill(QaContext q, String type, Class<E> mobClass, String advancement) {
        E mob = summon(q, type, mobClass);
        kill(q, mob, advancement);
        return mob;
    }

    /** Strikes the mob as the player until it dies, then expects the kill advancement. */
    private static void kill(QaContext q, WildyMonster mob, String advancement) {
        q.server(() -> {
            List<String> hits = new ArrayList<>();
            for (int i = 0; i < 20 && mob.isAlive(); i++) {
                mob.invulnerableTime = 0;
                //? if >=1.21.2 {
                boolean hurt = mob.hurtServer((ServerLevel) mob.level(), playerHit(q), 100000);
                //?} else {
                /*boolean hurt = mob.hurt(playerHit(q), 100000);
                *///?}
                hits.add(hurt + "/" + mob.getHealth());
            }
            check(mob.isDeadOrDying(), mob.getType() + " survived: " + hits + " removed=" + mob.isRemoved());
        });
        expect(q, List.of(advancement), List.of());
        q.clearDrops();
    }

    /** A rare drop of {@code mob} from the player's killing blow: grants {@code granted}, never {@code withheld}. */
    private static void drop(QaContext q, WildyMonster mob, Supplier<? extends Item> item, String granted, String withheld) {
        q.server(() -> WildyAdvancements.onMobDrop(mob, playerHit(q), new ItemStack(item.get())));
        expect(q, granted == null ? List.of() : List.of(granted), withheld == null ? List.of() : List.of(withheld));
    }

    private static DamageSource playerHit(QaContext q) {
        return q.player().damageSources().playerAttack(q.player());
    }

    /** Waits for {@code granted} on the server, then checks that {@code withheld} are still not done. */
    private static void expect(QaContext q, List<String> granted, List<String> withheld) {
        for (String path : granted) {
            q.waitServer("advancement wildycraft:" + path, 40, () -> done(q, path));
        }
        for (String path : withheld) {
            check(!q.server(() -> done(q, path)), "wildycraft:" + path + " granted too early");
        }
    }

    /** Revokes every Wildycraft advancement and reloads player advancements so the client resets cleanly. */
    private static void resetWildyAdvancements(QaContext q) {
        q.server(() -> {
            var server = q.level().getServer();
            var progress = q.player().getAdvancements();
            for (String path : WildyAdvancements.ALL_IDS) {
                //? if >=1.21 {
                var advancement = server.getAdvancements().get(WildycraftMod.id(path));
                //?} else {
                /*var advancement = server.getAdvancements().getAdvancement(WildycraftMod.id(path));
                *///?}
                if (advancement == null) continue;
                var state = progress.getOrStartProgress(advancement);
                for (String criterion : List.copyOf(java.util.stream.StreamSupport
                        .stream(state.getCompletedCriteria().spliterator(), false).toList())) {
                    progress.revoke(advancement, criterion);
                }
            }
            progress.save();
            progress.reload(server.getAdvancements());
        });
    }

    /** Whether the player has completed {@code wildycraft:<path>}; call on the server thread. */
    private static boolean done(QaContext q, String path) {
        var server = q.level().getServer();
        //? if >=1.21 {
        var advancement = server.getAdvancements().get(WildycraftMod.id(path));
        //?} else {
        /*var advancement = server.getAdvancements().getAdvancement(WildycraftMod.id(path));
        *///?}
        check(advancement != null, "no advancement wildycraft:" + path);
        return q.player().getAdvancements().getOrStartProgress(advancement).isDone();
    }
}
