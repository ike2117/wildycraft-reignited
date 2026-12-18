package io.github.ike2117.wildycraft.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * The worn armor sets, version-neutral. Each set has its own worn texture ({@link #assetName}); sets that shared a
 * 1.7.10 armor material (Rune and its trimmed variants, Black and White) repeat its stats. Values per piece are in
 * {@link ArmorPiece} order: helmet, chestplate, leggings, boots.
 *
 * <ul>
 *     <li>Durability multiplier and defense: the 1.7.10 armor materials (Wildycraft.java#L111), enchantability
 *     {@value #ENCHANTABILITY}, no toughness, knockback resistance or repair ingredient.</li>
 *     <li>Health boost: points of Health Boost per worn piece ({@code RSArmor.getHealthBoost}), each worth 4 health.</li>
 *     <li>Special armor ratios: the {@code ISpecialArmor} damage ratios of {@code AddyArmor}, {@code DragonArmor} and
 *     {@code BandosArmor}.</li>
 *     <li>Melee boost: the Bandos melee damage percentages of {@code RSArmorEvent}.</li>
 * </ul>
 */
public enum WildyArmorSet {
    MITHRIL("mithril", 30, pieces(2, 7, 5, 2), Health.NONE, null, null),
    ADAMANT("adamant", 75, pieces(3, 8, 6, 3), Health.NONE, new double[]{0.135, 0.36, 0.27, 0.135}, null),
    RUNE("rune", 400, pieces(4, 9, 7, 4), Health.RS_ARMOR, null, null),
    RUNE_TRIM("rune_trim", 400, pieces(4, 9, 7, 4), Health.RS_ARMOR, null, null),
    RUNE_GOLD("rune_gold", 400, pieces(4, 9, 7, 4), Health.RS_ARMOR, null, null),
    BLACK("black", 20, pieces(2, 6, 5, 2), Health.RS_ARMOR, null, null),
    WHITE("white", 20, pieces(2, 6, 5, 2), Health.RS_ARMOR, null, null),
    DRAGON("dragon", 1000, pieces(5, 10, 8, 5), pieces(2, 4, 3, 1), Ratios.DRAGON, null),
    BANDOS("bandos", 4000, pieces(6, 14, 10, 6), pieces(2, 3, 2, 1), Ratios.DRAGON, pieces(5, 15, 10, 8));

    public static final int ENCHANTABILITY = 10;

    private final String assetName;
    private final int durabilityMultiplier;
    private final int[] defense;
    private final int[] healthBoost;
    private final double[] specialRatios;
    private final int[] meleeBoostPercent;

    WildyArmorSet(String assetName, int durabilityMultiplier, int[] defense, int[] healthBoost, double[] specialRatios,
                  int[] meleeBoostPercent) {
        this.assetName = assetName;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defense = defense;
        this.healthBoost = healthBoost;
        this.specialRatios = specialRatios;
        this.meleeBoostPercent = meleeBoostPercent;
    }

    /** Path of the worn texture and modern equipment asset, in the {@code wildycraft} namespace. */
    public String assetName() {
        return assetName;
    }

    public int durabilityMultiplier() {
        return durabilityMultiplier;
    }

    public int durability(ArmorPiece piece) {
        return piece.durability(durabilityMultiplier);
    }

    public int defense(ArmorPiece piece) {
        return defense[piece.ordinal()];
    }

    public int healthBoost(ArmorPiece piece) {
        return healthBoost[piece.ordinal()];
    }

    /** Whether the set replaces ordinary armor reduction with fixed damage ratios, like 1.7.10 {@code ISpecialArmor}. */
    public boolean isSpecialArmor() {
        return specialRatios != null;
    }

    public double specialRatio(ArmorPiece piece) {
        return specialRatios == null ? 0.0 : specialRatios[piece.ordinal()];
    }

    /** Extra melee damage in percent while worn, or 0. */
    public int meleeBoostPercent(ArmorPiece piece) {
        return meleeBoostPercent == null ? 0 : meleeBoostPercent[piece.ordinal()];
    }

    /** The 1.7.10 tooltip lines: dark red melee damage, then green health. */
    public List<Component> tooltip(ArmorPiece piece) {
        List<Component> lines = new ArrayList<>(2);
        int melee = meleeBoostPercent(piece);
        if (melee > 0) {
            lines.add(Component.translatable("tooltip.wildycraft.melee_damage", melee).withStyle(ChatFormatting.DARK_RED));
        }
        int health = healthBoost(piece);
        if (health > 0) {
            lines.add(Component.translatable("tooltip.wildycraft.health", health * 4).withStyle(ChatFormatting.GREEN));
        }
        return lines;
    }

    private static int[] pieces(int helmet, int chestplate, int leggings, int boots) {
        return new int[]{helmet, chestplate, leggings, boots};
    }

    private static final class Health {
        static final int[] NONE = {0, 0, 0, 0};
        // RSArmor.getHealthBoost, also used by RuneArmor and BlackArmor.
        static final int[] RS_ARMOR = {1, 2, 1, 1};
    }

    private static final class Ratios {
        static final double[] DRAGON = {0.163, 0.367, 0.287, 0.163};
    }
}
