package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.prayer.AltarPose;
import io.github.ike2117.wildycraft.client.prayer.ClientPrayer;
import io.github.ike2117.wildycraft.compat.PrayerAltarOffering;
import io.github.ike2117.wildycraft.compat.PrayerAltarTooltips;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.client.prayer.PrayerBookScreen;
import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerProgression;
import io.github.ike2117.wildycraft.prayer.PrayerRules;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import io.github.ike2117.wildycraft.prayer.PrayerXp;
import io.github.ike2117.wildycraft.prayer.net.PrayerActionPayload;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.crafting.Recipe;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
*///?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
//? if >=1.21 {
import net.minecraft.core.Holder;
//?}
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Prayer progression, the book and orb UI, drain and its lifecycle, and the combat prayers. */
final class PrayerTests {
    /** Before 26.1, a player who has just joined takes no damage for 60 ticks, which count here if this test is the first. */
    private static final int SPAWN_PROTECTION = 65;

    private static final int ALTAR_Z = 2;

    /** The loader's event for damage about to be dealt, after armor and the like. */
    //? if >=1.21 {
    static final String DAMAGE_EVENT = "net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Pre";
    //?} else {
    /*static final String DAMAGE_EVENT = "net.minecraftforge.event.entity.living.LivingDamageEvent";
    *///?}

    private PrayerTests() {
    }

    // ---- Helpers (QA only: these set state directly instead of through survival play) ----

    /** Fresh prayer state at a level with some points, the book removed and prayers off. */
    static void setup(QaContext q, int level, int points) {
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

    static void equipBook(QaContext q) {
        q.server(() -> {
            ServerPlayer player = q.player();
            QaContext.check(PrayerPlatform.tryEquipPrayerBook(player, new ItemStack(PrayerContent.PRAYER_BOOK.get())),
                    "could not equip the prayer book");
            PrayerService.onBookChanged(player);
        });
        q.waitClient("client to see the equipped book", 40, () -> PrayerPlatform.getPrayerData(q.mc.player).bookEquipped());
    }

    static void setPreset(QaContext q, int index, int mask) {
        q.server(() -> {
            ServerPlayer player = q.player();
            PrayerData data = PrayerService.data(player);
            PrayerService.updatePreset(player, data, index, data.presetName(index), mask);
            PrayerService.selectPreset(player, data, index);
        });
    }

    /** Sends a toggle like the orb and keybind do, and waits for the server to reach the wanted state. */
    static void toggle(QaContext q, boolean wanted) {
        q.client(() -> ClientPrayer.send(PrayerActionPayload.toggle()));
        q.waitServer("prayers " + (wanted ? "on" : "off"), 40, () -> PrayerService.data(q.player()).active() == wanted);
    }

    static PrayerData serverData(QaContext q) {
        return q.server(() -> {
            PrayerData copy = PrayerData.createDefault();
            PrayerData data = PrayerService.data(q.player());
            copy.copyFrom(data);
            copy.setActive(data.active());
            return copy;
        });
    }

    static void lookUp(QaContext q) {
        q.client(() -> q.mc.player.setXRot(-90.0F));
        q.ticks(2);
    }

    // ---- Tests ----

    static void altarAnimations(QaContext q) {
        setup(q, 10, 10);
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, QaSuite.FLOOR + 1, ALTAR_Z, "wildycraft:prayer_altar");
        q.input.hold("minecraft:bone");
        lookUp(q);
        q.input.use();
        q.waitServer("burial", 30, () -> q.player().getMainHandItem().isEmpty());
        inactive(q, "ordinary burial");
        q.ticks(8);
        q.input.aimInside(0, QaSuite.FLOOR + 1, ALTAR_Z, 0.70);
        q.input.use();
        inactive(q, "already full");
        captureGesture(q, false, true, "prayer-restore-third.png");
        captureGesture(q, false, false, "prayer-restore-first.png");
        captureGesture(q, true, true, "prayer-offer-third.png");
        captureGesture(q, true, false, "prayer-offer-first.png");
        q.cmd("item replace entity @s armor.chest with minecraft:diamond_chestplate");
        q.cmd("item replace entity @s armor.head with minecraft:diamond_helmet");
        q.cmd("item replace entity @s armor.legs with minecraft:diamond_leggings");
        captureGesture(q, false, true, "prayer-altar-armored.png");
        q.resetView();
        beginGesture(q, false);
        beginGesture(q, true);
        q.input.attack();
        inactive(q, "attack");
        q.ticks(8);
        beginGesture(q, false);
        q.input.moveTo(0.8, QaSuite.FLOOR + 1, 0.5);
        q.ticks(4);
        inactive(q, "movement");
        q.note("restore, offer, armor, and cancel animations verified");
    }

