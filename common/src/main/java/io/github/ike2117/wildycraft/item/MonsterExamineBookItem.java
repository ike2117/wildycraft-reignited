package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.block.EncounterData;
import io.github.ike2117.wildycraft.entity.MonsterExamineSpellEntity;
import io.github.ike2117.wildycraft.registry.ModEntities;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}

public final class MonsterExamineBookItem extends TrailUseItem {
    public static Consumer<ItemStack> openScreen = stack -> {};

    public MonsterExamineBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    public static ListTag list(CompoundTag tag, String key) {
        //? if >=26.1 {
        return tag.getListOrEmpty(key);
        //?} else {
        /*return tag.getList(key, 8);
        *///?}
    }

    public static String text(ListTag list, int index) {
        if (index < 0 || index >= list.size()) return "";
        //? if >=26.1 {
        return list.getStringOr(index, "");
        //?} else {
        /*return list.getString(index);
        *///?}
    }

    public static String lastMonster(ItemStack stack) {
        ListTag monsters = list(EncounterData.customData(stack), "monsters");
        return text(monsters, monsters.size() - 1);
    }

    public static void record(ItemStack stack, String id, String stats) {
        CompoundTag tag = EncounterData.customData(stack);
        ListTag monsters = list(tag, "monsters"), pages = list(tag, "pages");
        int index = monsters.indexOf(StringTag.valueOf(id));
        if (index < 0) {
            monsters.add(StringTag.valueOf(id));
            pages.add(StringTag.valueOf(stats));
        } else if (index < pages.size()) {
            pages.set(index, StringTag.valueOf(stats));
        }
        tag.put("monsters", monsters);
        tag.put("pages", pages);
        EncounterData.setCustomData(stack, tag);
    }

    @Override
    void activate(Player player, ItemStack stack) {
        CompoundTag tag = EncounterData.customData(stack);
        if (player.isShiftKeyDown()) {
            if (player.level().isClientSide() && !list(tag, "pages").isEmpty()) openScreen.accept(stack);
            return;
        }
        if (player.level().isClientSide()) return;
        int charges = EncounterData.getInt(tag, "Charges", 0);
        if (!player.isCreative()) {
            if (charges <= 0) return;
            tag.putInt("Charges", charges - 1);
            EncounterData.setCustomData(stack, tag);
        }
        new MonsterExamineSpellEntity(ModEntities.MONSTER_EXAMINE_SPELL.get(), player.level()).launch(player);
    }

    //? if >=26.1 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        tooltip(stack, lines, flag);
    }
    //?} elif >=1.21 {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip(stack, lines::add, flag);
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        tooltip(stack, lines::add, flag);
    }
    *///?}

    private void tooltip(ItemStack stack, Consumer<Component> lines, TooltipFlag flag) {
        int charges = EncounterData.getInt(EncounterData.customData(stack), "Charges", 0);
        lines.accept(Component.literal("Charges: " + charges).withStyle(ChatFormatting.GRAY));
        if (flag.isAdvanced() && !lastMonster(stack).isEmpty()) {
            EncounterData.type(lastMonster(stack)).ifPresent(type -> lines.accept(Component.literal("Last Examine: ")
                    .append(type.getDescription()).withStyle(ChatFormatting.GRAY)));
        }
    }
}
