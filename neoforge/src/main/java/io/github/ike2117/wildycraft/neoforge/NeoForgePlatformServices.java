package io.github.ike2117.wildycraft.neoforge;

import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import com.mojang.serialization.MapCodec;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.network.OpenRsInventoryPayload;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import io.github.ike2117.wildycraft.platform.CreativeTabContents;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
//? if >=1.20.5 && <1.21.2 {
/*import net.minecraft.world.item.ArmorMaterial;
*///?}
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NeoForgePlatformServices implements PlatformServices {
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, WildycraftMod.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, WildycraftMod.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, WildycraftMod.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, WildycraftMod.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, WildycraftMod.MOD_ID);
    //? if >=1.20.5 && <1.21.2 {
    /*private static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, WildycraftMod.MOD_ID);
    *///?}
    private static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, WildycraftMod.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, WildycraftMod.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, WildycraftMod.MOD_ID);
    private static final CreativeTabContents CREATIVE_TAB_CONTENTS = new CreativeTabContents();

    /** Hooks the deferred registers and creative tab listener to the mod event bus once common init has run. */
    static void registerModBusListeners(IEventBus modEventBus) {
        BIOME_SOURCES.register(modEventBus);
        CHUNK_GENERATORS.register(modEventBus);
        BLOCKS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        //? if >=1.20.5 && <1.21.2 {
        /*ARMOR_MATERIALS.register(modEventBus);
        *///?}
        RECIPE_SERIALIZERS.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        modEventBus.addListener(NeoForgePlatformServices::buildCreativeTabContents);
    }

    private static void buildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        for (Supplier<? extends ItemLike> item : CREATIVE_TAB_CONTENTS.get(event.getTabKey())) {
            event.accept(item.get());
        }
    }

    @Override
    public String loaderName() {
        return "NeoForge";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        //? if >=26.1 {
        return !FMLLoader.getCurrent().isProduction();
        //?} else {
        /*return !FMLLoader.isProduction();
        *///?}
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

    //? if >=1.20.5 && <1.21.2 {
    /*@Override
    public Holder<ArmorMaterial> registerArmorMaterial(String path, Supplier<ArmorMaterial> factory) {
        return ARMOR_MATERIALS.register(path, factory);
    }
    *///?}

    @Override
    public Holder<MobEffect> registerMobEffect(String path, Supplier<? extends MobEffect> factory) {
        return MOB_EFFECTS.register(path, factory);
    }

    @Override
    public <T extends RecipeSerializer<?>> Supplier<T> registerRecipeSerializer(String path, Supplier<T> factory) {
        return RECIPE_SERIALIZERS.register(path, factory);
    }

    @Override
    public Block createGielinorSoil(BlockBehaviour.Properties properties) {
        return new NeoForgeGielinorSoilBlock(properties);
    }

    @Override
    public GielinorFarmlandBlock createGielinorFarmland(BlockBehaviour.Properties properties) {
        //? if <26.1 {
        /*return new NeoForgeGielinorFarmlandBlock(properties);
        *///?} else {
        return new GielinorFarmlandBlock(properties);
        //?}
    }

    @Override
    public void addToCreativeTab(ResourceKey<CreativeModeTab> tabKey, Supplier<? extends ItemLike> item) {
        CREATIVE_TAB_CONTENTS.add(tabKey, item);
    }

    @Override
    public <T extends AbstractContainerMenu> Supplier<MenuType<T>> registerMenuType(String path, MenuFactory<T> factory) {
        return MENU_TYPES.register(path, () -> IMenuTypeExtension.create((containerId, inventory, data) -> factory.create(containerId, inventory)));
    }

    @Override
    public WildyPlayerState playerState(Player player) {
        return NeoForgePlayerEvents.get(player);
    }

    @Override
    public void sendToPlayer(ServerPlayer target, RsInventorySyncPayload payload) {
        NeoForgePlayerEvents.sendToPlayer(target, payload);
    }

    @Override
    public void sendToTrackingAndSelf(ServerPlayer player, RsInventorySyncPayload payload) {
        NeoForgePlayerEvents.sendToTrackingAndSelf(player, payload);
    }

    @Override
    public void sendOpenRsInventory() {
        //? if >=26.1 {
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(OpenRsInventoryPayload.INSTANCE);
        //?} else {
        /*net.neoforged.neoforge.network.PacketDistributor.sendToServer(OpenRsInventoryPayload.INSTANCE);
        *///?}
    }

    @Override
    public void registerBiomeSource(MapCodec<? extends BiomeSource> codec) {
        BIOME_SOURCES.register("gielinor", () -> codec);
    }

    @Override
    public void registerChunkGenerator(MapCodec<? extends ChunkGenerator> codec) {
        CHUNK_GENERATORS.register("gielinor", () -> codec);
    }
}
