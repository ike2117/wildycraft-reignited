package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.block.BoxTrapBlockEntity;
import io.github.ike2117.wildycraft.block.EncounterData;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
//? if >=1.21.2 {
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
//?} else {
/*import java.util.List;
*///?}

/**
 * The Box Trap and Admin Box Trap items ({@code ItemBlockBoxTrap}, {@code ItemBlockAdminBoxTrap}). An empty trap
 * places the block; a trap holding a creature names it in its tooltip and, used on a block, lets it out where the trap
 * would have been placed and becomes empty. Crafting a full Box Trap with a Knife ({@code CraftingHandler}) kills two
 * creatures of the caught kind at the crafter, so their drops fall there, and leaves an empty trap.
 */
public class BoxTrapItem extends BlockItem {
    // The full traps whose catch a craft already killed: vanilla notifies a shift-click craft twice.
    private static final Set<ItemStack> BUTCHERED = Collections.newSetFromMap(new WeakHashMap<>());

    public BoxTrapItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** The registry id of the caught creature's type, or an empty string. */
    public static String trappedEntityName(ItemStack stack) {
        return EncounterData.getString(EncounterData.customData(stack), BoxTrapBlockEntity.ENTITY_NAME);
    }

    public static boolean isFull(ItemStack stack) {
        return !trappedEntityName(stack).isEmpty();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!isFull(stack)) {
            return super.useOn(context);
        }
        BlockPlaceContext place = new BlockPlaceContext(context);
        BlockPos pos = place.getClickedPos();
        Player player = context.getPlayer();
        if (!place.canPlace() || player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
        }
        Level level = context.getLevel();
        if (!level.isClientSide()) {
            CompoundTag data = EncounterData.customData(stack);
            CompoundTag entityData = EncounterData.getCompound(data, BoxTrapBlockEntity.ENTITY_DATA);
            // Released creatures get a new UUID, so a copied trap cannot collide with one already released.
            entityData.remove("UUID");
            Entity entity = EncounterData.load(entityData, level);
            if (entity != null) {
                entity.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                level.addFreshEntity(entity);
            }
            data.remove(BoxTrapBlockEntity.ENTITY_NAME);
            data.remove(BoxTrapBlockEntity.ENTITY_DATA);
            EncounterData.setCustomData(stack, data);
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=1.21.2 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        Component name = trappedName(stack);
        if (name != null) {
            lines.accept(name);
        }
    }
    //?} elif >=1.21 {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Component name = trappedName(stack);
        if (name != null) {
            lines.add(name);
        }
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        Component name = trappedName(stack);
        if (name != null) {
            lines.add(name);
        }
    }
    *///?}

    private static Component trappedName(ItemStack stack) {
        String id = trappedEntityName(stack);
        if (id.isEmpty()) {
            return null;
        }
        return EncounterData.type(id).<Component>map(EntityType::getDescription).orElse(Component.literal(id));
    }

    //? if >=26.1 {
    @Override
    public void onCraftedBy(ItemStack stack, Player player) {
        super.onCraftedBy(stack, player);
        butcher(player.level(), player);
    }
    //?} else {
    /*@Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);
        butcher(level, player);
    }
    *///?}

    // CraftingHandler.onCrafting: a crafted Box Trap made from a full Box Trap kills two of its creatures.
    private void butcher(Level level, Player player) {
        if (this != ModItems.BOX_TRAP.get() || !(level instanceof ServerLevel server) || player.containerMenu == null) {
            return;
        }
        for (Slot slot : player.containerMenu.slots) {
            ItemStack input = slot.getItem();
            if (!(slot.container instanceof CraftingContainer) || input.getItem() != this || !isFull(input)
                    || !BUTCHERED.add(input)) {
                continue;
            }
            EntityType<?> type = EncounterData.type(trappedEntityName(input)).orElse(null);
            if (type == null) {
                continue;
            }
            for (int i = 0; i < 2; i++) {
                if (EncounterData.create(type, server) instanceof LivingEntity victim) {
                    victim.setPos(player.getX(), player.getY(), player.getZ());
                    server.addFreshEntity(victim);
                    victim.die(server.damageSources().generic());
                    victim.discard();
                }
            }
        }
    }
}
