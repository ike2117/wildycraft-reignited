package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import io.github.ike2117.wildycraft.effect.MobEffectRef;
import io.github.ike2117.wildycraft.entity.BaitedFishHookEntity;
import io.github.ike2117.wildycraft.entity.ChinchompaProjectileEntity;
import io.github.ike2117.wildycraft.entity.MagicArrowEntity;
import io.github.ike2117.wildycraft.entity.RuneArrowEntity;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.entity.WildyArrowEntity;
import io.github.ike2117.wildycraft.item.HealingFoodItem;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.registry.ModEffects;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
//? if >=26.1 {
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//?} else {
/*import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.projectile.AbstractArrow;
*///?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.PotionContents;
//?} else {
/*import net.minecraft.world.item.alchemy.PotionUtils;
*///?}
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** Milestone 5: foods, fishing, bows, rune arrows, chinchompas, four-dose potions and the new mob effects. */
final class M5Tests {
    private static final int FLOOR = QaSuite.FLOOR;
    private static final AABB AREA = new AABB(-30, FLOOR - 5, -30, 30, FLOOR + 20, 30);

    private static final List<String> FOODS = List.of(
            "raw_ugthanki_meat", "ugthanki_kebab", "scorpion_meat", "raw_herring", "cooked_herring", "raw_pike",
            "cooked_pike", "raw_cavefish", "cooked_cavefish", "raw_yak", "cooked_yak", "raw_swordfish",
            "cooked_swordfish", "spinach_roll");
    private static final List<String> POTIONS = List.of("antipoison", "super_ranging_potion", "super_magic_potion");
    private static final List<String> FISH = List.of("wildycraft:raw_herring", "wildycraft:raw_pike", "wildycraft:raw_cavefish");

    private M5Tests() {
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.stream()
                .filter(i -> BuiltInRegistries.ITEM.getKey(i).toString().equals(id))
                .findFirst()
                .orElseThrow(() -> new QaContext.QaFailure("unknown item " + id));
    }

    /** All 27 new items appear in their creative tabs, with the foods and potions in Food & Drinks. */
    static void creative(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.input.openInventory();

        List<String> food = q.input.creativeTabItems("food_and_drinks");
        for (String id : FOODS) {
            QaContext.check(food.contains("wildycraft:" + id), "food_and_drinks tab misses wildycraft:" + id);
        }
        for (String id : POTIONS) {
            QaContext.check(food.contains("wildycraft:" + id), "food_and_drinks tab misses wildycraft:" + id);
        }
        List<String> ingredients = q.input.creativeTabItems("ingredients");
        for (String id : List.of("fishing_bait", "unicorn_horn", "potato_cactus", "wine_of_zamorak", "rune_arrowhead")) {
            QaContext.check(ingredients.contains("wildycraft:" + id), "ingredients tab misses wildycraft:" + id);
        }
        List<String> tools = q.input.creativeTabItems("tools_and_utilities");
        QaContext.check(tools.contains("wildycraft:baited_fishing_rod"), "tools_and_utilities tab misses the baited fishing rod");
        List<String> combat = q.input.creativeTabItems("combat");
        for (String id : List.of("magic_short_bow", "zaryte_bow", "rune_arrow", "chinchompa")) {
            QaContext.check(combat.contains("wildycraft:" + id), "combat tab misses wildycraft:" + id);
        }

        List<String> cooked = q.input.creativeSearch("cooked");
        for (String id : List.of("cooked_herring", "cooked_pike", "cooked_cavefish", "cooked_yak", "cooked_swordfish")) {
            QaContext.check(cooked.contains("wildycraft:" + id), "search 'cooked' misses wildycraft:" + id);
        }
        q.screenshot("m5-creative.png");
        q.input.closeScreen();
        q.note("verified 27 M5 items: food_and_drinks (14 foods + 3 potions), ingredients (5), tools (rod), combat (4)");
    }

    /** Rod, arrowheads, arrows and bow by hand in a crafting table; the three potions need an Awkward Potion. */
    static void crafting(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, FLOOR + 1, 2, "minecraft:crafting_table");
        q.input.aim(0, FLOOR + 1, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);

