package io.github.ike2117.wildycraft.forge;

import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import com.mojang.serialization.Codec;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import io.github.ike2117.wildycraft.platform.CreativeTabContents;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.platform.MobRegistrations;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.Supplier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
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
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.DeferredRegister;

public final class ForgePlatformServices implements PlatformServices {
    private static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, WildycraftMod.MOD_ID);
    private static final DeferredRegister<Codec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, WildycraftMod.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, WildycraftMod.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, WildycraftMod.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, WildycraftMod.MOD_ID);
    private static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, WildycraftMod.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, WildycraftMod.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, WildycraftMod.MOD_ID);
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
        BLOCK_ENTITY_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        modEventBus.addListener(ForgePlatformServices::buildCreativeTabContents);
        modEventBus.addListener(ForgePlatformServices::createEntityAttributes);
        modEventBus.addListener(ForgePlatformServices::registerSpawnPlacements);
    }

    private static void createEntityAttributes(EntityAttributeCreationEvent event) {
        for (MobRegistrations.AttributeEntry entry : MobRegistrations.attributes()) {
            event.put(entry.type().get(), entry.build());
        }
    }

    private static void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        for (MobRegistrations.SpawnPlacementEntry<?> entry : MobRegistrations.spawnPlacements()) {
            registerSpawnPlacement(event, entry);
        }
    }

    private static <T extends Mob> void registerSpawnPlacement(SpawnPlacementRegisterEvent event,
                                                               MobRegistrations.SpawnPlacementEntry<T> entry) {
        event.register(entry.type().get(), entry.kind().vanilla(), entry.heightmap(), entry.predicate(),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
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
    public <T extends Mob> Item createSpawnEgg(Supplier<? extends EntityType<T>> type, int primaryColor, int secondaryColor,
                                               Item.Properties properties) {
        return new ForgeSpawnEggItem(type, primaryColor, secondaryColor, properties);
    }

    @Override
    @SafeVarargs
    public final <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntityType(String path,
            BlockEntityFactory<T> factory, Supplier<? extends Block>... blocks) {
        return BLOCK_ENTITY_TYPES.register(path, () -> BlockEntityType.Builder.<T>of(factory::create,
                Arrays.stream(blocks).map(Supplier::get).toArray(Block[]::new)).build(null));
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

    @Override
    public <T extends AbstractContainerMenu> Supplier<MenuType<T>> registerMenuType(String path, MenuFactory<T> factory) {
        return MENU_TYPES.register(path, () -> IForgeMenuType.create((containerId, inventory, data) -> factory.create(containerId, inventory)));
    }

    @Override
    public WildyPlayerState playerState(Player player) {
        return ForgePlayerEvents.get(player);
    }

    @Override
    public void sendToPlayer(ServerPlayer target, RsInventorySyncPayload payload) {
        ForgeNetworking.sendToPlayer(target, payload);
    }

    @Override
    public void sendToTrackingAndSelf(ServerPlayer player, RsInventorySyncPayload payload) {
        ForgeNetworking.sendToTrackingAndSelf(player, payload);
    }

    @Override
    public void sendOpenRsInventory() {
        ForgeNetworking.sendOpenRsInventory();
    }

    @Override
    public void registerBiomeSource(Codec<? extends BiomeSource> codec) {
        BIOME_SOURCES.register("gielinor", () -> codec);
    }

    @Override
    public void registerChunkGenerator(Codec<? extends ChunkGenerator> codec) {
        CHUNK_GENERATORS.register("gielinor", () -> codec);
    }
}
