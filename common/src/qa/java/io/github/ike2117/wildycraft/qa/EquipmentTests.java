package io.github.ike2117.wildycraft.qa;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import io.github.ike2117.wildycraft.client.equipment.ScytheDrops;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.EquipmentContent;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import io.github.ike2117.wildycraft.equipment.ScytheSwinger;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import java.util.List;
//? if >=1.21 {
import java.util.stream.Stream;
import net.minecraft.core.Holder;
//?}
//? if >=26.1 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.TemptingSensor;
//? if >=26.1 {
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.pig.Pig;
//?} else {
/*import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.goat.Goat;
*///?}
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.AnvilMenu;
//? if <1.21 {
/*import net.minecraft.world.item.EnchantedBookItem;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
//? if <1.21 {
/*import net.minecraft.world.item.enchantment.EnchantmentInstance;
*///?}
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The Scythe of Vitur. The player stands at 0.5, 0.5 facing south (+z), so targets in front are at z = 2.5. */
final class EquipmentTests {
    static final String SCYTHE = "wildycraft:scythe_of_vitur";
    static final double Y = QaSuite.FLOOR + 1;
    static final float HEALTH = 200.0F;
    /** Enough ticks for a full charge at one attack every 40 ticks, with some to spare. */
    static final int CHARGE = 45;
    /** A loaded crossbow, which vanilla holds up in third person. */
    //? if >=1.21 {
    static final String CROSSBOW = "minecraft:crossbow[charged_projectiles=[{id:\"minecraft:arrow\"}]]";
    //?} else {
    /*static final String CROSSBOW = "minecraft:crossbow{Charged:1b,ChargedProjectiles:[{id:\"minecraft:arrow\",Count:1b}]}";
    *///?}

    private EquipmentTests() {
    }

    static void scytheMechanics(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        Difficulty originalDifficulty = q.server(() -> q.level().getDifficulty());
        difficulty(q, Difficulty.NORMAL);
        double originalCrit = apothicCritBase(q, 0.0);
        try {
            items(q);
            q.input.hold(SCYTHE);
            singleTargets(q);
            oneShots(q);
            cleaveTargets(q);
            weakAndCrit(q);
            deniedHits(q);
            blocked(q);
            knockbackAndInvulnerability(q);
            deadTargets(q);
            hitIndicators(q);
            dragon(q);
            enchanted(q);
            prayers(q);
            realClick(q);
        } finally {
            apothicCritBase(q, originalCrit);
            q.discardMobs();
            difficulty(q, originalDifficulty);
        }
    }

    // ---- Helpers. Swings run in one server task, so nothing moves, burns or heals between spawning and checking. ----

    /** Unlike /difficulty, this does not fail when an earlier test left the same difficulty. */
    static void difficulty(QaContext q, Difficulty difficulty) {
        q.server(() -> q.level().getServer().setDifficulty(difficulty, true));
    }

    /** Sets the crit chance that is not from prayers; at 0 damage is exact. Returns the old one. */
    static double apothicCritBase(QaContext q, double value) {
        return q.server(() -> {
            AttributeInstance crit = PrayerTests.apothicCritInstance(q);
            double old = crit.getBaseValue();
            crit.setBaseValue(value);
            return old;
        });
    }

    /** A still, unarmored mob with plenty of health, so every hit shows. */
    static <T extends LivingEntity> T spawn(QaContext q, EntityType<T> type, double x, double z) {
        T entity = spawnFresh(q, type, x, z);
        base(entity, entity.getAttribute(Attributes.ARMOR), 0.0);
        base(entity, entity.getAttribute(Attributes.MAX_HEALTH), HEALTH);
        entity.setHealth(HEALTH);
        return entity;
    }

