package io.github.ike2117.wildycraft.neoforge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.WoodenAltars;
import io.github.ike2117.wildycraft.world.block.VillageBlocks;
import java.util.function.Supplier;
import net.mehvahdjukaar.every_compat.api.PaletteStrategies;
import net.mehvahdjukaar.every_compat.api.PaletteStrategy;
import net.mehvahdjukaar.every_compat.api.SimpleEntrySet;
import net.mehvahdjukaar.every_compat.api.SimpleModule;
import net.mehvahdjukaar.moonlight.api.resources.textures.Palette;
import net.mehvahdjukaar.moonlight.api.resources.textures.PaletteColor;
import net.mehvahdjukaar.moonlight.api.set.wood.VanillaWoodTypes;
import net.mehvahdjukaar.moonlight.api.set.wood.WoodType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
//? if <26.1 {
/*import net.minecraft.world.level.block.state.BlockBehaviour;
*///?}

/**
 * An altar, Timbered Plaster and a Star Window of the planks of each wood that another mod adds, if Every Compat is there, which finds
 * the woods and draws, names and registers what is made of them. Only that mod loads this class. Without it, or for planks that it does not
 * know as a wood, the recipes {@code OtherPlanksAltarRecipe}, {@code OtherPlanksTimberedPlasterRecipe} and
 * {@code OtherPlanksStarWindowRecipe} make those of oak.
 *
 * <p>Those of spruce are the pattern, as their pictures and recipes are files of their own.
 */
public final class EveryCompatAltars extends SimpleModule {
    /** How bright the frame of an altar is, against its planks. {@code tools} draw our own altars the same. */
    private static final float FRAME = 0.62F;
    private static final PaletteStrategy DARK_PLANKS = PaletteStrategies.registerCached((wood, manager) ->
            PaletteStrategies.makePaletteFromChild(wood, manager, "planks", null, EveryCompatAltars::darken));

    public EveryCompatAltars() {
        super(WildycraftMod.MOD_ID, "ec", WildycraftMod.MOD_ID);
        addAltars();
        addTimberedPlaster();
        addStarWindow();
    }

    private void addAltars() {
        Supplier<Block> spruce = WoodenAltars.all().get("spruce");
        addEntry(SimpleEntrySet.builder(WoodType.class, "prayer_altar", spruce, () -> VanillaWoodTypes.SPRUCE,
                        //? if >=26.1 {
                        (wood, properties) -> WoodenAltars.of(wood.planks, properties))
                        //?} else {
                        /*wood -> WoodenAltars.of(wood.planks, BlockBehaviour.Properties.of()))
                        *///?}
                .requiresChildren("stripped_log")
                .addTexture(WildycraftMod.id("block/spruce_prayer_altar"), DARK_PLANKS)
                .addTag(WildycraftMod.id("wooden_prayer_altars"), Registries.BLOCK, Registries.ITEM)
                //? if >=26.1 {
                .setTab(() -> BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.FUNCTIONAL_BLOCKS))
                //?} else {
                /*.setTab(() -> BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(CreativeModeTabs.FUNCTIONAL_BLOCKS))
                *///?}
                .defaultRecipe()
                .build());
    }

    /** It only gives a wood's colors to what a mask leaves empty: here, all but the plaster. */
    private void addTimberedPlaster() {
        Supplier<Block> spruce = VillageBlocks.timberedPlasters().get("spruce");
        addEntry(SimpleEntrySet.builder(WoodType.class, "timbered_plaster", spruce, () -> VanillaWoodTypes.SPRUCE,
                        //? if >=26.1 {
                        (wood, properties) -> VillageBlocks.plaster(wood.planks, properties))
                        //?} else {
                        /*wood -> VillageBlocks.plaster(wood.planks, BlockBehaviour.Properties.of()))
                        *///?}
                .requiresChildren("stripped_log")
                .addTextureM(WildycraftMod.id("block/spruce_timbered_plaster_cross"),
                        WildycraftMod.id("every_compat/timbered_plaster_cross"), PaletteStrategies.STRIPPED_LOG_SIDE_STANDARD)
                .addTextureM(WildycraftMod.id("block/spruce_timbered_plaster_left"),
                        WildycraftMod.id("every_compat/timbered_plaster_left"), PaletteStrategies.STRIPPED_LOG_SIDE_STANDARD)
                .addTextureM(WildycraftMod.id("block/spruce_timbered_plaster_right"),
                        WildycraftMod.id("every_compat/timbered_plaster_right"), PaletteStrategies.STRIPPED_LOG_SIDE_STANDARD)
                .addTag(WildycraftMod.id("timbered_plasters"), Registries.BLOCK, Registries.ITEM)
                //? if >=26.1 {
                .setTab(() -> BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.BUILDING_BLOCKS))
                //?} else {
                /*.setTab(() -> BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(CreativeModeTabs.BUILDING_BLOCKS))
                *///?}
                .defaultRecipe()
                .build());
    }

    /** The frame's colors are those of Timbered Plaster, and the glass is the same for all. */
    private void addStarWindow() {
        Supplier<Block> spruce = VillageBlocks.woodenStarWindows().get("spruce");
        addEntry(SimpleEntrySet.builder(WoodType.class, "star_window", spruce, () -> VanillaWoodTypes.SPRUCE,
                        //? if >=26.1 {
                        (wood, properties) -> VillageBlocks.woodenWindow(wood.planks, properties))
                        //?} else {
                        /*wood -> VillageBlocks.woodenWindow(wood.planks, BlockBehaviour.Properties.of()))
                        *///?}
                .requiresChildren("stripped_log")
                .addTexture(WildycraftMod.id("block/spruce_star_window"), PaletteStrategies.STRIPPED_LOG_SIDE_STANDARD)
                .addTag(WildycraftMod.id("wooden_star_windows"), Registries.BLOCK, Registries.ITEM)
                //? if >=26.1 {
                .setTab(() -> BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.BUILDING_BLOCKS))
                //?} else {
                /*.setTab(() -> BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(CreativeModeTabs.BUILDING_BLOCKS))
                *///?}
                .defaultRecipe()
                .build());
    }

    private static void darken(Palette palette) {
        for (int i = 0; i < palette.size(); i++) {
            PaletteColor color = palette.get(i);
            palette.set(i, new PaletteColor(dimmed(color.value())));
        }
    }

    /** All but the highest byte, which is how opaque a color is. */
    private static int dimmed(int color) {
        int result = color & 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) {
            result |= (int) ((color >> shift & 0xFF) * FRAME) << shift;
        }
        return result;
    }
}
