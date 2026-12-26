package io.github.ike2117.wildycraft.world.boat.platform.forge;

import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.material.FluidState;

/** What Forge decides about boats. */
public final class BoatPlatformImpl {
    private BoatPlatformImpl() {
    }

    public static boolean floatsOn(Boat boat, FluidState fluid) {
        return boat.canBoatInFluid(fluid);
    }
}
