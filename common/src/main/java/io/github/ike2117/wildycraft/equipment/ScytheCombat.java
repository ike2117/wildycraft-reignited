package io.github.ike2117.wildycraft.equipment;

import dev.architectury.event.events.common.TickEvent;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.net.ScytheNetwork;
import io.github.ike2117.wildycraft.equipment.platform.EquipmentPlatform;
import io.github.ike2117.wildycraft.mixin.LivingEntityAccessor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
//? if >=26.1 {
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
//?} else {
/*import net.minecraft.world.entity.boss.EnderDragonPart;
*///?}
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Scythe of Vitur's multi-hit, all on the server. A charged swing has three hits, worth 100%, 50% and 25%. Vanilla
 * deals the first; if it lands, a big target takes one or both of the others itself, and what is left cleaves onto
 * other targets in an arc three blocks wide in front of the player.
 *
 * <p>A click only starts the swing. All hits land together {@link #impactTicks} later, when the blade connects: until
 * then PlayerMixin holds the vanilla attack back, and then it runs once, with the charge, the crit conditions and the
 * sprint of the click. A swing hits nothing if meanwhile either side died or left, the player put that scythe away, or
 * the target got out of reach. A player has one swing at a time, and attacks during it do nothing.
 *
 * <p>Whether the target may be attacked at all is settled at the click, once: the loader's attack event and vanilla's
 * own checks come before the swing, and a click that they refuse starts none. They do not run again at the impact
 * (see PlayerMixin).
 */
public final class ScytheCombat {
    public static final int MAX_HITS = 3;
    /** From the click to the hits at normal speed: when the swing animation's blade passes through the target. */
    public static final int IMPACT_TICKS = 8;
    /** Vanilla's threshold for a fully charged swing, which crits and sweeps need too. */
    static final float FULL_CHARGE = 0.9F;

    /** A player's attacks per second with the scythe and nothing that speeds them up or slows them down. */
    private static final double BASE_ATTACK_SPEED = 4.0 + ScytheOfViturItem.ATTACK_SPEED_BONUS;
    private static final float[] HIT_FRACTIONS = {1.0F, 0.5F, 0.25F};
    /** A part of a part is as deep as any mod is expected to go. */
    private static final int MAX_PART_DEPTH = 4;

    private static final int MAX_SCAN = 32;
    private static final double ARC_MIN_FORWARD = 0.25;
    private static final double ARC_REACH = 3.5;
    /** Half of three blocks, plus a margin for the target's own width. */
    private static final double ARC_HALF_WIDTH = 1.75;
    private static final double ARC_HEIGHT = 2.0;
    /** Vanilla's sweep knockback. */
    private static final double CLEAVE_KNOCKBACK = 0.4;
    /** Shortest time between two misses shown to other players; mining and fast clicking swing more often than that. */
    private static final int MISS_INTERVAL = 4;
    /** Shortest time between two attacks shown to other players, unless the swing itself is faster. */
    private static final int ATTACK_INTERVAL = 4;

    private ScytheCombat() {
    }

    public static void register() {
        TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof ServerPlayer serverPlayer) {
                tick(serverPlayer);
            }
        });
    }

    // ---- Swaps ----

    /**
     * Whether an attack now would still go by the item held before: the attributes and the cooldown only follow a swap in
     * the player's next tick, and packets can bring a swap and an attack before that. Vanilla puts up with it, but a scythe
     * put away would lend its damage to a fist without the wait for the blade, and one just taken out would hit with the
     * charge and speed of the fist. So this asks for the swap to be settled first if a scythe is on either side of it.
     *
     * @param before what the player held in their last tick
     */
    public static boolean isUnsettledSwap(ServerPlayer player, ItemStack before) {
        ItemStack now = player.getMainHandItem();
        return (ScytheOfViturItem.isScythe(before) || ScytheOfViturItem.isScythe(now)) && !ItemStack.matches(before, now)
                && isTicked(player);
    }

    /**
     * Does for a swap what the player's next tick would: a new cooldown for another item, the new item's attributes, and
     * the end of a swing whose scythe was put away, which would go on if the scythe came back before that tick. The
     * attributes come last, as the loader's event for them can lead to an attack.
     */
    public static void settleSwap(ServerPlayer player, ItemStack before) {
        ScytheSwinger swinger = (ScytheSwinger) player;
        ScytheSwing swing = swinger.wildycraft$getSwing();
        if (swing != null && !swing.isLanding(player) && !swing.mayGoOn(player)) {
            swinger.wildycraft$setSwing(null);
        }
        if (!ItemStack.isSameItem(before, player.getMainHandItem())) {
            player.resetAttackStrengthTicker();
        }
        ((LivingEntityAccessor) player).wildycraft$detectEquipmentUpdates();
    }

    // ---- From the click to the impact ----

    /**
     * How long the blade takes to connect if this player swings now. Attack speed above the scythe's own shortens it, to
     * one tick at the least, so it always stays a small part of the cooldown; attack speed below it changes nothing.
     * The motion, the crescent and the sound all run at {@link #pace} of this, so they meet the hit exactly.
     */
    public static int impactTicks(Player player) {
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        if (speed <= BASE_ATTACK_SPEED) {
            return IMPACT_TICKS;
        }
        return Math.max(1, (int) Math.round(IMPACT_TICKS * BASE_ATTACK_SPEED / speed));
    }

    /** How many times faster than normal a swing runs that connects after this many ticks. */
    public static float pace(int impactTicks) {
        return (float) IMPACT_TICKS / impactTicks;
    }

    /** Called first for every attack of a player; true if it must do nothing because a swing is on its way. */
    public static boolean ignores(ServerPlayer player) {
        ScytheSwinger swinger = (ScytheSwinger) player;
        ScytheSwing current = swinger.wildycraft$getSwing();
        if (current == null || current.enterAttack(player)) {
            return false;
        }
        // A riptide spin touching a mob is not a swing.
        if (!player.isAutoSpinAttack() && current.mayGoOn(player)) {
            return true;
        }
        swinger.wildycraft$setSwing(null);
        return false;
    }

    /**
     * Called for every attack that the loader's event and vanilla's checks of the target have let through; true if
     * vanilla must not carry it out now.
     */
    public static boolean holdBack(ServerPlayer player, Entity target) {
        ScytheSwinger swinger = (ScytheSwinger) player;
        ScytheSwing current = swinger.wildycraft$getSwing();
        if (current != null && current.isLanding(player)) {
            return false;
        }
        if (player.isAutoSpinAttack() || !ScytheOfViturItem.isScythe(player.getMainHandItem())) {
            return false;
        }
        if (current != null) {
            // Another mod attacked in reaction to this very attack's event, and that swing came first.
            return true;
        }
        ScytheSwing swing = new ScytheSwing(player, target);
        swinger.wildycraft$setSwing(swing);
        swinger.wildycraft$setLastSwing(player.level().getGameTime());
        ((LivingEntityAccessor) player).wildycraft$setAttackCharge(0);
        showAttack(player, swinger, swing);
        if (!isTicked(player)) {
            land(player, swing);
        }
        return true;
    }

    /**
     * Shows that a swing began. Putting the scythe away ends a swing, so a modified client could begin many in one tick
     * by switching back and forth. Other players then only see some of them, though they still see every hit. A swing
     * that runs its course is always shown. The attacker is always told, as their client waits for the answer.
     */
    private static void showAttack(ServerPlayer player, ScytheSwinger swinger, ScytheSwing swing) {
        long now = player.level().getGameTime();
        if (now - swinger.wildycraft$getLastShownAttack() < Math.min(ATTACK_INTERVAL, swing.impactTicks())) {
            ScytheNetwork.confirmSwing(player, swing.impactTicks());
            return;
        }
        swinger.wildycraft$setLastShownAttack(now);
        ScytheNetwork.broadcastSwing(player, 0, swing.impactTicks());
    }

    /** The swing whose own hits this player is dealing right now, or null. Its click settled the charge and the target. */
    @Nullable
    public static ScytheSwing resolving(Player player) {
        ScytheSwing swing = ((ScytheSwinger) player).wildycraft$getSwing();
        return swing != null && swing.isResolving() ? swing : null;
    }

    /**
     * Called by each loader's PlayerMixin from within {@code Player#attack}, with the crit that this very attack goes by.
     * It only concerns the first hit of a swing, not an attack that another mod sets off meanwhile.
     */
    public static void onCritSettled(Player player, ScytheCrit crit) {
        ScytheSwing swing = resolving(player);
        if (swing != null) {
            swing.settleCrit(crit);
        }
    }

    /** Other mods' fake players attack without ever ticking, so their hits cannot wait, nor their items be compared. */
    private static boolean isTicked(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (player.connection == null || server == null) {
            return false;
        }
        PlayerList players = server.getPlayerList();
        return players.getPlayer(player.getUUID()) == player;
    }

    /** Runs once per tick of the player: moves their swing on, ends it, or lands it. */
    public static void tick(ServerPlayer player) {
        ScytheSwinger swinger = (ScytheSwinger) player;
        ScytheSwing swing = swinger.wildycraft$getSwing();
        if (swing == null) {
            return;
        }
        if (!swing.mayGoOn(player)) {
            swinger.wildycraft$setSwing(null);
        } else if (swing.tick()) {
            if (swing.isInReach(player)) {
                land(player, swing);
            }
            swinger.wildycraft$setSwing(null);
        }
    }

    /**
     * Runs the vanilla attack as if the player clicked now, in the state they clicked in. Afterwards the attack charge
     * goes on counting from the click. A hit that ends the sprint it was dealt in ends the player's sprint for good.
     */
    private static void land(ServerPlayer player, ScytheSwing swing) {
        LivingEntityAccessor charge = (LivingEntityAccessor) player;
        boolean sprinting = player.isSprinting();
        boolean differs = sprinting != swing.sprinting();
        swing.beginLanding(player);
        charge.wildycraft$setAttackCharge(swing.charge());
        if (differs) {
            player.setSprinting(swing.sprinting());
        }
        try {
            player.attack(swing.target());
        } finally {
            charge.wildycraft$setAttackCharge(swing.elapsed());
            if (differs && player.isSprinting() == swing.sprinting()) {
                player.setSprinting(sprinting);
            }
            ((ScytheSwinger) player).wildycraft$setSwing(null);
        }
    }

    // ---- Hits ----

    /** The living thing that takes the damage: the target itself, the mob one of its parts belongs to, otherwise null. */
    @Nullable
    static LivingEntity body(Entity target) {
        Entity current = target;
        for (int i = 0; i < MAX_PART_DEPTH && current != null; i++) {
            if (current instanceof LivingEntity living) {
                return living;
            }
            current = current instanceof EnderDragonPart part ? part.parentMob : EquipmentPlatform.partParent(current);
        }
        return null;
    }

    /** How many hits of one swing a target takes; see {@link ScytheSizing}. */
    public static int hitsForTarget(LivingEntity target) {
        return ScytheSizing.classify(target).hits();
    }

    /** Called when vanilla is done with a swing's own hit: deals the extra hits and shows the impact to everyone nearby. */
    public static void finish(ServerPlayer player, ScytheSwing swing) {
        int hits = swing.cleaves() ? cleave(player, swing) : 0;
        if (hits > 0) {
            ScytheNetwork.broadcastSwing(player, hits, swing.impactTicks());
        }
        LivingEntity primary = body(swing.target());
        if (primary != null && swing.primaryDrops() > 0) {
            ScytheNetwork.sendDrops(player, primary, swing.primaryDrops());
        }
    }

    /**
     * A client says it swung its scythe at the air or a block, or attacked something that refused it. That only ever shows
     * the swing to the players around it, and only if the server agrees that it could have happened. The client has
     * already animated its own.
     */
    public static void miss(ServerPlayer player) {
        ScytheSwinger swinger = (ScytheSwinger) player;
        long now = player.level().getGameTime();
        if (swinger.wildycraft$getSwing() != null || !maySwing(player) || player.isSpectator() || player.isAutoSpinAttack()
                || now - swinger.wildycraft$getLastSwing() < MISS_INTERVAL) {
            return;
        }
        swinger.wildycraft$setLastSwing(now);
        // A scythe just taken out: the players around must see it in hand first, and swung at its own speed.
        swinger.wildycraft$settleSwap();
        ScytheNetwork.broadcastMiss(player);
    }

    /** A hit can break the scythe, take it away or kill its wielder, by Thorns or another mod; each ends the swing. */
    private static boolean maySwing(ServerPlayer player) {
        return player.isAlive() && ScytheOfViturItem.isScythe(player.getMainHandItem());
    }

    /** Returns how many hits of the swing landed, the first one included. */
    private static int cleave(ServerPlayer player, ScytheSwing swing) {
        LivingEntity body = body(swing.target());
        if (body == null || !maySwing(player)) {
            return 1;
        }
        int primaryHits = hitsForTarget(body);
        int landed = 1 + hitPrimary(player, swing, body, primaryHits);
        if (primaryHits < MAX_HITS) {
            landed += hitOthers(player, swing, body, primaryHits);
        }
        return landed;
    }

    /**
     * The follow-up hits on the first target. They have to ignore the invulnerability the first hit gave it, and must
     * leave no trace but their damage: the knockback, the invulnerability and the damage it is measured against stay as
     * the first hit left them. The velocity flag matters for players, whom vanilla has already sent their knockback.
     */
    private static int hitPrimary(ServerPlayer player, ScytheSwing swing, LivingEntity body, int hits) {
        LivingEntityAccessor damage = (LivingEntityAccessor) body;
        Vec3 motion = body.getDeltaMovement();
        boolean velocityChanged = body.hurtMarked;
        int invulnerableTime = body.invulnerableTime;
        float lastHurt = damage.wildycraft$getLastHurt();
        int landed = 0;
        for (int i = 1; i < hits && i < MAX_HITS && body.isAlive() && maySwing(player); i++) {
            body.invulnerableTime = 0;
            landed += strike(player, swing, swing.target(), HIT_FRACTIONS[i]) ? 1 : 0;
        }
        body.setDeltaMovement(motion);
        body.hurtMarked = velocityChanged;
        body.invulnerableTime = invulnerableTime;
        damage.wildycraft$setLastHurt(lastHurt);
        return landed;
    }

    /**
     * Spends the hits the first target did not take on the targets closest to it, one each. Every hit can change who may
     * be hit next, so a target that has died or become protected since the scan is passed over.
     */
    private static int hitOthers(ServerPlayer player, ScytheSwing swing, LivingEntity body, int used) {
        ServerLevel level = ServerCompat.level(player);
        List<LivingEntity> others = arcTargets(player, level, swing.target(), body);
        double sin = Mth.sin(player.getYRot() * Mth.DEG_TO_RAD);
        double cos = Mth.cos(player.getYRot() * Mth.DEG_TO_RAD);
        int hit = used;
        int landed = 0;
        for (int i = 0; i < others.size() && hit < MAX_HITS && maySwing(player); i++) {
            LivingEntity other = others.get(i);
            if (!mayCleave(player, other)) {
                continue;
            }
            ItemStack scythe = player.getMainHandItem();
            if (strike(player, swing, other, HIT_FRACTIONS[hit++])) {
                other.knockback(CLEAVE_KNOCKBACK, sin, -cos);
                ServerCompat.postAttackEffects(level, player, other, player.damageSources().playerAttack(player), scythe);
                landed++;
            }
        }
        return landed;
    }

    /**
     * One extra hit, a normal melee hit of the player: prayers, armor, blocking and Apothic's crit chance all apply to
     * it alone. A jump crit is the exception. It belongs to the whole swing, see {@link ScytheSwing#critOn}.
     */
    private static boolean strike(ServerPlayer player, ScytheSwing swing, Entity target, float fraction) {
        ServerLevel level = ServerCompat.level(player);
        ScytheCrit crit = swing.critOn(player, target);
        DamageSource source = player.damageSources().playerAttack(player);
        float bonus = ServerCompat.enchantedDamageBonus(level, player.getMainHandItem(), target, source, swing.baseDamage());
        LivingEntity victim = body(target);
        float health = victim == null ? 0 : victim.getHealth();
        float absorption = victim == null ? 0 : victim.getAbsorptionAmount();
        boolean landed = ServerCompat.hurt(target, level, source, swing.damage(bonus, crit) * fraction);
        // Modded damage hooks and dragon parts can return true without taking damage.
        if (landed && victim != null && (victim.getHealth() < health || victim.getAbsorptionAmount() < absorption)) {
            if (target == swing.target()) {
                swing.addPrimaryDrop();
            } else {
                ScytheNetwork.sendDrops(player, victim, 1);
            }
        }
        if (landed && crit.crits()) {
            player.crit(target);
        }
        return landed;
    }

    private static List<LivingEntity> arcTargets(ServerPlayer player, ServerLevel level, Entity primary, LivingEntity body) {
        AABB box = player.getBoundingBox().inflate(ARC_REACH, ARC_HEIGHT, ARC_REACH);
        List<LivingEntity> found = new ArrayList<>(MAX_SCAN);
        level.getEntities(EntityTypeTest.forClass(LivingEntity.class), box,
                other -> other != body && isInArc(player, other) && mayCleave(player, other), found, MAX_SCAN);
        found.sort(Comparator.<LivingEntity>comparingDouble(other -> other.distanceToSqr(primary))
                .thenComparingInt(Entity::getId));
        return found;
    }

    private static boolean isInArc(ServerPlayer player, LivingEntity other) {
        double dx = other.getX() - player.getX();
        double dz = other.getZ() - player.getZ();
        double sin = Mth.sin(player.getYRot() * Mth.DEG_TO_RAD);
        double cos = Mth.cos(player.getYRot() * Mth.DEG_TO_RAD);
        double forward = dz * cos - dx * sin;
        double sideways = dx * cos + dz * sin;
        return forward >= ARC_MIN_FORWARD && forward <= ARC_REACH && Math.abs(sideways) <= ARC_HALF_WIDTH
                && Math.abs(other.getY() - player.getY()) <= ARC_HEIGHT
                && other.distanceToSqr(player) <= ARC_REACH * ARC_REACH;
    }

    /**
     * Whether a hit the player did not aim may land on this: no allies, decoration, protected players, pets of any of
     * these or of the player, and nothing in the same vehicle, which also covers the player's own mount.
     */
    private static boolean mayCleave(ServerPlayer player, LivingEntity other) {
        if (other == player || !other.isAlive() || other.isSpectator() || other instanceof ArmorStand
                || player.isAlliedTo(other) || other.getRootVehicle() == player.getRootVehicle()) {
            return false;
        }
        return !isProtected(player, other) && !isProtectedPet(player, other);
    }

    private static boolean isProtected(ServerPlayer player, LivingEntity other) {
        return other instanceof Player victim && (victim.isCreative() || !player.canHarmPlayer(victim));
    }

    /** Horses are no TamableAnimal and never count as allies, so this asks for the owner itself. */
    private static boolean isProtectedPet(ServerPlayer player, LivingEntity other) {
        if (!(other instanceof OwnableEntity pet) || !ServerCompat.hasOwner(pet)) {
            return false;
        }
        LivingEntity owner = pet.getOwner();
        // An owner who is offline or in another dimension cannot be asked, so their pet gets the benefit of the doubt.
        return owner == null || owner == player || player.isAlliedTo(owner) || isProtected(player, owner);
    }
}
