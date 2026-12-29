package io.github.ike2117.wildycraft.mixin;

//? if >=1.21 {
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What {@link ServerPlayerInvoker} finds. Invariant (1.21.1 and 26.1.2): a private record of the place and where to look from there. */
@Mixin(targets = "net.minecraft.server.level.ServerPlayer$RespawnPosAngle")
public interface RespawnPosAngleAccessor {
    @Accessor("position")
    Vec3 wildycraft$position();
}
//?}
