package io.github.ike2117.wildycraft.world.teleport;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.dimension.DimensionType;

/** The book that takes its reader to Gielinor and back, its sounds, and the tag of dimensions in which it does not work. */
public final class HomeTeleportContent {
    /** The book's id. Its name and texts are in the language file under the same key. */
    public static final String CHRONICLE_ID = "chronicle";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.SOUND_EVENT);

    public static final RegistrySupplier<Item> CHRONICLE =
            ITEMS.register(CHRONICLE_ID, () -> new ChronicleItem(properties().stacksTo(1)));
    /** The wind that swells until the reader is gone. */
    public static final RegistrySupplier<SoundEvent> DEPART = sound("home_teleport.depart");
    /** What is left of it where they arrive, a chord and two notes. */
    public static final RegistrySupplier<SoundEvent> ARRIVE = sound("home_teleport.arrive");
    /** The same two in stereo, for the traveller. The game only places sounds with one channel in the world. */
    public static final RegistrySupplier<SoundEvent> DEPART_OWN = sound("home_teleport.depart_own");
    public static final RegistrySupplier<SoundEvent> ARRIVE_OWN = sound("home_teleport.arrive_own");

    /** Dimension types in which the book does not work, neither to leave nor to come back to (none by default; for data packs). */
    public static final TagKey<DimensionType> BLOCKED =
            TagKey.create(Registries.DIMENSION_TYPE, WildycraftMod.id("home_teleport_blocked"));

    private HomeTeleportContent() {
    }

    public static void register() {
        ITEMS.register();
        SOUNDS.register();
        CreativeTabRegistry.appendStack(CreativeModeTabs.TOOLS_AND_UTILITIES, () -> new ItemStack(CHRONICLE.get()));
    }

    private static RegistrySupplier<SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(WildycraftMod.id(path)));
    }

    /** Item properties; from 26.1 they carry the item's registry key. */
    private static Item.Properties properties() {
        //? if >=26.1 {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(CHRONICLE_ID)));
        //?} else {
        /*return new Item.Properties();
        *///?}
    }
}
