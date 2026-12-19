package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.platform.MobRegistrations;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

/**
 * The default attributes of Wildycraft's living entity types on Fabric, built from {@link MobRegistrations} the first
 * time vanilla asks for them, after the entity types have been registered. Read by {@code DefaultAttributesMixin}.
 */
public final class FabricEntityAttributes {
    private static Map<EntityType<?>, AttributeSupplier> suppliers = Map.of();
    private static int builtFrom = -1;

    private FabricEntityAttributes() {
    }

    /** The default attributes of {@code type}, or null when Wildycraft does not define them. */
    public static synchronized AttributeSupplier get(EntityType<?> type) {
        List<MobRegistrations.AttributeEntry> entries = MobRegistrations.attributes();
        if (entries.size() != builtFrom) {
            Map<EntityType<?>, AttributeSupplier> built = new IdentityHashMap<>();
            for (MobRegistrations.AttributeEntry entry : entries) {
                built.put(entry.type().get(), entry.build());
            }
            suppliers = built;
            builtFrom = entries.size();
        }
        return suppliers.get(type);
    }
}
