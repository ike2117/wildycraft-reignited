package io.github.ike2117.wildycraft.fabric.mixin;

import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The key binding categories' sort order, which the controls screen requires every category to be in (before 26.1). */
@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("CATEGORY_SORT_ORDER")
    static Map<String, Integer> wildycraft$categorySortOrder() {
        throw new AssertionError();
    }
}
