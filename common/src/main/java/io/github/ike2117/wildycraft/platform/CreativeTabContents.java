package io.github.ike2117.wildycraft.platform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ItemLike;

/**
 * Creative tab entries requested through {@link PlatformServices#addToCreativeTab}, kept in registration order per tab
 * so each loader can append them when it builds that tab.
 */
public final class CreativeTabContents {
    private final Map<ResourceKey<CreativeModeTab>, List<Supplier<? extends ItemLike>>> entries = new HashMap<>();

    public void add(ResourceKey<CreativeModeTab> tabKey, Supplier<? extends ItemLike> item) {
        entries.computeIfAbsent(tabKey, key -> new ArrayList<>()).add(item);
    }

    public List<Supplier<? extends ItemLike>> get(ResourceKey<CreativeModeTab> tabKey) {
        return entries.getOrDefault(tabKey, List.of());
    }
}
