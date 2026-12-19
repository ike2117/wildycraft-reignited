package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.platform.CreativeTabContents;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.DeferredRegister;

public final class ForgePlatformServices implements PlatformServices {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, WildycraftMod.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, WildycraftMod.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, WildycraftMod.MOD_ID);
    private static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, WildycraftMod.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, WildycraftMod.MOD_ID);
    private static final CreativeTabContents CREATIVE_TAB_CONTENTS = new CreativeTabContents();

    /** Hooks the deferred registers and creative tab listener to the mod event bus once common init has run. */
    static void registerModBusListeners(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        modEventBus.addListener(ForgePlatformServices::buildCreativeTabContents);
    }

    private static void buildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        for (Supplier<? extends ItemLike> item : CREATIVE_TAB_CONTENTS.get(event.getTabKey())) {
            event.accept(item.get());
        }
    }

    @Override
    public String loaderName() {
        return "Forge";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public <T extends Block> Supplier<T> registerBlock(String path, Supplier<T> factory) {
        return BLOCKS.register(path, factory);
    }

    @Override
    public <T extends Item> Supplier<T> registerItem(String path, Supplier<T> factory) {
        return ITEMS.register(path, factory);
    }

    @Override
    public <T extends Entity> Supplier<EntityType<T>> registerEntityType(String path, Supplier<EntityType<T>> factory) {
        return ENTITY_TYPES.register(path, factory);
    }

    @Override
    public Supplier<MobEffect> registerMobEffect(String path, Supplier<? extends MobEffect> factory) {
        return MOB_EFFECTS.register(path, factory);
    }

    @Override
    public <T extends RecipeSerializer<?>> Supplier<T> registerRecipeSerializer(String path, Supplier<T> factory) {
        return RECIPE_SERIALIZERS.register(path, factory);
    }

    @Override
    public Block createGielinorSoil(BlockBehaviour.Properties properties) {
        return new ForgeGielinorSoilBlock(properties);
    }

    @Override
    public GielinorFarmlandBlock createGielinorFarmland(BlockBehaviour.Properties properties) {
        return new ForgeGielinorFarmlandBlock(properties);
    }

    @Override
    public void addToCreativeTab(ResourceKey<CreativeModeTab> tabKey, Supplier<? extends ItemLike> item) {
        CREATIVE_TAB_CONTENTS.add(tabKey, item);
    }
}