    private static void inactive(QaContext q, String reason) {
        QaContext.check(q.client(() -> {
            AltarPose pose = new AltarPose();
            AltarAnimations.INSTANCE.sample(q.mc.player, 0.5F, pose);
            return pose.weight() == 0;
        }), "unexpected altar pose after " + reason);
    }

    private static void beginGesture(QaContext q, boolean offering) {
        if (offering) {
            q.input.hold("minecraft:bone");
        } else {
            q.server(() -> PrayerService.data(q.player()).setPoints(1));
        }
        q.input.aimInside(0, QaSuite.FLOOR + 1, ALTAR_Z, 0.70);
        q.input.use();
        AltarPose pose = new AltarPose();
        q.waitClient(offering ? "offering gesture" : "restore gesture", 12, () -> {
            AltarAnimations.INSTANCE.sample(q.mc.player, 0.5F, pose);
            return pose.weight() > 0 && pose.offering() == offering;
        });
    }

    private static void captureGesture(QaContext q, boolean offering, boolean third, String file) {
        // Isolate the current gesture from long-lived vanilla end rods in previous captures.
        //? if >=26.1 {
        q.client(() -> q.mc.particleEngine.clearParticles());
        //?} else {
        /*q.client(() -> q.mc.particleEngine.setLevel(q.mc.level));
        *///?}
        q.view(third ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON, third);
        beginGesture(q, offering);
        if (third) {
            q.client(() -> q.mc.player.setXRot(-13.0F));
        }
        // The input settles for four ticks before beginGesture returns.
        q.ticks(offering ? 11 : 14);
        q.screenshot(file);
        q.ticks(offering ? 17 : 22);
        inactive(q, "natural expiry");
    }

    /** Holds an offering, uses it on an altar and checks the Prayer XP it gave. */
    private static void offer(QaContext q, int x, String item, double expectedXp) {
        q.input.hold(item);
        double before = serverData(q).xp();
        q.input.aimInside(x, QaSuite.FLOOR + 1, ALTAR_Z, 0.75);
        q.input.use();
        q.waitServer(item + " offering XP at x=" + x, 40, () -> PrayerService.data(q.player()).xp() >= before + expectedXp - 0.001);
        QaContext.near(serverData(q).xp() - before, expectedXp, 0.001, "XP for offering " + item + " at x=" + x);
        QaContext.equal(q.count(QaContext.itemId(item)), 0, "items left after offering " + item + " at x=" + x);
    }

    /**
     * Burying bones gives XP and uses one bone; levels raise max points; altar-only offerings cannot be buried; each altar
     * offers every matching stack at its own multiplier; the altar restores points and the drain remainder.
     */
    static void progression(QaContext q) {
        setup(q, 1, 1);
        q.gameMode(GameType.SURVIVAL);
        q.input.hold("minecraft:bone 3");
        lookUp(q);
        q.input.use();
        q.waitServer("bone XP", 40, () -> PrayerService.data(q.player()).xp() >= 25.0);
        QaContext.equal(q.count("minecraft:bone"), 2, "bones after burying one");
        QaContext.near(serverData(q).xp(), 25.0, 0.001, "XP after one bone");
        q.ticks(PrayerProgression.BURY_COOLDOWN_TICKS + 2);
        q.input.hold("minecraft:blaze_rod 2");
        q.input.use();
        q.ticks(5);
        QaContext.equal(q.count("minecraft:blaze_rod"), 2, "blaze rods are altar-only and must not be buried");
        QaContext.near(serverData(q).xp(), 25.0, 0.001, "XP after trying to bury a blaze rod");
        q.server(() -> PrayerProgression.addXp(q.player(),
                PrayerXp.xpForLevel(10) - PrayerService.data(q.player()).xp()));
        PrayerData leveled = serverData(q);
        QaContext.equal(leveled.level(), 10, "level after XP");
        QaContext.check(leveled.points() > 1, "points should grow with levels, got " + leveled.points());

        q.setblock(0, QaSuite.FLOOR + 1, ALTAR_Z, "wildycraft:prayer_altar");
        q.ticks(10);
        // Bulk offer: the held stack, another main-inventory stack and the offhand, but never an armor slot.
        q.cmd("give @s minecraft:bone 64", "item replace entity @s weapon.offhand with minecraft:bone 5",
                "item replace entity @s armor.head with minecraft:bone");
        offerAllBones(q);
        gildedCandles(q);
        altarTiers(q);
        compatData(q);
        restoreAndScreenshot(q);
    }

