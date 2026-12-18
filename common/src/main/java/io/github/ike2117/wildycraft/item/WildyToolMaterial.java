package io.github.ike2117.wildycraft.item;

/**
 * The 1.7.10 tool materials (Wildycraft.java#L69), version-neutral: harvest level, uses, mining speed and the
 * material's attack damage bonus. Every material has enchantability {@value #ENCHANTABILITY} and no repair ingredient.
 */
public enum WildyToolMaterial {
    DEFAULT(1, 20, 5.0F, 0.0F),
    BLACK(2, 500, 5.0F, 1.5F),
    WOLFBANE(2, 500, 5.0F, 2.0F),
    MITHRIL(2, 500, 7.0F, 5.0F),
    ADAMANT(3, 1000, 10.0F, 12.0F),
    FREMENNIK(3, 1200, 10.0F, 14.0F),
    RUNE(4, 2000, 14.0F, 30.0F),
    GRANITE(5, 2500, 18.0F, 40.0F),
    DRAGON(6, 3000, 25.0F, 50.0F),
    CHAOTIC(8, 4000, 25.0F, 120.0F),
    DRYGORE(9, 4000, 25.0F, 200.0F),
    PROMETHIUM(9, 4000, 25.0F, 300.0F),
    PRIMAL(10, 4000, 25.0F, 500.0F),
    ABYSSAL(7, 4000, 25.0F, 70.0F),
    GODSWORD(7, 4000, 25.0F, 85.0F),
    BANE(5, 2000, 25.0F, 21.0F),
    CLEAVER(7, 4000, 25.0F, 62.0F),
    SPEAR(7, 4000, 25.0F, 21.0F),
    SUQAH(7, 4000, 25.0F, 40.0F);

    public static final int ENCHANTABILITY = 14;

    private final int level;
    private final int uses;
    private final float speed;
    private final float attackDamageBonus;

    WildyToolMaterial(int level, int uses, float speed, float attackDamageBonus) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.attackDamageBonus = attackDamageBonus;
    }

    /** 1.7.10 harvest level: 0 wood, 1 stone, 2 iron, 3 diamond; higher levels mine everything diamond can. */
    public int level() {
        return level;
    }

    public int uses() {
        return uses;
    }

    public float speed() {
        return speed;
    }

    public float attackDamageBonus() {
        return attackDamageBonus;
    }
}
