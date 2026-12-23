package io.github.ike2117.wildycraft.equipment.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * What the loaders do differently in combat. Mobs made of several hitboxes: vanilla only has the Ender Dragon, which
 * common code handles; Forge and NeoForge let any mob have parts, and Fabric has no such API. Reach: before 1.21 only
 * Forge has an attribute for it.
 */
public final class EquipmentPlatform {
    private EquipmentPlatform() {
    }

    /** What a loader's multipart hitbox belongs to; null if the entity is not such a part. */
    @ExpectPlatform
    @Nullable
    public static Entity partParent(Entity entity) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /** How far a player can attack, in blocks from the eyes. */
    @ExpectPlatform
    public static double entityReach(Player player) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /** The loader's multipart hitboxes of a mob, some of which may be null; null if it has none. Do not modify. */
    @ExpectPlatform
    @Nullable
    public static Entity[] parts(LivingEntity entity) {
        throw new AssertionError("Replaced by the platform implementation");
    }
}
