package io.github.ike2117.wildycraft.equipment;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Registered weapons with their sounds, and the data-pack tags that tune them. */
public final class EquipmentContent {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.SOUND_EVENT);

    private static final String SCYTHE = "scythe_of_vitur";
    /** Drawn as a flat sprite, or with a 3D model in the hand while the built-in {@code scythe_3d} resource pack is on. */
    public static final RegistrySupplier<Item> SCYTHE_OF_VITUR =
            ITEMS.register(SCYTHE, () -> new ScytheOfViturItem(itemProperties(SCYTHE)));
    /** Played when a charged scythe swing lands. */
    public static final RegistrySupplier<SoundEvent> SCYTHE_SWEEP_SOUND = SOUNDS.register("item.scythe_of_vitur.sweep",
            () -> SoundEvent.createVariableRangeEvent(WildycraftMod.id("item.scythe_of_vitur.sweep")));

    /** Mobs a scythe swing hits once whatever their size (none by default; for data packs). */
    public static final TagKey<EntityType<?>> SCYTHE_SINGLE_HIT_TARGETS = entityTag("scythe_single_hit_targets");
    /** Mobs a scythe swing hits twice whatever their size (none by default; for data packs). */
    public static final TagKey<EntityType<?>> SCYTHE_MEDIUM_TARGETS = entityTag("scythe_medium_targets");
    /** Mobs a scythe swing hits three times whatever their size: bosses with a narrow hitbox. */
    public static final TagKey<EntityType<?>> SCYTHE_LARGE_TARGETS = entityTag("scythe_large_targets");
    /** Bosses as the loaders and other mods tag them: Fabric and NeoForge under c, Forge and older mods under forge. */
    public static final TagKey<EntityType<?>> COMMON_BOSSES = sharedEntityTag("c", "bosses");
    public static final TagKey<EntityType<?>> FORGE_BOSSES = sharedEntityTag("forge", "bosses");

    private EquipmentContent() {
    }

    public static void register() {
        ITEMS.register();
        SOUNDS.register();
        CreativeTabRegistry.appendStack(CreativeModeTabs.COMBAT, () -> new ItemStack(SCYTHE_OF_VITUR.get()));
    }

    /** Item properties; from 26.1 they carry the item's registry key. */
    private static Item.Properties itemProperties(String path) {
        //? if >=26.1 {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(path)));
        //?} else {
        /*return new Item.Properties();
        *///?}
    }

    private static TagKey<EntityType<?>> entityTag(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, WildycraftMod.id(path));
    }

    private static TagKey<EntityType<?>> sharedEntityTag(String namespace, String path) {
        //? if >=26.1 {
        return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(namespace, path));
        //?} elif >=1.21 {
        /*return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(namespace, path));
        *///?} else {
        /*return TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(namespace, path));
        *///?}
    }
}
