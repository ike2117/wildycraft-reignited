package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.2 {
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.component.TooltipDisplay;
//?} elif >=1.20.5 {
/*import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.level.Level;
*///?} else {
/*import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.level.Level;
*///?}

/**
 * A piece of a Wildycraft armor set ({@code MithrilArmor}, {@code AddyArmor}, {@code RuneArmor}, {@code BlackArmor},
 * {@code DragonArmor} and {@code BandosArmor}). Its set supplies the health boost, special damage ratios and tooltip;
 * the effects themselves are applied by {@link EquipmentCombatHandler}.
 */
//? if >=1.21.2 {
public class WildyArmorItem extends Item {
//?} else {
/*public class WildyArmorItem extends ArmorItem {
*///?}
    private final WildyArmorSet set;
    private final ArmorPiece piece;

    public WildyArmorItem(WildyArmorSet set, ArmorPiece piece, Item.Properties properties) {
        //? if >=1.21.2 {
        super(properties.humanoidArmor(EquipmentItems.armorMaterial(set), EquipmentItems.armorType(piece))
                .durability(set.durability(piece)));
        //?} elif >=1.20.5 {
        /*super(EquipmentItems.armorMaterial(set), EquipmentItems.armorType(piece),
                properties.durability(set.durability(piece)));
        *///?} else {
        /*super(EquipmentItems.armorMaterial(set), EquipmentItems.armorType(piece), properties);
        *///?}
        this.set = set;
        this.piece = piece;
    }

    public WildyArmorSet set() {
        return set;
    }

    public ArmorPiece piece() {
        return piece;
    }

    //? if >=1.21.2 {
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (slot != null && entity instanceof Player player) {
            EquipmentCombatHandler.tickWornArmor(player, stack);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        set.tooltip(piece).forEach(tooltip);
    }
    //?} elif >=1.20.5 {
    /*@Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide() && entity instanceof Player player) {
            EquipmentCombatHandler.tickWornArmor(player, stack);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.addAll(set.tooltip(piece));
    }
    *///?} else {
    /*@Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide() && entity instanceof Player player) {
            EquipmentCombatHandler.tickWornArmor(player, stack);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.addAll(set.tooltip(piece));
    }
    *///?}
}
