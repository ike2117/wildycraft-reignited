package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Version-specific registry property and key helpers, kept in one place so registration code stays version-neutral.
 */
public final class RegistryHelpers {
    private RegistryHelpers() {
    }

    /** Fresh block properties for the block registered at {@code path}. */
    public static BlockBehaviour.Properties blockProperties(String path) {
        //? if >=1.21.2 {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(path)));
        //?} else {
        /*return BlockBehaviour.Properties.of();
        *///?}
    }

    /** Fresh item properties for the item registered at {@code path}. */
    public static Item.Properties itemProperties(String path) {
        //? if >=1.21.2 {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(path)));
        //?} else {
        /*return new Item.Properties();
        *///?}
    }

    /** Fresh item properties for the block item registered at {@code path}, translated with the block's key. */
    public static Item.Properties blockItemProperties(String path) {
        //? if >=1.21.2 {
        return itemProperties(path).useBlockDescriptionPrefix();
        //?} else {
        /*return itemProperties(path);
        *///?}
    }

    /** Key of a vanilla creative mode tab; the vanilla {@code CreativeModeTabs} key fields are private. */
    public static ResourceKey<CreativeModeTab> vanillaCreativeTab(String path) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, minecraftId(path));
    }

    //? if >=1.21.11 {
    private static Identifier minecraftId(String path) {
        return Identifier.withDefaultNamespace(path);
    }
    //?} elif >=1.21 {
    /*private static ResourceLocation minecraftId(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }
    *///?} else {
    /*private static ResourceLocation minecraftId(String path) {
        return new ResourceLocation(ResourceLocation.DEFAULT_NAMESPACE, path);
    }
    *///?}
}
