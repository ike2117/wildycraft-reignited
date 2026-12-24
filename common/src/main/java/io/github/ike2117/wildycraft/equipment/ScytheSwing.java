package io.github.ike2117.wildycraft.equipment;

import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.platform.EquipmentPlatform;
import io.github.ike2117.wildycraft.mixin.LivingEntityAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * One scythe swing. It begins with the click, which fixes the target, the charge, the speed, the crit conditions and
 * the sprint, and waits until the blade gets there. Then {@code Player#attack} runs, and this keeps what vanilla uses up or resets
 * along the way until the extra hits are done. PlayerMixin holds it on the attacking player, so nothing is shared
 * between players or worlds.
 */
public final class ScytheSwing {
    /** How far a target may get out of reach during the swing and still be hit, in blocks. */
    private static final double REACH_LENIENCY = 2.0;

    private final Entity target;
    private final Level level;
    private final ItemStack scythe;
    private final int slot;
    private final int charge;
    private final float scale;
    private final boolean jumpCrit;
    private final boolean sprinting;
    private final double distance;
    private final int impactTicks;
    private int elapsed;

    private boolean landing;
    private long landingTick;
    private boolean entered;
    private int nestedAttacks;
    private boolean landed;
    private float targetHealth;
    private float absorption;
    private float baseDamage;
    private boolean critSettled;
    private boolean crit;
    private float critMultiplier = 1.0F;
    private int primaryDrops;

    ScytheSwing(ServerPlayer player, Entity target) {
        this.target = target;
        this.level = player.level();
        this.scythe = player.getMainHandItem();
        this.slot = ServerCompat.selectedSlot(player);
        this.charge = ((LivingEntityAccessor) player).wildycraft$getAttackCharge();
        this.scale = player.getAttackStrengthScale(0.5F);
        this.sprinting = player.isSprinting();
        this.jumpCrit = scale > ScytheCombat.FULL_CHARGE && player.fallDistance > 0.0F && !player.onGround() && !player.onClimbable()
                && !player.isInWater() && !ServerCompat.isMobilityRestricted(player) && !player.isPassenger()
                && !this.sprinting;
        this.distance = distance(player, target);
        this.impactTicks = ScytheCombat.impactTicks(player);
    }

    // ---- Until the blade gets there ----

    /** Whether the player still holds the very scythe they swung, in the same slot. */
    boolean isHeldBy(ServerPlayer player) {
        return ServerCompat.selectedSlot(player) == slot && player.getMainHandItem() == scythe
                && ScytheOfViturItem.isScythe(scythe);
    }

    /** Whether nothing has ended this swing: both sides are alive, here and in the same dimension as at the click. */
    boolean mayGoOn(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected() || player.level() != level
                || !isHeldBy(player) || target.isRemoved() || target.level() != level) {
            return false;
        }
        LivingEntity body = ScytheCombat.body(target);
        return body == null || body.isAlive() && !body.isRemoved();
    }

    /** Whether the target is close enough to be hit now. One that came no farther away than it was always is. */
    boolean isInReach(ServerPlayer player) {
        double now = distance(player, target);
        return now <= distance || now <= EquipmentPlatform.entityReach(player) + REACH_LENIENCY;
    }

    /** From the eyes to the nearest point of the hitbox, as vanilla measures reach. */
    private static double distance(ServerPlayer player, Entity target) {
        return Math.sqrt(target.getBoundingBox().distanceToSqr(player.getEyePosition()));
    }

    /** One tick passes; true once the blade has reached the target. */
    boolean tick() {
        return ++elapsed >= impactTicks;
    }

    /** Ticks from the click to the hit, by the attack speed at the click. */
    int impactTicks() {
        return impactTicks;
    }

    /** Ticks since the click. */
    int elapsed() {
        return elapsed;
    }

    /** Vanilla's count of ticks since the previous swing, as it was at the click. */
    int charge() {
        return charge;
    }

    /** How charged the attack was at the click, from 0 to 1. Every hit of the swing goes by this. */
    public float scale() {
        return scale;
    }

    // ---- Impact ----

    /** The attack that follows on this player is this swing's hit. */
    void beginLanding(ServerPlayer player) {
        LivingEntity body = ScytheCombat.body(target);
        targetHealth = body == null ? 0.0F : body.getHealth();
        absorption = body == null ? 0.0F : body.getAbsorptionAmount();
        baseDamage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        landingTick = level.getGameTime();
        landing = true;
    }

    /** Whether vanilla is dealing this swing's own hit, rather than one that another mod set off meanwhile. */
    public boolean isResolving() {
        return entered && nestedAttacks == 0;
    }

    /** Whether the hits are being dealt right now. False if an exception left the swing behind in an earlier tick. */
    boolean isLanding(ServerPlayer player) {
        return landing && player.level().getGameTime() == landingTick;
    }

    /**
     * Lets an attack through while this swing lands: first its own hit, then any that a mod starts in reaction to one,
     * which are not swings of their own. False while it waits.
     */
    boolean enterAttack(ServerPlayer player) {
        if (!isLanding(player)) {
            return false;
        }
        if (entered) {
            nestedAttacks++;
        }
        entered = true;
        return true;
    }

    /** Ends the innermost nested attack; false if the attack that ended is this swing's own. */
    public boolean exitNested() {
        if (nestedAttacks == 0) {
            return false;
        }
        nestedAttacks--;
        return true;
    }

    /** Vanilla accepted the first hit: it was not blocked, dodged or swallowed by invulnerability. */
    public void markLanded() {
        if (nestedAttacks == 0) {
            landed = true;
            if (hasHurt(ScytheCombat.body(target))) {
                primaryDrops = 1;
            }
        }
    }

    /**
     * Whether vanilla should take this swing's own hit on {@code victim} for a jump crit, by the charge and stance of
     * the click. The loader's crit event has the last word, see {@link #settleCrit}.
     */
    public boolean isJumpCrit(Entity victim) {
        return jumpCrit && victim instanceof LivingEntity;
    }

    /**
     * Keeps what the loader's crit event made of the swing's own hit: whether it crits, and by how much. Apothic
     * Attributes raises a jump crit to the player's crit damage there, and other mods may change, refuse or force one.
     * The extra hits take the same multiplier. Apothic's crit chance is apart from this: it rolls for each hit as that
     * deals its damage. Only the first answer counts, as mods can post such events of their own later on.
     */
    void settleCrit(Entity victim, boolean isCrit, float multiplier) {
        if (isResolving() && !critSettled && victim == target) {
            critSettled = true;
            crit = isCrit;
            critMultiplier = isCrit ? multiplier : 1.0F;
        }
    }

    /** Whether the swing's own hit was a crit in the end, and with it every extra hit. */
    boolean isCrit() {
        return crit;
    }

    /** Whether the target has lost health or absorption to this swing. */
    private boolean hasHurt(@Nullable LivingEntity body) {
        return body != null && (body.getHealth() < targetHealth || body.getAbsorptionAmount() < absorption);
    }

    /** Whether the first hit landed on something alive at full charge, which is what the extra hits need. */
    boolean cleaves() {
        LivingEntity body = ScytheCombat.body(target);
        if (!landed || body == null || scale <= ScytheCombat.FULL_CHARGE) {
            return false;
        }
        // An Ender Dragon part reports every hit as landed, even one that invulnerability swallowed.
        return body == target || hasHurt(body);
    }

    void addPrimaryDrop() {
        primaryDrops++;
    }

    int primaryDrops() {
        return primaryDrops;
    }

    Entity target() {
        return target;
    }

    boolean sprinting() {
        return sprinting;
    }

    float baseDamage() {
        return baseDamage;
    }

    /** Vanilla's damage for a hit of this swing: enchantment damage scales with the charge but never crits. */
    float damage(float enchantBonus) {
        float weapon = baseDamage * (0.2F + scale * scale * 0.8F);
        return weapon * critMultiplier + enchantBonus * scale;
    }
}
