package io.github.ike2117.wildycraft.equipment;

import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * What the settings file says about target sizes. Never changes; a reload replaces it.
 *
 * @param sizes      the sizes set for mobs that exist in this game
 * @param listed     every size in the file by entity id in order, those of mods that are not installed included
 * @param thresholds the limits for every other mob
 * @param bossesLarge whether the loaders' shared boss tags make a mob large
 */
public record ScytheTargetRules(Map<EntityType<?>, ScytheSize> sizes, Map<String, ScytheSize> listed,
        Thresholds thresholds, boolean bossesLarge) {
    public static final ScytheTargetRules DEFAULT = new ScytheTargetRules(Map.of(), Map.of(), Thresholds.DEFAULT, true);

    /** Lower limits of a standing hitbox, in blocks and cubic blocks. A size needs both of its limits. */
    public record Thresholds(float mediumVolume, float mediumMinWidth, float largeVolume, float largeMinWidth) {
        public static final Thresholds DEFAULT = new Thresholds(1.75F, 0.8F, 6.0F, 1.2F);

        /** Whether the large limits are at least the medium ones, as they must be. */
        public boolean inOrder() {
            return largeVolume >= mediumVolume && largeMinWidth >= mediumMinWidth;
        }
    }

    /** The rules of the server this entity is on; the defaults on a client. */
    static ScytheTargetRules of(LivingEntity entity) {
        return entity.level() instanceof ServerLevel level
                ? ScytheTargetOverrides.of(level.getServer()).rules() : DEFAULT;
    }

    @Nullable
    ScytheSize sizeOf(EntityType<?> type) {
        return sizes.get(type);
    }
}
