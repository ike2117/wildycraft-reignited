package io.github.ike2117.wildycraft.neoforge.client.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.PrayerAltarOffering;
import io.github.ike2117.wildycraft.equipment.EquipmentContent;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportContent;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.world.item.ItemStack;

/** JEI discovers this class by its annotation. Without JEI installed, nothing loads it. */
@JeiPlugin
public final class WildycraftJeiPlugin implements IModPlugin {
    //? if >=26.1 {
    private static final Identifier UID = WildycraftMod.id("jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }
    //?} else {
    /*private static final ResourceLocation UID = WildycraftMod.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }
    *///?}

    // Collected as JEI starts, which begins with the categories, and again whenever it restarts.
    private List<ItemStack> altars = List.of();

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        altars = PrayerAltarOffering.collectAltars();
        registration.addRecipeCategories(new PrayerAltarJeiCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(PrayerAltarJeiCategory.TYPE, PrayerAltarOffering.collectOfferings());
        registration.addIngredientInfo(PrayerContent.PRAYER_BOOK.get(),
                Component.translatable("jei.wildycraft.info.prayer_book"));
        registration.addItemStackInfo(altars,
                Component.translatable("jei.wildycraft.info.prayer_altar"));
        registration.addIngredientInfo(HomeTeleportContent.CHRONICLE.get(),
                Component.translatable("jei.wildycraft.info.chronicle"));
        registration.addIngredientInfo(EquipmentContent.SCYTHE_OF_VITUR.get(),
                Component.translatable("jei.wildycraft.info.scythe_of_vitur"));
        registration.addItemStackInfo(PrayerAltarOffering.collectPotions(),
                Component.translatable("jei.wildycraft.info.prayer_potions"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (ItemStack altar : altars) {
            //? if >=26.1 {
            registration.addCraftingStation(PrayerAltarJeiCategory.TYPE, altar);
            //?} else {
            /*registration.addRecipeCatalyst(altar, PrayerAltarJeiCategory.TYPE);
            *///?}
        }
    }
}
