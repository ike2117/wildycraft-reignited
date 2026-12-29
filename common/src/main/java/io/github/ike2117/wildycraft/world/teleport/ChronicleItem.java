package io.github.ike2117.wildycraft.world.teleport;

//? if <26.1 {
/*import java.util.List;
*///?}
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
//? if >=26.1 {
import net.minecraft.world.InteractionResult;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=26.1 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.Level;
//? if <1.21 {
/*import org.jetbrains.annotations.Nullable;
*///?}

/** The Chronicle. Reading it in a circle of chalk takes the reader to Gielinor, and from there back to where they were. */
public final class ChronicleItem extends Item {
    public ChronicleItem(Item.Properties properties) {
        super(properties);
    }

    // The hand never swings: the server's answer begins the cast on every client.
    //? if >=26.1 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME;
        }
        return HomeTeleportService.start(serverPlayer, hand) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.consume(stack);
        }
        return HomeTeleportService.start(serverPlayer, hand) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }
    *///?}

    //? if >=26.1 {
    @Override
    @SuppressWarnings("deprecation") // The vanilla tooltip hook; Item#appendHoverText is the only per-item entry point.
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> builder, TooltipFlag flag) {
        tooltip(builder);
    }
    //?} elif >=1.21 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?}

    private static void tooltip(Consumer<Component> builder) {
        builder.accept(Component.translatable("item.wildycraft.chronicle.tooltip.go").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("item.wildycraft.chronicle.tooltip.back").withStyle(ChatFormatting.GRAY));
    }
}