    /** Verifies shared JEI/Jade Prayer Altar offering & tooltip data without requiring those optional mods. */
    private static void compatData(QaContext q) {
        q.server(() -> {
            List<PrayerAltarOffering> offerings = PrayerAltarOffering.collectOfferings();
            QaContext.check(offerings.size() >= 10, "expected at least 10 prayer offerings, got " + offerings.size());
            QaContext.near(offerings.get(0).baseXp(), 25.0, 0.001, "lowest offering XP should be bone (25)");
            QaContext.check(offerings.stream().anyMatch(o -> !o.buryable() && o.offering().is(Items.BLAZE_ROD)),
                    "altar-only blaze rod should be present and non-buryable");
            QaContext.check(PrayerAltarOffering.collectAltars().size() >= 3, "should collect at least the 3 core altars");
            boundedAltarScan();
            QaContext.equal(PrayerAltarOffering.collectPotions().size(), 12, "should collect all 12 prayer potion doses");

            BlockPos gildedPos = new BlockPos(0, QaSuite.FLOOR + 1, ALTAR_Z);
            BlockPos darkPos = new BlockPos(1, QaSuite.FLOOR + 1, ALTAR_Z);
            List<Component> gildedLines =
                    PrayerAltarTooltips.lines(q.level(), gildedPos, PrayerAltarBlock.Tier.GILDED);
            QaContext.equal(gildedLines.size(), 2, "gilded altar should report multiplier and candle lines");
            List<Component> darkLines =
                    PrayerAltarTooltips.lines(q.level(), darkPos, PrayerAltarBlock.Tier.DARK);
            QaContext.check(darkLines == PrayerAltarTooltips.lines(q.level(), darkPos, PrayerAltarBlock.Tier.DARK),
                    "the tooltip should not be made anew each time");
            QaContext.equal(PrayerAltarTooltips.lines(q.level(), darkPos, PrayerAltarBlock.Tier.OAK).stream()
                    .map(Component::getString).toList(), List.of("Offering XP: 2x"), "wooden altar tooltip");
            QaContext.equal(darkLines.size(), 2, "dark altar should report multiplier and save chance lines");
            QaContext.equal(darkLines.get(0).getString(), "Offering XP: 3.5x", "Dark altar multiplier line");
            QaContext.equal(darkLines.get(1).getString(), "Save Chance: 50%", "Dark altar save chance line");
        });
        q.setblock(-1, QaSuite.FLOOR + 1, ALTAR_Z + 1, "minecraft:candle[lit=true]");
        candleLines(q, "Offering XP: 3x", "Lit Candles: 1 / 2 (+0.5x each)");
        q.setblock(1, QaSuite.FLOOR + 1, ALTAR_Z + 1, "minecraft:candle[lit=true]");
        candleLines(q, "Offering XP: 3.5x", "Lit Candles: 2 / 2 (Max)");
        for (int x : new int[]{-1, 1}) {
            q.setblock(x, QaSuite.FLOOR + 1, ALTAR_Z + 1, "minecraft:air");
        }
        candleLines(q, "Offering XP: 2.5x", "Lit Candles: 0 / 2 (+0.5x each)");
    }

    /** The scan stops where it is told to, whether it found altars or not. */
    private static void boundedAltarScan() throws Exception {
        long registered = BuiltInRegistries.ITEM.stream().filter(item -> item instanceof BlockItem block
                && block.getBlock() instanceof PrayerAltarBlock).count();
        QaContext.equal((long) PrayerAltarOffering.collectAltars().size(), registered, "altars found among all items");
        Item maple = BuiltInRegistries.ITEM.stream().filter(item -> item.toString().contains("maple_prayer_altar"))
                .findFirst().orElseThrow();
        List<Item> items = List.of(Items.BONE, Items.STONE, maple);
        QaContext.expectLog("altar-scan", () -> {
            QaContext.equal(PrayerAltarOffering.altarItems(items, 3).size(), 4, "altars with the third item looked at");
            QaContext.equal(PrayerAltarOffering.altarItems(items, 2).size(), 3, "altars with only two items looked at");
        });
    }

    private static void candleLines(QaContext q, String multiplier, String candles) {
        List<String> lines = q.server(() -> PrayerAltarTooltips.lines(q.level(), new BlockPos(0, QaSuite.FLOOR + 1, ALTAR_Z),
                PrayerAltarBlock.Tier.GILDED).stream().map(Component::getString).toList());
        QaContext.equal(lines, List.of(multiplier, candles), "Gilded altar tooltip");
    }

