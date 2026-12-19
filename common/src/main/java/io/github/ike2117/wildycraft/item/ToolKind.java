package io.github.ike2117.wildycraft.item;

/**
 * The 1.7.10 tool classes and their attack modifiers. A tool's attack damage modifier is its base damage plus the
 * material's damage bonus, as in 1.7.10 ({@code ItemSword} 4, {@code ItemAxe} 3, {@code ItemPickaxe} 2,
 * {@code ItemSpade} 1, {@code ItemHoe} none); the player's own 1 point comes on top. Attack speeds are the modern
 * vanilla modifiers of each tool class.
 */
public enum ToolKind {
    SWORD(4.0F, -2.4F),
    PICKAXE(2.0F, -2.8F),
    HATCHET(3.0F, -3.0F),
    SHOVEL(1.0F, -3.0F),
    /** The base cancels the material bonus, so a hoe adds no damage. */
    HOE(Float.NaN, 0.0F);

    private final float baseDamage;
    private final float attackSpeed;

    ToolKind(float baseDamage, float attackSpeed) {
        this.baseDamage = baseDamage;
        this.attackSpeed = attackSpeed;
    }

    /** The damage the tool adds before the material bonus, which vanilla adds on top. */
    public float baseDamage(WildyToolMaterial material) {
        return this == HOE ? -material.attackDamageBonus() : baseDamage;
    }

    /** The full attack damage modifier: base damage plus material bonus. */
    public float attackDamage(WildyToolMaterial material) {
        return baseDamage(material) + material.attackDamageBonus();
    }

    public float attackSpeed() {
        return attackSpeed;
    }
}
