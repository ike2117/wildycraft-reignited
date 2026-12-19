package io.github.ike2117.wildycraft.entity;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** Elements of the eight ported Wildycraft spell blast projectiles. */
public enum SpellElement {
    FIRE("magic_blast", "textures/entity/fire_blast.png", ModItems.FIRE_RUNE, ModEntities.MAGIC_BLAST, ParticleTypes.LAVA),
    ICE("ice_blast", "textures/entity/water_blast.png", ModItems.WATER_RUNE, ModEntities.ICE_BLAST, ParticleTypes.ITEM_SNOWBALL),
    AIR("air_blast", "textures/entity/air_blast.png", ModItems.AIR_RUNE, ModEntities.AIR_BLAST, ParticleTypes.ENCHANT),
    EARTH("earth_blast", "textures/entity/earth_blast.png", ModItems.EARTH_RUNE, ModEntities.EARTH_BLAST, ParticleTypes.MYCELIUM),
    WEAKEN("weaken_blast", "textures/entity/weaken_blast.png", ModItems.BODY_RUNE, ModEntities.WEAKEN_BLAST, ParticleTypes.SPLASH),
    DEATH("death_blast", "textures/entity/death_blast.png", ModItems.DEATH_RUNE, ModEntities.DEATH_BLAST, ParticleTypes.SMOKE),
    POLYPORE("polypore_blast", "textures/entity/polypore_blast.png", ModItems.FIRE_RUNE, ModEntities.POLYPORE_BLAST, ParticleTypes.ITEM_SLIME),
    BLOOD("blood_blast", "textures/entity/fire_blast.png", ModItems.BLOOD_RUNE, ModEntities.BLOOD_BLAST, ParticleTypes.CRIT);

    private final String entityId;
    //? if >=1.21.11 {
    private final Identifier texture;
    //?} else {
    /*private final ResourceLocation texture;
    *///?}
    private final Supplier<? extends Item> pickupRune;
    private final Supplier<EntityType<SpellBlastEntity>> entityType;
    private final ParticleOptions trailParticle;

    SpellElement(String entityId, String texturePath, Supplier<? extends Item> pickupRune,
                 Supplier<EntityType<SpellBlastEntity>> entityType, ParticleOptions trailParticle) {
        this.entityId = entityId;
        this.texture = WildycraftMod.id(texturePath);
        this.pickupRune = pickupRune;
        this.entityType = entityType;
        this.trailParticle = trailParticle;
    }

    public String entityId() {
        return entityId;
    }

    //? if >=1.21.11 {
    public Identifier texture() {
        return texture;
    }
    //?} else {
    /*public ResourceLocation texture() {
        return texture;
    }
    *///?}

    public Item pickupRune() {
        return pickupRune.get();
    }

    public EntityType<SpellBlastEntity> entityType() {
        return entityType.get();
    }

    public ParticleOptions trailParticle() {
        return trailParticle;
    }
}
