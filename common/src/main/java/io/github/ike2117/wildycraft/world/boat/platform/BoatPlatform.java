package io.github.ike2117.wildycraft.world.boat.platform;

//? if <26.1 {
/*import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.material.FluidState;

/^* What the loaders decide about boats. From 26.1 on vanilla's own items ask them. ^/
public final class BoatPlatform {
    private BoatPlatform() {
    }

    /^* Whether a boat can be on some fluid. Mods can allow it on theirs, which are no water to vanilla. ^/
    @ExpectPlatform
    public static boolean floatsOn(Boat boat, FluidState fluid) {
        throw new AssertionError("Replaced by the platform implementation");
    }
}
*///?}