    /** A still mob with its normal health and armor. */
    private static <T extends LivingEntity> T spawnFresh(QaContext q, EntityType<T> type, double x, double z) {
        //? if >=26.1 {
        T entity = type.create(q.level(), EntitySpawnReason.COMMAND);
        //?} else {
        /*T entity = type.create(q.level());
        *///?}
        QaContext.check(entity != null, "could not create " + type);
        entity.setPos(x, Y, z);
        entity.setOnGround(true);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
        }
        QaContext.check(q.level().addFreshEntity(entity), "could not add " + type);
        return entity;
    }

    private static void base(LivingEntity entity, AttributeInstance attribute, double value) {
        QaContext.check(attribute != null, entity + " lacks an attribute");
        attribute.setBaseValue(value);
    }

    static void discard(Entity... entities) {
        for (Entity entity : entities) {
            entity.discard();
        }
    }

    /** Gives a full charge and a ready stance, then runs the scenario on the server. */
    static void charged(QaContext q, QaContext.Action scenario) {
        q.ticks(CHARGE);
        q.server(() -> {
            ServerPlayer player = q.player();
            player.setYRot(0.0F);
            player.setXRot(0.0F);
            player.setSprinting(false);
            QaContext.check(player.getAttackStrengthScale(0.5F) > 0.99F, "the swing is not charged");
            QaContext.check(ScytheOfViturItem.isScythe(player.getMainHandItem()), "the player holds no scythe");
            QaContext.check(player.distanceToSqr(0.5, Y, 0.5) < 0.01, "the player moved to " + player.position());
            scenario.run();
        });
    }

    /**
     * Swings the scythe and lets the blade connect at once, all in the running server task. ScytheImpactTests checks
     * what may happen in between, and that the wait is really this long.
     */
    static void hit(QaContext q, Entity target) {
        q.player().attack(target);
        connect(q, ScytheCombat.IMPACT_TICKS);
        QaContext.check(((ScytheSwinger) q.player()).wildycraft$getSwing() == null, "the swing should be over");
    }

    /** Moves the player's swing on without the world. */
    static void connect(QaContext q, int ticks) {
        for (int i = 0; i < ticks; i++) {
            ScytheCombat.tick(q.player());
        }
    }

    static void lost(LivingEntity entity, double expected, String what) {
        QaContext.near(HEALTH - entity.getHealth(), expected, 0.01, what);
    }

    // ---- Scenarios ----

    /** Stats, tab, enchantments, no recipe. Leaves one in the hand. */
    private static void items(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.input.openInventory();
        List<String> combat = q.input.creativeTabItems("combat");
        QaContext.check(combat.contains(SCYTHE), "the Combat tab should list the scythe, got " + combat);
        q.input.closeScreen();
        q.gameMode(GameType.SURVIVAL);
        QaContext.check(!ScytheOfViturItem.isScythe(null) && !ScytheOfViturItem.isScythe(ItemStack.EMPTY)
                && !ScytheOfViturItem.isScythe(new ItemStack(Items.DIAMOND_SWORD)), "isScythe accepts something else");
        q.input.hold(SCYTHE);
        q.ticks(3);
        q.server(() -> {
            ItemStack stack = q.player().getMainHandItem();
            QaContext.check(ScytheOfViturItem.isScythe(stack), "the scythe is not a scythe");
            QaContext.near(q.player().getAttributeValue(Attributes.ATTACK_DAMAGE), 40.0, 0.001, "the scythe attack damage");
            QaContext.near(q.player().getAttributeValue(Attributes.ATTACK_SPEED), 0.5, 0.001, "the scythe attack speed");
            QaContext.check(PrayerCombat.isMeleeWeapon(q.player(), stack), "the scythe should be a melee weapon");
            QaContext.check(PrayerCombat.isMeleeWeaponHit(q.player(), q.level().damageSources().playerAttack(q.player())),
                    "the scythe hits should be melee weapon hits");
            //? if >=26.1 {
            List<String> tags = stack.tags().map(tag -> tag.location().toString()).toList();
            //?} else {
            /*List<String> tags = stack.getTags().map(tag -> tag.location().toString()).toList();
            *///?}
            //? if >=1.21 {
            QaContext.check(tags.containsAll(List.of("c:tools/melee_weapon", "c:tools")), "the scythe should be a tool, is in " + tags);
            //?} else {
            /*QaContext.check(tags.contains("forge:tools"), "the scythe should be a tool, is in " + tags);
            *///?}
            enchantments(q, stack);
            QaContext.check(q.level().getServer().getRecipeManager().byKey(PrayerTests.recipeKey("scythe_of_vitur")).isEmpty(),
                    "the scythe must not be craftable");
        });
    }

    /**
     * The enchanting table, a survival anvil and /enchant take every sword enchantment for the held scythe except
     * Sweeping Edge, which a real sword still takes. Call inside server(...).
     */
    private static void enchantments(QaContext q, ItemStack stack) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        //? if >=1.21 {
        for (var key : List.of(Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS,
                Enchantments.FIRE_ASPECT, Enchantments.KNOCKBACK, Enchantments.LOOTING, Enchantments.UNBREAKING,
                Enchantments.MENDING, Enchantments.VANISHING_CURSE, PrayerBonus.DEVOTION)) {
            enchantable(q, stack, PrayerItemTests.enchantment(q, key), true);
        }
        enchantable(q, stack, PrayerItemTests.enchantment(q, Enchantments.SWEEPING_EDGE), false);
        enchantable(q, sword, PrayerItemTests.enchantment(q, Enchantments.SWEEPING_EDGE), true);
        String sweeping = "minecraft:sweeping_edge";
        //?} else {
        /*for (var enchantment : List.of(Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS,
                Enchantments.FIRE_ASPECT, Enchantments.KNOCKBACK, Enchantments.MOB_LOOTING, Enchantments.UNBREAKING,
                Enchantments.MENDING, Enchantments.VANISHING_CURSE, PrayerBonus.DEVOTION.get())) {
            enchantable(q, stack, enchantment, true);
        }
        enchantable(q, stack, Enchantments.SWEEPING_EDGE, false);
        enchantable(q, sword, Enchantments.SWEEPING_EDGE, true);
        String sweeping = "minecraft:sweeping";
        *///?}
        boolean refused = false;
        try {
            q.cmd("enchant @s " + sweeping);
        } catch (QaContext.QaFailure expected) {
            refused = true;
        }
        QaContext.check(refused && !stack.isEnchanted(), "/enchant should refuse Sweeping Edge on " + stack);
        q.cmd("enchant @s minecraft:looting");
        QaContext.check(stack.isEnchanted(), "/enchant should put Looting on " + stack);
    }

    //? if >=1.21 {
    static void enchantable(QaContext q, ItemStack stack, Holder<Enchantment> enchantment, boolean wanted) {
        String name = enchantment.getRegisteredName();
        boolean offered = false;
        for (int cost = 1; cost <= 60; cost++) {
            offered |= !EnchantmentHelper.getAvailableEnchantmentResults(cost, stack, Stream.of(enchantment)).isEmpty();
        }
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(enchantment, 1);
    //?} else {
    /*static void enchantable(QaContext q, ItemStack stack, Enchantment enchantment, boolean wanted) {
        String name = enchantment.getDescriptionId();
        boolean offered = false;
        for (int cost = 1; cost <= 60; cost++) {
            offered |= EnchantmentHelper.getAvailableEnchantmentResults(cost, stack, true).stream()
                    .anyMatch(result -> result.enchantment == enchantment);
        }
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(enchantment, 1));
    *///?}
        AnvilMenu anvil = new AnvilMenu(0, q.player().getInventory());
        anvil.getSlot(0).set(stack.copy());
        anvil.getSlot(1).set(book);
        QaContext.equal(offered, wanted, "enchanting table offers " + name + " for " + stack);
        QaContext.equal(!anvil.getSlot(2).getItem().isEmpty(), wanted, "anvil puts " + name + " on " + stack);
    }

    /** One, two or three hits by size. */
    private static void singleTargets(QaContext q) {
        sized(q, EntityType.HUSK, 1, 40.0);
        sized(q, EntityType.SPIDER, 2, 60.0);
        sized(q, EntityType.IRON_GOLEM, 2, 60.0);
        sized(q, EntityType.RAVAGER, 3, 70.0);
        sized(q, EntityType.WARDEN, 3, 70.0);
        q.server(() -> {
            LivingEntity wither = spawn(q, EntityType.WITHER, 8.5, 8.5);
            LivingEntity enderman = spawn(q, EntityType.ENDERMAN, 8.5, 8.5);
            QaContext.equal(ScytheCombat.hitsForTarget(wither), 3, "hits on a Wither");
            QaContext.equal(ScytheCombat.hitsForTarget(enderman), 1, "hits on an Enderman");
            discard(wither, enderman);
        });
        q.note("husk 40, spider and golem 60, ravager and warden 70");
    }

    private static void sized(QaContext q, EntityType<? extends LivingEntity> type, int hits, double damage) {
        charged(q, () -> {
            LivingEntity target = spawn(q, type, 0.5, 2.5);
            QaContext.equal(ScytheCombat.hitsForTarget(target), hits, "hits on " + type);
            hit(q, target);
            lost(target, damage, "damage to " + type);
            discard(target);
        });
    }

    /** A full swing kills common small mobs outright, up to an Enderman's 40 health. */
    private static void oneShots(QaContext q) {
        for (EntityType<? extends LivingEntity> type : List.of(EntityType.ENDERMAN, EntityType.ZOMBIE)) {
            charged(q, () -> {
                LivingEntity target = spawnFresh(q, type, 0.5, 2.5);
                float health = target.getHealth();
                hit(q, target);
                QaContext.check(target.isDeadOrDying(), "a full swing should kill a fresh " + type + ", which has "
                        + target.getHealth() + " of " + health + " health left");
                discard(target);
            });
        }
        q.clearDrops();
        q.note("one swing kills a fresh Enderman and Zombie");
    }

    /** Hits the first target does not take go to its nearest neighbours in the arc, and to nothing else. */
    private static void cleaveTargets(QaContext q) {
        charged(q, () -> {
            LivingEntity first = spawn(q, EntityType.HUSK, 0.5, 2.5);
            LivingEntity near = spawn(q, EntityType.HUSK, 1.3, 2.5);
            LivingEntity next = spawn(q, EntityType.HUSK, -0.5, 2.5);
            // In the arc and in vanilla sweep range, but there are only three hits.
            LivingEntity fourth = spawn(q, EntityType.HUSK, -0.9, 2.5);
            hit(q, first);
            lost(first, 40.0, "first of four husks");
            lost(near, 20.0, "second of four husks");
            lost(next, 10.0, "third of four husks");
            lost(fourth, 0.0, "fourth husk, also by a vanilla sweep");
            discard(first, near, next, fourth);
        });
        charged(q, () -> {
            LivingEntity golem = spawn(q, EntityType.IRON_GOLEM, 0.5, 2.5);
            LivingEntity husk = spawn(q, EntityType.HUSK, 1.9, 2.5);
            hit(q, golem);
            lost(golem, 60.0, "golem next to a husk");
            lost(husk, 10.0, "husk next to a golem");
            discard(golem, husk);
        });
        charged(q, () -> {
            LivingEntity ravager = spawn(q, EntityType.RAVAGER, 0.5, 2.5);
            LivingEntity husk = spawn(q, EntityType.HUSK, 1.9, 2.5);
            hit(q, ravager);
            lost(ravager, 70.0, "ravager next to a husk");
            lost(husk, 0.0, "husk next to a ravager that took every hit");
            discard(ravager, husk);
        });
        charged(q, () -> {
            LivingEntity first = spawn(q, EntityType.HUSK, 0.5, 2.0);
            LivingEntity behind = spawn(q, EntityType.HUSK, 1.4, 0.2);
            LivingEntity aside = spawn(q, EntityType.HUSK, 2.5, 2.0);
            LivingEntity above = spawn(q, EntityType.HUSK, 0.5, 2.0);
            above.setPos(0.5, Y + 2.5, 2.0);
            LivingEntity stand = spawn(q, EntityType.ARMOR_STAND, 1.0, 2.0);
            TamableAnimal wolf = spawn(q, EntityType.WOLF, 0.0, 2.0);
            wolf.tame(q.player());
            float wolfHealth = wolf.getHealth();
            LivingEntity last = spawn(q, EntityType.HUSK, -0.9, 2.0);
            hit(q, first);
            lost(first, 40.0, "husk among bystanders");
            lost(behind, 0.0, "husk behind the player");
            lost(aside, 0.0, "husk beside the arc");
            lost(above, 0.0, "husk above the arc");
            QaContext.near(wolf.getHealth(), wolfHealth, 0.001, "the player's own wolf");
            // The nearer armor stand and wolf must not use up a hit either.
            lost(last, 20.0, "husk past the armor stand and the wolf");
            discard(first, behind, aside, above, stand, wolf, last);
        });
    }

    /** An uncharged swing is one weak vanilla hit; an airborne crit carries over to every hit. */
    private static void weakAndCrit(QaContext q) {
        charged(q, () -> {
            LivingEntity ravager = spawn(q, EntityType.RAVAGER, 0.5, 2.5);
            q.player().resetAttackStrengthTicker();
            hit(q, ravager);
            float dealt = HEALTH - ravager.getHealth();
            QaContext.check(dealt > 7.9F && dealt < 8.2F, "a weak swing should deal about 8, dealt " + dealt);
            LivingEntity first = spawn(q, EntityType.HUSK, 0.5, 2.5);
            LivingEntity second = spawn(q, EntityType.HUSK, 1.3, 2.5);
            q.player().resetAttackStrengthTicker();
            hit(q, first);
            lost(second, 0.0, "neighbour of a weak swing");
            discard(ravager, first, second);
        });
        charged(q, () -> {
            LivingEntity ravager = spawn(q, EntityType.RAVAGER, 0.5, 2.5);
            q.player().setOnGround(false);
            q.player().fallDistance = 1;
            hit(q, ravager);
            q.player().fallDistance = 0;
            q.player().setOnGround(true);
            lost(ravager, 105.0, "ravager hit by an airborne crit");
            discard(ravager);
        });
    }

    /** A first hit that vanilla refuses gives no extra hits, for mobs and for dragon parts. */
    private static void deniedHits(QaContext q) {
        charged(q, () -> {
            LivingEntity golem = spawn(q, EntityType.IRON_GOLEM, 0.5, 2.5);
            LivingEntity husk = spawn(q, EntityType.HUSK, 1.9, 2.5);
            ServerCompat.hurt(golem, q.level(), q.level().damageSources().generic(), 50.0F);
            hit(q, golem);
            lost(golem, 50.0, "golem that was still invulnerable");
            lost(husk, 0.0, "neighbour of an invulnerable golem");
            discard(golem, husk);
        });
        charged(q, () -> {
            LivingEntity golem = spawn(q, EntityType.IRON_GOLEM, 0.5, 2.5);
            LivingEntity husk = spawn(q, EntityType.HUSK, 1.9, 2.5);
            golem.setInvulnerable(true);
            hit(q, golem);
            lost(golem, 0.0, "invulnerable golem");
            lost(husk, 0.0, "neighbour of a golem that cannot be hurt");
            discard(golem, husk);
        });
    }

    /** A shield that stops the first hit stops the swing. */
    private static void blocked(QaContext q) {
        LivingEntity[] husks = q.server(() -> {
            LivingEntity blocker = spawn(q, EntityType.HUSK, 0.5, 2.5);
            blocker.setYRot(180.0F);
            blocker.setYHeadRot(180.0F);
            blocker.setYBodyRot(180.0F);
            blocker.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            blocker.startUsingItem(InteractionHand.OFF_HAND);
            return new LivingEntity[] {blocker, spawn(q, EntityType.HUSK, 1.5, 2.5)};
        });
        charged(q, () -> {
            QaContext.check(husks[0].isBlocking(), "the husk should be blocking");
            hit(q, husks[0]);
            lost(husks[0], 0.0, "husk behind a shield");
            lost(husks[1], 0.0, "neighbour of a husk behind a shield");
        });
        q.ticks(4);
        drops(q, husks[0], 0);
        drops(q, husks[1], 0);
        q.server(() -> discard(husks));
    }

    private static void drops(QaContext q, Entity target, int count) {
        int id = target.getId();
        QaContext.equal(q.client(() -> ScytheDrops.INSTANCE.countFor(id)), count, "blood drops on " + id);
    }

    /** Read the actual client receiver, including lethal damage, a cleave and a weak replacement. */
    private static void hitIndicators(QaContext q) {
        LivingEntity[] mobs = q.server(() -> new LivingEntity[] {
                spawn(q, EntityType.IRON_GOLEM, .5, 2.5), spawn(q, EntityType.HUSK, 1.9, 2.5)});
        charged(q, () -> {
            mobs[1].setHealth(5);
            hit(q, mobs[0]);
            QaContext.check(mobs[1].isDeadOrDying(), "cleave kills the husk");
        });
        q.ticks(4);
        drops(q, mobs[0], 2);
        drops(q, mobs[1], 1);
        q.server(() -> {
            mobs[0].invulnerableTime = 0;
            hit(q, mobs[0]);
        });
        q.ticks(4);
        drops(q, mobs[0], 1);
        q.ticks(21);
        drops(q, mobs[0], 0);
        drops(q, mobs[1], 0);
        q.server(() -> discard(mobs));
        q.clearDrops();
        killedDrops(q, 20.0F, 1);
        killedDrops(q, 50.0F, 2);
        LivingEntity resistant = q.server(() -> spawn(q, EntityType.RAVAGER, .5, 3.0));
        q.cmd("effect give @e[type=minecraft:ravager,distance=..5] minecraft:resistance 10 4 true");
        charged(q, () -> {
            hit(q, resistant);
            lost(resistant, 0, "fully resisted damage");
        });
        q.ticks(4);
        drops(q, resistant, 0);
        q.server(() -> discard(resistant));
    }

    /** A large target that dies early shows only the hits it took. */
    private static void killedDrops(QaContext q, float health, int hits) {
        LivingEntity ravager = q.server(() -> spawn(q, EntityType.RAVAGER, .5, 3.0));
        charged(q, () -> {
            ravager.setHealth(health);
            hit(q, ravager);
            QaContext.check(ravager.isDeadOrDying(), "a ravager with " + health + " health should die");
        });
        q.ticks(4);
        drops(q, ravager, hits);
        q.server(() -> discard(ravager));
        q.clearDrops();
    }

    /**
     * With a scythe in the main hand the off-hand item stays in its slot but does nothing, and it works again with
     * another weapon.
     */
    static void scytheTwoHanded(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        Difficulty original = q.server(() -> q.level().getDifficulty());
        difficulty(q, Difficulty.NORMAL);
        String scythe = SCYTHE;
        try {
            offHandShield(q, scythe);
            q.server(() -> offHandShown(q));
            offHandClicks(q, scythe);
            offHandTotem(q, scythe);
            offHandDevotion(q, scythe);
            q.server(() -> offHandFood(q));
            q.server(() -> offHandThorns(q));
        } finally {
            q.cmd("item replace entity @s weapon.offhand with minecraft:air");
            q.setblock(0, QaSuite.FLOOR + 1, 2, "air");
            q.server(() -> {
                q.player().setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                q.player().removeAllEffects();
                q.player().setHealth(q.player().getMaxHealth());
            });
            q.discardMobs();
            difficulty(q, original);
        }
        q.note("off hand disabled while wielding");
    }

    static void offHand(QaContext q, String item) {
        q.cmd("item replace entity @s weapon.offhand with " + item);
        String id = QaContext.itemId(item);
        q.waitClient("client to have " + item + " in the off hand", 40,
                () -> QaContext.id(q.mc.player.getOffhandItem()).equals(id));
    }

    /** Switching with the use key held lowers a raised shield on both sides, and it stays down until switching back. */
    private static void offHandShield(QaContext q, String scythe) {
        InputConstants.Key use = q.mc.options.keyUse.getDefaultKey();
        q.input.hold("minecraft:iron_sword");
        offHand(q, "minecraft:shield");
        q.client(() -> KeyMapping.set(use, true));
        try {
            q.waitServer("the shield to block next to a sword", 40, () -> q.player().isBlocking());
            q.server(() -> {
                ItemStack sword = q.player().getMainHandItem();
                q.player().setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(EquipmentContent.SCYTHE_OF_VITUR.get()));
                QaContext.check(!q.player().isBlocking(), "a scythe should stop a raised shield at once");
                q.player().setItemSlot(EquipmentSlot.MAINHAND, sword);
            });
            q.input.hold(scythe);
            q.waitClient("the client to lower the shield", 5, () -> !q.mc.player.isUsingItem());
            for (int i = 0; i < 10; i++) {
                q.ticks(1);
                QaContext.check(!q.client(() -> q.mc.player.isUsingItem()), "the client raised the shield next to a scythe");
                QaContext.check(!q.server(() -> q.player().isUsingItem()), "the server raised the shield next to a scythe");
            }
            q.input.hold("minecraft:iron_sword");
            q.waitServer("the shield to block again", 40, () -> q.player().isBlocking());
        } finally {
            q.client(() -> KeyMapping.set(use, false));
        }
        q.input.settle();
    }

    /**
     * Using an off-hand item that a scythe was hiding makes the server compare the equipment at once, so that others see
     * the item before its use. Any other use leaves that to the next tick, as vanilla does. A helmet shows which it was.
     */
    private static void offHandShown(QaContext q) throws ReflectiveOperationException {
        ServerPlayer player = q.player();
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        for (boolean hidden : new boolean[] {true, false, true}) {
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(hidden ? EquipmentContent.SCYTHE_OF_VITUR.get() : Items.IRON_SWORD));
            QaReflect.call(player, "detectEquipmentUpdates");
            double bare = player.getAttributeValue(Attributes.ARMOR);
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            player.startUsingItem(InteractionHand.OFF_HAND);
            QaContext.check(player.isUsingItem(), "the shield should be in use");
            QaContext.equal(player.getAttributeValue(Attributes.ARMOR) > bare, hidden, "equipment compared at once, item hidden before: " + hidden);
            player.stopUsingItem();
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            QaReflect.call(player, "detectEquipmentUpdates");
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, main);
        player.setItemSlot(EquipmentSlot.OFFHAND, off);
    }

    /** Neither placing a block nor using an item nor dressing an armor stand works from the off hand. */
    private static void offHandClicks(QaContext q, String scythe) {
        int floor = QaSuite.FLOOR;
        q.setblock(0, floor + 1, 2, "air");
        q.input.hold(scythe);
        offHand(q, "minecraft:cobblestone 5");
        q.input.aim(0, floor, 2, Direction.UP);
        q.input.use();
        QaContext.equal(q.block(0, floor + 1, 2), "minecraft:air", "block placed from the off hand next to a scythe");
        QaContext.equal(q.offhand().getCount(), 5, "cobblestone left next to a scythe");
        QaContext.equal(q.client(() -> q.mc.player.getOffhandItem().getCount()), 5, "cobblestone left on the client");
        q.input.hold("minecraft:iron_sword");
        q.input.use();
        QaContext.equal(q.block(0, floor + 1, 2), "minecraft:cobblestone", "block placed from the off hand next to a sword");
        q.setblock(0, floor + 1, 2, "air");
        q.input.hold(scythe);
        offHand(q, "minecraft:snowball 5");
        // At the sky, so the click reaches the item and not a block.
        q.client(() -> q.mc.player.setXRot(-80.0F));
        q.ticks(2);
        q.input.use();
        QaContext.equal(q.offhand().getCount(), 5, "snowballs left next to a scythe");
        q.server(() -> {
            ArmorStand stand = spawnFresh(q, EntityType.ARMOR_STAND, 0.5, 2.5);
            q.player().setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.DIAMOND_HELMET));
            //? if >=26.1 {
            q.player().interactOn(stand, InteractionHand.OFF_HAND, new Vec3(0.0, 1.7, 0.0));
            //?} else {
            /*stand.interactAt(q.player(), new Vec3(0.0, 1.7, 0.0), InteractionHand.OFF_HAND);
            *///?}
            QaContext.check(stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                    && q.player().getOffhandItem().is(Items.DIAMOND_HELMET), "the off hand dressed an armor stand");
            discard(stand);
        });
    }

    /** An off-hand totem saves a sword wielder but not a scythe wielder, who keeps it. */
    private static void offHandTotem(QaContext q, String scythe) {
        q.input.hold("minecraft:iron_sword");
        offHand(q, "minecraft:totem_of_undying");
        q.server(() -> {
            QaContext.check(!killed(q), "an off-hand totem should save a sword wielder");
            QaContext.check(q.player().getOffhandItem().isEmpty(), "the totem should be used up");
        });
        q.input.hold(scythe);
        offHand(q, "minecraft:totem_of_undying");
        q.server(() -> {
            QaContext.check(killed(q), "an off-hand totem must not save a scythe wielder");
            QaContext.check(q.player().getOffhandItem().is(Items.TOTEM_OF_UNDYING), "the unused totem should stay");
        });
    }

    /** Deals fatal damage and says whether the player would have died; the death itself is called off. */
    private static boolean killed(QaContext q) {
        ServerPlayer player = q.player();
        boolean[] died = {false};
        EntityEvent.LivingDeath callOff = (entity, source) -> {
            if (entity != player) {
                return EventResult.pass();
            }
            died[0] = true;
            return EventResult.interruptFalse();
        };
        EntityEvent.LIVING_DEATH.register(callOff);
        try {
            player.invulnerableTime = 0;
            ServerCompat.hurt(player, q.level(), q.level().damageSources().generic(), 1000.0F);
        } finally {
            EntityEvent.LIVING_DEATH.unregister(callOff);
            player.setHealth(player.getMaxHealth());
        }
        return died[0];
    }

    /** Devotion on an off-hand sword stops next to a scythe and comes back; on an off-hand scythe it never counts. */
    private static void offHandDevotion(QaContext q, String scythe) {
        q.input.hold("minecraft:iron_sword");
        double base = q.server(() -> {
            q.player().setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            return PrayerBonus.value(q.player());
        });
        q.server(() -> q.player().setItemSlot(EquipmentSlot.OFFHAND, devoted(q, new ItemStack(Items.DIAMOND_SWORD))));
        q.waitServer("Devotion II in the off hand", 20, () -> PrayerBonus.value(q.player()) == base + 2.0);
        q.input.hold(scythe);
        q.waitServer("a scythe to turn off-hand Devotion off", 20, () -> PrayerBonus.value(q.player()) == base);
        QaContext.check(q.offhand().is(Items.DIAMOND_SWORD) && q.offhand().isEnchanted(), "the off-hand sword should stay");
        q.input.hold("minecraft:iron_sword");
        q.waitServer("off-hand Devotion to come back", 20, () -> PrayerBonus.value(q.player()) == base + 2.0);
        q.server(() -> q.player().setItemSlot(EquipmentSlot.OFFHAND,
                devoted(q, new ItemStack(EquipmentContent.SCYTHE_OF_VITUR.get()))));
        q.waitServer("the off-hand sword's Devotion to go", 20, () -> PrayerBonus.value(q.player()) == base);
        q.ticks(3);
        q.server(() -> QaContext.near(PrayerBonus.value(q.player()), base, 0.001, "Prayer bonus with a scythe in the off hand"));
    }

    /** Off-hand food tempts next to a sword but not next to a scythe; main-hand food always does. */
    private static void offHandFood(QaContext q) {
        ItemStack scythe = new ItemStack(EquipmentContent.SCYTHE_OF_VITUR.get());
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemStack carrot = new ItemStack(Items.CARROT);
        tempts(q, sword, carrot, true);
        tempts(q, scythe, carrot, false);
        tempts(q, carrot, scythe, true);
        tempts(q, scythe, ItemStack.EMPTY, false);
    }

    /** Asks both of vanilla's ways to be tempted: the goal most animals use, and the sensor of those with a brain. */
    private static void tempts(QaContext q, ItemStack main, ItemStack off, boolean wanted) {
        q.player().setItemSlot(EquipmentSlot.MAINHAND, main.copy());
        q.player().setItemSlot(EquipmentSlot.OFFHAND, off.copy());
        Pig pig = spawnFresh(q, EntityType.PIG, 0.5, 4.5);
        Goat goat = spawnFresh(q, EntityType.GOAT, 2.5, 4.5);
        String hands = " with " + main + " and " + off;
        QaContext.equal(new TemptGoal(pig, 1.0, Ingredient.of(Items.CARROT), false).canUse(), wanted, "pig tempted" + hands);
        TemptingSensor sensor = new TemptingSensor(Ingredient.of(Items.CARROT));
        // The first scan comes after a random delay of up to 20 ticks.
        for (int i = 0; i < 21; i++) {
            sensor.tick(q.level(), goat);
        }
        QaContext.equal(goat.getBrain().hasMemoryValue(MemoryModuleType.TEMPTING_PLAYER), wanted, "goat tempted" + hands);
        discard(pig, goat);
    }

    /** Off-hand Thorns hurts an attacker next to a sword but not next to a scythe; worn and main-hand Thorns still does. */
    private static void offHandThorns(QaContext q) {
        ItemStack scythe = new ItemStack(EquipmentContent.SCYTHE_OF_VITUR.get());
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemStack plate = thorny(q, new ItemStack(Items.DIAMOND_CHESTPLATE));
        QaContext.check(thornsHit(q, sword, plate, ItemStack.EMPTY), "off-hand Thorns should work next to a sword");
        QaContext.check(!thornsHit(q, scythe, plate, ItemStack.EMPTY), "off-hand Thorns must not work next to a scythe");
        QaContext.check(thornsHit(q, scythe, ItemStack.EMPTY, plate), "worn Thorns should work with a scythe");
        QaContext.check(thornsHit(q, thorny(q, scythe.copy()), ItemStack.EMPTY, ItemStack.EMPTY),
                "Thorns on the main-hand scythe should work");
        QaContext.check(!thornsHit(q, sword, thorny(q, scythe.copy()), ItemStack.EMPTY),
                "Thorns on an off-hand scythe must not work");
    }

    /** Thorns VII always triggers, at 15% a level. */
    private static ItemStack thorny(QaContext q, ItemStack stack) {
        //? if >=1.21 {
        stack.enchant(PrayerItemTests.enchantment(q, Enchantments.THORNS), 7);
        //?} else {
        /*stack.enchant(Enchantments.THORNS, 7);
        *///?}
        return stack;
    }

    /** Whether a husk is hurt by hitting the player, who has these items. */
    private static boolean thornsHit(QaContext q, ItemStack main, ItemStack off, ItemStack chest) {
        ServerPlayer player = q.player();
        player.setItemSlot(EquipmentSlot.MAINHAND, main.copy());
        player.setItemSlot(EquipmentSlot.OFFHAND, off.copy());
        player.setItemSlot(EquipmentSlot.CHEST, chest.copy());
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        LivingEntity husk = spawn(q, EntityType.HUSK, 0.5, 2.5);
        //? if >=26.1 {
        boolean landed = husk.doHurtTarget(q.level(), player);
        //?} else {
        /*boolean landed = husk.doHurtTarget(player);
        *///?}
        QaContext.check(landed, "the husk's hit should land");
        boolean hurt = husk.getHealth() < HEALTH;
        discard(husk);
        return hurt;
    }

    private static ItemStack devoted(QaContext q, ItemStack stack) {
        //? if >=1.21 {
        stack.enchant(PrayerItemTests.enchantment(q, PrayerBonus.DEVOTION), 2);
        //?} else {
        /*stack.enchant(PrayerBonus.DEVOTION.get(), 2);
        *///?}
        return stack;
    }

    /** The extra hits add damage only: one hit's knockback, and the first hit's protection from other damage. */
    private static void knockbackAndInvulnerability(QaContext q) {
        for (EntityType<? extends LivingEntity> type : List.of(EntityType.SPIDER, EntityType.RAVAGER)) {
            charged(q, () -> {
                LivingEntity once = spawn(q, type, 0.5, 2.5);
                ServerCompat.hurt(once, q.level(), q.level().damageSources().playerAttack(q.player()), 40.0F);
                Vec3 expected = once.getDeltaMovement();
                discard(once);
                QaContext.check(expected.length() > 0.05, "a single hit should knock " + type + " back");
                LivingEntity target = spawn(q, type, 0.5, 2.5);
                hit(q, target);
                QaContext.near(target.getDeltaMovement().distanceTo(expected), 0.0, 0.001, "knockback of " + type
                        + " against one hit's " + expected);
                float health = target.getHealth();
                ServerCompat.hurt(target, q.level(), q.level().damageSources().generic(), 39.0F);
                QaContext.near(target.getHealth(), health, 0.001, type + " should still be protected by the first hit");
                discard(target);
            });
        }
    }

    /** A target that dies early takes its unused hits with it; the rest of the swing goes on. */
    private static void deadTargets(QaContext q) {
        for (float health : new float[] {20.0F, 50.0F}) {
            charged(q, () -> {
                LivingEntity golem = spawn(q, EntityType.IRON_GOLEM, 0.5, 2.5);
                LivingEntity husk = spawn(q, EntityType.HUSK, 1.9, 2.5);
                golem.setHealth(health);
                hit(q, golem);
                QaContext.check(golem.isDeadOrDying(), "a golem with " + health + " health should die");
                lost(husk, 10.0, "neighbour of a golem killed at " + health + " health");
                discard(golem, husk);
            });
        }
        q.clearDrops();
    }

    /** Dragon parts count as the dragon; they claim every hit landed, so a refused one must be noticed. */
    private static void dragon(QaContext q) {
        EnderDragon victim = q.server(() -> createDragon(q));
        charged(q, () -> {
            hit(q, victim.head);
            QaContext.near(200.0F - victim.getHealth(), 70.0, 0.01, "damage to a dragon's head");
        });
        q.ticks(4);
        drops(q, victim, 3);
        drops(q, victim.head, 0);
        EnderDragon immune = q.server(() -> createDragon(q));
        charged(q, () -> {
            ServerCompat.hurt(immune.head, q.level(), q.level().damageSources().playerAttack(q.player()), 50.0F);
            hit(q, immune.head);
            QaContext.near(200.0F - immune.getHealth(), 50.0, 0.01, "damage to a dragon that was still invulnerable");
        });
        q.ticks(4);
        drops(q, immune, 0);
        EnderDragon absorbing = q.server(() -> createDragon(q));
        charged(q, () -> {
            //? if >=1.21 {
            base(absorbing, absorbing.getAttribute(Attributes.MAX_ABSORPTION), 60.0);
            //?}
            absorbing.setAbsorptionAmount(60.0F);
            hit(q, absorbing.head);
            QaContext.near(absorbing.getAbsorptionAmount(), 0.0, 0.01, "absorption left on a dragon");
            QaContext.near(200.0F - absorbing.getHealth(), 10.0, 0.01, "damage to a dragon after its absorption");
        });
        q.ticks(4);
        drops(q, absorbing, 3);
    }

    /** A dragon that is not in the world, so it cannot fly off or break the arena. */
    static EnderDragon createDragon(QaContext q) {
        //? if >=26.1 {
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(q.level(), EntitySpawnReason.COMMAND);
        //?} else {
        /*EnderDragon dragon = EntityType.ENDER_DRAGON.create(q.level());
        *///?}
        QaContext.check(dragon != null, "could not create a dragon");
        base(dragon, dragon.getAttribute(Attributes.ARMOR), 0.0);
        dragon.setHealth(200.0F);
        dragon.setPos(0.5, Y, 4.5);
        QaContext.equal(ScytheCombat.hitsForTarget(dragon), 3, "hits on an Ender Dragon");
        return dragon;
    }

    /** Sharpness V adds 3 to the full hit and scales with the others. Fire Aspect reaches cleaved targets. */
    private static void enchanted(QaContext q) {
        q.server(() -> {
            ItemStack scythe = q.player().getMainHandItem();
            //? if >=1.21 {
            scythe.enchant(PrayerItemTests.enchantment(q, Enchantments.SHARPNESS), 5);
            scythe.enchant(PrayerItemTests.enchantment(q, Enchantments.FIRE_ASPECT), 1);
            //?} else {
            /*scythe.enchant(Enchantments.SHARPNESS, 5);
            scythe.enchant(Enchantments.FIRE_ASPECT, 1);
            *///?}
        });
        charged(q, () -> {
            LivingEntity golem = spawn(q, EntityType.IRON_GOLEM, 0.5, 2.5);
            LivingEntity husk = spawn(q, EntityType.HUSK, 1.9, 2.5);
            hit(q, golem);
            lost(golem, 43.0 * 1.5, "golem hit with Sharpness V");
            lost(husk, 43.0 * 0.25, "husk cleaved with Sharpness V");
            QaContext.check(husk.getRemainingFireTicks() > 20, "Fire Aspect should burn a cleaved husk");
            discard(golem, husk);
        });
        q.input.hold(SCYTHE);
    }

    /** Attack raises all three hits; Piety also crits, separately for each hit, and leaves Apothic's attribute alone. */
    private static void prayers(QaContext q) {
        PrayerTests.equipBook(q);
        PrayerTests.setPreset(q, 0, PrayerSlot.ATTACK.bit());
        PrayerTests.toggle(q, true);
        charged(q, () -> {
            double base = q.player().getAttributeValue(Attributes.ATTACK_DAMAGE);
            QaContext.check(base > 40.0, "Attack should raise the scythe's damage, got " + base);
            LivingEntity ravager = spawn(q, EntityType.RAVAGER, 0.5, 2.5);
            hit(q, ravager);
            lost(ravager, base * 1.75, "ravager hit with Attack on");
            discard(ravager);
        });
        PrayerTests.setPreset(q, 0, PrayerSlot.PIETY.bit());
        for (int i = 0; i < 4; i++) {
            charged(q, () -> pietySwing(q));
        }
        // Piety's 25% makes these certain, so any hit that Apothic does not roll with it shows.
        double originalCrit = apothicCritBase(q, 0.75);
        try {
            for (int i = 0; i < 4; i++) {
                charged(q, () -> certainCrits(q));
            }
        } finally {
            apothicCritBase(q, originalCrit);
        }
        PrayerTests.toggle(q, false);
    }

    private static void pietySwing(QaContext q) {
        double chance = PrayerTests.apothicCritInstance(q).getValue();
        double base = q.player().getAttributeValue(Attributes.ATTACK_DAMAGE);
        LivingEntity ravager = spawn(q, EntityType.RAVAGER, 0.5, 2.5);
        hit(q, ravager);
        double dealt = (HEALTH - ravager.getHealth()) / base;
        boolean valid = false;
        for (int crits = 0; crits < 8; crits++) {
            double sum = ((crits & 1) != 0 ? 1.5 : 1.0) + ((crits & 2) != 0 ? 0.75 : 0.5) + ((crits & 4) != 0 ? 0.375 : 0.25);
            valid |= Math.abs(sum - dealt) < 0.002;
        }
        QaContext.check(valid, "each Piety hit should be normal or a 1.5x crit, dealt " + dealt + " times " + base);
        QaContext.near(PrayerTests.apothicCritInstance(q).getValue(), chance, 0.001, "Apothic crit chance after a swing");
        q.note("Piety x" + String.format(java.util.Locale.ROOT, "%.3f", dealt));
        discard(ravager);
    }

    /** All three hits of the swing take the prayer's crit chance. */
    private static void certainCrits(QaContext q) {
        QaContext.near(PrayerTests.apothicCritInstance(q).getValue(), 1.0, 0.001, "crit chance of 75% and Piety");
        double base = q.player().getAttributeValue(Attributes.ATTACK_DAMAGE);
        LivingEntity ravager = spawn(q, EntityType.RAVAGER, 0.5, 2.5);
        hit(q, ravager);
        lost(ravager, base * 1.75 * 1.5, "ravager hit with a certain crit");
        discard(ravager);
    }

    /** A real left click, through the client's attack packet. */
    private static void realClick(QaContext q) {
        LivingEntity ravager = q.server(() -> spawn(q, EntityType.RAVAGER, 0.5, 3.0));
        q.input.aim(ravager);
        q.ticks(CHARGE);
        q.input.attack();
        q.waitServer("a clicked swing to land", 20, () -> ravager.getHealth() < HEALTH);
        q.server(() -> lost(ravager, 70.0, "ravager hit by a real click"));
    }

    /** The 3D pack is only drawn here with all pictures. That it loads and turns off again is checked with the other weapons. */
    static void scytheVisuals(QaContext q) {
        boolean all = q.spec.pictures();
        //? if >=1.21 {
        q.note("Arm model " + q.client(() -> q.mc.player.getSkin().model()));
        //?} else {
        /*q.note("Arm model " + q.client(() -> q.mc.player.getModelName()));
        *///?}
        q.gameMode(GameType.SURVIVAL);
        Difficulty original = q.server(() -> q.level().getDifficulty());
        difficulty(q, Difficulty.NORMAL);
        try {
            q.input.hold(SCYTHE);
            q.ticks(44);
            WeaponModelPackTests.offByDefault(q);
            look(q, "2d");
            if (all) {
                walking(q, "2d-");
            }
            captureCleave(q, "2d-first");
            captureDrops(q, false);
            q.resetView();
            if (all) {
                WeaponModelPackTests.toggle(q, true);
                look(q, "3d");
            }
            leftHanded(q);
            if (all) {
                walking(q, "");
                switchingAway(q);
                captureCleave(q, "first");
            }
            captureFastCleave(q);
            captureDrops(q, true);
            captureDragonDrops(q);
            if (all) {
                q.cmd("item replace entity @s armor.chest with minecraft:diamond_chestplate");
                captureCleave(q, "third");
                q.resetView();
                WeaponModelPackTests.toggle(q, false);
                q.screenshot("scythe-pack-off-again.png");
            }
        } finally {
            WeaponModelPackTests.toggle(q, false);
            q.resetView();
            q.discardMobs();
            difficulty(q, original);
        }
    }

    /** The icon and the held item, in first and third person. */
    private static void look(QaContext q, String model) {
        q.input.openInventory();
        q.screenshot("scythe-" + model + "-inventory.png");
        q.input.closeScreen();
        q.screenshot("scythe-" + model + "-first.png");
        frontView(q, model);
    }

    private static void frontView(QaContext q, String model) {
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        q.client(() -> {
            q.mc.player.setXRot(4);
            q.mc.player.setYRot(-55);
        });
        q.ticks(5);
        q.screenshot("scythe-" + model + "-third.png");
    }

    private static void leftHanded(QaContext q) {
        HumanoidArm original = q.client(() -> q.mc.player.getMainArm());
        try {
            q.client(() -> {
                q.mc.player.setMainArm(HumanoidArm.LEFT);
                q.mc.player.setXRot(0);
                q.mc.player.setYRot(0);
            });
            q.resetView();
            q.ticks(8);
            q.screenshot("scythe-left-first.png");
            q.view(CameraType.THIRD_PERSON_FRONT, true);
            q.cmd("item replace entity @s weapon.offhand with minecraft:shield");
            q.waitClient("shield equipped but hidden", 40, () -> q.mc.player.getOffhandItem().is(Items.SHIELD));
            q.ticks(8);
            q.screenshot("scythe-left-third.png");
            offHand(q, CROSSBOW);
            q.ticks(8);
            q.screenshot("scythe-crossbow-third.png");
        } finally {
            q.client(() -> q.mc.player.setMainArm(original));
            q.cmd("item replace entity @s weapon.offhand with minecraft:air");
        }
    }

    private static void walking(QaContext q, String prefix) {
        q.resetView();
        q.client(() -> q.mc.options.keyRight.setDown(true));
        try {
            q.ticks(9);
            q.screenshot("scythe-" + prefix + "walk-first.png");
            q.view(CameraType.THIRD_PERSON_BACK, true);
            q.client(() -> q.mc.player.setXRot(21));
            q.screenshot("scythe-" + prefix + "walk-third.png");
        } finally {
            q.client(() -> q.mc.options.keyRight.setDown(false));
            q.ticks(10);
            q.input.moveTo(0.5, Y, 0.5);
        }
    }

    /** Vanilla shows the old item for a few ticks after a hotbar change; the scythe should sink from where it was. */
    private static void switchingAway(QaContext q) {
        q.resetView();
        q.cmd("item replace entity @s hotbar.1 with minecraft:iron_sword");
        q.ticks(CHARGE);
        q.client(() -> ScytheRuleTests.select(q.mc.player, 1));
        q.ticks(1);
        q.captureFrame("scythe-switch-first.png", 1);
        q.ticks(8);
        q.client(() -> ScytheRuleTests.select(q.mc.player, 0));
        q.ticks(3);
    }

    private static void captureDrops(QaContext q, boolean large) {
        q.resetView();
        LivingEntity target = q.server(() -> {
            if (large) {
                return spawn(q, EntityType.RAVAGER, .5, 3.5);
            }
            LivingEntity husk = spawn(q, EntityType.HUSK, 1.85, 3.2);
            husk.setCustomName(net.minecraft.network.chat.Component.literal("Husk"));
            husk.setCustomNameVisible(true);
            return spawn(q, EntityType.IRON_GOLEM, -.35, 3.2);
        });
        q.client(() -> {
            q.mc.player.setYRot(0);
            q.mc.player.setXRot(large ? 3 : 2);
            QaCompat.clearToasts(q.mc);
        });
        charged(q, () -> q.player().attack(target));
        q.waitServer("the blade to connect", 20, () -> target.getHealth() < HEALTH);
        long start = q.runtime.ticks();
        for (int tick : new int[]{2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22}) {
            int delay = (int) (start + tick - q.runtime.ticks());
            if (delay > 0) {
                q.ticks(delay);
            }
            if (!large && tick == 8) {
                q.view(CameraType.THIRD_PERSON_BACK, false);
                q.captureFrame("scythe-drops-distance.png", 1);
                q.resetView();
            }
            if (large && tick == 12) {
                q.view(CameraType.FIRST_PERSON, true);
                q.captureFrame("scythe-drops-hidden.png", 1);
                q.resetView();
            }
            q.captureFrame("scythe-drops-" + (large ? "three-" : "mixed-") + tick + ".png", 1);
        }
        q.discardMobs();
    }

    /** The drops on the largest mob there is stay on screen and in front of it. */
    private static void captureDragonDrops(QaContext q) {
        q.resetView();
        EnderDragon dragon = q.server(() -> spawn(q, EntityType.ENDER_DRAGON, 0.5, 9.5));
        q.client(() -> {
            q.mc.player.setYRot(0);
            q.mc.player.setXRot(-10);
        });
        charged(q, () -> q.player().attack(dragon.head));
        q.waitServer("the blade to connect", 20, () -> dragon.getHealth() < HEALTH);
        q.client(() -> q.mc.player.setXRot(-10));
        q.ticks(4);
        drops(q, dragon, 3);
        q.captureFrame("scythe-drops-dragon.png", 1);
        q.discardMobs();
    }

    private static void captureCleave(QaContext q, String view) {
        captureCleave(q, view, 1, 3, 5, 7, 8, 10, 12, 15, 18, 20, 23, 25, 28);
    }

    /** At 2.5 times the normal attack speed the blade connects after 3 ticks. */
    private static void captureFastCleave(QaContext q) {
        ScytheImpactTests.attackSpeed(q, 1.25);
        try {
            captureCleave(q, "fast", 1, 2, 3, 4, 5, 6, 8);
        } finally {
            ScytheImpactTests.attackSpeed(q, 0.5);
        }
    }

    private static void captureCleave(QaContext q, String view, int... ticks) {
        q.resetView();
        LivingEntity target = q.server(() -> {
            LivingEntity ravager = spawn(q, EntityType.RAVAGER, 0.5, 3.9);
            ravager.setYRot(180);
            ravager.setYHeadRot(180);
            ravager.setYBodyRot(180);
            return ravager;
        });
        q.input.aim(target);
        q.ticks(CHARGE);
        if ("third".equals(view)) {
            q.view(CameraType.THIRD_PERSON_BACK, true);
            q.client(() -> {
                q.mc.player.setXRot(24);
                q.mc.player.setYRot(23);
            });
        }
        q.client(() -> QaCompat.clearToasts(q.mc));
        q.server(() -> {
            q.player().setYRot(0);
            q.player().attack(target);
        });
        long start = q.runtime.ticks();
        for (int tick : ticks) {
            int delay = (int) (start + tick - q.runtime.ticks());
            if (delay > 0) {
                q.ticks(delay);
            }
            String suffix = tick == 10 ? "" : "-" + tick;
            q.captureFrame("scythe-swing-" + view + suffix + ".png", 1);
        }
        q.server(() -> QaContext.check(target.getHealth() < HEALTH, "charged cleave"));
        q.discardMobs();
    }
}
