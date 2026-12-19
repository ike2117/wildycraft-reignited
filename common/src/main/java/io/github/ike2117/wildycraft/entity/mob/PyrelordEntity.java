package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public final class PyrelordEntity extends WildyFamiliarEntity {
    public PyrelordEntity(EntityType<? extends PyrelordEntity> type, Level level) {
        super(type, level, ModItems.HEAT_PROTECTION_SCROLL, 100, 3);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(400, 18);
    }

    private final SimpleContainerData progress = new SimpleContainerData(4);

    //? if >=26.1 {
    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("BurnTime", progress.get(0));
        output.putInt("BurnDuration", progress.get(1));
        output.putInt("CookTime", progress.get(2));
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        progress.set(0, input.getIntOr("BurnTime", 0));
        progress.set(1, input.getIntOr("BurnDuration", 0));
        progress.set(2, input.getIntOr("CookTime", 0));
    }
    //?} else {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BurnTime", progress.get(0));
        tag.putInt("BurnDuration", progress.get(1));
        tag.putInt("CookTime", progress.get(2));
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        progress.set(0, tag.getInt("BurnTime"));
        progress.set(1, tag.getInt("BurnDuration"));
        progress.set(2, tag.getInt("CookTime"));
    }
    *///?}

    @Override
    protected boolean feed(ItemStack stack) { return stack.is(ModItems.ASH.get()); }

    @Override
    protected boolean cast(ServerLevel level, Player owner) {
        owner.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600));
        return true;
    }

    @Override
    protected void openInventory(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new FurnaceMenu(id, inventory, cargo, progress), getDisplayName()));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        int burn = Math.max(0, progress.get(0) - 1);
        progress.set(0, burn);
        progress.set(3, 200);
        if (cargo.getItem(0).isEmpty() || !smelt(server, burn)) progress.set(2, 0);
    }

    private boolean smelt(ServerLevel server, int burn) {
        var output = cargo.getItem(2);
        //? if >=26.1 {
        var input = new net.minecraft.world.item.crafting.SingleRecipeInput(cargo.getItem(0));
        var recipe = server.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, server);
        if (recipe.isEmpty()) return false;
        var result = recipe.get().value().assemble(input);
        //?} else if >=1.21 {
        /*var input = new net.minecraft.world.item.crafting.SingleRecipeInput(cargo.getItem(0));
        var recipe = server.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, server);
        if (recipe.isEmpty()) return false;
        var result = recipe.get().value().assemble(input, server.registryAccess());
        *///?} else {
        /*var recipe = server.getRecipeManager().getRecipeFor(RecipeType.SMELTING, cargo, server);
        if (recipe.isEmpty()) return false;
        var result = recipe.get().assemble(cargo, server.registryAccess());
        *///?}
        if (!output.isEmpty() && (!output.is(result.getItem()) ||
                output.getCount() + result.getCount() > output.getMaxStackSize())) return false;
        if (burn == 0) {
            var fuel = cargo.getItem(1);
            //? if >=26.1 {
            burn = server.fuelValues().burnDuration(fuel);
            //?} else {
            /*burn = net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.getFuel().getOrDefault(fuel.getItem(), 0);
            *///?}
            if (burn <= 0) return false;
            progress.set(0, burn);
            progress.set(1, burn);
            if (fuel.is(Items.LAVA_BUCKET)) cargo.setItem(1, new ItemStack(Items.BUCKET));
            else cargo.removeItem(1, 1);
        }
        progress.set(2, progress.get(2) + 1);
        if (progress.get(2) >= 200) {
            cargo.removeItem(0, 1);
            if (output.isEmpty()) cargo.setItem(2, result);
            else output.grow(result.getCount());
            progress.set(2, 0);
        }
        return true;
    }
}
