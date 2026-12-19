package io.github.ike2117.wildycraft.qa;

import static io.github.ike2117.wildycraft.qa.QaContext.*;

import io.github.ike2117.wildycraft.block.EncounterData;
import io.github.ike2117.wildycraft.client.MonsterExamineScreen;
import io.github.ike2117.wildycraft.client.TreasureTrailScreen;
import io.github.ike2117.wildycraft.combat.RareDropTable;
import io.github.ike2117.wildycraft.entity.MonsterExamineSpellEntity;
import io.github.ike2117.wildycraft.entity.TabletSpellEntity;
import io.github.ike2117.wildycraft.entity.mob.DarkWizardEntity;
import io.github.ike2117.wildycraft.entity.mob.LunarVillagerEntity;
import io.github.ike2117.wildycraft.item.LunarTabletType;
import io.github.ike2117.wildycraft.item.MonsterExamineBookItem;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModDamageTypes;
import io.github.ike2117.wildycraft.registry.ModEffects;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.world.GielinorBiomeLayers;
import io.github.ike2117.wildycraft.world.LegacyTerrain;
import io.github.ike2117.wildycraft.world.ModDimensions;
import io.github.ike2117.wildycraft.world.structure.GielinorStructurePlanner;
import io.github.ike2117.wildycraft.world.structure.GielinorStructures;
import io.github.ike2117.wildycraft.world.structure.StructureKind;
import io.github.ike2117.wildycraft.world.structure.WildySchematic;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
*///?}

final class M9Tests {
    private static final int FLOOR = QaSuite.FLOOR;
    private static final AABB ARENA = new AABB(-24, FLOOR - 2, -24, 24, FLOOR + 30, 24);
    private static final List<String> ALL_TABLETS = List.of(
            "cook_food_tablet", "plank_make_tablet", "tune_bane_tablet",
            "cure_other_tablet", "cure_me_tablet", "cure_group_tablet",
            "fertile_soil_tablet", "instant_farm_tablet", "disruption_shield_tablet",
            "heal_other_tablet", "vengeance_other_tablet", "vengeance_tablet",
            "vengeance_group_tablet", "heal_group_tablet");
    private static final Set<String> CANDY_DROPS = Set.of(
            "minecraft:cookie", "minecraft:apple", "minecraft:cake", "minecraft:golden_apple");
    private static final Set<String> TRAIL_REWARDS = Set.of(
            "wildycraft:rune_med_helm_t", "wildycraft:rune_platebody_t",
            "wildycraft:rune_platelegs_t", "wildycraft:rune_boots_t",
            "wildycraft:rune_med_helm_g", "wildycraft:rune_platebody_g",
            "wildycraft:rune_platelegs_g", "wildycraft:rune_boots_g",
            "wildycraft:top_hat", "wildycraft:onyx", "wildycraft:purple_partyhat");

    private M9Tests() {
    }

    static void creative(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.input.openInventory();
        var building = q.input.creativeTabItems("building_blocks");
        for (String block : List.of("halloween_candy_box", "kalphite_sand", "kalphite_hive")) {
            check(building.contains("wildycraft:" + block), "building tab " + block);
        }
        var ingredients = q.input.creativeTabItems("ingredients");
        for (String item : List.of("tooth_half", "loop_half", "crystal_key")) {
            check(ingredients.contains("wildycraft:" + item), "ingredients tab " + item);
        }
        var tools = q.input.creativeTabItems("tools_and_utilities");
        check(tools.contains("wildycraft:clue_scroll"), "tools tab clue_scroll");
        check(tools.contains("wildycraft:monster_examine_book"), "tools tab monster_examine_book");
        for (String tablet : ALL_TABLETS) {
            check(tools.contains("wildycraft:" + tablet), "tools tab " + tablet);
        }
        var tablets = q.input.creativeSearch("tablet");
        for (String tablet : ALL_TABLETS) {
            check(tablets.contains("wildycraft:" + tablet), "tablet search " + tablet);
        }
        var keys = q.input.creativeSearch("key");
        check(keys.contains("wildycraft:crystal_key") && keys.contains("wildycraft:tooth_half")
                && keys.contains("wildycraft:loop_half"), "key search " + keys);
        var clues = q.input.creativeSearch("clue");
        check(clues.contains("wildycraft:clue_scroll"), "clue search " + clues);
        q.screenshot("m9-creative.png");
        q.input.closeScreen();
    }

    static void rewardsCrafting(QaContext q) throws Exception {
        withMonsters(q, () -> rewardsCraftingBody(q));
    }

    private static void rewardsCraftingBody(QaContext q) throws Exception {
        // 1. Halloween Candy Box crafting + loot table drops.
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, FLOOR + 1, 2, "minecraft:crafting_table");
        q.input.aim(0, FLOOR + 1, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);
        M5Tests.craft(q, null, "wildycraft:halloween_candy_box", 1,
                new String[]{"minecraft:netherrack 8", "minecraft:pumpkin 1"},
                new int[][]{{1, 2, 3, 4, 6, 7, 8, 9}, {5}});

        // 2. Crystal Key crafting screenshot + Survival chest spawn.
        M5Tests.craft(q, "m9-craft-key.png", "wildycraft:crystal_key", 1,
                new String[]{"wildycraft:tooth_half 1", "wildycraft:loop_half 1"},
                new int[][]{{1}, {2}});
        q.input.closeScreen();

