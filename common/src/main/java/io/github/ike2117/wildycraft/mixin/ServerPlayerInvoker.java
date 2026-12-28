package io.github.ike2117.wildycraft.mixin;

//? if >=1.21 {
import java.util.Optional;
//?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.core.BlockPos;
*///?}
//? if >=1.21 {
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * The game's look for a place beside a bed or an anchor. Invariant (1.21.1 and 26.1.2): this reads nothing but the blocks around
 * it, while the public method that calls it goes on to the world's spawn if there is none, and loads the chunks there.
 * What it finds is a {@link RespawnPosAngleAccessor}.
 */
@Mixin(ServerPlayer.class)
public interface ServerPlayerInvoker {
//?}
    //? if >=26.1 {
    @Invoker("findRespawnAndUseSpawnBlock")
    static Optional<?> wildycraft$findRespawn(ServerLevel level, ServerPlayer.RespawnConfig config, boolean useCharge) {
        throw new AssertionError("ServerPlayerInvoker was not applied");
    }
    //?} elif >=1.21 {
    /*@Invoker("findRespawnAndUseSpawnBlock")
    static Optional<?> wildycraft$findRespawn(ServerLevel level, BlockPos block, float angle, boolean forced, boolean keepCharge) {
        throw new AssertionError("ServerPlayerInvoker was not applied");
    }
    *///?}
//? if >=1.21 {
}
//?}
