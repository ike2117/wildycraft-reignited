package io.github.ike2117.wildycraft.prayer;

//? if >=26.1 {
import com.mojang.serialization.MapCodec;
import net.minecraft.network.codec.StreamCodec;
//?} elif >=1.21 {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
*///?} else {
/*import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
*///?}
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?}
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * OSRS-style decanting in a crafting grid: two or more partly drunk potions of one kind combine into as many full
 * potions as their doses allow. The result slot shows the fullest potion; the other potions come back in the grid as
 * more full potions, at most one partial potion, and a glass bottle for each emptied vial, so doses and vials are kept.
 * Three (3)s give a (4) plus a (4), a (1) and nothing else; four (1)s give a (4) and three bottles. A grid that is
 * already decanted (all full but at most one) does not match, so shift-clicking stops on its own.
 */
public final class PotionDecantingRecipe extends CustomRecipe {
    /** Room for the 9x9 crafting tables some mods add; vanilla grids have at most 9 slots. */
    private static final int MAX_GRID_SLOTS = 81;

    //? if >=26.1 {
    public static final PotionDecantingRecipe INSTANCE = new PotionDecantingRecipe();
    public static final RecipeSerializer<PotionDecantingRecipe> SERIALIZER =
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));
    //?} else {
    /*public static final RecipeSerializer<PotionDecantingRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(PotionDecantingRecipe::new);
    *///?}

    /** A matching grid: the potion kind and its total doses. */
    private record Plan(PrayerPotions.Kind kind, int doses) {
    }

    //? if >=26.1 {
    public PotionDecantingRecipe() {
        super();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return plan(input.items()) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return result(plan(input.items()));
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return remaining(input.items());
    }

    @Override
    public RecipeSerializer<PotionDecantingRecipe> getSerializer() {
        return SERIALIZER;
    }
    //?} elif >=1.21 {
    /*public PotionDecantingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return plan(input.items()) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return result(plan(input.items()));
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return remaining(input.items());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    *///?} else {
    /*public PotionDecantingRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return plan(container.getItems()) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        return result(plan(container.getItems()));
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        return remaining(container.getItems());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    *///?}

    /** The grid's kind and doses, or null if it is not two or more potions of one kind that decanting would change. */
    @Nullable
    private static Plan plan(List<ItemStack> items) {
        if (items.size() > MAX_GRID_SLOTS) {
            return null;
        }
        PrayerPotions.Kind kind = null;
        int doses = 0;
        int vials = 0;
        int full = 0;
        for (ItemStack stack : items) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getCount() != 1 || !(stack.getItem() instanceof PrayerPotionItem potion)
                    || kind != null && potion.kind() != kind) {
                return null;
            }
            kind = potion.kind();
            doses += potion.doses();
            vials++;
            full += potion.doses() == PrayerPotions.DOSES ? 1 : 0;
        }
        if (kind == null || vials < 2) {
            return null;
        }
        int partials = doses % PrayerPotions.DOSES == 0 ? 0 : 1;
        boolean decanted = full == doses / PrayerPotions.DOSES && vials - full == partials;
        return decanted ? null : new Plan(kind, doses);
    }

    private static ItemStack result(@Nullable Plan plan) {
        if (plan == null) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(PrayerPotions.item(plan.kind(), Math.min(PrayerPotions.DOSES, plan.doses())));
    }

    /**
     * What each grid slot holds after crafting: nothing in the first potion's slot (its vial became the result), then
     * full potions, at most one partial potion and glass bottles in the other potion slots, in grid order.
     */
    private static NonNullList<ItemStack> remaining(List<ItemStack> items) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(items.size(), ItemStack.EMPTY);
        Plan plan = plan(items);
        if (plan == null) {
            return remaining;
        }
        int left = plan.doses() - Math.min(PrayerPotions.DOSES, plan.doses());
        boolean first = true;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).isEmpty()) {
                continue;
            }
            if (first) {
                first = false;
                continue;
            }
            int poured = Math.min(PrayerPotions.DOSES, left);
            left -= poured;
            remaining.set(i, poured > 0 ? new ItemStack(PrayerPotions.item(plan.kind(), poured)) : new ItemStack(Items.GLASS_BOTTLE));
        }
        return remaining;
    }
}
