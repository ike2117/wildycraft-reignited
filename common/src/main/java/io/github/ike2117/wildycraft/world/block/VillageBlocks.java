package io.github.ike2117.wildycraft.world.block;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.mixin.FireBlockInvoker;
import io.github.ike2117.wildycraft.prayer.WoodenAltars;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/**
 * What Gielinor's villages are built with besides vanilla's blocks: Star Windows, and Timbered Plaster in every wood of vanilla's and in
 * Gielinor's own. Players can craft all of it. Planks of other mods make the oak plaster ({@link OtherPlanksTimberedPlasterRecipe}), unless
 * something else gives them one. {@code tools/gielinor/village_blocks.py} lists the same blocks and writes their models, recipes and loot.
 */
public final class VillageBlocks {
    /** How many blocks one crafting makes, also in {@code village_blocks.py}. */
    static final int PLASTER_PER_CRAFT = 4;
    /** How easily fire lights the plaster and eats it: as planks. */
    private static final int CATCHES = 5;
    private static final int BURNS_AWAY = 20;
    private static final String OAK = "oak";

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.RECIPE_SERIALIZER);

    public static final RegistrySupplier<Block> STAR_WINDOW = window("star_window", MapColor.STONE);
    public static final RegistrySupplier<Block> SANDSTONE_STAR_WINDOW = window("sandstone_star_window", MapColor.SAND);
    /** By the name of their wood, in the order of the creative tab. */
    private static final Map<String, RegistrySupplier<Block>> TIMBERED_PLASTERS = plasters();

    private VillageBlocks() {
    }

    private static Map<String, RegistrySupplier<Block>> plasters() {
        Map<String, Supplier<Block>> planks = new LinkedHashMap<>();
        planks.put(OAK, () -> Blocks.OAK_PLANKS);
        planks.putAll(WoodenAltars.planks());
        Map<String, RegistrySupplier<Block>> plasters = new LinkedHashMap<>();
        planks.forEach((wood, of) -> plasters.put(wood, add(wood + "_timbered_plaster", properties -> plaster(of.get(), properties))));
        return Collections.unmodifiableMap(plasters);
    }

    public static void register() {
        SERIALIZERS.register("timbered_plaster_of_other_planks", () -> OtherPlanksTimberedPlasterRecipe.SERIALIZER);
        BLOCKS.register();
        ITEMS.register();
        SERIALIZERS.register();
    }

    /** Timbered Plaster of vanilla's and Gielinor's woods, by the name of the wood. */
    public static Map<String, RegistrySupplier<Block>> timberedPlasters() {
        return TIMBERED_PLASTERS;
    }

    static Block oakTimberedPlaster() {
        return Objects.requireNonNull(TIMBERED_PLASTERS.get(OAK), "oak timbered plaster").get();
    }

    /** Timbered Plaster of some planks, which sounds, burns and looks on maps as they do. The properties are new ones, with the block's key if it needs one. */
    public static Block plaster(Block planks, BlockBehaviour.Properties properties) {
        BlockBehaviour.Properties own = properties.mapColor(planks.defaultMapColor()).sound(planks.defaultBlockState().getSoundType())
                .instrument(NoteBlockInstrument.BASS).strength(2, 3);
        return new TimberedPlasterBlock(planks.defaultBlockState().ignitedByLava() ? own.ignitedByLava() : own);
    }

    /** Once all is registered. Those that Every Compat makes of other mods' woods burn as well, if their planks do. */
    static void letFireBurn(FireBlockInvoker fire) {
        BuiltInRegistries.BLOCK.stream().filter(TimberedPlasterBlock.class::isInstance).filter(block -> block.defaultBlockState().ignitedByLava())
                .forEach(block -> fire.wildycraft$setFlammable(block, CATCHES, BURNS_AWAY));
    }

    private static RegistrySupplier<Block> window(String id, MapColor frame) {
        return add(id, properties -> new StarWindowBlock(properties
                .mapColor(frame).instrument(NoteBlockInstrument.HAT).sound(SoundType.GLASS).strength(1.5F, 4).noOcclusion()));
    }

    private static RegistrySupplier<Block> add(String id, Function<BlockBehaviour.Properties, Block> kind) {
        RegistrySupplier<Block> block = BLOCKS.register(id, () -> {
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
            //? if >=26.1
            properties.setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
            return kind.apply(properties);
        });
        RegistrySupplier<Item> item = ITEMS.register(id, () -> {
            Item.Properties properties = new Item.Properties();
            //? if >=26.1
            properties.setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(id))).useBlockDescriptionPrefix();
            return new BlockItem(block.get(), properties);
        });
        CreativeTabRegistry.appendStack(CreativeModeTabs.BUILDING_BLOCKS, () -> new ItemStack(item.get()));
        return block;
    }
}
