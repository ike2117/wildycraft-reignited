package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ToolTier;
import io.github.ike2117.wildycraft.equipment.WildyToolMaterials;
import java.util.List;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.common.TierSortingRegistry;

/**
 * Where the tool tiers stand among vanilla's: Iron, Mithril, Diamond, Adamant, Netherite, Rune, Dragon. A tool cannot
 * harvest a block that is in the {@code needs_<tier>_tool} tag of any later tier.
 */
final class ForgeToolTiers {
    private ForgeToolTiers() {
    }

    static void register() {
        add(ToolTier.MITHRIL, Tiers.IRON, List.of(Tiers.DIAMOND));
        add(ToolTier.ADAMANT, Tiers.DIAMOND, List.of(Tiers.NETHERITE));
        Tier rune = add(ToolTier.RUNE, Tiers.NETHERITE, List.of());
        add(ToolTier.DRAGON, rune, List.of());
    }

    private static Tier add(ToolTier tier, Tier after, List<Object> before) {
        return TierSortingRegistry.registerTier(WildyToolMaterials.material(tier), WildycraftMod.id(tier.id()), List.of(after), before);
    }
}
