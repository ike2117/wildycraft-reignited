package io.github.ike2117.wildycraft.fabric;

import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.platform.CreativeTabContents;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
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

    @Override
    public <T extends AbstractContainerMenu> Supplier<MenuType<T>> registerMenuType(String path, MenuFactory<T> factory) {
        MenuType<T> type = Registry.register(BuiltInRegistries.MENU, WildycraftMod.id(path), createMenuType(factory));
        return () -> type;
    }

    /**
     * Vanilla's menu type constructor and its factory interface are private, and Fabric API is not there to expose them,
     * so the menu type is built reflectively with a proxy of the factory interface.
     */
    @SuppressWarnings("unchecked")
    private static <T extends AbstractContainerMenu> MenuType<T> createMenuType(MenuFactory<T> factory) {
        try {
            Class<?> supplierType = Arrays.stream(MenuType.class.getDeclaredClasses())
                    .filter(Class::isInterface)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("MenuType has no menu supplier interface"));
            Object supplier = Proxy.newProxyInstance(supplierType.getClassLoader(), new Class<?>[] {supplierType},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "equals" -> proxy == args[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "toString" -> "MenuSupplier[" + factory + "]";
                        default -> factory.create((Integer) args[0], (Inventory) args[1]);
                    });
            Constructor<?> constructor = MenuType.class.getDeclaredConstructors()[0];
            constructor.setAccessible(true);
            return (MenuType<T>) constructor.newInstance(supplier, FeatureFlags.VANILLA_SET);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create a menu type", e);
        }
    }

    @Override
    public <T extends Mob> Item createSpawnEgg(Supplier<? extends EntityType<T>> type, int primaryColor, int secondaryColor,
                                               Item.Properties properties) {
        //? if >=26.1 {
        return new SpawnEggItem(properties.spawnEgg(type.get()));
        //?} else {
        /*return new SpawnEggItem(type.get(), primaryColor, secondaryColor, properties);
        *///?}
    }

    @Override
    @SafeVarargs
    public final <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntityType(String path,
            BlockEntityFactory<T> factory, Supplier<? extends Block>... blocks) {
        Set<Block> validBlocks = Arrays.stream(blocks).map(Supplier::get).collect(Collectors.toUnmodifiableSet());
        BlockEntityType<T> type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, WildycraftMod.id(path),
                createBlockEntityType(factory, validBlocks));
        return () -> type;
    }

    /**
     * The block entity supplier interface is private on Fabric (from 1.21.2 the type constructor is too), and Fabric API
     * is not there to widen them, so the type is built reflectively with a proxy of the supplier interface. Members
     * are found by signature, as their names are obfuscated at runtime.
     */
    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(BlockEntityFactory<T> factory,
                                                                                    Set<Block> validBlocks) {
        try {
            Class<?> supplierType = Arrays.stream(BlockEntityType.class.getDeclaredClasses())
                    .filter(Class::isInterface)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("BlockEntityType has no block entity supplier interface"));
            Object supplier = Proxy.newProxyInstance(supplierType.getClassLoader(), new Class<?>[] {supplierType},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "equals" -> proxy == args[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "toString" -> "BlockEntitySupplier[" + factory + "]";
                        default -> factory.create((net.minecraft.core.BlockPos) args[0],
                                (net.minecraft.world.level.block.state.BlockState) args[1]);
                    });
            //? if >=26.1 {
            Constructor<?> constructor = Arrays.stream(BlockEntityType.class.getDeclaredConstructors())
                    .filter(candidate -> candidate.getParameterCount() == 2
                            && candidate.getParameterTypes()[1] == Set.class)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("BlockEntityType has no (supplier, blocks) constructor"));
            constructor.setAccessible(true);
            return (BlockEntityType<T>) constructor.newInstance(supplier, validBlocks);
            //?} else {
            /*java.lang.reflect.Method of = Arrays.stream(BlockEntityType.Builder.class.getDeclaredMethods())
                    .filter(candidate -> java.lang.reflect.Modifier.isStatic(candidate.getModifiers())
                            && candidate.getParameterCount() == 2 && candidate.getParameterTypes()[0] == supplierType
                            && candidate.getParameterTypes()[1] == Block[].class)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("BlockEntityType.Builder has no of(supplier, blocks)"));
            BlockEntityType.Builder<T> builder = (BlockEntityType.Builder<T>) of.invoke(null, supplier,
                    validBlocks.toArray(Block[]::new));
            return builder.build(null);
            *///?}
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create a block entity type", e);
        }
    }

    @Override
    public WildyPlayerState playerState(Player player) {
        return ((PlayerStateHolder) player).wildycraft$playerState();
    }

    @Override
    public void sendToPlayer(ServerPlayer target, RsInventorySyncPayload payload) {
        FabricNetworking.sendToPlayer(target, payload);
    }

    @Override
    public void sendToTrackingAndSelf(ServerPlayer player, RsInventorySyncPayload payload) {
        FabricNetworking.sendToTrackingAndSelf(player, payload);
    }

    @Override
    public void sendOpenRsInventory() {
        FabricClientNetworking.sendOpenRsInventory();
    }

    @Override
    //? if >=1.21 {
    public void registerBiomeSource(com.mojang.serialization.MapCodec<? extends BiomeSource> codec) {
    //?} else {
    /*public void registerBiomeSource(com.mojang.serialization.Codec<? extends BiomeSource> codec) {
    *///?}
        Registry.register(BuiltInRegistries.BIOME_SOURCE, WildycraftMod.id("gielinor"), codec);
    }

    @Override
    //? if >=1.21 {
    public void registerChunkGenerator(com.mojang.serialization.MapCodec<? extends ChunkGenerator> codec) {
    //?} else {
    /*public void registerChunkGenerator(com.mojang.serialization.Codec<? extends ChunkGenerator> codec) {
    *///?}
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, WildycraftMod.id("gielinor"), codec);
    }
}
