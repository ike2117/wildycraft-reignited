package io.github.ike2117.wildycraft.qa;

import static io.github.ike2117.wildycraft.qa.QaContext.*;

import io.github.ike2117.wildycraft.block.BoxTrapBlockEntity;
import io.github.ike2117.wildycraft.block.BrazierBlockEntity;
import io.github.ike2117.wildycraft.block.TrophyBlock;
import io.github.ike2117.wildycraft.combat.AccessoryCombatHandler;
import io.github.ike2117.wildycraft.entity.mob.CyrisusEntity;
import io.github.ike2117.wildycraft.entity.mob.DesertLizardEntity;
import io.github.ike2117.wildycraft.entity.mob.InadequacyEntity;
import io.github.ike2117.wildycraft.entity.mob.PackYakEntity;
import io.github.ike2117.wildycraft.entity.mob.TormentedDemonEntity;
import io.github.ike2117.wildycraft.entity.mob.WerewolfEntity;
import io.github.ike2117.wildycraft.entity.mob.WildyFamiliarEntity;
import io.github.ike2117.wildycraft.item.BoxTrapItem;
import io.github.ike2117.wildycraft.player.WildyExtendedInventory;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModDamageTypes;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class M8Tests {
    private static final int FLOOR = QaSuite.FLOOR;
    private static final AABB AREA = new AABB(-24, FLOOR - 2, -24, 24, FLOOR + 20, 24);

    static void creative(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.input.openInventory();
        var eggs = q.input.creativeTabItems("spawn_eggs");
        for (String egg : List.of("green_dragon", "werewolf", "tormented_demon", "cyrisus", "the_inadequacy")) {
            check(eggs.contains("wildycraft:" + egg + "_spawn_egg"), "spawn egg " + egg);
        }
        var tools = q.input.creativeTabItems("tools_and_utilities");
        for (String item : List.of("pack_yak_pouch", "winter_storage_scroll", "spirit_wolf_pouch", "box_trap", "admin_box_trap")) {
            check(tools.contains("wildycraft:" + item), "tools tab " + item);
        }
        var functional = q.input.creativeTabItems("functional_blocks");
        for (String item : List.of("single_mob_spawner", "brazier", "trophy")) {
            check(functional.contains("wildycraft:" + item), "functional tab " + item);
        }
        check(q.input.creativeTabItems("food_and_drinks").contains("wildycraft:dream_potion"), "dream potion");
        var found = q.input.creativeSearch("trap");
        check(found.contains("wildycraft:box_trap") && found.contains("wildycraft:admin_box_trap"), "trap search " + found);
        q.screenshot("m8-creative.png");
        q.input.closeScreen();
    }

    static void mobsCombat(QaContext q) throws Exception {
        withMonsters(q, () -> mobsCombatBody(q));
    }

    private static void mobsCombatBody(QaContext q) throws Exception {
        // Every creature runs its AI for two seconds without crashing the server.
        List<String> all = q.server(() -> BuiltInRegistries.ENTITY_TYPE.stream()
                .filter(type -> type.getCategory() != net.minecraft.world.entity.MobCategory.MISC)
                .map(type -> BuiltInRegistries.ENTITY_TYPE.getKey(type).toString())
                .filter(id -> id.startsWith("wildycraft:")).sorted().toList());
        check(all.size() >= 60, "creature types " + all.size());
        for (int i = 0; i < all.size(); i++) {
            q.cmd("summon " + all.get(i) + " " + (-20.5 + (i % 14) * 3) + " " + (FLOOR + 1) + " " + (6.5 + (i / 14) * 4));
        }
        q.ticks(40);
        check(q.server(() -> q.player().isAlive()), "player survived the creatures");
        q.discardMobs();
        String[] mobs = {"green_dragon", "werewolf", "dagannoth", "tormented_demon", "banshee", "cyrisus"};
        for (int i = 0; i < mobs.length; i++) {
            q.cmd("summon wildycraft:" + mobs[i] + " " + (-8.5 + i * 3.5) + " " + (FLOOR + 1) + " 9.5"
                    + " {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
        }
        q.server(() -> {
            var p = q.player();
            var level = q.level();
            var source = p.damageSources().playerAttack(p);
            var found = level.getEntitiesOfClass(Mob.class, AREA);
            equal(found.size(), mobs.length, "summoned mobs");
            near(byType(found, "green_dragon").getMaxHealth(), 150, .01, "green dragon health");
            near(byType(found, "dagannoth").getMaxHealth(), 350, .01, "dagannoth health");
            near(byType(found, "tormented_demon").getMaxHealth(), 1000, .01, "tormented demon health");
            near(byType(found, "banshee").getMaxHealth(), 90, .01, "banshee health");

            var wolf = (WerewolfEntity) byType(found, "werewolf");
            near(wolf.getMaxHealth(), 30, .01, "werewolf health");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WOLFBANE_DAGGER.get()));
            hurt(wolf, source, 1);
            check(!wolf.isTransformed(), "Wolfbane keeps the werewolf human");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            hurt(wolf, source, 1);
            check(wolf.isTransformed(), "plain hit transforms the werewolf");
            near(wolf.getMaxHealth(), 300, .01, "wolf form health");
            check(wolf.getHealth() > 250, "wolf form heals before the hit: " + wolf.getHealth());

            var dagannoth = byType(found, "dagannoth");
            float plain = loss(dagannoth, source, 2);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BALMUNG.get()));
            float balmung = loss(dagannoth, source, 2);
            check(plain > 0 && balmung >= 3 * plain - .01, "Balmung " + balmung + " vs plain " + plain);

            var demon = (TormentedDemonEntity) byType(found, "tormented_demon");
            QaReflect.call(demon, "setVariant", 1 << 16); // Protected from ranged; shield up.
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            float shielded = loss(demon, source, 4);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SILVERLIGHT.get()));
            float silverlight = loss(demon, source, 4);
            check(shielded > 0 && silverlight >= 3 * shielded - .01, "Silverlight " + silverlight + " vs " + shielded);
            equal(demon.variant() >>> 18, 1200, "Silverlight shield delay");
            check(loss(demon, p.damageSources().arrow(null, p), 4) == 0, "protected style ignored");

            var state = WildyPlayerState.of(p);
            var dragonfire = ModDamageTypes.dragonfire(level);
            p.setHealth(20);
            state.inventory().setItem(WildyExtendedInventory.SLOT_SHIELD, new ItemStack(ModItems.ANTI_DRAGON_SHIELD.get()));
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
            near(AccessoryCombatHandler.defend(p, dragonfire, 10), 0, .001, "shield and potion block dragonfire");
            near(p.getHealth(), 20, .001, "no burn with shield and potion");
            state.inventory().clearContent();
            p.removeAllEffects();
            near(AccessoryCombatHandler.defend(p, dragonfire, 10), 10, .001, "unshielded dragonfire");
            check(p.getHealth() < 20, "dragonfire burn");
            p.setHealth(p.getMaxHealth());
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

            var cyrisus = (CyrisusEntity) byType(found, "cyrisus");
            check(((net.minecraft.world.item.trading.Merchant) cyrisus).getOffers().stream()
                    .anyMatch(offer -> offer.getResult().is(ModItems.DREAM_POTION.get())), "Cyrisus sells the Dream Potion");
        });
        q.input.moveTo(0.5, -60, -2.5);
        q.cmd("tp @s 0.5 -60 -2.5 0 8");
        q.ticks(20);
        q.screenshot("m8-mobs.png");
    }

    static void familiars(QaContext q) throws Exception {
        String[] pouches = {"pack_yak", "war_tortoise", "spirit_wolf", "pyrelord"};
        List<WildyFamiliarEntity> summoned = new ArrayList<>();
        for (int i = 0; i < pouches.length; i++) {
            int x = -6 + i * 4;
            String pouch = pouches[i];
            String type = "wildycraft:" + pouches[i];
            q.input.moveTo(x + 0.5, -60, 0.5);
            q.input.hold("wildycraft:" + pouches[i] + "_pouch");
            q.input.aim(x, FLOOR, 2, Direction.UP);
            q.input.use();
            q.waitServer("summon " + pouches[i], 40, () -> !familiars(q, type).isEmpty());
            q.server(() -> {
                var familiar = familiars(q, type).get(0);
                equal(familiar.getFamiliarOwnerUuid(), q.player().getUUID(), pouch + " owner");
                familiar.setOrderedToSit(true);
                familiar.getNavigation().stop();
                summoned.add(familiar);
            });
        }
        q.server(() -> {
            var p = q.player();
            var yak = (PackYakEntity) summoned.get(0);
            var cargo = (SimpleContainer) QaReflect.get(yak, "cargo");
            equal(cargo.getContainerSize(), 27, "pack yak cargo size");
            cargo.setItem(3, new ItemStack(Items.DIAMOND, 3));
            p.getEnderChestInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WINTER_STORAGE_SCROLL.get()));
            p.setShiftKeyDown(true);
            try {
                check(yak.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "winter storage");
                equal(describe(p.getEnderChestInventory().getItem(0)), "3x minecraft:diamond", "banked");
                check(cargo.isEmpty(), "cargo emptied");
                check(!yak.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "nothing to bank");
            } finally {
                p.setShiftKeyDown(false);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.getEnderChestInventory().clearContent();
            }
        });
        q.input.moveTo(0.5, -60, -3.5);
        q.cmd("tp @s 0.5 -60 -3.5 0 15");
        q.ticks(20);
        q.screenshot("m8-familiars.png");
    }

    static void encountersTraps(QaContext q) throws Exception {
        withMonsters(q, () -> encountersTrapsBody(q));
    }

    private static void encountersTrapsBody(QaContext q) throws Exception {
        // A plain Box Trap ignores monsters; the admin trap takes them.
        BlockPos plain = new BlockPos(-3, FLOOR + 1, 3);
        BlockPos admin = new BlockPos(-3, FLOOR + 1, 6);
        q.setblock(plain.getX(), plain.getY(), plain.getZ(), "wildycraft:box_trap");
        q.setblock(admin.getX(), admin.getY(), admin.getZ(), "wildycraft:admin_box_trap");
        q.cmd("summon wildycraft:werewolf -2.5 " + (FLOOR + 1) + " 3.5");
        q.ticks(10);
        check(q.server(() -> !trap(q, plain).isClosed()), "plain trap caught a monster");
        q.cmd("tp @e[type=wildycraft:werewolf] -2.5 " + (FLOOR + 1) + " 6.5");
        q.waitServer("admin trap", 40, () -> trap(q, admin).closeTime() == BoxTrapBlockEntity.MAX_CLOSE_TIME);
        equal(q.server(() -> trap(q, admin).entityTypeName()), "wildycraft:werewolf", "admin trap creature");
        q.waitServer("werewolf removed", 5, () -> q.level().getEntitiesOfClass(WerewolfEntity.class, AREA).isEmpty());

        // Catch a Chinchompa, break the trap, and release it.
        BlockPos chinTrap = new BlockPos(2, FLOOR + 1, 3);
        q.setblock(chinTrap.getX(), chinTrap.getY(), chinTrap.getZ(), "wildycraft:box_trap");
        q.cmd("summon wildycraft:chinchompa 2.5 " + (FLOOR + 1) + " 3.5");
        q.waitServer("chinchompa trapped", 40, () -> trap(q, chinTrap).closeTime() == BoxTrapBlockEntity.MAX_CLOSE_TIME);
        equal(q.server(() -> trap(q, chinTrap).entityTypeName()), "wildycraft:chinchompa", "trapped creature");
        q.waitServer("chinchompa removed", 5, () -> chinchompas(q).isEmpty());
        q.gameMode(GameType.SURVIVAL);
        q.input.mine(chinTrap.getX(), chinTrap.getY(), chinTrap.getZ(), Direction.NORTH, 200);
        q.ticks(20);
        ItemStack full = q.server(() -> {
            var stacks = new ArrayList<ItemStack>();
            q.level().getEntitiesOfClass(ItemEntity.class, AREA).forEach(item -> stacks.add(item.getItem()));
            for (int i = 0; i < q.player().getInventory().getContainerSize(); i++) stacks.add(q.player().getInventory().getItem(i));
            var traps = stacks.stream().filter(stack -> stack.is(ModItems.BOX_TRAP.get())).toList();
            equal(traps.size(), 1, "dropped box traps");
            return traps.get(0).copy();
        });
        equal(BoxTrapItem.trappedEntityName(full), "wildycraft:chinchompa", "filled trap item");
        q.clearDrops();
        q.clearInventory();
        q.gameMode(GameType.CREATIVE);
        q.server(() -> {
            var p = q.player();
            p.setItemInHand(InteractionHand.MAIN_HAND, full);
            var floor = new BlockPos(5, FLOOR, 5);
            var hit = new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false);
            check(full.getItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit)).consumesAction(), "release");
            check(!BoxTrapItem.isFull(p.getMainHandItem()) && p.getMainHandItem().is(ModItems.BOX_TRAP.get()), "trap emptied");
            check(q.level().getBlockState(floor.above()).isAir(), "release does not place the trap");
            equal(chinchompas(q).size(), 1, "released chinchompa");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });

        // The Single Mob Spawner spawns its preset once and removes itself.
        BlockPos spawner = new BlockPos(7, FLOOR + 1, 8);
        q.setblock(spawner.getX(), spawner.getY(), spawner.getZ(), "wildycraft:single_mob_spawner[preset=0]");
        q.waitServer("spawner trigger", 100, () -> q.level().getBlockState(spawner).isAir());
        q.ticks(20);
        q.server(() -> {
            var spawned = q.level().getEntitiesOfClass(Mob.class, AREA, mob -> typeId(mob).equals("wildycraft:dagannoth_mother"));
            equal(spawned.size(), 1, "spawned Dagannoth Mothers");
            spawned.forEach(Entity::discard);
        });

        // Fire on a Brazier plus a Dream Potion summons The Inadequacy.
        BlockPos brazier = new BlockPos(0, FLOOR + 1, 4);
        q.setblock(brazier.getX(), brazier.getY(), brazier.getZ(), "wildycraft:brazier");
        q.setblock(brazier.getX(), brazier.getY() + 1, brazier.getZ(), "minecraft:fire");
        q.setblock(-2, FLOOR + 1, 4, "wildycraft:trophy[facing=east]");
        q.setblock(chinTrap.getX(), chinTrap.getY(), chinTrap.getZ(), "wildycraft:box_trap");
        q.input.moveTo(0.5, -60, 0.5);
        q.input.hold("wildycraft:dream_potion");
        q.input.aimInside(brazier.getX(), brazier.getY() + 1, brazier.getZ(), 0.03);
        q.input.use();
        q.waitServer("countdown", 20, () -> brazierAt(q, brazier).isCounting());
        check(q.server(() -> q.player().getMainHandItem().is(ModItems.DREAM_POTION.get())), "creative keeps the potion");
        q.ticks(10);
        check(q.server(() -> q.level().getBlockState(brazier.above()).is(net.minecraft.world.level.block.Blocks.FIRE)),
                "fire burns on the Brazier");
        q.waitServer("The Inadequacy", 260, () -> !q.level().getEntitiesOfClass(InadequacyEntity.class, AREA).isEmpty());
        q.server(() -> {
            check(!brazierAt(q, brazier).isCounting(), "countdown reset");
            var boss = q.level().getEntitiesOfClass(InadequacyEntity.class, AREA);
            equal(boss.size(), 1, "Inadequacies");
            boss.get(0).setNoAi(true);
            check(boss.get(0).blockPosition().distManhattan(brazier.above()) <= 2, "spawned on the Brazier");
            boss.get(0).teleportTo(-9.5, FLOOR + 1, 16.5); // Out of the way of the blocks in the screenshot.
        });
        q.cmd("tp @s 0.5 -60 -2.5 0 25");
        q.input.moveTo(0.5, -60, -2.5);
        q.ticks(20);
        q.screenshot("m8-encounters.png");
        q.setblock(brazier.getX(), brazier.getY() + 1, brazier.getZ(), "minecraft:air");
    }

    static void persistence(QaContext q) throws Exception {
        withMonsters(q, () -> persistenceBody(q));
    }

    private static void persistenceBody(QaContext q) throws Exception {
        BlockPos brazier = new BlockPos(0, FLOOR + 1, 7);
        BlockPos trophy = new BlockPos(-2, FLOOR + 1, 7);
        BlockPos trap = new BlockPos(2, FLOOR + 1, 7);
        q.setblock(brazier.getX(), brazier.getY(), brazier.getZ(), "wildycraft:brazier");
        q.setblock(trophy.getX(), trophy.getY(), trophy.getZ(), "wildycraft:trophy[facing=west]");
        q.setblock(trap.getX(), trap.getY(), trap.getZ(), "wildycraft:box_trap");
        q.cmd("summon wildycraft:chinchompa 2.5 " + (FLOOR + 1) + " 7.5",
                "summon wildycraft:desert_lizard -4.5 " + (FLOOR + 1) + " 5.5 {Type:3,NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}",
                "summon wildycraft:pack_yak 4.5 " + (FLOOR + 1) + " 5.5 {NoAI:1b,Rotation:[180f,0f]}");
        q.waitServer("trap closed", 40, () -> trap(q, trap).closeTime() == BoxTrapBlockEntity.MAX_CLOSE_TIME);
        q.server(() -> {
            var yak = q.level().getEntitiesOfClass(PackYakEntity.class, AREA).get(0);
            yak.tame(q.player());
            ((SimpleContainer) QaReflect.get(yak, "cargo")).setItem(4, new ItemStack(Items.EMERALD, 7));
            brazierAt(q, brazier).startCountdown();
            near(q.level().getEntitiesOfClass(DesertLizardEntity.class, AREA).get(0).getMaxHealth(), 140, .01, "lizard health");
        });
        var owner = q.server(() -> q.player().getUUID());
        q.client(() -> QaCompat.leaveWorld(q.mc));
        q.waitClient("title", 1200, () -> q.mc.level == null && q.mc.getSingleplayerServer() == null
                && q.mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen);
        q.client(() -> QaCompat.openWorld(q.mc, QaSuite.WORLD));
        q.waitClient("reconnected", 1200, () -> q.mc.player != null && q.mc.level != null && q.mc.screen == null);
        q.waitServer("restored creatures", 200, () -> !q.level().getEntitiesOfClass(PackYakEntity.class, AREA).isEmpty()
                && !q.level().getEntitiesOfClass(DesertLizardEntity.class, AREA).isEmpty());
        q.server(() -> {
            var lizard = q.level().getEntitiesOfClass(DesertLizardEntity.class, AREA).get(0);
            equal(lizard.variant(), 3, "lizard variant");
            near(lizard.getMaxHealth(), 140, .01, "restored lizard health");
            var yak = q.level().getEntitiesOfClass(PackYakEntity.class, AREA).get(0);
            equal(yak.getFamiliarOwnerUuid(), owner, "restored yak owner");
            equal(describe(((SimpleContainer) QaReflect.get(yak, "cargo")).getItem(4)), "7x minecraft:emerald", "restored cargo");
            // The integrated server keeps ticking while the client reconnects, so the boss may already be out.
            var fire = brazierAt(q, brazier);
            check(fire.isCounting() && fire.countdown() > 0 && fire.countdown() <= BrazierBlockEntity.COUNTDOWN
                    || !q.level().getEntitiesOfClass(InadequacyEntity.class, AREA).isEmpty(),
                    "restored countdown " + fire.countdown());
            equal(q.level().getBlockState(trophy).getValue(TrophyBlock.FACING), Direction.WEST, "restored trophy");
            var box = trap(q, trap);
            check(box.isClosed() && box.closeTime() == BoxTrapBlockEntity.MAX_CLOSE_TIME, "restored trap closed");
            equal(box.entityTypeName(), "wildycraft:chinchompa", "restored trap creature");
        });
        q.waitClient("client block entities", 100, () -> q.mc.level.getBlockEntity(trap) instanceof BoxTrapBlockEntity t
                && t.closeTime() == BoxTrapBlockEntity.MAX_CLOSE_TIME && q.mc.level.getBlockEntity(brazier) instanceof BrazierBlockEntity);
        q.cmd("tp @s 0.5 -60 0.5 0 12");
        q.ticks(20);
        q.screenshot("m8-restored.png");
        q.setblock(brazier.getX(), brazier.getY(), brazier.getZ(), "minecraft:air");
    }

    private interface Body {
        void run() throws Exception;
    }

    /** Runs a test on Normal difficulty, which new QA worlds before 26.1 lack, so monsters stay. */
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

    private static String typeId(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    private static Mob byType(List<Mob> mobs, String path) {
        return mobs.stream().filter(mob -> typeId(mob).equals("wildycraft:" + path)).findFirst()
                .orElseThrow(() -> new QaFailure("missing " + path));
    }

    private static List<WildyFamiliarEntity> familiars(QaContext q, String type) {
        return q.level().getEntitiesOfClass(WildyFamiliarEntity.class, AREA, familiar -> typeId(familiar).equals(type));
    }

    private static List<Mob> chinchompas(QaContext q) {
        return q.level().getEntitiesOfClass(Mob.class, AREA, mob -> typeId(mob).equals("wildycraft:chinchompa"));
    }

    private static BoxTrapBlockEntity trap(QaContext q, BlockPos pos) {
        if (q.level().getBlockEntity(pos) instanceof BoxTrapBlockEntity trap) return trap;
        throw new QaFailure("no box trap at " + pos);
    }

    private static BrazierBlockEntity brazierAt(QaContext q, BlockPos pos) {
        if (q.level().getBlockEntity(pos) instanceof BrazierBlockEntity brazier) return brazier;
        throw new QaFailure("no brazier at " + pos);
    }

    /** The health a fresh hit takes, ignoring the cooldown of the previous hit. */
    private static float loss(LivingEntity target, DamageSource source, float amount) {
        target.invulnerableTime = 0;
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
}
