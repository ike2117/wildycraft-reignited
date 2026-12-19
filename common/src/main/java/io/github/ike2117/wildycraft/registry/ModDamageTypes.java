package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Damage types of the Runescape inventory, defined in {@code data/wildycraft/damage_type}: the Ring of Recoil's
 * reflected damage ({@code Wildycraft.causeRecoilDamage}) and the Vengeance spell of stage 9
 * ({@code causeVengeanceDamage}). Neither reflects again.
 */
public final class ModDamageTypes {
    public static final ResourceKey<DamageType> RECOIL = key("recoil");
    public static final ResourceKey<DamageType> VENGEANCE = key("vengeance");

    public static final ResourceKey<DamageType> TAINT = key("taint");
    /**
     * Dragonfire breath ({@code Wildycraft.causeDragonfireDamage}): bypasses armor, and players also suffer the random
     * burns of {@code AccessoryCombatHandler#defend} unless an Anti-Dragon Shield and Fire Resistance both protect them.
     */
    public static final ResourceKey<DamageType> DRAGONFIRE = key("dragonfire");

    public static DamageSource dragonfire(Level level) {
        return source(level, DRAGONFIRE);
    }

    public static DamageSource taint(Level level) {
        return source(level, TAINT);
    }

    private ModDamageTypes() {
    }

    /** Recoil damage dealt back to the attacker of a player wearing a Ring of Recoil. */
    public static DamageSource recoil(Level level) {
        return source(level, RECOIL);
    }

    public static DamageSource vengeance(Level level) {
        return source(level, VENGEANCE);
    }

    /** Whether damage is itself reflected, so a reflecting item must not reflect it again. */
    public static boolean isReflected(DamageSource source) {
        return source.is(RECOIL) || source.is(VENGEANCE);
    }

    private static DamageSource source(Level level, ResourceKey<DamageType> key) {
        //? if >=1.21.2 {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(key));
        //?} else {
        /*return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
        *///?}
    }

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, WildycraftMod.id(path));
    }
}
