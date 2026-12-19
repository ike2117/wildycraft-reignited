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
    BANDOS("bandos", 4000, pieces(6, 14, 10, 6), pieces(2, 3, 2, 1), Ratios.DRAGON, pieces(5, 15, 10, 8)),
    // Milestone 8. Green d'hide used vanilla's diamond material; Blue and Red d'hide and Mystic the Adamant and Mystic
    // stats (RangeArmor, BlueRangeArmor, RedRangeArmor, MysticArmor).
    GREEN_DHIDE("green_dhide", 33, pieces(3, 8, 6, 3), Health.NONE, null, null,
            pieces(5, 15, 10, 8), null),
    BLUE_DHIDE("blue_dhide", 75, pieces(3, 8, 6, 3), Health.NONE, new double[]{0.1275, 0.34, 0.1275, 0.255}, null,
            pieces(8, 20, 14, 10), null, Extra.FREEZING_AURA),
    RED_DHIDE("red_dhide", 75, pieces(3, 8, 6, 3), Health.NONE, new double[]{0.135, 0.36, 0.135, 0.27}, null,
            pieces(10, 25, 18, 14), null),
    // Mystic robes are drawn with their own 3D model, so their worn textures are blank.
    DARK_MYSTIC("dark_mystic", 75, pieces(3, 8, 6, 3), Health.NONE, Ratios.MYSTIC, null,
            null, pieces(10, 25, 18, 14)),
    LIGHT_MYSTIC("light_mystic", 75, pieces(3, 8, 6, 3), Health.NONE, Ratios.MYSTIC, null,
            null, pieces(10, 25, 18, 14)),
    YAKHIDE("yakhide", 33, pieces(2, 5, 4, 1), Health.NONE, null, null, null, null, Extra.REDUCES_PROJECTILE_DAMAGE),
    // AgilArmor used the White material.
    AGILE("agile", 20, pieces(2, 6, 5, 2), Health.NONE, null, null),
    SUBJUGATION("subjugation", 400, pieces(4, 9, 7, 4), Health.NONE, new double[]{0.16, 0.36, 0.28, 0.16}, null,
            null, pieces(15, 30, 22, 18)),
    MOONCLAN("moonclan", 30, pieces(2, 7, 5, 2), Health.NONE, null, null,
            null, pieces(0, 12, 7, 5), Extra.FLOAT),
    // The Moonclan Hat is Headwear with the Mithril material, drawn with its own 3D model.
    MOONCLAN_HAT("moonclan_hat", 30, pieces(2, 7, 5, 2), Health.NONE, null, null,
            null, pieces(4, 0, 0, 0), Extra.FLOAT),
    LUNAR("lunar", 400, pieces(4, 9, 7, 4), Health.NONE, new double[]{0.16, 0.36, 0.16, 0.28}, null,
            null, pieces(6, 15, 10, 8)),
    // The Cosmetic material: no defense and a durability multiplier of -1, so the pieces never wear. The Top Hat,
    // Earmuffs and Nosepeg are drawn with their own 3D models.
    COSMETIC("cosmetic", 0, pieces(0, 0, 0, 0), Health.NONE, null, null),
    TOP_HAT("top_hat", 0, pieces(0, 0, 0, 0), Health.NONE, null, null),
    EARMUFFS("earmuffs", 0, pieces(0, 0, 0, 0), Health.NONE, null, null),
    NOSEPEG("nosepeg", 0, pieces(0, 0, 0, 0), Health.NONE, null, null);

    /** Tooltip lines of the Milestone 8 sets beyond their damage bonuses. */
    public enum Extra {
        FREEZING_AURA("tooltip.wildycraft.set_effect.freezing_aura", ChatFormatting.BLUE),
        FLOAT("tooltip.wildycraft.set_effect.float", ChatFormatting.YELLOW),
        REDUCES_PROJECTILE_DAMAGE("tooltip.wildycraft.reduces_projectile_damage", ChatFormatting.YELLOW);

        private final String key;
        private final ChatFormatting color;

        Extra(String key, ChatFormatting color) {
            this.key = key;
            this.color = color;
        }

        Component line() {
            return Component.translatable(key).withStyle(color);
        }
    }

    public static final int ENCHANTABILITY = 10;

    private final String assetName;
    private final int durabilityMultiplier;
    private final int[] defense;
    private final int[] healthBoost;
    private final double[] specialRatios;
    private final int[] meleeBoostPercent;
    private final int[] rangeBoostPercent;
    private final int[] magicBoostPercent;
    private final Extra[] extras;

    WildyArmorSet(String assetName, int durabilityMultiplier, int[] defense, int[] healthBoost, double[] specialRatios,
                  int[] meleeBoostPercent) {
        this(assetName, durabilityMultiplier, defense, healthBoost, specialRatios, meleeBoostPercent, null, null);
    }

    WildyArmorSet(String assetName, int durabilityMultiplier, int[] defense, int[] healthBoost, double[] specialRatios,
                  int[] meleeBoostPercent, int[] rangeBoostPercent, int[] magicBoostPercent, Extra... extras) {
        this.assetName = assetName;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defense = defense;
        this.healthBoost = healthBoost;
        this.specialRatios = specialRatios;
        this.meleeBoostPercent = meleeBoostPercent;
        this.rangeBoostPercent = rangeBoostPercent;
        this.magicBoostPercent = magicBoostPercent;
        this.extras = extras;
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

    /** Extra projectile damage in percent while worn ({@code RangeArmor.getRangeBoost}), or 0. */
    public int rangeBoostPercent(ArmorPiece piece) {
        return rangeBoostPercent == null ? 0 : rangeBoostPercent[piece.ordinal()];
    }

    /**
     * Extra magic damage in percent while worn ({@code MagicArmor.getMagicBoost}), or 0. Follows the tooltips: 1.7.10
     * gave the Moonclan skirt and boots and the Lunar helm and boots ten times their tooltip values.
     */
    public int magicBoostPercent(ArmorPiece piece) {
        return magicBoostPercent == null ? 0 : magicBoostPercent[piece.ordinal()];
    }

    /** Whether the pieces never wear out, like the 1.7.10 Cosmetic material's negative durability. */
    public boolean isUnbreakable() {
        return durabilityMultiplier <= 0;
    }

    /**
     * The 1.7.10 tooltip lines: dark red melee damage, dark green range damage, blue magic damage, set effects, then
     * green health.
     */
    public List<Component> tooltip(ArmorPiece piece) {
        List<Component> lines = new ArrayList<>(2);
        int melee = meleeBoostPercent(piece);
        if (melee > 0) {
            lines.add(Component.translatable("tooltip.wildycraft.melee_damage", melee).withStyle(ChatFormatting.DARK_RED));
        }
        int range = rangeBoostPercent(piece);
        if (range > 0) {
            lines.add(Component.translatable("tooltip.wildycraft.range_damage", range).withStyle(ChatFormatting.DARK_GREEN));
        }
        int magic = magicBoostPercent(piece);
        if (magic > 0) {
            lines.add(Component.translatable("tooltip.wildycraft.magic_damage", magic).withStyle(ChatFormatting.BLUE));
        }
        for (Extra extra : extras) {
            lines.add(extra.line());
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
        // MysticArmor: hat 0.1275, robe top 0.34, robe bottom 0.255, boots 0.1275.
        static final double[] MYSTIC = {0.1275, 0.34, 0.255, 0.1275};
    }
}
