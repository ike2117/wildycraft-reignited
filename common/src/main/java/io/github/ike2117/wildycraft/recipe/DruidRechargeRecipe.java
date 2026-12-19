package io.github.ike2117.wildycraft.recipe;

import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingInput;
//?} elif >=1.20.5 {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
*///?} else {
/*import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
*///?}

/**
 * {@code wildycraft:druid_recharge}: one Druid Pouch plus seeds, mushrooms, dead bushes, flowers, leaves, or tall
 * plants restores 1000 charge per unit of their weight, as 1.7.10's RecipesDruidRecharge did.
 */
public class DruidRechargeRecipe extends CustomRecipe {
    /** Charge restored per unit of recharge weight. */
    private static final int CHARGE_PER_WEIGHT = 1000;

    /** 1.7.10's valid recharges and their weights; its block items matched every metadata variant. */
    private static Map<Item, Integer> weights() {
        Map<Item, Integer> weights = new java.util.IdentityHashMap<>();
        for (Item item : List.of(Items.WHEAT_SEEDS, Items.RED_MUSHROOM, Items.BROWN_MUSHROOM)) {
            weights.put(item, 1);
        }
        for (Item item : List.of(Items.DEAD_BUSH, Items.POPPY, Items.BLUE_ORCHID, Items.ALLIUM, Items.AZURE_BLUET,
                Items.RED_TULIP, Items.ORANGE_TULIP, Items.WHITE_TULIP, Items.PINK_TULIP, Items.OXEYE_DAISY,
                Items.DANDELION)) {
            weights.put(item, 2);
        }
        for (Item item : List.of(Items.OAK_LEAVES, Items.SPRUCE_LEAVES, Items.BIRCH_LEAVES, Items.JUNGLE_LEAVES,
                Items.SUNFLOWER, Items.LILAC, Items.TALL_GRASS, Items.LARGE_FERN, Items.ROSE_BUSH, Items.PEONY)) {
            weights.put(item, 4);
        }
        return weights;
    }

    /** The recharged pouch, or empty when the grid is not exactly one pouch and at least one recharge item. */
    static ItemStack recharge(List<ItemStack> grid) {
        Map<Item, Integer> weights = weights();
        ItemStack pouch = ItemStack.EMPTY;
        int weight = 0;
        for (ItemStack stack : grid) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.DRUID_POUCH.get())) {
                if (!pouch.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                pouch = stack;
            } else {
                Integer itemWeight = weights.get(stack.getItem());
                if (itemWeight == null) {
                    return ItemStack.EMPTY;
                }
                weight += itemWeight;
            }
        }
        if (pouch.isEmpty() || weight < 1) {
            return ItemStack.EMPTY;
        }
        ItemStack result = new ItemStack(ModItems.DRUID_POUCH.get());
        result.setDamageValue(Math.max(0, pouch.getDamageValue() - weight * CHARGE_PER_WEIGHT));
        return result;
    }

    //? if >=26.1 {
    public static final DruidRechargeRecipe INSTANCE = new DruidRechargeRecipe();
    public static final MapCodec<DruidRechargeRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, DruidRechargeRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    public static RecipeSerializer<DruidRechargeRecipe> createSerializer() {
        return new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !recharge(input.items()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return recharge(input.items());
    }

    @Override
    public RecipeSerializer<DruidRechargeRecipe> getSerializer() {
        return ModRecipeSerializers.DRUID_RECHARGE.get();
    }
    //?} elif >=1.20.5 {
    /*public static RecipeSerializer<DruidRechargeRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(DruidRechargeRecipe::new);
    }

    public DruidRechargeRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !recharge(input.items()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return recharge(input.items());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.DRUID_RECHARGE.get();
    }
    *///?} else {
    /*public static RecipeSerializer<DruidRechargeRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(DruidRechargeRecipe::new);
    }

    public DruidRechargeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static List<ItemStack> grid(CraftingContainer container) {
        List<ItemStack> grid = new java.util.ArrayList<>(container.getContainerSize());
        for (int i = 0; i < container.getContainerSize(); i++) {
            grid.add(container.getItem(i));
        }
        return grid;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return !recharge(grid(container)).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        return recharge(grid(container));
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.DRUID_RECHARGE.get();
    }
    *///?}
}
