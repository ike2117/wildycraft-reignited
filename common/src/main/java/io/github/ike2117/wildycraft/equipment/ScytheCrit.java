package io.github.ike2117.wildycraft.equipment;

/**
 * What the loader's crit event makes of a hit, once every listener has had its say. Apothic Attributes raises a jump
 * crit to the player's crit damage there, and other mods may change, refuse or force one.
 *
 * @param crits      whether the hit is a crit
 * @param multiplier what a crit multiplies the weapon's damage by; 1 without one
 */
public record ScytheCrit(boolean crits, float multiplier) {
    public static final ScytheCrit NONE = new ScytheCrit(false, 1.0F);
    /** What vanilla proposes for a jump crit. */
    public static final float JUMP_MULTIPLIER = 1.5F;
}