    /** The Gilded altar offers every bone outside the armor slots at 2.5x. */
    private static void offerAllBones(QaContext q) {
        q.input.hold("minecraft:bone 2");
        double before = serverData(q).xp();
        int bones = q.count("minecraft:bone") - 1;
        q.input.aimInside(0, QaSuite.FLOOR + 1, ALTAR_Z, 0.75);
        q.input.use();
        double expected = bones * 25.0 * 2.5;
        q.waitServer("bulk bone offering XP", 40, () -> PrayerService.data(q.player()).xp() >= before + expected - 0.001);
        QaContext.near(serverData(q).xp() - before, expected, 0.001, "XP for " + bones + " bones at the Gilded altar");
        QaContext.equal(q.count("minecraft:bone"), 1, "bones left (the helmet slot) after a bulk offering " + q.inventory());
        q.cmd("item replace entity @s armor.head with minecraft:air");
    }

    /** Lit candles beside a Gilded altar add 0.5x each, up to two; unlit candles do not count. */
    private static void gildedCandles(QaContext q) {
        q.setblock(-1, QaSuite.FLOOR + 1, ALTAR_Z + 1, "minecraft:candle[lit=true]");
        q.setblock(1, QaSuite.FLOOR + 1, ALTAR_Z + 1, "minecraft:white_candle[lit=true,candles=3]");
        q.setblock(1, QaSuite.FLOOR + 1, ALTAR_Z - 1, "minecraft:candle[lit=true]");
        offer(q, 0, "minecraft:bone_block 4", 4 * 75.0 * 3.5);
        q.setblock(1, QaSuite.FLOOR + 1, ALTAR_Z + 1, "minecraft:white_candle[lit=false,candles=3]");
        q.setblock(1, QaSuite.FLOOR + 1, ALTAR_Z - 1, "minecraft:air");
        offer(q, 0, "minecraft:blaze_powder 2", 2 * 100.0 * 3.0);
        for (int x : new int[]{-1, 1}) {
            q.setblock(x, QaSuite.FLOOR + 1, ALTAR_Z + 1, "minecraft:air");
        }
    }

    /** Oak offers at 2x; Dark offers at 3.5x and saves about half of the items, which stay in the inventory. */
    private static void altarTiers(QaContext q) {
        q.setblock(-1, QaSuite.FLOOR + 1, ALTAR_Z, "wildycraft:oak_prayer_altar");
        q.setblock(1, QaSuite.FLOOR + 1, ALTAR_Z, "wildycraft:dark_prayer_altar");
        q.ticks(5);
        offer(q, -1, "minecraft:blaze_rod 3", 3 * 200.0 * 2.0);
        q.input.hold("minecraft:bone 64");
        double before = serverData(q).xp();
        q.input.aimInside(1, QaSuite.FLOOR + 1, ALTAR_Z, 0.7);
        q.input.use();
        double expected = 64 * 25.0 * 3.5;
        q.waitServer("Dark altar offering XP", 40, () -> PrayerService.data(q.player()).xp() >= before + expected - 0.001);
        QaContext.near(serverData(q).xp() - before, expected, 0.001, "XP for 64 bones at the Dark altar");
        int saved = q.count("minecraft:bone");
        QaContext.check(saved > 0 && saved < 64, "the Dark altar should save some but not all of 64 bones, saved " + saved);
        q.note("Dark altar saved " + saved + " of 64 bones");
    }

    private static void restoreAndScreenshot(QaContext q) {
        q.server(() -> {
            PrayerData data = PrayerService.data(q.player());
            data.setPoints(3);
            data.setDrainAccumulator(0.5);
        });
        q.cmd("item replace entity @s weapon.mainhand with minecraft:air");
        q.ticks(2);
        q.input.aimInside(0, QaSuite.FLOOR + 1, ALTAR_Z, 0.75);
        q.input.use();
        q.waitServer("altar restore", 40, () -> PrayerService.data(q.player()).points() == PrayerService.data(q.player()).level());
        QaContext.near(serverData(q).drainAccumulator(), 0.0, 0.0001, "drain remainder after restoring");
        // All finishes share the same interactions. Inspect their silhouettes and book orientation together.
        for (int x : new int[]{-1, 1}) {
            q.server(() -> PrayerService.data(q.player()).setPoints(1));
            q.input.aimInside(x, QaSuite.FLOOR + 1, ALTAR_Z, 0.7);
            q.input.use();
            q.waitServer("variant restores points", 40,
                    () -> PrayerService.data(q.player()).points() == PrayerService.data(q.player()).level());
        }
        q.view(CameraType.FIRST_PERSON, true);
        q.input.moveTo(0.5, QaSuite.FLOOR + 1, 0.45);
        q.input.aimInside(0, QaSuite.FLOOR + 1, ALTAR_Z, 0.58);
        q.ticks(75);
        q.screenshot("prayer-altar.png");
        q.resetView();
        q.note("bury +25 XP, level " + serverData(q).level() + ", bulk offerings at every tier and restore");
    }

