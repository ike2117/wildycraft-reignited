package io.github.ike2117.wildycraft.equipment.platform.forge;

import dev.shadowsoffire.attributeslib.impl.PercentBasedAttribute;
import io.github.ike2117.wildycraft.equipment.ScytheCrit;
import io.github.ike2117.wildycraft.forge.mixin.CapabilityProviderInvoker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.capabilities.CapabilityDispatcher;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import org.jetbrains.annotations.Nullable;

/** Forge's {@link PartEntity}, which modded mobs with several hitboxes are built on, and its reach and crits. */
public final class EquipmentPlatformImpl {
    private EquipmentPlatformImpl() {
    }

    @Nullable
    public static Entity partParent(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : null;
    }

    public static double entityReach(Player player) {
        return player.getEntityReach();
    }

    public static Attribute entityReachAttribute() {
        return ForgeMod.ENTITY_REACH.get();
    }

    /** As {@code ItemStack#copy} does, but for another item: what is saved for a mod goes to what that mod attached to it. */
    public static void copyCapabilities(ItemStack from, ItemStack to) {
        CapabilityDispatcher source = ((CapabilityProviderInvoker) (Object) from).wildycraft$getCapabilities();
        CapabilityDispatcher target = ((CapabilityProviderInvoker) (Object) to).wildycraft$getCapabilities();
        if (source != null && target != null) {
            target.deserializeNBT(source.serializeNBT());
        }
    }

    public static ScytheCrit jumpCrit(Player player, Entity target) {
        return crit(ForgeHooks.getCriticalHit(player, target, true, ScytheCrit.JUMP_MULTIPLIER));
    }

    /** Reads what {@code ForgeHooks#getCriticalHit} returns: the event if the hit is a crit, otherwise null. */
    public static ScytheCrit crit(@Nullable CriticalHitEvent event) {
        return event == null ? ScytheCrit.NONE : new ScytheCrit(true, event.getDamageModifier());
    }

    /** Forge has none, so this is Apothic Attributes' own, which its tooltips and attribute screen format. */
    public static Attribute createPercentageAttribute(String descriptionId, double defaultValue, double min, double max) {
        return new PercentBasedAttribute(descriptionId, defaultValue, min, max).setSyncable(true);
    }

    @Nullable
    public static Entity[] parts(LivingEntity entity) {
        return entity.isMultipartEntity() ? entity.getParts() : null;
    }
}
