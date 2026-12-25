package io.github.ike2117.wildycraft.world.carver;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarverDebugSettings;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;

/** How rare a 1.6.4 carver's start chunks are (one in {@code rarity}) and what it cuts through. */
public final class ClassicCarverConfig extends CarverConfiguration {
    private static final int MAX_RARITY = 100_000;
    static final Codec<ClassicCarverConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, MAX_RARITY).fieldOf("rarity").forGetter(ClassicCarverConfig::rarity),
            RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("replaceable").forGetter(config -> config.replaceable)
    ).apply(instance, ClassicCarverConfig::new));

    private final int rarity;

    /** The vanilla settings go unused: 1.6.4's heights, sizes and lava level are part of the algorithm. */
    private ClassicCarverConfig(int rarity, HolderSet<Block> replaceable) {
        super(1.0F, ConstantHeight.of(VerticalAnchor.bottom()), ConstantFloat.of(1.0F), VerticalAnchor.bottom(),
                CarverDebugSettings.DEFAULT, replaceable);
        this.rarity = rarity;
    }

    int rarity() {
        return rarity;
    }
}
