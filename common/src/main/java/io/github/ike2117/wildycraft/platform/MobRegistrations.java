package io.github.ike2117.wildycraft.platform;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The default attributes and spawn placements requested through {@link PlatformServices}, in registration order, for
 * each loader to apply when its game is ready for them. The entity type suppliers are only resolved then.
 */
public final class MobRegistrations {
    private static final List<AttributeEntry> ATTRIBUTES = new ArrayList<>();
    private static final List<SpawnPlacementEntry<?>> SPAWN_PLACEMENTS = new ArrayList<>();

    private MobRegistrations() {
    }

    /** Default attributes of a living entity type. */
    public record AttributeEntry(Supplier<? extends EntityType<? extends LivingEntity>> type,
                                 Supplier<AttributeSupplier.Builder> attributes) {
        public AttributeSupplier build() {
            return attributes.get().build();
        }
    }

    /** Spawn placement of a mob type. */
    public record SpawnPlacementEntry<T extends Mob>(Supplier<? extends EntityType<T>> type, SpawnPlacementKind kind,
                                                     Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate) {
    }

    static synchronized void addAttributes(Supplier<? extends EntityType<? extends LivingEntity>> type,
                                           Supplier<AttributeSupplier.Builder> attributes) {
        ATTRIBUTES.add(new AttributeEntry(type, attributes));
    }

    static synchronized <T extends Mob> void addSpawnPlacement(Supplier<? extends EntityType<T>> type, SpawnPlacementKind kind,
                                                               Heightmap.Types heightmap,
                                                               SpawnPlacements.SpawnPredicate<T> predicate) {
        SPAWN_PLACEMENTS.add(new SpawnPlacementEntry<>(type, kind, heightmap, predicate));
    }

    public static synchronized List<AttributeEntry> attributes() {
        return Collections.unmodifiableList(new ArrayList<>(ATTRIBUTES));
    }

    public static synchronized List<SpawnPlacementEntry<?>> spawnPlacements() {
        return Collections.unmodifiableList(new ArrayList<>(SPAWN_PLACEMENTS));
    }
}
