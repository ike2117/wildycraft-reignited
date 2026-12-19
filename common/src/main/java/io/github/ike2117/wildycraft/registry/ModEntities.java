package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entity types ported from 1.7.10 Wildycraft. */
public final class ModEntities {
    public static final Supplier<EntityType<SpellBlastEntity>> MAGIC_BLAST = blast("magic_blast", () -> SpellElement.FIRE);
    public static final Supplier<EntityType<SpellBlastEntity>> ICE_BLAST = blast("ice_blast", () -> SpellElement.ICE);
    public static final Supplier<EntityType<SpellBlastEntity>> AIR_BLAST = blast("air_blast", () -> SpellElement.AIR);
    public static final Supplier<EntityType<SpellBlastEntity>> EARTH_BLAST = blast("earth_blast", () -> SpellElement.EARTH);
    public static final Supplier<EntityType<SpellBlastEntity>> WEAKEN_BLAST = blast("weaken_blast", () -> SpellElement.WEAKEN);
    public static final Supplier<EntityType<SpellBlastEntity>> DEATH_BLAST = blast("death_blast", () -> SpellElement.DEATH);
    public static final Supplier<EntityType<SpellBlastEntity>> POLYPORE_BLAST = blast("polypore_blast", () -> SpellElement.POLYPORE);
    public static final Supplier<EntityType<SpellBlastEntity>> BLOOD_BLAST = blast("blood_blast", () -> SpellElement.BLOOD);

    private ModEntities() {
    }

    /** Loads this class, which registers its entity types. */
    public static void register() {
    }

    public static List<Supplier<EntityType<SpellBlastEntity>>> spellBlasts() {
        return List.of(MAGIC_BLAST, ICE_BLAST, AIR_BLAST, EARTH_BLAST, WEAKEN_BLAST, DEATH_BLAST, POLYPORE_BLAST, BLOOD_BLAST);
    }

    private static Supplier<EntityType<SpellBlastEntity>> blast(String path, Supplier<SpellElement> element) {
        return PlatformServices.INSTANCE.registerEntityType(path, () -> {
            EntityType.Builder<SpellBlastEntity> builder = EntityType.Builder
                    .<SpellBlastEntity>of((type, level) -> new SpellBlastEntity(type, level, element.get()), MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .noSave();
            //? if >=1.21.2 {
            return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, WildycraftMod.id(path)));
            //?} else {
            /*return builder.build(WildycraftMod.id(path).toString());
            *///?}
        });
    }
}
