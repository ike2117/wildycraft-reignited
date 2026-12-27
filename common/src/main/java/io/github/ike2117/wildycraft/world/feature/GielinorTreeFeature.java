package io.github.ike2117.wildycraft.world.feature;

import com.mojang.serialization.Codec;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** One tree of a kind that the data files name. */
public final class GielinorTreeFeature extends Feature<GielinorTreeFeature.Config> {
    record Config(GielinorTree kind) implements FeatureConfiguration {
        private static final Codec<Config> CODEC = GielinorTree.CODEC.fieldOf("kind").xmap(Config::new, Config::kind).codec();
    }

    public GielinorTreeFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        return context.config().kind().grow(context.level(), context.random(), context.origin());
    }
}
