package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.monster.Creeper;

public final class TopHatCreeperEntity extends Creeper {
    public TopHatCreeperEntity(EntityType<? extends TopHatCreeperEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Creeper.createAttributes().add(Attributes.MAX_HEALTH, 40);
    }

    @Override
    //? if >=1.21 {
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
    //?} else {
    /*protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        ServerLevel level = (ServerLevel) level();
    *///?}
        if (random.nextInt(100) == 0) {
            //? if >=1.21.2 {
            spawnAtLocation(level, ModItems.TOP_HAT.get());
            //?} else {
            /*spawnAtLocation(ModItems.TOP_HAT.get());
            *///?}
        }
    }

}
