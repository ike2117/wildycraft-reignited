package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.platform.CreativeTabContents;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
//? if >=1.20.5 {
import net.minecraft.core.Holder;
//?}
//? if >=1.20.5 && <1.21.2 {
/*import net.minecraft.world.item.ArmorMaterial;
*///?}
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class FabricPlatformServices implements PlatformServices {
    /** Read by {@code CreativeModeTabMixin} when a tab builds its contents. */
    public static final CreativeTabContents CREATIVE_TAB_CONTENTS = new CreativeTabContents();

    @Override
    public String loaderName() {
        return "Fabric";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public <T extends Block> Supplier<T> registerBlock(String path, Supplier<T> factory) {
        T block = Registry.register(BuiltInRegistries.BLOCK, WildycraftMod.id(path), factory.get());
        if (!FabricApiCompat.providesLateRegistration()) {
            // What Blocks' static initializer does for vanilla blocks, which were registered before ours.
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                Block.BLOCK_STATE_REGISTRY.add(state);
                state.initCache();
            }
        }
        return () -> block;
    }

    @Override
    public <T extends Item> Supplier<T> registerItem(String path, Supplier<T> factory) {
        T item = Registry.register(BuiltInRegistries.ITEM, WildycraftMod.id(path), factory.get());
        if (item instanceof BlockItem blockItem && !FabricApiCompat.providesLateRegistration()) {
            // What Items.registerBlock does for vanilla block items.
            blockItem.registerBlocks(Item.BY_BLOCK, item);
        }
        return () -> item;
    }

    @Override
    public <T extends Entity> Supplier<EntityType<T>> registerEntityType(String path, Supplier<EntityType<T>> factory) {
        EntityType<T> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, WildycraftMod.id(path), factory.get());
        return () -> type;
    }

    //? if >=1.20.5 && <1.21.2 {
    /*@Override
    public Holder<ArmorMaterial> registerArmorMaterial(String path, Supplier<ArmorMaterial> factory) {
        return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, WildycraftMod.id(path), factory.get());
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    public Holder<MobEffect> registerMobEffect(String path, Supplier<? extends MobEffect> factory) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, WildycraftMod.id(path), factory.get());
    }
    //?} else {
    /*@Override
    public Supplier<MobEffect> registerMobEffect(String path, Supplier<? extends MobEffect> factory) {
        MobEffect effect = Registry.register(BuiltInRegistries.MOB_EFFECT, WildycraftMod.id(path), factory.get());
        return () -> effect;
    }
    *///?}

    @Override
    public <T extends RecipeSerializer<?>> Supplier<T> registerRecipeSerializer(String path, Supplier<T> factory) {
        T serializer = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, WildycraftMod.id(path), factory.get());
        return () -> serializer;
    }

    @Override
    public void addToCreativeTab(ResourceKey<CreativeModeTab> tabKey, Supplier<? extends ItemLike> item) {
        CREATIVE_TAB_CONTENTS.add(tabKey, item);
    }
}
