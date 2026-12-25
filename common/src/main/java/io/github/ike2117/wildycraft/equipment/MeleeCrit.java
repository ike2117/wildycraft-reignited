package io.github.ike2117.wildycraft.equipment;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.platform.EquipmentPlatform;
//? if >=1.21 {
import net.minecraft.core.Holder;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

/**
 * The melee crit chance attribute ({@code wildycraft:melee_crit_chance}), a fraction of 1 that armor carries.
 *
 * <p>Apothic Attributes rolls its own crit chance for all of a player's damage, arrows and spells included, so armor
 * does not carry that one. {@link io.github.ike2117.wildycraft.prayer.PrayerCombat} copies this attribute onto
 * Apothic's and takes the copy away while damage that is not a melee weapon hit is rolled.
 *
 * <p>Players get the attribute through NeoForge's and Forge's EntityAttributeModificationEvent.
 */
public final class MeleeCrit {
    public static final String ATTRIBUTE_KEY = "attribute.name.wildycraft.melee_crit_chance";
    /** Apothic's limit for its crit chance. */
    private static final double MAX_CHANCE = 10.0;

    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ATTRIBUTE);
    /** Synced so that Apothic's attribute screen can list it. */
    private static final RegistrySupplier<Attribute> MELEE_CRIT_CHANCE = ATTRIBUTES.register("melee_crit_chance",
            () -> EquipmentPlatform.createPercentageAttribute(ATTRIBUTE_KEY, 0.0, 0.0, MAX_CHANCE));

    private MeleeCrit() {
    }

    public static void register() {
        ATTRIBUTES.register();
    }

    //? if >=1.21 {
    /** The registry holder of the attribute, as attribute maps and modifiers key it. */
    public static Holder<Attribute> attribute() {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(MELEE_CRIT_CHANCE.get());
    }
    //?} else {
    /*/^* The attribute itself, as 1.20.1 attribute maps key it. ^/
    public static Attribute attribute() {
        return MELEE_CRIT_CHANCE.get();
    }
    *///?}

    /** An entity's melee crit chance, or 0 if it has no such attribute. Allocation-free. */
    public static double value(LivingEntity entity) {
        AttributeInstance instance = entity.getAttribute(attribute());
        return instance == null ? 0.0 : instance.getValue();
    }

    /** Whether the attribute is registered under its expected id. */
    public static boolean isRegistered() {
        return BuiltInRegistries.ATTRIBUTE.containsKey(WildycraftMod.id("melee_crit_chance"));
    }
}
