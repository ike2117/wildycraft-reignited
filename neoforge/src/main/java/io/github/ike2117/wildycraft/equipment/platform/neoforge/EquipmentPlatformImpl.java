package io.github.ike2117.wildycraft.equipment.platform.neoforge;

import io.github.ike2117.wildycraft.equipment.ScytheCrit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.PercentageAttribute;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import org.jetbrains.annotations.Nullable;

/** NeoForge's {@link PartEntity}, which modded mobs with several hitboxes are built on, and its reach and crits. */
public final class EquipmentPlatformImpl {
    private EquipmentPlatformImpl() {
    }

    @Nullable
    public static Entity partParent(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : null;
    }

    public static double entityReach(Player player) {
        return player.entityInteractionRange();
    }

    public static ScytheCrit jumpCrit(Player player, Entity target) {
        return crit(CommonHooks.fireCriticalHit(player, target, true, ScytheCrit.JUMP_MULTIPLIER));
    }

    /** Reads an event that every listener has seen. */
    public static ScytheCrit crit(CriticalHitEvent event) {
        return event.isCriticalHit() ? new ScytheCrit(true, event.getDamageMultiplier()) : ScytheCrit.NONE;
    }

    public static Attribute createPercentageAttribute(String descriptionId, double defaultValue, double min, double max) {
        return new PercentageAttribute(descriptionId, defaultValue, min, max).setSyncable(true);
    }

    @Nullable
    public static Entity[] parts(LivingEntity entity) {
        return entity.isMultipartEntity() ? entity.getParts() : null;
    }
}