    /** Altar loot tables and recipes match their tiers, and player-killed mobs in the drop tags drop their bones. */
    static void dropsAndLoot(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.server(() -> {
            ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
            ItemStack silk = pickaxe.copy();
            //? if >=1.21 {
            silk.enchant(q.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
            //?} else {
            /*silk.enchant(Enchantments.SILK_TOUCH, 1);
            *///?}
            QaContext.equal(altarDrops(q, "oak_prayer_altar", new ItemStack(Items.DIAMOND_AXE)), List.of("1x wildycraft:oak_prayer_altar"),
                    "Oak altar drops with an axe");
            QaContext.equal(altarDrops(q, "prayer_altar", pickaxe), List.of(), "Gilded altar drops without Silk Touch");
            QaContext.equal(altarDrops(q, "prayer_altar", silk), List.of("1x wildycraft:prayer_altar"), "Gilded altar drops with Silk Touch");
            QaContext.equal(altarDrops(q, "dark_prayer_altar", silk), List.of(), "Dark altar drops with Silk Touch");
            RecipeManager recipes = q.level().getServer().getRecipeManager();
            QaContext.check(recipes.byKey(recipeKey("oak_prayer_altar")).isPresent(), "the Oak altar should be craftable");
            QaContext.check(recipes.byKey(recipeKey("prayer_altar")).isEmpty(), "the Gilded altar must not be craftable");
            QaContext.check(recipes.byKey(recipeKey("dark_prayer_altar")).isEmpty(), "the Dark altar must not be craftable");
        });
        expectDrop(q, EntityType.HOGLIN, "wildycraft:big_bones");
        expectDrop(q, EntityType.WITHER_SKELETON, "wildycraft:charred_bones");
        expectDrop(q, EntityType.SHULKER, "wildycraft:ender_bones");
        expectDrop(q, EntityType.ELDER_GUARDIAN, "wildycraft:dragon_bones");
        expectDrop(q, EntityType.WARDEN, "wildycraft:boss_remains");
        List<String> generic = killDrops(q, EntityType.HOGLIN, false);
        QaContext.check(!generic.contains("1x wildycraft:big_bones"), "a hoglin not killed by a player dropped Big Bones: " + generic);
        q.note("altar loot, recipes and player-kill bone drops");
    }

    //? if >=26.1 {
    static ResourceKey<Recipe<?>> recipeKey(String name) {
        return ResourceKey.create(Registries.RECIPE, WildycraftMod.id(name));
    }
    //?} else {
    /*static ResourceLocation recipeKey(String name) {
        return WildycraftMod.id(name);
    }
    *///?}

    /** A new, unspawned entity of a type, as /summon makes it; null if the type cannot be created. */
    static <T extends Entity> T create(QaContext q, EntityType<T> type) {
        //? if >=26.1 {
        return type.create(q.level(), EntitySpawnReason.COMMAND);
        //?} else {
        /*return type.create(q.level());
        *///?}
    }

    /** What breaking an altar with a tool drops, as "count id" strings. Call inside server(...). */
    private static List<String> altarDrops(QaContext q, String name, ItemStack tool) {
        //? if >=26.1 {
        BlockState state = BuiltInRegistries.BLOCK.getValue(WildycraftMod.id(name)).defaultBlockState();
        //?} else {
        /*BlockState state = BuiltInRegistries.BLOCK.get(WildycraftMod.id(name)).defaultBlockState();
        *///?}
        BlockPos pos = new BlockPos(0, QaSuite.FLOOR + 1, ALTAR_Z);
        return Block.getDrops(state, q.level(), pos, null, q.player(), tool).stream().map(QaContext::describe).toList();
    }

    private static void expectDrop(QaContext q, EntityType<?> type, String bones) {
        List<String> drops = killDrops(q, type, true);
        QaContext.check(drops.contains("1x " + bones), EntityType.getKey(type) + " killed by a player should drop " + bones
                + ", dropped " + drops);
    }

    /** Spawns a mob, kills it in one hit (by the player or not) and returns the items it dropped. */
    private static List<String> killDrops(QaContext q, EntityType<?> type, boolean byPlayer) {
        q.clearDrops();
        int x = 4;
        int z = 4;
        q.server(() -> {
            Entity created = create(q, type);
            QaContext.check(created instanceof LivingEntity, "could not create " + EntityType.getKey(type));
            LivingEntity mob = (LivingEntity) created;
            mob.setPos(x + 0.5, QaSuite.FLOOR + 1, z + 0.5);
            q.level().addFreshEntity(mob);
            var sources = q.level().damageSources();
            ServerCompat.hurt(mob, q.level(), byPlayer ? sources.playerAttack(q.player()) : sources.generic(), 100000.0F);
            QaContext.check(mob.isDeadOrDying(), EntityType.getKey(type) + " survived the killing blow");
        });
        List<String> drops = q.droppedItems(x, QaSuite.FLOOR + 1, z, 3.0);
        q.discardMobs();
        q.clearDrops();
        return drops;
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
        q.ticks(SPAWN_PROTECTION);
        float health = q.server(() -> {
            ServerPlayer player = q.player();
            player.setHealth(20.0F);
            player.invulnerableTime = 0;
            ServerCompat.hurt(player, q.level(), q.level().damageSources().magic(), 10.0F);
            return player.getHealth();
        });
        QaContext.near(health, 20.0 - 10.0 * 0.85 * 0.6, 0.05, "health after a 10-damage magic hit with Piety + Protect from Magic");

        int zombieId = q.server(() -> {
            Zombie zombie = create(q, EntityType.ZOMBIE);
            QaContext.check(zombie != null, "could not create a zombie");
            zombie.setPos(2.5, QaSuite.FLOOR + 1, 2.5);
            zombie.setNoAi(true);
            // Keep the crit target alive in daylight while the healing test advances the clock.
            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
            // Room for Apothic crits, which would kill a 20-health zombie.
            AttributeInstance maxHealth = zombie.getAttribute(Attributes.MAX_HEALTH);
            QaContext.check(maxHealth != null, "zombie has no max health attribute");
            maxHealth.setBaseValue(100.0);
            zombie.setHealth(100.0F);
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
            ServerCompat.hurt(player, q.level(), q.level().damageSources().magic(), 19.0F);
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
        meleeWeapons(q);
        apothicCrit(q);
        apothicCritScope(q, zombieId);
        // Last, as its knockback moves the player out of reach of the zombie.
        smite(q);
    }

    /**
     * Smite drains a quarter of the health that its hit took, also if another mod answers the hit's damage event with
     * damage of its own.
     */
    private static void smite(QaContext q) {
        q.server(() -> {
            ServerPlayer player = q.player();
            ServerPlayer attacker = new ScytheRuleTests.Stranger(q);
            // Every player starts with a 5% crit chance, and a crit would change the damage.
            AttributeInstance crit = apothicInstance(attacker, "crit_chance");
            crit.setBaseValue(0.0);
            QaContext.near(crit.getValue(), 0.0, 1.0E-9, "crit chance of an attacker without armor");
            PrayerData smiting = PrayerService.data(attacker);
            smiting.setXp(PrayerXp.xpForLevel(99));
            smiting.setPreset(0, "", PrayerSlot.SMITE.bit());
            smiting.setSelectedPreset(0);
            smiting.setActive(true);
            smiteHit(q, player, attacker, 12.0F);
            boolean[] answered = new boolean[1];
            ScytheCritTests.listening(DAMAGE_EVENT, "LOWEST", event -> {
                if (!answered[0]) {
                    answered[0] = true;
                    player.invulnerableTime = 0;
                    ServerCompat.hurt(player, q.level(), q.level().damageSources().magic(), 4.0F);
                }
            }, () -> smiteHit(q, player, attacker, 8.0F));
            QaContext.check(answered[0], "the damage event was not heard");
        });
        q.note("an 8-damage hit with Smite drains 2 points, with or without other damage in between");
    }

    private static void smiteHit(QaContext q, ServerPlayer player, ServerPlayer attacker, float healthAfter) {
        PrayerData data = PrayerService.data(player);
        data.setPoints(99);
        data.setDrainAccumulator(0.0);
        player.setHealth(20.0F);
        player.invulnerableTime = 0;
        ServerCompat.hurt(player, q.level(), q.level().damageSources().playerAttack(attacker), 8.0F);
        QaContext.near(player.getHealth(), healthAfter, 0.01, "health after a hit with Smite");
        QaContext.near(99.0 - data.points() + data.drainAccumulator(), 2.0, 0.01, "points that Smite drained");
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

    /** Each Strength-type prayer's crit chance stays on the attribute while active. */
    private static void apothicCrit(QaContext q) {
        q.server(() -> PrayerService.data(q.player()).setPoints(99));
        double off = q.server(() -> apothicCritInstance(q).getValue());
        for (PrayerSlot slot : List.of(PrayerSlot.STRENGTH, PrayerSlot.CHIVALRY, PrayerSlot.PIETY)) {
            setPreset(q, 0, slot.bit());
            toggle(q, true);
            q.ticks(5);
            float expected = PrayerRules.critChance(slot.bit(), 99);
            QaContext.near(q.server(() -> apothicCritInstance(q).getValue()) - off, expected, 0.001,
                    "crit chance while " + slot.key() + " is active");
            toggle(q, false);
            QaContext.near(q.server(() -> apothicCritInstance(q).getValue()), off, 0.001,
                    "crit chance after " + slot.key() + " is turned off");
        }
        q.note("Apothic: Strength, Chivalry and Piety add crit chance while active");
    }

    /** What counts as a melee weapon for the prayer crit bonus. */
    private static void meleeWeapons(QaContext q) {
        q.server(() -> {
            for (Item item : List.of(Items.AIR, Items.IRON_SWORD, Items.STONE_AXE, Items.IRON_PICKAXE, Items.TRIDENT)) {
                QaContext.check(PrayerCombat.isMeleeWeapon(q.player(), new ItemStack(item)), item + " should be a melee weapon");
            }
            for (Item item : List.of(Items.BOW, Items.CROSSBOW, Items.STICK, Items.SHIELD)) {
                QaContext.check(!PrayerCombat.isMeleeWeapon(q.player(), new ItemStack(item)), item + " should not be a melee weapon");
            }
        });
    }

    /**
     * Real damage through Apothic's crit roll with Piety on. With no other crit chance only melee weapon hits may crit;
     * even with 100% from elsewhere, Retribution never crits.
     */
    private static void apothicCritScope(QaContext q, int zombieId) {
        setPreset(q, 0, PrayerSlot.PIETY.bit());
        toggle(q, true);
        String result = q.server(() -> {
            ServerPlayer player = q.player();
            Zombie target = (Zombie) q.level().getEntity(zombieId);
            QaContext.check(target != null && target.isAlive(), "crit target disappeared");
            AttributeInstance crit = apothicCritInstance(q);
            double originalBase = crit.getBaseValue();
            crit.setBaseValue(0.0);
            try {
                String report = critCases(q, player, target);
                critNesting(q, player);
                Set<Integer> plain = damageDealt(target, () -> PrayerCombat.retribution(player, 99));
                QaContext.check(plain.size() == 1, "Retribution without crit chance should never vary, dealt " + plain);
                crit.setBaseValue(1.0);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
                Set<Integer> gear = damageDealt(target, () -> PrayerCombat.retribution(player, 99));
                QaContext.check(gear.equals(plain), "Retribution must never crit, even with 100% crit chance, dealt " + gear + " instead of " + plain);
                return report + ", Retribution with 100% gear crit " + gear;
            } finally {
                crit.setBaseValue(originalBase);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        });
        toggle(q, false);
        q.note("Apothic crits with Piety, damage in hundredths: " + result);
    }

    private static String critCases(QaContext q, ServerPlayer player, Zombie target) {
        var sources = q.level().damageSources();
        var arrow = create(q, EntityType.ARROW);
        QaContext.check(arrow != null, "could not create an arrow");
        StringBuilder report = new StringBuilder();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        critCase(q, target, report, "sword swing", true, () -> {
            player.resetAttackStrengthTicker();
            player.attack(target);
        });
        critCase(q, target, report, "sword hit", true, () -> ServerCompat.hurt(target, q.level(), sources.playerAttack(player), 10.0F));
        critCase(q, target, report, "arrow", false, () -> ServerCompat.hurt(target, q.level(), sources.arrow(arrow, player), 10.0F));
        critCase(q, target, report, "thrown trident", false, () -> ServerCompat.hurt(target, q.level(), sources.trident(arrow, player), 10.0F));
        critCase(q, target, report, "spell", false, () -> ServerCompat.hurt(target, q.level(), sources.indirectMagic(player, player), 10.0F));
        critCase(q, target, report, "thorns", false, () -> ServerCompat.hurt(target, q.level(), sources.thorns(player), 10.0F));
        critCase(q, target, report, "Retribution", false, () -> PrayerCombat.retribution(player, 99));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        critCase(q, target, report, "bow punch", false, () -> ServerCompat.hurt(target, q.level(), sources.playerAttack(player), 10.0F));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        critCase(q, target, report, "fist", true, () -> ServerCompat.hurt(target, q.level(), sources.playerAttack(player), 10.0F));
        return report.toString();
    }

    /** A crit shows as a second damage value; the prayer's modifier must be back on the attribute afterwards. */
    private static void critCase(QaContext q, Zombie target, StringBuilder report, String name, boolean crits, Runnable hit) {
        Set<Integer> dealt = damageDealt(target, hit);
        QaContext.check(!dealt.contains(0), name + " did no damage: " + dealt);
        if (crits) {
            critsBy(q, dealt, name + " with Piety");
        } else {
            QaContext.equal(dealt.size(), 1, "damage values, as it must not crit, of " + name + " with Piety, dealt " + dealt);
        }
        QaContext.near(apothicCritInstance(q).getValue(), 0.25, 0.001, "crit chance on the attribute after " + name);
        report.append(report.isEmpty() ? "" : ", ").append(name).append(' ').append(dealt);
    }

    /** Exactly two values, the higher one the lower times Apothic's crit damage. Returns the lower one, in hundredths. */
    static int critsBy(QaContext q, Set<Integer> dealt, String name) {
        QaContext.equal(dealt.size(), 2, "damage values, normal and crit, of " + name + ", dealt " + dealt);
        int normal = Collections.min(dealt);
        // Both are rounded to a hundredth.
        QaContext.near(Collections.max(dealt), normal * apothicInstance(q, "crit_damage").getValue(), 1.5, name + " crit in hundredths");
        return normal;
    }

    /** The distinct damage of 80 hits, in hundredths. At 25% the odds of no crit at all are about 1 in 10 billion. */
    static Set<Integer> damageDealt(LivingEntity target, Runnable hit) {
        Set<Integer> dealt = new TreeSet<>();
        for (int i = 0; i < 80; i++) {
            target.setHealth(100.0F);
            target.invulnerableTime = 0;
            hit.run();
            dealt.add(Math.round((100.0F - target.getHealth()) * 100.0F));
        }
        return dealt;
    }

    /** Damage caused inside other damage gets its own answer, and leftovers are cleared with the next tick. */
    private static void critNesting(QaContext q, ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        var melee = q.level().damageSources().playerAttack(player);
        var magic = q.level().damageSources().indirectMagic(player, player);
        AttributeInstance crit = apothicCritInstance(q);
        PrayerCombat.beginCritScope(magic);
        QaContext.near(crit.getValue(), 0.0, 0.001, "crit chance during a spell");
        PrayerCombat.beginCritScope(melee);
        QaContext.near(crit.getValue(), 0.25, 0.001, "crit chance during a melee hit caused by the spell");
        PrayerCombat.endCritScope(melee);
        QaContext.near(crit.getValue(), 0.0, 0.001, "crit chance back in the spell");
        PrayerService.serverTick(player);
        QaContext.near(crit.getValue(), 0.25, 0.001, "crit chance on the tick after an unfinished spell");
    }

    static AttributeInstance apothicCritInstance(QaContext q) {
        return apothicInstance(q, "crit_chance");
    }

    static AttributeInstance apothicInstance(QaContext q, String path) {
        return apothicInstance(q.player(), path);
    }

    /** One of Apothic's attributes on a player. */
    private static AttributeInstance apothicInstance(ServerPlayer player, String path) {
        //? if >=26.1 {
        Holder.Reference<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.get(
                Identifier.fromNamespaceAndPath(PrayerCombat.APOTHIC_ID, path)).orElse(null);
        //?} elif >=1.21 {
        /*Holder.Reference<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(
                ResourceLocation.fromNamespaceAndPath(PrayerCombat.APOTHIC_ID, path)).orElse(null);
        *///?} else {
        /*Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(new ResourceLocation(PrayerCombat.APOTHIC_ID, path));
        *///?}
        QaContext.check(attribute != null, PrayerCombat.APOTHIC_ID + ":" + path + " is not registered");
        AttributeInstance instance = player.getAttribute(attribute);
        QaContext.check(instance != null, "player has no Apothic " + path + " attribute");
        return instance;
    }
}
