package io.github.ike2117.wildycraft.platform;

import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?} else {
/*import com.mojang.serialization.Codec;
*///?}
import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import java.nio.file.Path;
import java.util.ServiceLoader;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
//? if >=1.20.5 {
import net.minecraft.core.Holder;
//?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.20.5 && <1.21.2 {
/*import net.minecraft.world.item.ArmorMaterial;
*///?}
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public interface PlatformServices {
    PlatformServices INSTANCE = ServiceLoader.load(PlatformServices.class)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No PlatformServices implementation found"));

    String loaderName();

    boolean isDevelopmentEnvironment();

    /** The directory holding configuration files, such as {@code wildycraft.properties}. */
    Path configDir();

    /**
     * Registers a block under the {@code wildycraft} namespace. The factory may run later (deferred registration),
     * so callers must only resolve the returned supplier once the block registry has been populated.
     */
    <T extends Block> Supplier<T> registerBlock(String path, Supplier<T> factory);

    /**
     * Registers an item under the {@code wildycraft} namespace, with the same deferral rules as {@link #registerBlock}.
     */
    <T extends Item> Supplier<T> registerItem(String path, Supplier<T> factory);

    /**
     * Registers an entity type under the {@code wildycraft} namespace, with the same deferral rules as {@link #registerBlock}.
     */
    <T extends Entity> Supplier<EntityType<T>> registerEntityType(String path, Supplier<EntityType<T>> factory);

    // 1.20.5 to 1.21.1 only: registers an armor material under the wildycraft namespace. Call it before registering
    // the items that use it; the returned holder is bound by the time items need its value.
    //? if >=1.20.5 && <1.21.2 {
    /*Holder<ArmorMaterial> registerArmorMaterial(String path, Supplier<ArmorMaterial> factory);
    *///?}

    /**
     * Registers a mob effect under the {@code wildycraft} namespace: a holder from 1.20.5, a supplier before. With deferred
     * registration the holder is bound once the mob effect registry has been populated.
     */
    //? if >=1.20.5 {
    Holder<MobEffect> registerMobEffect(String path, Supplier<? extends MobEffect> factory);
    //?} else {
    /*Supplier<MobEffect> registerMobEffect(String path, Supplier<? extends MobEffect> factory);
    *///?}

    /**
     * Registers a recipe serializer under the {@code wildycraft} namespace, with the same deferral rules as
     * {@link #registerBlock}.
     */
    <T extends RecipeSerializer<?>> Supplier<T> registerRecipeSerializer(String path, Supplier<T> factory);

    /**
     * Creates Gielinor Soil. Loaders that till blocks through {@code getToolModifiedState} return a subclass that tills
     * it into Gielinor Farmland with the extra hoe wear of {@link GielinorFarmlandBlock#damageHoe}.
     */
    default Block createGielinorSoil(BlockBehaviour.Properties properties) {
        return new Block(properties);
    }

    /**
     * Creates Gielinor Farmland. Loaders whose plants ask the soil below whether it sustains them return a subclass that
     * accepts the crops vanilla farmland accepts.
     */
    default GielinorFarmlandBlock createGielinorFarmland(BlockBehaviour.Properties properties) {
        return new GielinorFarmlandBlock(properties);
    }

    /**
     * Appends an item to the end of a creative mode tab, in call order. The supplier is only resolved while the tab's
     * contents are being built.
     */
    void addToCreativeTab(ResourceKey<CreativeModeTab> tabKey, Supplier<? extends ItemLike> item);

    /**
     * Registers a menu type under the {@code wildycraft} namespace, with the same deferral rules as {@link #registerBlock}.
     * The menu opens without extra data.
     */
    <T extends AbstractContainerMenu> Supplier<MenuType<T>> registerMenuType(String path, MenuFactory<T> factory);

    /** The Runescape inventory and Lunar timers that the loader keeps for {@code player}, on either side. */
    WildyPlayerState playerState(Player player);

    /** Sends the Runescape inventory of a player to one player. */
    void sendToPlayer(ServerPlayer target, RsInventorySyncPayload payload);

    /** Sends the Runescape inventory of {@code player} to them and to every player tracking them. */
    void sendToTrackingAndSelf(ServerPlayer player, RsInventorySyncPayload payload);

    /** Client only: asks the server to open the Runescape inventory. */
    void sendOpenRsInventory();

    /**
     * Gives a living entity type its default attributes, like 1.7.10 {@code applyEntityAttributes}. Every loader reads
     * the attributes from {@link MobRegistrations} once the entity type exists: Fabric when vanilla first asks for them,
     * Forge and NeoForge in {@code EntityAttributeCreationEvent}.
     */
    default void registerEntityAttributes(Supplier<? extends EntityType<? extends LivingEntity>> type,
                                          Supplier<AttributeSupplier.Builder> attributes) {
        MobRegistrations.addAttributes(type, attributes);
    }

    /**
     * Sets where natural spawning may place a mob and the rule it must pass. Applied by every loader from
     * {@link MobRegistrations}: Fabric in its mod initializer, Forge and NeoForge in their spawn placement events.
     * {@code predicate} is vanilla's spawn predicate, so method references such as {@code Monster::checkMonsterSpawnRules}
     * work on every Minecraft version.
     */
    default <T extends Mob> void registerSpawnPlacement(Supplier<? extends EntityType<T>> type, SpawnPlacementKind kind,
                                                       Heightmap.Types heightmap,
                                                       SpawnPlacements.SpawnPredicate<T> predicate) {
        MobRegistrations.addSpawnPlacement(type, kind, heightmap, predicate);
    }

    /**
     * Creates the spawn egg item of a mob. The colors tint the vanilla egg before 26.1; from 26.1 the item definition
     * tints it and the colors are unused. Must be called from an item factory: on Fabric and 26.1 the entity type must
     * already be registered, which {@code WildycraftMod.registerContent} ensures by registering entities first.
     */
    <T extends Mob> Item createSpawnEgg(Supplier<? extends EntityType<T>> type, int primaryColor, int secondaryColor,
                                        Item.Properties properties);

    /**
     * Registers a block entity type under the {@code wildycraft} namespace, valid for the given blocks, with the same
     * deferral rules as {@link #registerBlock}. The block suppliers are resolved when the type is created.
     */
    @SuppressWarnings("unchecked")
    <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntityType(String path, BlockEntityFactory<T> factory,
                                                                                 Supplier<? extends Block>... blocks);

    /** Creates a block entity at a position; the version-neutral form of vanilla's block entity supplier. */
    @FunctionalInterface
    interface BlockEntityFactory<T extends BlockEntity> {
        T create(BlockPos pos, BlockState state);
    }

    /** Creates a menu on either side from its container id and the opening player's inventory. */
    @FunctionalInterface
    interface MenuFactory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory inventory);
    }

    //? if >=1.21 {
    void registerBiomeSource(MapCodec<? extends BiomeSource> codec);
    //?} else {
    /*void registerBiomeSource(Codec<? extends BiomeSource> codec);
    *///?}

    //? if >=1.21 {
    void registerChunkGenerator(MapCodec<? extends ChunkGenerator> codec);
    //?} else {
    /*void registerChunkGenerator(Codec<? extends ChunkGenerator> codec);
    *///?}
}
