package io.github.ike2117.wildycraft.world.boat;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.function.Function;
import java.util.function.Supplier;
//? if >=26.1 {
import net.minecraft.core.dispenser.BoatDispenseItemBehavior;
//?}
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
//? if >=26.1 {
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.item.BoatItem;
//?} else {
/*import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
*///?}
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * The boat of one of Gielinor's woods, and the one with a chest. Each is an entity of its own on every version, as vanilla's are
 * from 1.21.2. Before that, a boat knew its wood from a list that nobody else can add to in the same way on both loaders.
 */
public final class GielinorBoats {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ENTITY_TYPE);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);

    public final RegistrySupplier<EntityType<Boat>> boat;
    public final RegistrySupplier<EntityType<ChestBoat>> chestBoat;
    public final RegistrySupplier<Item> boatItem;
    public final RegistrySupplier<Item> chestBoatItem;

    public GielinorBoats(String wood, Supplier<Block> planks) {
        //? if >=26.1 {
        boat = entity(wood + "_boat", (type, level) -> new Boat(type, level, this::boatItem));
        chestBoat = entity(wood + "_chest_boat", (type, level) -> new ChestBoat(type, level, this::chestBoatItem));
        //?} else {
        /*boat = entity(wood + "_boat", (type, level) -> new GielinorBoat(type, level, this::boatItem, planks));
        chestBoat = entity(wood + "_chest_boat", (type, level) -> new GielinorChestBoat(type, level, this::chestBoatItem, planks));
        *///?}
        // Vanilla's item only knows the boats of vanilla's woods before 26.1.
        //? if >=26.1 {
        boatItem = item(wood + "_boat", properties -> new BoatItem(boat.get(), properties));
        chestBoatItem = item(wood + "_chest_boat", properties -> new BoatItem(chestBoat.get(), properties));
        //?} else {
        /*boatItem = item(wood + "_boat", properties -> new GielinorBoatItem(boat, properties));
        chestBoatItem = item(wood + "_chest_boat", properties -> new GielinorBoatItem(chestBoat, properties));
        *///?}
    }

    public static void register() {
        ENTITIES.register();
        ITEMS.register();
    }

    public void letDispensersPlaceThem() {
        //? if >=26.1 {
        DispenserBlock.registerBehavior(boatItem.get(), new BoatDispenseItemBehavior(boat.get()));
        DispenserBlock.registerBehavior(chestBoatItem.get(), new BoatDispenseItemBehavior(chestBoat.get()));
        //?} else {
        /*DispenserBlock.registerBehavior(boatItem.get(), new GielinorBoatDispenser(boat.get()));
        DispenserBlock.registerBehavior(chestBoatItem.get(), new GielinorBoatDispenser(chestBoat.get()));
        *///?}
    }

    private Item boatItem() {
        return boatItem.get();
    }

    private Item chestBoatItem() {
        return chestBoatItem.get();
    }

    /** With the size of vanilla's boats, seen from as far. */
    private static <T extends Entity> RegistrySupplier<EntityType<T>> entity(String id, EntityType.EntityFactory<T> kind) {
        EntityType.Builder<T> builder = EntityType.Builder.of(kind, MobCategory.MISC).sized(1.375F, 0.5625F).clientTrackingRange(10);
        //? if >=26.1 {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, WildycraftMod.id(id));
        return ENTITIES.register(id, () -> builder.noLootTable().eyeHeight(0.5625F).build(key));
        //?} elif >=1.21 {
        /*return ENTITIES.register(id, () -> builder.eyeHeight(0.5625F).build(id));
        *///?} else {
        /*return ENTITIES.register(id, () -> builder.build(id));
        *///?}
    }

    private static RegistrySupplier<Item> item(String id, Function<Item.Properties, Item> kind) {
        Item.Properties properties = new Item.Properties().stacksTo(1);
        //? if >=26.1
        properties.setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(id)));
        RegistrySupplier<Item> item = ITEMS.register(id, () -> kind.apply(properties));
        CreativeTabRegistry.appendStack(CreativeModeTabs.TOOLS_AND_UTILITIES, () -> new ItemStack(item.get()));
        return item;
    }
}