        q.setblock(0, FLOOR + 1, 4, "wildycraft:halloween_candy_box");
        q.clearInventory();
        for (int i = 0; i < 6; i++) {
            q.cmd("loot give @s mine 0 " + (FLOOR + 1) + " 4 minecraft:iron_pickaxe");
        }
        q.server(() -> {
            int found = 0;
            var inv = q.player().getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.isEmpty()) continue;
                String itemId = id(s);
                check(CANDY_DROPS.contains(itemId), "unexpected candy box drop " + itemId);
                found += s.getCount();
            }
            check(found >= 6, "candy box drops count " + found);
        });

        // Use Crystal Key in Survival -> spawns chest with dragonstone in slot 0 and consumes key.
        q.clearInventory();
        q.input.moveTo(4.5, FLOOR + 1, 4.5);
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack key = new ItemStack(ModItems.CRYSTAL_KEY.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, key);
            useMainHand(p);
            check(p.getMainHandItem().isEmpty(), "crystal key consumed in survival");
            BlockPos chestPos = BlockPos.containing(p.getX(), Math.max(5, p.getY() - 1), p.getZ());
            check(q.level().getBlockEntity(chestPos) instanceof ChestBlockEntity, "crystal key chest at " + chestPos);
            ChestBlockEntity chest = (ChestBlockEntity) q.level().getBlockEntity(chestPos);
            equal(id(chest.getItem(0)), "wildycraft:dragonstone", "crystal key slot 0");
            q.level().setBlockAndUpdate(chestPos, Blocks.AIR.defaultBlockState());
        });

        // 3. Treasure Trail Clue Scroll lifecycle + screen screenshot.
        q.clearInventory();
        q.input.moveTo(0.5, FLOOR + 1, 0.5);
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack scroll = new ItemStack(ModItems.CLUE_SCROLL.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, scroll);
            useMainHand(p); // Initializes type 0 -> 1..4
            CompoundTag tag = EncounterData.customData(p.getMainHandItem());
            int type = EncounterData.getInt(tag, "ClueScrollType", 0);
            int len = EncounterData.getInt(tag, "ClueScrollLength", 0);
            check(type >= 1 && type <= 4, "initialized clue type " + type);
            check(len >= 1 && len <= 2, "initialized clue length " + len);
            // Force a guaranteed-unmet coordinate clue to capture TreasureTrailScreen deterministically.
            tag.putInt("ClueScrollType", 1);
            tag.putInt("ClueScrollLength", 2);
            tag.putInt("xCoord", 500);
            tag.putInt("zCoord", 500);
            EncounterData.setCustomData(p.getMainHandItem(), tag);
            p.inventoryMenu.broadcastChanges();
        });
        q.ticks(2);
        q.server(() -> useMainHand(q.player()));
        q.waitClient("TreasureTrailScreen", 60, () -> q.mc.screen instanceof TreasureTrailScreen);
        q.ticks(6);
        q.screenshot("m9-treasure-screen.png");
        q.input.closeScreen();

        // Solve each clue type (1 coord, 2 block, 3 entity, 4 armor) and final reward chest.
        q.server(() -> {
            ServerPlayer p = q.player();
            ServerLevel level = q.level();

            // Type 1: coord.
            ItemStack scroll = p.getMainHandItem();
            CompoundTag tag = new CompoundTag();
            tag.putInt("ClueScrollType", 1);
            tag.putInt("ClueScrollLength", 4);
            tag.putInt("xCoord", (int) p.getX());
            tag.putInt("zCoord", (int) p.getZ());
            EncounterData.setCustomData(scroll, tag);
            useMainHand(p);
            equal(EncounterData.getInt(EncounterData.customData(p.getMainHandItem()), "ClueScrollLength", -1), 3, "type 1 solved");

            // Type 2: block below.
            BlockPos below = p.blockPosition().below();
            BlockState oldBelow = level.getBlockState(below);
            level.setBlockAndUpdate(below, Blocks.BOOKSHELF.defaultBlockState());
            tag = new CompoundTag();
            tag.putInt("ClueScrollType", 2);
            tag.putInt("ClueScrollLength", 3);
            tag.putInt("TargetBlock", 0); // Bookshelf
            EncounterData.setCustomData(p.getMainHandItem(), tag);
            useMainHand(p);
            level.setBlockAndUpdate(below, oldBelow);
            equal(EncounterData.getInt(EncounterData.customData(p.getMainHandItem()), "ClueScrollLength", -1), 2, "type 2 solved");

            // Type 3: entity nearby.
            LivingEntity pig = (LivingEntity) EncounterData.create(EntityType.PIG, level);
            pig.setPos(p.getX() + 1.5, p.getY(), p.getZ());
            level.addFreshEntity(pig);
            tag = new CompoundTag();
            tag.putInt("ClueScrollType", 3);
            tag.putInt("ClueScrollLength", 2);
            tag.putString("EntityName", "minecraft:pig");
            EncounterData.setCustomData(p.getMainHandItem(), tag);
            useMainHand(p);
            pig.discard();
            equal(EncounterData.getInt(EncounterData.customData(p.getMainHandItem()), "ClueScrollLength", -1), 1, "type 3 solved");

            // Type 4: armor equipped.
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
            tag = new CompoundTag();
            tag.putInt("ClueScrollType", 4);
            tag.putInt("ClueScrollLength", 1);
            tag.putInt("Slot0", 0);
            tag.putInt("Armor0", 0);
            tag.putInt("Slot1", 1);
            tag.putInt("Armor1", 0);
            tag.putInt("Slot2", 2);
            tag.putInt("Armor2", 0);
            EncounterData.setCustomData(p.getMainHandItem(), tag);
            useMainHand(p);
            equal(EncounterData.getInt(EncounterData.customData(p.getMainHandItem()), "ClueScrollLength", -1), 0, "type 4 solved");

            // Final completion at length == 0 in Survival -> reward chest.
            BlockPos chestPos = BlockPos.containing(p.getX(), Math.max(5, p.getY() - 1), p.getZ());
            BlockState oldChestFloor = level.getBlockState(chestPos);
            tag = EncounterData.customData(p.getMainHandItem());
            tag.putInt("ClueScrollType", 1);
            tag.putInt("ClueScrollLength", 0);
            tag.putInt("xCoord", (int) p.getX());
            tag.putInt("zCoord", (int) p.getZ());
            EncounterData.setCustomData(p.getMainHandItem(), tag);
            useMainHand(p);
            check(p.getMainHandItem().isEmpty(), "clue scroll consumed on completion");
            check(level.getBlockEntity(chestPos) instanceof ChestBlockEntity, "treasure trail chest placed");
            ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
            String reward = id(chest.getItem(0));
            check(TRAIL_REWARDS.contains(reward), "unexpected trail reward " + reward);
            boolean hasDungeonLoot = false;
            for (int i = 1; i < chest.getContainerSize(); i++) {
                if (!chest.getItem(i).isEmpty()) {
                    hasDungeonLoot = true;
                    break;
                }
            }
            check(hasDungeonLoot, "treasure trail chest includes dungeon loot");
            level.setBlockAndUpdate(chestPos, oldChestFloor);
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        });

        // 4. All 4 special crafting recipes + BaneTune bonus damage + RareDropTable.
        q.server(() -> {
            ServerLevel level = q.level();
            ServerPlayer p = q.player();

            // bake_food
            equal(describe(craftResult(level, new ItemStack(ModItems.COOK_FOOD_TABLET.get()), new ItemStack(Items.BEEF))),
                    "1x minecraft:cooked_beef", "bake_food beef");
            equal(describe(craftResult(level, new ItemStack(ModItems.COOK_FOOD_TABLET.get()),
                    new ItemStack(ModItems.RAW_SWORDFISH.get()))),
                    "1x wildycraft:cooked_swordfish", "bake_food swordfish");

            // plank_make
            equal(describe(craftResult(level, new ItemStack(ModItems.PLANK_MAKE_TABLET.get()),
                    new ItemStack(ModItems.MAGIC_WOOD.get()))),
                    "8x wildycraft:magic_planks", "plank_make magic_wood");
            equal(describe(craftResult(level, new ItemStack(ModItems.PLANK_MAKE_TABLET.get()),
                    new ItemStack(Items.OAK_LOG))),
                    "8x minecraft:oak_planks", "plank_make oak_log");
            ItemStack craftedWood = craftResult(level, new ItemStack(ModItems.PLANK_MAKE_TABLET.get()),
                    new ItemStack(Items.CRAFTING_TABLE));
            equal(describe(craftedWood), "4x minecraft:oak_planks", "plank_make crafting_table");
            check(craftResult(level, new ItemStack(ModItems.PLANK_MAKE_TABLET.get()),
                    new ItemStack(ModItems.BLOOD_WOOD.get())).isEmpty(), "plank_make rejects blood_wood");

            // charge_monster_examine
            ItemStack book = new ItemStack(ModItems.MONSTER_EXAMINE_BOOK.get());
            CompoundTag bookTag = new CompoundTag();
            bookTag.putInt("Charges", 1);
            ListTag monsters = new ListTag();
            monsters.add(StringTag.valueOf("minecraft:zombie"));
            ListTag pages = new ListTag();
            pages.add(StringTag.valueOf("Zombie\nMax Health: 20"));
            bookTag.put("monsters", monsters);
            bookTag.put("pages", pages);
            EncounterData.setCustomData(book, bookTag);
            ItemStack charged = craftResult(level, book, new ItemStack(ModItems.COSMIC_RUNE.get()),
                    new ItemStack(ModItems.ASTRAL_RUNE.get()), new ItemStack(ModItems.MIND_RUNE.get()));
            CompoundTag chargedTag = EncounterData.customData(charged);
            equal(EncounterData.getInt(chargedTag, "Charges", 0), 5, "charged book charges");
            equal(MonsterExamineBookItem.lastMonster(charged), "minecraft:zombie", "charged book kept monsters");
            equal(MonsterExamineBookItem.list(chargedTag, "pages").size(), 1, "charged book kept pages");

            // tune_weapon
            check(craftResult(level, new ItemStack(Items.IRON_SWORD), new ItemStack(ModItems.TUNE_BANE_TABLET.get()),
                    new ItemStack(ModItems.MONSTER_EXAMINE_BOOK.get())).isEmpty(), "empty book cannot tune");
            ItemStack tuned = craftResult(level, new ItemStack(Items.IRON_SWORD),
                    new ItemStack(ModItems.TUNE_BANE_TABLET.get()), charged);
            equal(EncounterData.getString(EncounterData.customData(tuned), "BaneTune"), "minecraft:zombie", "BaneTune tag");
            var remainders = craftRemainders(level, new ItemStack(Items.IRON_SWORD),
                    new ItemStack(ModItems.TUNE_BANE_TABLET.get()), charged);
            check(remainders.stream().anyMatch(s -> s.is(ModItems.MONSTER_EXAMINE_BOOK.get())),
                    "tune_weapon keeps book in crafting grid: " + remainders);

            // BaneTune bonus damage against zombie, not against skeleton.
            Mob zombie = (Mob) EncounterData.create(EntityType.ZOMBIE, level);
            zombie.setNoAi(true);
            zombie.setPos(6.5, FLOOR + 1, 6.5);
            level.addFreshEntity(zombie);
            Mob pig = (Mob) EncounterData.create(EntityType.PIG, level);
            pig.setNoAi(true);
            pig.setPos(8.5, FLOOR + 1, 6.5);
            level.addFreshEntity(pig);
            DamageSource attack = p.damageSources().playerAttack(p);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            float plainZombie = damageLoss(zombie, attack, 4);
            float plainPig = damageLoss(pig, attack, 4);
            p.setItemInHand(InteractionHand.MAIN_HAND, tuned);
            float tunedZombie = damageLoss(zombie, attack, 4);
            float tunedPig = damageLoss(pig, attack, 4);
            check(tunedZombie >= plainZombie * 1.09F, "tuned sword vs zombie " + tunedZombie + " vs plain " + plainZombie);
            near(tunedPig, plainPig, 0.01, "tuned sword vs pig unchanged");
            zombie.discard();
            pig.discard();
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

            // RareDropTable 1% key half + RareDropTable.roll clue scroll & key half drops.
            RandomSource rng = RandomSource.create(12345L);
            boolean sawTooth = false, sawLoop = false;
            for (int i = 0; i < 5000 && !(sawTooth && sawLoop); i++) {
                for (ItemStack s : RareDropTable.rollTable(rng)) {
                    if (s.is(ModItems.TOOTH_HALF.get())) sawTooth = true;
                    if (s.is(ModItems.LOOP_HALF.get())) sawLoop = true;
                }
            }
            check(sawTooth && sawLoop, "rare drop table key halves tooth=" + sawTooth + " loop=" + sawLoop);

            LivingEntity dragon = (LivingEntity) EncounterData.create(ModEntities.GREEN_DRAGON.get(), level);
            ((Mob) dragon).setNoAi(true);
            dragon.setPos(4.5, FLOOR + 1, 8.5);
            level.addFreshEntity(dragon);
            boolean rolledClue = false, rolledHalf = false;
            DamageSource src = p.damageSources().playerAttack(p);
            for (int i = 0; i < 2000 && !(rolledClue && rolledHalf); i++) {
                for (var drop : RareDropTable.roll(dragon, src)) {
                    if (drop.getItem().is(ModItems.CLUE_SCROLL.get())) rolledClue = true;
                    if (drop.getItem().is(ModItems.TOOTH_HALF.get()) || drop.getItem().is(ModItems.LOOP_HALF.get())) rolledHalf = true;
                }
            }
            dragon.discard();
            check(rolledClue && rolledHalf, "mob drop helpers clue=" + rolledClue + " keyHalf=" + rolledHalf);
        });
        q.gameMode(GameType.CREATIVE);
    }

    static void lunarExamine(QaContext q) throws Exception {
        withMonsters(q, () -> lunarExamineBody(q));
    }

    private static void lunarExamineBody(QaContext q) throws Exception {
        // 1. Representative Lunar tablet & examine book crafting checks.
        q.server(() -> {
            ServerLevel level = q.level();
            equal(describe(craftResult(level,
                    ItemStack.EMPTY, new ItemStack(ModItems.ASTRAL_RUNE.get()), ItemStack.EMPTY,
                    new ItemStack(ModItems.COSMIC_RUNE.get()), new ItemStack(ModItems.ASTRAL_RUNE.get()), new ItemStack(ModItems.COSMIC_RUNE.get()))),
                    "1x wildycraft:cure_me_tablet", "craft cure_me_tablet");
            equal(describe(craftResult(level,
                    new ItemStack(ModItems.EARTH_RUNE.get()), new ItemStack(ModItems.NATURE_RUNE.get()), new ItemStack(ModItems.EARTH_RUNE.get()),
                    new ItemStack(ModItems.EARTH_RUNE.get()), new ItemStack(ModItems.ASTRAL_RUNE.get()), new ItemStack(ModItems.EARTH_RUNE.get()),
                    new ItemStack(ModItems.EARTH_RUNE.get()), new ItemStack(ModItems.EARTH_RUNE.get()), new ItemStack(ModItems.EARTH_RUNE.get()))),
                    "4x wildycraft:fertile_soil_tablet", "craft fertile_soil_tablet");
            equal(describe(craftResult(level,
                    new ItemStack(ModItems.BLOOD_RUNE.get()), new ItemStack(ModItems.BLOOD_RUNE.get()), new ItemStack(ModItems.BLOOD_RUNE.get()),
                    new ItemStack(ModItems.BODY_RUNE.get()), new ItemStack(ModItems.ASTRAL_RUNE.get()), new ItemStack(ModItems.BODY_RUNE.get()),
                    new ItemStack(ModItems.BODY_RUNE.get()), new ItemStack(ModItems.BODY_RUNE.get()), new ItemStack(ModItems.BODY_RUNE.get()))),
                    "1x wildycraft:disruption_shield_tablet", "craft disruption_shield_tablet");
            equal(describe(craftResult(level,
                    new ItemStack(ModItems.DEATH_RUNE.get()), new ItemStack(ModItems.ASTRAL_RUNE.get()), new ItemStack(ModItems.DEATH_RUNE.get()),
                    new ItemStack(ModItems.DEATH_RUNE.get()), new ItemStack(ModItems.ASTRAL_RUNE.get()), new ItemStack(ModItems.DEATH_RUNE.get()),
                    new ItemStack(ModItems.EARTH_RUNE.get()), new ItemStack(ModItems.EARTH_RUNE.get()), new ItemStack(ModItems.EARTH_RUNE.get()))),
                    "1x wildycraft:vengeance_tablet", "craft vengeance_tablet");
            equal(describe(craftResult(level,
                    new ItemStack(ModItems.DEATH_RUNE.get()), new ItemStack(ModItems.ASTRAL_RUNE.get()), new ItemStack(ModItems.DEATH_RUNE.get()),
                    new ItemStack(ModItems.DEATH_RUNE.get()), new ItemStack(ModItems.VENGEANCE_OTHER_TABLET.get()), new ItemStack(ModItems.DEATH_RUNE.get()),
                    new ItemStack(ModItems.EARTH_RUNE.get()), new ItemStack(ModItems.EARTH_RUNE.get()), new ItemStack(ModItems.EARTH_RUNE.get()))),
                    "1x wildycraft:vengeance_group_tablet", "craft vengeance_group_tablet");
            equal(describe(craftResult(level,
                    new ItemStack(ModItems.COSMIC_RUNE.get()), new ItemStack(ModItems.ASTRAL_RUNE.get()),
                    new ItemStack(ModItems.MIND_RUNE.get()), new ItemStack(Items.BOOK))),
                    "1x wildycraft:monster_examine_book", "craft monster_examine_book");
        });

        // 2. TabletSpellEntity effects (launch real spells onto blocks/entities).
        q.gameMode(GameType.SURVIVAL);
        q.input.moveTo(0.5, FLOOR + 1, 0.5);
        q.server(() -> {
            ServerPlayer p = q.player();
            ServerLevel level = q.level();
            p.setXRot(90.0F);

            // CURE_ME clears Poison and Super Poison.
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            p.addEffect(ModEffects.SUPER_POISON.instance(200, 0));
            castBlockTablet(p, LunarTabletType.CURE_ME, new BlockPos(0, FLOOR, 0));
            check(!p.hasEffect(MobEffects.POISON) && !ModEffects.SUPER_POISON.isActive(p), "cure_me cleared poisons");

            // CURE_OTHER clears Poison and Super Poison on target entity.
            Mob pig = (Mob) EncounterData.create(EntityType.PIG, level);
            pig.setNoAi(true);
            pig.setPos(0.5, FLOOR + 1, 2.5);
            level.addFreshEntity(pig);
            pig.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            pig.addEffect(ModEffects.SUPER_POISON.instance(200, 0));
            castEntityTablet(p, LunarTabletType.CURE_OTHER, pig);
            check(!pig.hasEffect(MobEffects.POISON) && !ModEffects.SUPER_POISON.isActive(pig), "cure_other cleared poisons");

            // CURE_GROUP clears Poison and Super Poison nearby.
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            p.addEffect(ModEffects.SUPER_POISON.instance(200, 0));
            pig.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            pig.addEffect(ModEffects.SUPER_POISON.instance(200, 0));
            castBlockTablet(p, LunarTabletType.CURE_GROUP, new BlockPos(0, FLOOR + 1, 1));
            check(!p.hasEffect(MobEffects.POISON) && !ModEffects.SUPER_POISON.isActive(p), "cure_group cleared player");
            check(!pig.hasEffect(MobEffects.POISON) && !ModEffects.SUPER_POISON.isActive(pig), "cure_group cleared pig");

            // FERTILE_SOIL tills dirt/grass to farmland and gielinor_soil to gielinor_farmland.
            BlockPos farmCenter = new BlockPos(5, FLOOR, 5);
            level.setBlockAndUpdate(farmCenter.west(), Blocks.DIRT.defaultBlockState());
            level.setBlockAndUpdate(farmCenter, Blocks.GRASS_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(farmCenter.east(), ModBlocks.GIELINOR_SOIL.get().defaultBlockState());
            castBlockTablet(p, LunarTabletType.FERTILE_SOIL, farmCenter);
            check(level.getBlockState(farmCenter.west()).is(Blocks.FARMLAND), "dirt tilled to farmland");
            check(level.getBlockState(farmCenter).is(Blocks.FARMLAND), "grass tilled to farmland");
            check(level.getBlockState(farmCenter.east()).is(ModBlocks.GIELINOR_FARMLAND.get()), "gielinor_soil tilled");

            // INSTANT_FARM bonemeals crops.
            BlockPos cropPos = farmCenter.above();
            level.setBlockAndUpdate(cropPos, Blocks.WHEAT.defaultBlockState());
            castBlockTablet(p, LunarTabletType.INSTANT_FARM, cropPos);
            int age = level.getBlockState(cropPos).getValue(CropBlock.AGE);
            check(age > 0, "instant_farm grew wheat to age " + age);

            // DISRUPTION_SHIELD blocks an attack, sets disruptionTime, enforces cooldown.
            WildyPlayerState state = WildyPlayerState.of(p);
            state.setDisruptionCooldown(0);
            state.setDisruptionShield(false);
            state.setDisruptionTime(0);
            castBlockTablet(p, LunarTabletType.DISRUPTION_SHIELD, new BlockPos(0, FLOOR, 0));
            check(state.disruptionShield(), "disruption shield active");
            check(state.disruptionCooldown() > 0, "disruption cooldown set");
            // Cooldown blocks re-cast without consuming tablet.
            ItemStack shieldStack = new ItemStack(ModItems.DISRUPTION_SHIELD_TABLET.get(), 2);
            p.setItemInHand(InteractionHand.MAIN_HAND, shieldStack);
            useMainHand(p);
            equal(shieldStack.getCount(), 2, "disruption cooldown blocked re-cast");
            p.setHealth(20.0F);
            p.invulnerableTime = 0;
            hurt(p, p.damageSources().mobAttack(pig), 6.0F);
            near(p.getHealth(), 20.0F, 0.01, "disruption shield blocked hit");
            check(!state.disruptionShield() && state.disruptionTime() > 0, "disruption shield consumed and timed");
            state.setDisruptionTime(0);

            // VENGEANCE reflects 75% damage back with vengeance damage type, clears flag, enforces cooldown.
            state.setVengeanceCooldown(0);
            state.setVengeance(false);
            castBlockTablet(p, LunarTabletType.VENGEANCE, new BlockPos(0, FLOOR, 0));
            check(state.vengeance() && state.vengeanceCooldown() > 0, "vengeance active and cooldown set");
            ItemStack vengStack = new ItemStack(ModItems.VENGEANCE_TABLET.get(), 2);
            p.setItemInHand(InteractionHand.MAIN_HAND, vengStack);
            useMainHand(p);
            equal(vengStack.getCount(), 2, "vengeance cooldown blocked re-cast");
            Mob attacker = (Mob) EncounterData.create(EntityType.ZOMBIE, level);
            attacker.setNoAi(true);
            attacker.setPos(1.5, FLOOR + 1, 1.5);
            level.addFreshEntity(attacker);
            float attackerBefore = attacker.getHealth();
            p.setHealth(20.0F);
            p.invulnerableTime = 0;
            hurt(p, p.damageSources().mobAttack(attacker), 8.0F);
            check(!state.vengeance(), "vengeance cleared after hit");
            near(attackerBefore - attacker.getHealth(), 6.0F, 0.1, "vengeance reflected 75%");
            check(attacker.getLastDamageSource() != null && attacker.getLastDamageSource().is(ModDamageTypes.VENGEANCE),
                    "vengeance damage type");
            attacker.discard();

            // VENGEANCE_GROUP sets vengeance and cooldown.
            state.setVengeanceCooldown(0);
            state.setVengeance(false);
            castBlockTablet(p, LunarTabletType.VENGEANCE_GROUP, new BlockPos(0, FLOOR, 0));
            check(state.vengeance() && state.vengeanceCooldown() > 0, "vengeance_group applied");
            state.setVengeance(false);
            state.setVengeanceCooldown(0);

            // HEAL_OTHER transfers health to damaged entity.
            p.setHealth(16.0F);
            pig.setHealth(2.0F);
            castEntityTablet(p, LunarTabletType.HEAL_OTHER, pig);
            check(pig.getHealth() > 2.0F, "heal_other healed pig to " + pig.getHealth());
            check(p.getHealth() < 16.0F, "heal_other drained caster to " + p.getHealth());
            pig.discard();

            // HEAL_GROUP with no nearby other players does not drain caster.
            p.setHealth(16.0F);
            castBlockTablet(p, LunarTabletType.HEAL_GROUP, new BlockPos(0, FLOOR, 0));
            near(p.getHealth(), 16.0F, 0.01, "heal_group safe with no nearby players");
            p.setHealth(p.getMaxHealth());
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });

        // 3. Monster Examine Book + MonsterExamineSpellEntity + MonsterExamineScreen.
        ItemStack examinedBook = q.server(() -> {
            ServerPlayer p = q.player();
            ServerLevel level = q.level();
            ItemStack book = new ItemStack(ModItems.MONSTER_EXAMINE_BOOK.get());
            CompoundTag tag = new CompoundTag();
            tag.putInt("Charges", 2);
            EncounterData.setCustomData(book, tag);
            p.setItemInHand(InteractionHand.MAIN_HAND, book);

            Mob dragon = (Mob) EncounterData.create(ModEntities.GREEN_DRAGON.get(), level);
            dragon.setNoAi(true);
            dragon.setPos(0.5, FLOOR + 1, 3.0);
            level.addFreshEntity(dragon);
            useMainHand(p); // Consumes 1 charge, launches spell
            equal(EncounterData.getInt(EncounterData.customData(p.getMainHandItem()), "Charges", -1), 1, "examine charge consumed");
            var spells = level.getEntitiesOfClass(MonsterExamineSpellEntity.class, ARENA);
            check(!spells.isEmpty(), "monster examine spell spawned");
            QaReflect.call(spells.get(0), "onHit", new net.minecraft.world.phys.EntityHitResult(dragon));
            equal(MonsterExamineBookItem.lastMonster(p.getMainHandItem()), "wildycraft:green_dragon", "examined green_dragon");
            check(MonsterExamineBookItem.list(EncounterData.customData(p.getMainHandItem()), "pages").size() == 1, "1 page recorded");
            dragon.discard();

            // Examine a second mob (zombie) so pagination buttons appear in the screenshot.
            Mob zombie = (Mob) EncounterData.create(EntityType.ZOMBIE, level);
            zombie.setNoAi(true);
            zombie.setPos(0.5, FLOOR + 1, 3.0);
            level.addFreshEntity(zombie);
            useMainHand(p);
            equal(EncounterData.getInt(EncounterData.customData(p.getMainHandItem()), "Charges", -1), 0, "second examine charge consumed");
            var spells2 = level.getEntitiesOfClass(MonsterExamineSpellEntity.class, ARENA);
            check(!spells2.isEmpty(), "second examine spell spawned");
            QaReflect.call(spells2.get(0), "onHit", new net.minecraft.world.phys.EntityHitResult(zombie));
            equal(MonsterExamineBookItem.list(EncounterData.customData(p.getMainHandItem()), "pages").size(), 2, "2 pages recorded");
            zombie.discard();
            return p.getMainHandItem().copy();
        });
        q.client(() -> MonsterExamineBookItem.openScreen.accept(examinedBook));
        q.waitClient("MonsterExamineScreen", 40, () -> q.mc.screen instanceof MonsterExamineScreen);
        q.ticks(8);
        q.screenshot("m9-examine-book.png");
        q.input.closeScreen();

        // 4. Lunar Villager trades include Lunar tablets.
        q.server(() -> {
            ServerLevel level = q.level();
            Set<String> tabletIds = new java.util.HashSet<>();
            ALL_TABLETS.forEach(t -> tabletIds.add("wildycraft:" + t));
            boolean foundTabletTrade = false;
            for (int i = 0; i < 24 && !foundTabletTrade; i++) {
                LunarVillagerEntity villager = (LunarVillagerEntity) EncounterData.create(ModEntities.LUNAR_VILLAGER.get(), level);
                villager.setPos(2.5, FLOOR + 1, 2.5);
                level.addFreshEntity(villager);
                for (MerchantOffer offer : villager.getOffers()) {
                    if (tabletIds.contains(id(offer.getResult())) || tabletIds.contains(id(offer.getCostA()))) {
                        foundTabletTrade = true;
                        break;
                    }
                }
                villager.discard();
            }
            check(foundTabletTrade, "lunar villager offers lunar tablets");
        });
        q.gameMode(GameType.CREATIVE);
    }

    static void structures(QaContext q) throws Exception {
        withMonsters(q, () -> structuresBody(q));
    }

    private static void structuresBody(QaContext q) throws Exception {
        // 1. All 8 .wstruct schematics load with expected non-zero counts.
        record Spec(String name, int spawners, int chests) {}
        List<Spec> specs = List.of(
                new Spec("black_knights_fortress", 8, 5),
                new Spec("dark_wizards_circle", 1, 0),
                new Spec("dark_wizards_tower", 1, 2),
                new Spec("lighthouse", 0, 0),
                new Spec("lighthouse_underground", 5, 0),
                new Spec("lunar_isle", 2, 0),
                new Spec("pyramid", 72, 4),
                new Spec("slayer_tower", 18, 0));
        for (Spec spec : specs) {
            WildySchematic s = WildySchematic.get(spec.name());
            check(s.blockCount() > 0 && s.paletteSize() > 0, spec.name() + " empty schematic");
            equal(s.spawners.size(), spec.spawners(), spec.name() + " spawner count");
            equal(s.chests.size(), spec.chests(), spec.name() + " chest count");
        }

        // 2. Deterministic GielinorStructurePlanner on seed 42L.
        q.server(() -> {
            LegacyTerrain terrain = new LegacyTerrain(42L, new GielinorBiomeLayers(42L));
            GielinorStructurePlanner planner = GielinorStructurePlanner.forSeed(42L);
            GielinorStructurePlanner.Placement found = null;
            int foundCx = 0, foundCz = 0;
            outer:
            for (int cx = -24; cx <= 24; cx++) {
                for (int cz = -24; cz <= 24; cz++) {
                    var plan1 = planner.plan(terrain, cx, cz);
                    var plan2 = planner.plan(terrain, cx, cz);
                    equal(plan1, plan2, "deterministic plan at " + cx + "," + cz);
                    for (var p : plan1) {
                        if (found == null || (p.kind() == StructureKind.DARK_WIZARDS_CIRCLE
                                || p.kind() == StructureKind.DARK_WIZARDS_TOWER
                                || p.kind() == StructureKind.WILDERNESS_RUINS)) {
                            found = p;
                            foundCx = cx;
                            foundCz = cz;
                            if (p.kind() == StructureKind.WILDERNESS_RUINS
                                    || p.kind() == StructureKind.DARK_WIZARDS_TOWER) {
                                break outer;
                            }
                        }
                    }
                }
            }
            check(found != null, "found at least one planned structure near origin on seed 42");
            // 3. Test chunk-clipped generation in Gielinor around the planned structure.
            ServerLevel gielinor = q.level().getServer().getLevel(ModDimensions.GIELINOR);
            check(gielinor != null, "Gielinor dimension missing");
            int minCx = Math.floorDiv(found.minX(), 16);
            int maxCx = Math.floorDiv(found.maxX(), 16);
            int minCz = Math.floorDiv(found.minZ(), 16);
            int maxCz = Math.floorDiv(found.maxZ(), 16);
            int loaded = 0;
            for (int cx = minCx; cx <= maxCx && loaded < 9; cx++) {
                for (int cz = minCz; cz <= maxCz && loaded < 9; cz++) {
                    gielinor.getChunk(cx, cz);
                    loaded++;
                }
            }
            check(loaded > 0, "loaded Gielinor chunks for " + found.kind() + " at " + foundCx + "," + foundCz);
            // Spot-check that the chunk at the placement origin contains non-air terrain/structure blocks.
            int nonAir = 0;
            int ocx = found.x() >> 4, ocz = found.z() >> 4;
            int baseX = ocx << 4, baseZ = ocz << 4;
            var chunk = gielinor.getChunk(ocx, ocz);
            for (int dx = Math.max(0, found.minX() - baseX);
                 dx <= Math.min(15, found.maxX() - baseX); dx++) {
                for (int dz = Math.max(0, found.minZ() - baseZ);
                     dz <= Math.min(15, found.maxZ() - baseZ); dz++) {
                    if (!chunk.getBlockState(new BlockPos(baseX + dx, found.y() + 1, baseZ + dz)).isAir()) {
                        nonAir++;
                    }
                }
            }
            check(nonAir > 0, "chunk-clipped structure " + found.kind() + " wrote blocks in Gielinor");
            q.note("verified 8 wstruct files and chunk-clipped " + found.kind() + " at (" + found.x() + "," + found.y() + "," + found.z() + ")");
        });

        // 4. Place Dark Wizards' Tower + Wilderness Ruins directly inside the reset arena.
        q.server(() -> {
            ServerLevel level = q.level();
            BlockPos towerOrigin = new BlockPos(0, FLOOR + 1, 4);
            BlockPos ruinsOrigin = new BlockPos(-10, FLOOR + 1, 6);
            GielinorStructures.placeDirect(level, StructureKind.DARK_WIZARDS_TOWER, towerOrigin, 1001L);
            GielinorStructures.placeDirect(level, StructureKind.WILDERNESS_RUINS, ruinsOrigin, 2002L);

            int spawners = 0;
            int filledChests = 0;
            for (BlockPos pos : BlockPos.betweenClosed(-12, FLOOR, 3, 14, FLOOR + 24, 18)) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof SpawnerBlockEntity) spawners++;
                if (be instanceof ChestBlockEntity chest) {
                    boolean nonEmpty = false;
                    for (int i = 0; i < chest.getContainerSize(); i++) {
                        if (!chest.getItem(i).isEmpty()) {
                            nonEmpty = true;
                            break;
                        }
                    }
                    if (nonEmpty) filledChests++;
                }
            }
            check(spawners >= 1, "tower spawner count " + spawners);
            check(filledChests >= 3, "filled chests (tower + ruins) " + filledChests);
            var wizards = level.getEntitiesOfClass(DarkWizardEntity.class, ARENA);
            check(!wizards.isEmpty(), "dark wizards spawned at tower");
            q.note("placed tower + ruins: spawners=" + spawners + ", filledChests=" + filledChests + ", wizards=" + wizards.size());
        });

        q.gameMode(GameType.CREATIVE);
        q.cmd("tp @s -12.5 -51 -11.5 -39 14");
        q.ticks(20);
        q.screenshot("m9-structures.png");
        q.server(() -> {
            // Clear tower top blocks above QaSuite.reset's FLOOR + 20 ceiling.
            for (BlockPos pos : BlockPos.betweenClosed(0, FLOOR + 21, 4, 11, FLOOR + 23, 16)) {
                q.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        });
    }

    private static void useMainHand(ServerPlayer player) {
        player.getMainHandItem().getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    private static void castBlockTablet(ServerPlayer player, LunarTabletType type, BlockPos pos) throws ReflectiveOperationException {
        TabletSpellEntity spell = new TabletSpellEntity(ModEntities.TABLET_SPELL.get(), player.level());
        spell.setTablet(type);
        spell.setOwner(player);
        spell.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        player.level().addFreshEntity(spell);
        var hit = new net.minecraft.world.phys.BlockHitResult(
                new net.minecraft.world.phys.Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5),
                Direction.UP, pos, false);
        QaReflect.call(spell, "onHitBlock", hit);
    }

    private static void castEntityTablet(ServerPlayer player, LunarTabletType type, Entity target) throws ReflectiveOperationException {
        TabletSpellEntity spell = new TabletSpellEntity(ModEntities.TABLET_SPELL.get(), player.level());
        spell.setTablet(type);
        spell.setOwner(player);
        spell.setPos(target.getX(), target.getY() + 0.5, target.getZ());
        player.level().addFreshEntity(spell);
        QaReflect.call(spell, "onHitEntity", new net.minecraft.world.phys.EntityHitResult(target));
    }

    private static ItemStack craftResult(ServerLevel level, ItemStack... cells) {
        List<ItemStack> padded = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            padded.add(i < cells.length && cells[i] != null ? cells[i].copy() : ItemStack.EMPTY);
        }
        //? if >=26.1 {
        CraftingInput input = CraftingInput.of(3, 3, padded);
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
        //?} elif >=1.21 {
        /*CraftingInput input = CraftingInput.of(3, 3, padded);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        *///?} else {
        /*TransientCraftingContainer container = new TransientCraftingContainer(dummyMenu(), 3, 3);
        for (int i = 0; i < 9; i++) container.setItem(i, padded.get(i));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, container, level)
                .map(recipe -> recipe.assemble(container, level.registryAccess())).orElse(ItemStack.EMPTY);
        *///?}
    }

    private static NonNullList<ItemStack> craftRemainders(ServerLevel level, ItemStack... cells) {
        List<ItemStack> padded = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            padded.add(i < cells.length && cells[i] != null ? cells[i].copy() : ItemStack.EMPTY);
        }
        //? if >=26.1 {
        CraftingInput input = CraftingInput.of(3, 3, padded);
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().getRemainingItems(input)).orElseGet(NonNullList::create);
        //?} elif >=1.21 {
        /*CraftingInput input = CraftingInput.of(3, 3, padded);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().getRemainingItems(input)).orElseGet(NonNullList::create);
        *///?} else {
        /*TransientCraftingContainer container = new TransientCraftingContainer(dummyMenu(), 3, 3);
        for (int i = 0; i < 9; i++) container.setItem(i, padded.get(i));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, container, level)
                .map(recipe -> recipe.getRemainingItems(container)).orElseGet(NonNullList::create);
        *///?}
    }

    //? if <1.21 {
    /*private static AbstractContainerMenu dummyMenu() {
        return new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                return false;
            }
        };
    }
    *///?}

    private static float damageLoss(LivingEntity target, DamageSource source, float amount) {
        target.invulnerableTime = 0;
        target.setHealth(target.getMaxHealth());
        float before = target.getHealth();
        hurt(target, source, amount);
        return before - target.getHealth();
    }

    private static void hurt(LivingEntity target, DamageSource source, float amount) {
        target.invulnerableTime = 0;
        //? if >=1.21.2 {
        target.hurtServer((ServerLevel) target.level(), source, amount);
        //?} else {
        /*target.hurt(source, amount);
        *///?}
    }

    private interface Body {
        void run() throws Exception;
    }

    private static void withMonsters(QaContext q, Body body) throws Exception {
        Difficulty original = q.server(() -> q.level().getDifficulty());
        if (original != Difficulty.NORMAL) q.cmd("difficulty normal");
        try {
            body.run();
        } finally {
            if (original != Difficulty.NORMAL && q.client(() -> q.mc.getSingleplayerServer() != null)) {
                q.cmd("difficulty " + original.getSerializedName());
            }
        }
    }
}