        craft(q, null, "wildycraft:baited_fishing_rod", 1,
                new String[]{"wildycraft:magic_stick 3", "minecraft:string 2"},
                new int[][]{{3, 5, 7}, {6, 9}});
        craft(q, "m5-craft-bow.png", "wildycraft:magic_short_bow", 1,
                new String[]{"wildycraft:magic_stick 3", "minecraft:string 3"},
                new int[][]{{2, 4, 8}, {3, 6, 9}});
        craft(q, null, "wildycraft:rune_arrowhead", 4,
                new String[]{"wildycraft:rune_bar 1"},
                new int[][]{{1}});
        craft(q, null, "wildycraft:rune_arrow", 4,
                new String[]{"wildycraft:rune_arrowhead 1", "wildycraft:magic_stick 1", "minecraft:feather 1"},
                new int[][]{{1}, {4}, {7}});

        // Antipoison: an Awkward Potion, a Unicorn Horn and milk; the bucket stays behind.
        potionCraft(q, true, "wildycraft:antipoison", "wildycraft:unicorn_horn", "minecraft:milk_bucket");
        q.screenshot("m5-craft-potions.png");
        q.input.quickMove(0);
        q.input.settle();
        QaContext.equal(q.count("wildycraft:antipoison"), 1, "antipoison crafted");
        ItemStack bucket = q.input.menuItem(3);
        QaContext.check(QaContext.id(bucket).equals("minecraft:bucket"),
                "milk bucket should leave a bucket, got " + QaContext.describe(bucket));
        clearGrid(q);

        potionCraft(q, true, "wildycraft:super_ranging_potion", "wildycraft:wine_of_zamorak");
        q.input.quickMove(0);
        q.input.settle();
        QaContext.equal(q.count("wildycraft:super_ranging_potion"), 1, "super ranging potion crafted");
        clearGrid(q);

        potionCraft(q, true, "wildycraft:super_magic_potion", "wildycraft:potato_cactus");
        q.input.quickMove(0);
        q.input.settle();
        QaContext.equal(q.count("wildycraft:super_magic_potion"), 1, "super magic potion crafted");
        clearGrid(q);

        // A Water Bottle is not an Awkward Potion.
        potionCraft(q, false, null, "wildycraft:wine_of_zamorak");
        QaContext.check(q.input.menuItem(0).isEmpty(), "a water bottle must not brew a super ranging potion");
        clearGrid(q);

