package io.github.ike2117.wildycraft.prayer;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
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

    /** How well altars withstand blasts: like stone, and the dark one, which nobody can bring back, like obsidian. */
    private static final float BLAST = 6.0F;
    private static final float OBSIDIAN = 1200.0F;

    public static final RegistrySupplier<Item> PRAYER_BOOK = ITEMS.register("prayer_book",
            () -> new PrayerBookItem(itemProperties("prayer_book").stacksTo(1).rarity(Rarity.UNCOMMON)));
    private static final RegistrySupplier<Item> GILDED = altar("prayer_altar", PrayerAltarBlock.Tier.GILDED,
            MapColor.QUARTZ, SoundType.STONE);
    static final RegistrySupplier<Item> OAK = altar("oak_prayer_altar", PrayerAltarBlock.Tier.OAK,
            MapColor.WOOD, SoundType.WOOD);
    private static final RegistrySupplier<Item> DARK = altar("dark_prayer_altar", PrayerAltarBlock.Tier.DARK,
            MapColor.COLOR_BLACK, SoundType.NETHER_BRICKS);

    public static final RegistrySupplier<Item> BIG_BONES = bones("big_bones", Rarity.COMMON, false);
    public static final RegistrySupplier<Item> CHARRED_BONES = bones("charred_bones", Rarity.UNCOMMON, true);
    public static final RegistrySupplier<Item> ENDER_BONES = bones("ender_bones", Rarity.UNCOMMON, false);
    public static final RegistrySupplier<Item> DRAGON_BONES = bones("dragon_bones", Rarity.UNCOMMON, false);
    public static final RegistrySupplier<Item> SUPERIOR_BONES = bones("superior_bones", Rarity.RARE, false);
    public static final RegistrySupplier<Item> BOSS_REMAINS = bones("boss_remains", Rarity.EPIC, true);

    private static RegistrySupplier<Item> altar(String name, PrayerAltarBlock.Tier tier, MapColor color, SoundType sound) {
        RegistrySupplier<Block> block = BLOCKS.register(name, () -> new PrayerAltarBlock(tier,
                altarProperties(blockProperties(name), color, sound).explosionResistance(tier == PrayerAltarBlock.Tier.DARK ? OBSIDIAN : BLAST)));
        //? if >=26.1 {
        return ITEMS.register(name, () -> new BlockItem(block.get(), itemProperties(name).useBlockDescriptionPrefix()));
        //?} else {
        /*return ITEMS.register(name, () -> new BlockItem(block.get(), itemProperties(name)));
        *///?}
    }

    /** What all altars have in common. Those of other woods are in {@link WoodenAltars}. */
    static BlockBehaviour.Properties altarProperties(BlockBehaviour.Properties properties, MapColor color, SoundType sound) {
        return properties.mapColor(color).strength(3.0F, BLAST).requiresCorrectToolForDrops()
                .sound(sound).noOcclusion().lightLevel(state -> 7);
    }

    private static RegistrySupplier<Item> bones(String name, Rarity rarity, boolean fireResistant) {
        return ITEMS.register(name, () -> {
            Item.Properties properties = itemProperties(name).rarity(rarity);
            return new Item(fireResistant ? properties.fireResistant() : properties);
        });
    }

    /** Items that can be buried in the field for Prayer XP (and offered at an altar). */
    public static final TagKey<Item> PRAYER_BONES = TagKey.create(Registries.ITEM, WildycraftMod.id("prayer_bones"));
    /** Items that can be offered at a Prayer Altar: every prayer bone plus altar-only offerings. */
    public static final TagKey<Item> PRAYER_OFFERINGS = TagKey.create(Registries.ITEM, WildycraftMod.id("prayer_offerings"));
    /** Mobs that drop Big Bones when a player kills them. */
    public static final TagKey<EntityType<?>> DROPS_BIG_BONES = entityTag("drops_big_bones");
    /** Mobs that drop Charred Bones when a player kills them. */
    public static final TagKey<EntityType<?>> DROPS_CHARRED_BONES = entityTag("drops_charred_bones");
    /** Mobs that drop Ender Bones when a player kills them. */
    public static final TagKey<EntityType<?>> DROPS_ENDER_BONES = entityTag("drops_ender_bones");
    /** Mobs that drop Dragon Bones when a player kills them. */
    public static final TagKey<EntityType<?>> DROPS_DRAGON_BONES = entityTag("drops_dragon_bones");
    /** Mobs that drop Superior Bones when a player kills them (none by default; for data packs). */
    public static final TagKey<EntityType<?>> DROPS_SUPERIOR_BONES = entityTag("drops_superior_bones");
    /** Mobs that drop Boss Remains when a player kills them. */
    public static final TagKey<EntityType<?>> DROPS_BOSS_REMAINS = entityTag("drops_boss_remains");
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

    public static Item gildedAltar() {
        return GILDED.get();
    }

    public static Item oakAltar() {
        return OAK.get();
    }

    public static Item darkAltar() {
        return DARK.get();
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
        CreativeTabRegistry.appendStack(CreativeModeTabs.TOOLS_AND_UTILITIES, () -> new ItemStack(PRAYER_BOOK.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.FUNCTIONAL_BLOCKS, () -> new ItemStack(GILDED.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.FUNCTIONAL_BLOCKS, () -> new ItemStack(OAK.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.FUNCTIONAL_BLOCKS, () -> new ItemStack(DARK.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.INGREDIENTS, () -> new ItemStack(BIG_BONES.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.INGREDIENTS, () -> new ItemStack(CHARRED_BONES.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.INGREDIENTS, () -> new ItemStack(ENDER_BONES.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.INGREDIENTS, () -> new ItemStack(DRAGON_BONES.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.INGREDIENTS, () -> new ItemStack(SUPERIOR_BONES.get()));
        CreativeTabRegistry.appendStack(CreativeModeTabs.INGREDIENTS, () -> new ItemStack(BOSS_REMAINS.get()));
    }

    /** Item properties; from 26.1 they carry the item's registry key. */
    static Item.Properties itemProperties(String path) {
        //? if >=26.1 {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(path)));
        //?} else {
        /*return new Item.Properties();
        *///?}
    }

    /** Block properties; from 26.1 they carry the block's registry key. */
    static BlockBehaviour.Properties blockProperties(String path) {
        //? if >=26.1 {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(path)));
        //?} else {
        /*return BlockBehaviour.Properties.of();
        *///?}
    }

    private static TagKey<EntityType<?>> entityTag(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, WildycraftMod.id(path));
    }
}
