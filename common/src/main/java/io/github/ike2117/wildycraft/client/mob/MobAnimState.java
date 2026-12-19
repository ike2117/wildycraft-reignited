package io.github.ike2117.wildycraft.client.mob;

/**
 * The per-frame values a 1.7.10 {@code setRotationAngles}/{@code setLivingAnimations} read, gathered the same way on
 * every Minecraft version so {@link WildyMobModel} subclasses need no version branches.
 */
public final class MobAnimState {
    /** 1.7.10 {@code par1}: the limb swing position. */
    public float limbSwing;
    /** 1.7.10 {@code par2}: the limb swing amount. */
    public float limbSwingAmount;
    /** 1.7.10 {@code par3}: ticks existed plus the partial tick. */
    public float ageInTicks;
    /** 1.7.10 {@code par4}: head yaw relative to the body, in degrees. */
    public float netHeadYaw;
    /** 1.7.10 {@code par5}: head pitch, in degrees. */
    public float headPitch;
    /** 1.7.10 {@code onGround}/{@code swingProgress}: the attack swing, from 0 to 1. */
    public float attackAnim;
    /** Extra render scale on top of the renderer's own. */
    public float scale = 1.0F;
    /** A mob-specific texture or model variant. */
    public int variant;
    /** Mob-specific flags, such as "attacking" or "charging". */
    public boolean flagA;
    public boolean flagB;
    public boolean isBaby;
    public boolean isSitting;
    /** A mob-specific value, such as a tail angle or a timer. */
    public float customFloat;

    /** Restores the defaults before a mob's values are gathered. */
    public void reset() {
        this.limbSwing = 0.0F;
        this.limbSwingAmount = 0.0F;
        this.ageInTicks = 0.0F;
        this.netHeadYaw = 0.0F;
        this.headPitch = 0.0F;
        this.attackAnim = 0.0F;
        this.scale = 1.0F;
        this.variant = 0;
        this.flagA = false;
        this.flagB = false;
        this.isBaby = false;
        this.isSitting = false;
        this.customFloat = 0.0F;
    }
}