        q.input.closeScreen();
        q.note("verified rod, magic short bow, 4 arrowheads, 4 rune arrows, the 3 awkward-potion recipes with the milk "
                + "bucket remainder, and the water bottle rejection");
    }

    private static void craft(QaContext q, String shot, String resultId, int count, String[] inputs, int[][] slots) {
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
        if (shot != null) {
            q.screenshot(shot);
        }
        q.input.quickMove(0);
        q.input.settle();
        QaContext.equal(q.count(resultId), count, resultId + " crafted count");
    }

    /** Puts a potion (Awkward or Water) and the ingredients in the grid, slots 1, 2, 3, and waits for a result. */
    private static void potionCraft(QaContext q, boolean awkward, String resultId, String... ingredients) {
        q.clearInventory();
        q.server(() -> {
            ServerPlayer p = q.player();
            p.getInventory().setItem(0, potion(awkward));
            for (int i = 0; i < ingredients.length; i++) {
                p.getInventory().setItem(i + 1, new ItemStack(item(ingredients[i])));
            }
            p.containerMenu.broadcastChanges();
        });
        q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR, "minecraft:potion", 1);
        for (int i = 0; i < ingredients.length; i++) {
            q.input.waitMenuItem(M1Tests.CRAFT_HOTBAR + i + 1, ingredients[i], 1);
        }
        for (int i = 0; i <= ingredients.length; i++) {
            q.input.distribute(M1Tests.CRAFT_HOTBAR + i, i + 1);
        }
        if (resultId != null) {
            q.input.waitMenuItem(0, resultId, 1);
        } else {
            q.input.settle();
        }
    }

    private static ItemStack potion(boolean awkward) {
        //? if >=1.20.5 {
        ItemStack stack = new ItemStack(Items.POTION);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(awkward ? Potions.AWKWARD : Potions.WATER));
        return stack;
        //?} else {
        /*return PotionUtils.setPotion(new ItemStack(Items.POTION), awkward ? Potions.AWKWARD : Potions.WATER);
        *///?}
    }

    private static void clearGrid(QaContext q) {
        for (int s = 1; s <= 9; s++) {
            q.input.quickMove(s);
        }
        q.input.settle();
    }

    /** Healing foods, a real client meal, Baited Fishing Rod catches and bait use, and Fishing Bait drops. */
    static void foodFishing(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.discardMobs();
        q.clearDrops();

        // Cooked Cavefish: +6 food, heals 20, and one of Speed, Haste, Strength or Resistance for 30 seconds.
        q.server(() -> {
            ServerPlayer p = q.player();
            p.getInventory().clearContent();
            p.setHealth(1.0F);
            p.getFoodData().setFoodLevel(10);
            ItemStack fish = new ItemStack(item("wildycraft:cooked_cavefish"), 2);
            fish.finishUsingItem(q.level(), p);
            QaContext.near(p.getHealth(), 20.0, 0.01, "health after cooked cavefish");
            QaContext.equal(p.getFoodData().getFoodLevel(), 16, "food level after cooked cavefish");
            QaContext.equal(fish.getCount(), 1, "cooked cavefish eaten");
            long buffs = HealingFoodItem.cavefishBuffs().stream().filter(b -> b.isActive(p)).count();
            QaContext.equal((int) buffs, 1, "cooked cavefish buffs");
            for (MobEffectRef buff : HealingFoodItem.cavefishBuffs()) {
                if (buff.isActive(p)) {
                    QaContext.check(buff.on(p).getDuration() <= HealingFoodItem.BUFF_TICKS
                            && buff.on(p).getDuration() > HealingFoodItem.BUFF_TICKS - 5, "cavefish buff duration");
                }
            }
            p.removeAllEffects();
        });

        // A real meal: Spinach Roll is always edible and heals 2 even at full hunger.
        q.server(() -> {
            ServerPlayer p = q.player();
            p.getFoodData().setFoodLevel(20);
            p.setHealth(10.0F);
        });
        q.input.hold("wildycraft:spinach_roll 2");
        holdUse(q, 60, () -> q.count("wildycraft:spinach_roll") == 1);
        float healed = q.server(() -> q.player().getHealth());
        QaContext.check(healed >= 12.0F, "spinach roll should heal 2 at full hunger, health=" + healed);

        // An ordinary food is not edible at full hunger.
        q.server(() -> q.player().getFoodData().setFoodLevel(20));
        q.input.hold("wildycraft:cooked_yak 2");
        q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), true));
        try {
            q.ticks(45);
        } finally {
            q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), false));
        }
        QaContext.equal(q.count("wildycraft:cooked_yak"), 2, "cooked yak must not be eaten at full hunger");

        // Fishing in a pool south of the player.
        q.clearInventory();
        q.cmd("fill -4 " + (FLOOR - 1) + " 2 4 " + FLOOR + " 14 minecraft:water");
        q.input.moveTo(0.5, FLOOR + 1, 0.5);
        q.input.hold("wildycraft:baited_fishing_rod");
        q.cmd("item replace entity @s hotbar.1 with wildycraft:fishing_bait 2");
        q.ticks(2);
        int hookId = cast(q);
        q.screenshot("m5-fishing.png");
        setBite(q, hookId, 100);
        q.input.use();
        q.waitServer("hook to be reeled in", 20, () -> q.player().fishing == null);
        QaContext.equal(q.count("wildycraft:fishing_bait"), 1, "a catch uses one fishing bait");
        QaContext.equal(q.server(() -> q.player().getMainHandItem().getDamageValue()), 1, "a catch wears the rod by 1");
        q.waitServer("caught fish to reach the player", 60, () -> fishCount(q.player()) == 1);

        // Reeling in without a bite catches nothing, uses no bait and does not wear the rod.
        hookId = cast(q);
        setBite(q, hookId, 0);
        q.input.use();
        q.waitServer("hook to be reeled in", 20, () -> q.player().fishing == null);
        q.ticks(20);
        QaContext.equal(q.count("wildycraft:fishing_bait"), 1, "no bite uses no bait");
        QaContext.equal(q.server(() -> fishCount(q.player())), 1, "no bite catches nothing");
        QaContext.equal(q.server(() -> q.player().getMainHandItem().getDamageValue()), 1, "no bite does not wear the rod");

        // A bite without bait catches nothing.
        q.cmd("item replace entity @s hotbar.1 with minecraft:air");
        q.ticks(2);
        hookId = cast(q);
        setBite(q, hookId, 100);
        q.input.use();
        q.waitServer("hook to be reeled in", 20, () -> q.player().fishing == null);
        q.ticks(20);
        QaContext.equal(q.server(() -> fishCount(q.player())), 1, "a bite without bait catches nothing");
        QaContext.equal(q.server(() -> q.player().getMainHandItem().getDamageValue()), 1, "an empty reel does not wear the rod");
        q.cmd("fill -4 " + (FLOOR - 1) + " 2 4 " + (FLOOR - 1) + " 14 minecraft:dirt",
                "fill -4 " + FLOOR + " 2 4 " + FLOOR + " 14 minecraft:grass_block");

        // Fishing Bait: 20% from undead deaths, none from other mobs.
        q.discardMobs();
        q.clearDrops();
        for (int i = 0; i < 40; i++) {
            q.cmd("summon minecraft:skeleton_horse " + (-6 + (i % 8) * 1.5) + " " + (FLOOR + 1) + " " + (-4 - (i / 8) * 1.5)
                    + " {NoAI:1b}");
        }
        q.cmd("kill @e[type=minecraft:skeleton_horse]");
        q.ticks(3);
        int undeadBait = baitDrops(q);
        QaContext.check(undeadBait > 0 && undeadBait < 40, "40 skeleton horses should drop some bait, got " + undeadBait);
        q.clearDrops();
        for (int i = 0; i < 40; i++) {
            q.cmd("summon minecraft:cow " + (-6 + (i % 8) * 1.5) + " " + (FLOOR + 1) + " " + (-4 - (i / 8) * 1.5)
                    + " {NoAI:1b}");
        }
        q.cmd("kill @e[type=minecraft:cow]");
        q.ticks(3);
        QaContext.equal(baitDrops(q), 0, "cows drop no fishing bait");
        q.clearDrops();
        q.note("verified cavefish heal/food/buff, real spinach roll meal at full hunger, yak refusal, baited catch "
                + "(-1 bait, +1 wear), empty reels, and " + undeadBait + "/40 undead bait drops vs 0/40 cows");
    }

    /** Holds the use key until {@code done} holds on the server. */
    private static void holdUse(QaContext q, int maxTicks, java.util.function.BooleanSupplier done) {
        q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), true));
        try {
            q.waitServer("held use to finish", maxTicks, done);
        } finally {
            q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), false));
        }
        q.input.settle();
    }

    /** Casts the held rod 20 degrees down to the south and waits until the hook floats in water. */
    private static int cast(QaContext q) {
        q.client(() -> {
            q.mc.player.setYRot(0.0F);
            q.mc.player.setXRot(20.0F);
            q.mc.player.yRotO = 0.0F;
            q.mc.player.xRotO = 20.0F;
        });
        q.ticks(2);
        q.input.use();
        q.waitServer("baited hook in water", 100, () -> q.player().fishing instanceof BaitedFishHookEntity hook
                && q.level().getFluidState(hook.blockPosition()).is(FluidTags.WATER));
        return q.server(() -> q.player().fishing.getId());
    }

    private static void setBite(QaContext q, int hookId, int ticks) {
        q.server(() -> {
            Entity hook = q.level().getEntity(hookId);
            Field field = BaitedFishHookEntity.class.getDeclaredField("ticksCatchable");
            field.setAccessible(true);
            field.setInt(hook, ticks);
            QaContext.equal(((BaitedFishHookEntity) hook).isBiting(), ticks > 0, "hook bite state");
        });
    }

    private static int fishCount(ServerPlayer p) {
        int total = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (FISH.contains(QaContext.id(s))) {
                total += s.getCount();
            }
        }
        for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, AREA)) {
            if (FISH.contains(QaContext.id(e.getItem()))) {
                total += e.getItem().getCount();
            }
        }
        return total;
    }

    private static int baitDrops(QaContext q) {
        return q.server(() -> q.level().getEntitiesOfClass(ItemEntity.class, AREA).stream()
                .filter(e -> QaContext.id(e.getItem()).equals("wildycraft:fishing_bait"))
                .mapToInt(e -> e.getItem().getCount()).sum());
    }

    /** Magic Short Bow, Zaryte Bow, Rune Arrow damage and dispensing, Range Boost, and Chinchompas. */
    static void ranged(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.discardMobs();
        q.clearDrops();
        q.input.moveTo(0.5, FLOOR + 1, 0.5);

        // 1. A real draw and release of the Magic Short Bow.
        q.clearInventory();
        q.input.hold("wildycraft:magic_short_bow");
        q.cmd("item replace entity @s hotbar.1 with wildycraft:rune_arrow 8");
        q.ticks(2);
        q.client(() -> {
            q.mc.player.setYRot(0.0F);
            q.mc.player.setXRot(-10.0F);
            q.mc.player.yRotO = 0.0F;
            q.mc.player.xRotO = -10.0F;
            KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), true);
            KeyMapping.click(q.mc.options.keyUse.getDefaultKey());
        });
        try {
            q.waitClient("client to draw the magic short bow", 20, () -> q.mc.player.isUsingItem());
            q.ticks(20);
            q.screenshot("m5-bows.png");
        } finally {
            q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), false));
        }
        q.waitServer("rune arrow to fly", 20, () -> arrows(q.level(), RuneArrowEntity.class).size() == 1);
        QaContext.equal(q.count("wildycraft:rune_arrow"), 7, "a shot uses one rune arrow");
        QaContext.equal(q.server(() -> q.player().getMainHandItem().getDamageValue()), 1, "a shot wears the bow by 1");
        QaContext.check(q.server(() -> arrows(q.level(), RuneArrowEntity.class).get(0).pickup == AbstractArrow.Pickup.ALLOWED),
                "a paid rune arrow can be picked up");

        // 2. Over-drawn shots are critical, a half draw is not, and Infinity spares the arrow.
        q.discardMobs();
        boolean[] crits = q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack bow = p.getMainHandItem();
            bow.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 25);
            boolean full = arrows(q.level(), RuneArrowEntity.class).get(0).isCritArrow();
            arrows(q.level(), RuneArrowEntity.class).forEach(Entity::discard);
            bow.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 15);
            boolean half = arrows(q.level(), RuneArrowEntity.class).get(0).isCritArrow();
            return new boolean[]{full, half};
        });
        QaContext.check(crits[0], "a 25-tick draw (charge > 1) must be critical");
        QaContext.check(!crits[1], "a 15-tick draw (charge < 1) must not be critical");
        QaContext.equal(q.count("wildycraft:rune_arrow"), 5, "two more shots use two arrows");
        q.discardMobs();
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack bow = new ItemStack(item("wildycraft:magic_short_bow"));
            enchant(q, bow, true);
            p.setItemInHand(InteractionHand.MAIN_HAND, bow);
            bow.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 25);
            RuneArrowEntity arrow = arrows(q.level(), RuneArrowEntity.class).get(0);
            QaContext.check(arrow.pickup == AbstractArrow.Pickup.CREATIVE_ONLY, "an Infinity arrow is creative-only");
            QaContext.near(arrow.getWildyBaseDamage(), RuneArrowEntity.BASE_DAMAGE + 1.5, 0.001, "Power II rune arrow base damage");
        });
        QaContext.equal(q.count("wildycraft:rune_arrow"), 5, "Infinity spares the rune arrow");

        // 3. Without rune arrows the bow cannot be drawn.
        q.clearInventory();
        q.input.hold("wildycraft:magic_short_bow");
        q.client(() -> KeyMapping.click(q.mc.options.keyUse.getDefaultKey()));
        q.input.settle();
        QaContext.check(!q.server(() -> q.player().isUsingItem()), "the bow must not draw without rune arrows");

        // 4. Rune arrow damage: ceil(speed * 12), and +50% with Range Boost.
        float plain = arrowHit(q, false);
        float boosted = arrowHit(q, true);
        QaContext.near(plain, 12.0, 0.01, "rune arrow damage at speed 1");
        QaContext.near(boosted, 18.0, 0.01, "rune arrow damage with Range Boost");

        // 5. Zaryte Bow: no ammo, a gravity-free critical magic arrow with base damage 32.
        q.discardMobs();
        q.clearInventory();
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack bow = new ItemStack(item("wildycraft:zaryte_bow"));
            p.setItemInHand(InteractionHand.MAIN_HAND, bow);
            bow.releaseUsing(q.level(), p, MagicStaffItem.MAX_USE_DURATION - 5);
            List<MagicArrowEntity> shots = arrows(q.level(), MagicArrowEntity.class);
            QaContext.equal(shots.size(), 1, "zaryte bow fires one magic arrow");
            MagicArrowEntity arrow = shots.get(0);
            QaContext.check(arrow.isNoGravity(), "magic arrow ignores gravity");
            QaContext.check(arrow.isMagicCrit(), "magic arrow is critical");
            QaContext.near(arrow.getWildyBaseDamage(), 32.0, 0.001, "magic arrow base damage");
            QaContext.equal(bow.getDamageValue(), 1, "zaryte bow wear");
        });
        // A magic arrow vanishes on a block and leaves nothing behind.
        q.discardMobs();
        q.clearDrops();
        q.setblock(0, FLOOR + 2, 4, "minecraft:stone");
        int magicId = q.server(() -> {
            MagicArrowEntity arrow = new MagicArrowEntity(q.level(), q.player());
            arrow.setPos(0.5, FLOOR + 2.5, 2.0);
            arrow.setDeltaMovement(0, 0, 1.0);
            q.level().addFreshEntity(arrow);
            return arrow.getId();
        });
        q.waitServer("magic arrow to vanish on the block", 20, () -> q.level().getEntity(magicId) == null);
        QaContext.equal(q.server(() -> q.level().getEntitiesOfClass(ItemEntity.class, AREA).size()), 0,
                "a magic arrow drops nothing");
        q.setblock(0, FLOOR + 2, 4, "minecraft:air");

        // 6. Chinchompa: thrown at a golem, uses one, hurts and explodes without breaking blocks.
        q.discardMobs();
        q.clearInventory();
        q.cmd("effect give @s minecraft:resistance 30 4 true");
        q.input.hold("wildycraft:chinchompa 3");
        IronGolem golem = q.server(() -> spawnTarget(q.level(), 0.5, FLOOR + 1, 3.2));
        q.input.aim(golem);
        q.input.use();
        QaContext.equal(q.count("wildycraft:chinchompa"), 2, "a throw uses one chinchompa");
        q.ticks(1);
        q.screenshot("m5-chinchompa.png");
        q.waitServer("chinchompa to explode", 40, () -> arrows(q.level(), ChinchompaProjectileEntity.class).isEmpty());
        float hurt = q.server(() -> golem.getMaxHealth() - golem.getHealth());
        QaContext.check(hurt >= 10.0F, "chinchompa should hurt the golem by at least 10, got " + hurt);
        QaContext.equal(q.block(0, FLOOR, 3), "minecraft:grass_block", "chinchompa explosion breaks no blocks");

        // 7. A dispenser fires rune arrows.
        q.discardMobs();
        q.setblock(4, FLOOR + 1, 3, "minecraft:dispenser[facing=south]");
        q.cmd("item replace block 4 " + (FLOOR + 1) + " 3 container.0 with wildycraft:rune_arrow 3");
        q.setblock(4, FLOOR + 2, 3, "minecraft:redstone_block");
        q.waitServer("dispensed rune arrow", 20, () -> !arrows(q.level(), RuneArrowEntity.class).isEmpty());
        int left = q.server(() -> ((net.minecraft.world.Container) q.level().getBlockEntity(new BlockPos(4, FLOOR + 1, 3)))
                .getItem(0).getCount());
        QaContext.equal(left, 2, "dispenser uses one rune arrow");
        q.note("verified magic short bow draw/crit/Infinity/Power/no-ammo, rune arrow 12 vs 18 boosted, zaryte magic "
                + "arrow, block vanish, chinchompa throw (" + hurt + " damage), and rune arrow dispensing");
    }

    private static float arrowHit(QaContext q, boolean boost) {
        q.discardMobs();
        int[] ids = q.server(() -> {
            ServerLevel level = q.level();
            ServerPlayer p = q.player();
            p.removeAllEffects();
            if (boost) {
                p.addEffect(ModEffects.RANGE_BOOST.instance(200, 0));
            }
            IronGolem target = spawnTarget(level, 0.5, FLOOR + 1, 3.5);
            RuneArrowEntity arrow = new RuneArrowEntity(level, p);
            arrow.setPos(0.5, FLOOR + 2.0, 2.0);
            arrow.setDeltaMovement(0, 0, 1.0);
            arrow.setCritArrow(false);
            level.addFreshEntity(arrow);
            return new int[]{target.getId(), arrow.getId()};
        });
        q.waitServer("rune arrow to hit", 20, () -> q.level().getEntity(ids[1]) == null
                || ((LivingEntity) q.level().getEntity(ids[0])).getHealth() < 100.0F);
        return q.server(() -> {
            LivingEntity target = (LivingEntity) q.level().getEntity(ids[0]);
            q.player().removeAllEffects();
            return target.getMaxHealth() - target.getHealth();
        });
    }

    /** Potion doses, cleansing, Super Poison, the spear, Magic Boost, and milk ending Bandos vulnerability. */
    static void potionsEffects(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.discardMobs();

        // Four doses, then a glass bottle; Creative drinks for free.
        q.server(() -> {
            ServerPlayer p = q.player();
            ItemStack potion = new ItemStack(item("wildycraft:antipoison"));
            for (int dose = 1; dose <= 3; dose++) {
                potion = potion.finishUsingItem(q.level(), p);
                QaContext.equal(QaContext.id(potion), "wildycraft:antipoison", "potion after dose " + dose);
                QaContext.equal(potion.getDamageValue(), dose, "potion damage after dose " + dose);
            }
            potion = potion.finishUsingItem(q.level(), p);
            QaContext.equal(QaContext.id(potion), "minecraft:glass_bottle", "potion after the fourth dose");
            MobEffectRef antipoison = ModEffects.ANTIPOISON;
            QaContext.check(antipoison.isActive(p), "antipoison applies its effect");
            QaContext.check(antipoison.on(p).getDuration() > 3590, "antipoison lasts 3600 ticks");
            p.removeAllEffects();
            p.getAbilities().instabuild = true;
            ItemStack free = new ItemStack(item("wildycraft:super_ranging_potion"));
            free = free.finishUsingItem(q.level(), p);
            p.getAbilities().instabuild = false;
            QaContext.equal(free.getDamageValue(), 0, "creative drinking does not use a dose");
            QaContext.check(ModEffects.RANGE_BOOST.isActive(p), "super ranging potion applies Range Boost");
            p.removeAllEffects();
        });

        // Antipoison cures Poison and Super Poison; Bravery cures Fear.
        q.server(() -> {
            ServerPlayer p = q.player();
            p.addEffect(ModEffects.POISON.instance(200, 0));
            p.addEffect(ModEffects.SUPER_POISON.instance(200, 0));
            p.addEffect(ModEffects.FEAR.instance(200, 0));
            p.addEffect(ModEffects.ANTIPOISON.instance(200, 0));
            p.addEffect(ModEffects.BRAVERY.instance(200, 0));
        });
        q.ticks(3);
        q.server(() -> {
            ServerPlayer p = q.player();
            QaContext.check(!ModEffects.POISON.isActive(p), "antipoison removes Poison");
            QaContext.check(!ModEffects.SUPER_POISON.isActive(p), "antipoison removes Super Poison");
            QaContext.check(!ModEffects.FEAR.isActive(p), "bravery removes Fear");
            p.removeAllEffects();
            p.setHealth(20.0F);
            // No natural regeneration while Super Poison is measured.
            p.getFoodData().setFoodLevel(10);
            p.getFoodData().setSaturation(0.0F);
        });

        // Super Poison: 2 per level to players, 9 per level to others, once a second.
        // Peaceful heals players once a second unless natural regeneration is off.
        q.gameRule("naturalRegeneration", false);
        int golemId = q.server(() -> {
            ServerPlayer p = q.player();
            p.addEffect(ModEffects.SUPER_POISON.instance(21, 0));
            IronGolem golem = spawnTarget(q.level(), 0.5, FLOOR + 1, 4.5);
            golem.addEffect(ModEffects.SUPER_POISON.instance(41, 0));
            return golem.getId();
        });
        q.ticks(45);
        q.server(() -> {
            QaContext.near(q.player().getHealth(), 18.0, 0.01, "player health after one Super Poison tick");
            LivingEntity golem = (LivingEntity) q.level().getEntity(golemId);
            QaContext.near(golem.getMaxHealth() - golem.getHealth(), 18.0, 0.01, "golem damage after two Super Poison ticks");
        });

        // Zamorakian Spear hits inflict Super Poison II for 5 seconds.
        q.discardMobs();
        q.input.moveTo(0.5, FLOOR + 1, 0.5);
        q.input.hold("wildycraft:zamorakian_spear");
        IronGolem target = q.server(() -> spawnTarget(q.level(), 0.5, FLOOR + 1, 2.5));
        q.input.aim(target);
        q.input.attack();
        q.server(() -> {
            var effect = ModEffects.SUPER_POISON.on(target);
            QaContext.check(effect != null, "spear hit applies Super Poison");
            QaContext.equal(effect.getAmplifier(), 1, "spear Super Poison amplifier");
            QaContext.check(effect.getDuration() <= 100 && effect.getDuration() > 90, "spear Super Poison duration");
        });

        // Magic Boost: +50% spell damage.
        float plain = spellHit(q, false);
        float boosted = spellHit(q, true);
        QaContext.check(plain > 0.0F, "spell blast should hurt");
        QaContext.near(boosted, plain * 1.5, 0.01, "spell damage with Magic Boost");

        // Milk ends a Bandos Godsword's vulnerability.
        q.discardMobs();
        q.server(() -> {
            ServerPlayer p = q.player();
            p.removeAllEffects();
            p.getFoodData().setFoodLevel(20);
            Method make = EquipmentCombatHandler.class.getDeclaredMethod("makeVulnerable", LivingEntity.class);
            make.setAccessible(true);
            make.invoke(null, p);
            QaContext.check(EquipmentCombatHandler.vulnerabilityMultiplier(p, p.damageSources().generic()) > 1.0F,
                    "player should be vulnerable");
        });
        q.input.hold("minecraft:milk_bucket");
        holdUse(q, 60, () -> q.count("minecraft:bucket") == 1);
        q.server(() -> {
            ServerPlayer p = q.player();
            QaContext.near(EquipmentCombatHandler.vulnerabilityMultiplier(p, p.damageSources().generic()), 1.0, 0.0001,
                    "milk should end the vulnerability");
        });

        // The six effects in the inventory.
        q.discardMobs();
        q.clearInventory();
        q.server(() -> {
            ServerPlayer p = q.player();
            // Fear is left out: Bravery would remove it.
            for (MobEffectRef effect : List.of(ModEffects.ANTIPOISON, ModEffects.RANGE_BOOST, ModEffects.MAGIC_BOOST,
                    ModEffects.BRAVERY)) {
                p.addEffect(effect.instance(2400, 0));
            }
        });
        q.input.openInventory();
        q.ticks(2);
        q.screenshot("m5-effects.png");
        q.input.closeScreen();
        q.server(() -> q.player().removeAllEffects());
        q.note("verified 4 doses + bottle, creative free dose, cleansing, Super Poison 2/9 per level, spear Super Poison II, "
                + "Magic Boost x1.5 (" + plain + " -> " + boosted + "), and milk ending vulnerability");
    }

    private static float spellHit(QaContext q, boolean boost) {
        q.discardMobs();
        int[] ids = q.server(() -> {
            ServerLevel level = q.level();
            ServerPlayer p = q.player();
            p.removeAllEffects();
            if (boost) {
                p.addEffect(ModEffects.MAGIC_BOOST.instance(200, 0));
            }
            IronGolem target = spawnTarget(level, 0.5, FLOOR + 1, 3.5);
            SpellBlastEntity blast = new SpellBlastEntity(level, p, SpellElement.ICE);
            blast.setBaseDamage(5.0D);
            blast.setPos(target.getX(), target.getY() + 1.0, target.getZ() - 1.5);
            blast.setDeltaMovement(0, 0, 1.0);
            level.addFreshEntity(blast);
            return new int[]{target.getId(), blast.getId()};
        });
        q.waitServer("spell blast to hit", 20, () -> q.level().getEntity(ids[1]) == null);
        return q.server(() -> {
            LivingEntity target = (LivingEntity) q.level().getEntity(ids[0]);
            q.player().removeAllEffects();
            return target.getMaxHealth() - target.getHealth();
        });
    }

    private static <T extends WildyArrowEntity> List<T> arrows(ServerLevel level, Class<T> type) {
        return level.getEntitiesOfClass(type, AREA);
    }

    private static void enchant(QaContext q, ItemStack stack, boolean infinity) {
        //? if >=1.21.2 {
        var ench = q.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (infinity) {
            stack.enchant(ench.getOrThrow(Enchantments.INFINITY), 1);
        }
        stack.enchant(ench.getOrThrow(Enchantments.POWER), 2);
        //?} elif >=1.20.5 {
        /*var ench = q.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        if (infinity) {
            stack.enchant(ench.getHolderOrThrow(Enchantments.INFINITY), 1);
        }
        stack.enchant(ench.getHolderOrThrow(Enchantments.POWER), 2);
        *///?} else {
        /*if (infinity) {
            stack.enchant(Enchantments.INFINITY_ARROWS, 1);
        }
        stack.enchant(Enchantments.POWER_ARROWS, 2);
        *///?}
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
}
