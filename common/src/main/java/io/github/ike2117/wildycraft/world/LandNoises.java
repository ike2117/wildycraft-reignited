package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.DensityFunction;

/** The noises that decide which land is where, before anything bends them. The last three are the overworld's own. */
record LandNoises(DensityFunction temperature, DensityFunction humidity, DensityFunction continents, DensityFunction erosion,
                  DensityFunction ridges) {
    static final Codec<LandNoises> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("temperature").forGetter(LandNoises::temperature),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("humidity").forGetter(LandNoises::humidity),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("continents").forGetter(LandNoises::continents),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("erosion").forGetter(LandNoises::erosion),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("ridges").forGetter(LandNoises::ridges)
    ).apply(instance, LandNoises::new));

    LandNoises mapAll(DensityFunction.Visitor visitor) {
        return new LandNoises(temperature.mapAll(visitor), humidity.mapAll(visitor), continents.mapAll(visitor), erosion.mapAll(visitor),
                ridges.mapAll(visitor));
    }
}
