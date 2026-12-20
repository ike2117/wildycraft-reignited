package io.github.ike2117.wildycraft.prayer;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registered Prayer content and the data-pack tags that make it extensible. */
public final class PrayerContent {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);

    public static final RegistrySupplier<Item> PRAYER_BOOK = ITEMS.register("prayer_book",
            () -> new PrayerBookItem(new Item.Properties().setId(itemKey("prayer_book")).stacksTo(1).rarity(Rarity.UNCOMMON)));
    private static final RegistrySupplier<Item> GILDED = altar("prayer_altar", MapColor.QUARTZ, SoundType.STONE);
    private static final RegistrySupplier<Item> OAK = altar("oak_prayer_altar", MapColor.WOOD, SoundType.WOOD);
    private static final RegistrySupplier<Item> DARK = altar("dark_prayer_altar", MapColor.COLOR_BLACK, SoundType.NETHER_BRICKS);

    private static RegistrySupplier<Item> altar(String name, MapColor color, SoundType sound) {
        RegistrySupplier<Block> block = BLOCKS.register(name, () -> new PrayerAltarBlock(BlockBehaviour.Properties.of()
                .setId(blockKey(name)).mapColor(color).strength(3.0F, 6.0F).requiresCorrectToolForDrops()
                .sound(sound).noOcclusion().lightLevel(state -> 7)));
        return ITEMS.register(name, () -> new BlockItem(block.get(),
                new Item.Properties().setId(itemKey(name)).useBlockDescriptionPrefix()));
    }

    /** Items that can be buried or offered for Prayer XP. */
    public static final TagKey<Item> PRAYER_BONES = TagKey.create(Registries.ITEM, WildycraftMod.id("prayer_bones"));
    /** Damage that Protect from Melee and the melee prayers treat as melee (Smite applies to all player-dealt damage). */
    public static final TagKey<DamageType> PRAYER_MELEE = TagKey.create(Registries.DAMAGE_TYPE, WildycraftMod.id("prayer_melee"));
    /** Damage that Protect from Missiles and ranged prayers treat as ranged. */
    public static final TagKey<DamageType> PRAYER_RANGED = TagKey.create(Registries.DAMAGE_TYPE, WildycraftMod.id("prayer_ranged"));
    /**
     * Damage that Protect from Magic and magic prayers treat as magic. Magic mods can add their damage types here
     * (directly or through {@code #c:is_magic}).
     */
    public static final TagKey<DamageType> PRAYER_MAGIC = TagKey.create(Registries.DAMAGE_TYPE, WildycraftMod.id("prayer_magic"));

    private PrayerContent() {
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
        CreativeTabRegistry.appendStack(CreativeModeTabs.TOOLS_AND_UTILITIES, () -> new ItemStack(PRAYER_BOOK.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.FUNCTIONAL_BLOCKS, () -> new ItemStack(GILDED.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.FUNCTIONAL_BLOCKS, () -> new ItemStack(OAK.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.FUNCTIONAL_BLOCKS, () -> new ItemStack(DARK.get()));
    }

    private static ResourceKey<Item> itemKey(String path) {
        return ResourceKey.create(Registries.ITEM, WildycraftMod.id(path));
    }

    private static ResourceKey<Block> blockKey(String path) {
        return ResourceKey.create(Registries.BLOCK, WildycraftMod.id(path));
    }
}
