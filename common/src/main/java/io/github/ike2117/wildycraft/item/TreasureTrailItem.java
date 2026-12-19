package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.block.EncounterData;
import io.github.ike2117.wildycraft.menu.TreasureTrailMenu;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.world.WildyLoot;
import static io.github.ike2117.wildycraft.registry.ModItems.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class TreasureTrailItem extends TrailUseItem {
    private static final String TYPE = "ClueScrollType", LENGTH = "ClueScrollLength";
    private static final String[] ENTITIES = {"pig", "cow", "sheep", "chicken", "zombified_piglin", "spider", "snow_golem"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public TreasureTrailItem(Properties properties) {
        super(properties);
    }

    private static int read(CompoundTag tag, String key) {
        return EncounterData.getInt(tag, key, 0);
    }

    private static Block block(CompoundTag tag) {
        return List.of(Blocks.BOOKSHELF, Blocks.IRON_ORE, ModBlocks.HALLOWEEN_CANDY_BOX.get(),
                Blocks.SNOW_BLOCK, Blocks.GRAVEL, Blocks.CRAFTING_TABLE).get(Math.floorMod(read(tag, "TargetBlock"), 6));
    }

    private static EntityType<?> entity(CompoundTag tag) {
        String id = EncounterData.getString(tag, "EntityName");
        return switch (id) {
            case "PigZombie" -> EntityType.ZOMBIFIED_PIGLIN;
            case "SnowMan" -> EntityType.SNOW_GOLEM;
            default -> EntityType.byString(id.toLowerCase(java.util.Locale.ROOT)).orElse(EntityType.PIG);
        };
    }

    private static int slot(CompoundTag tag, int index) {
        return Math.floorMod(read(tag, "Slot" + index), 4);
    }

    private static Item armor(CompoundTag tag, int index) {
        Item[] choices = switch (slot(tag, index)) {
            case 0 -> new Item[]{Items.LEATHER_HELMET, Items.IRON_HELMET, Items.GOLDEN_HELMET, Items.DIAMOND_HELMET,
                    MITHRIL_MED_HELM.get(), ADAMANT_MED_HELM.get(), Items.CARVED_PUMPKIN};
            case 1 -> new Item[]{Items.LEATHER_CHESTPLATE, Items.IRON_CHESTPLATE, Items.GOLDEN_CHESTPLATE,
                    Items.DIAMOND_CHESTPLATE, MITHRIL_PLATEBODY.get(), ADAMANT_PLATEBODY.get()};
            case 2 -> new Item[]{Items.LEATHER_LEGGINGS, Items.IRON_LEGGINGS, Items.GOLDEN_LEGGINGS,
                    Items.DIAMOND_LEGGINGS, MITHRIL_PLATELEGS.get(), ADAMANT_PLATELEGS.get()};
            default -> new Item[]{Items.LEATHER_BOOTS, Items.IRON_BOOTS, Items.GOLDEN_BOOTS, Items.DIAMOND_BOOTS,
                    MITHRIL_BOOTS.get(), ADAMANT_BOOTS.get()};
        };
        return choices[Math.floorMod(read(tag, "Armor" + index), choices.length)];
    }

    public static String clue(ItemStack stack) {
        CompoundTag tag = EncounterData.customData(stack);
        int x = read(tag, "xCoord"), z = read(tag, "zCoord");
        return switch (read(tag, TYPE)) {
            case 1 -> Math.abs(x) + (x < 0 ? " West, " : " East, ") + Math.abs(z) + (z < 0 ? " North" : " South");
            case 2 -> "Stand on top: " + block(tag).getName().getString();
            case 3 -> "A " + entity(tag).getDescription().getString() + " has it";
            case 4 -> "Equip: " + new ItemStack(armor(tag, 0)).getHoverName().getString() + ", "
                    + new ItemStack(armor(tag, 1)).getHoverName().getString() + ", "
                    + new ItemStack(armor(tag, 2)).getHoverName().getString();
            default -> "Open again to generate this clue";
        };
    }

    private static boolean solved(Player player, CompoundTag tag) {
        switch (read(tag, TYPE)) {
            case 1:
                return Math.abs(player.getX() - read(tag, "xCoord")) < 5 && Math.abs(player.getZ() - read(tag, "zCoord")) < 5;
            case 2:
                BlockPos center = player.blockPosition().below();
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                    if (player.level().getBlockState(pos).is(block(tag))) return true;
                }
                return false;
            case 3:
                var target = entity(tag);
                return !player.level().getEntities(player, player.getBoundingBox().inflate(5, 2, 5), e -> e.getType() == target).isEmpty();
            case 4:
                for (int i = 0; i < 3; i++) {
                    if (!player.getItemBySlot(SLOTS[slot(tag, i)]).is(armor(tag, i))) return false;
                }
                return true;
            default:
                return false;
        }
    }

    @Override
    void activate(Player player, ItemStack stack) {
        if (player.level().isClientSide()) return;
        CompoundTag tag = EncounterData.customData(stack);
        boolean first = read(tag, TYPE) == 0;
        if (!first && !solved(player, tag)) {
            player.inventoryMenu.broadcastChanges();
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new TreasureTrailMenu(id, inventory),
                    Component.literal("Treasure Trail")));
            return;
        }
        var random = player.getRandom();
        int length = read(tag, LENGTH);
        if (!first && length == 0) {
            if (!player.isCreative()) {
                var chest = WildyLoot.placeChest(player);
                if (chest == null) return;
                WildyLoot.fillDungeonChest(chest, random);
                var rewards = List.of(RUNE_MED_HELM_T, RUNE_PLATEBODY_T, RUNE_PLATELEGS_T, RUNE_BOOTS_T,
                        RUNE_MED_HELM_G, RUNE_PLATEBODY_G, RUNE_PLATELEGS_G, RUNE_BOOTS_G, TOP_HAT, ONYX);
                chest.setItem(0, new ItemStack(random.nextInt(50) == 0 ? PURPLE_PARTYHAT.get()
                        : rewards.get(random.nextInt(rewards.size())).get()));
                player.sendSystemMessage(Component.literal("Congratulations! You completed a Treasure Trail."));
            }
            stack.shrink(1);
            return;
        }
        tag.putInt(LENGTH, first ? random.nextInt(2) + 1 : length - 1);
        int roll = random.nextInt(10);
        int type = roll < 3 ? 1 : roll < 5 ? 2 : roll < 7 ? 3 : 4;
        tag.putInt(TYPE, type);
        switch (type) {
            case 1 -> {
                double angle = random.nextDouble() * Math.PI * 2;
                tag.putInt("xCoord", (int) (player.getX() + 70 * Math.cos(angle)));
                tag.putInt("zCoord", (int) (player.getZ() + 70 * Math.sin(angle)));
            }
            case 2 -> tag.putInt("TargetBlock", random.nextInt(6));
            case 3 -> tag.putString("EntityName", "minecraft:" + ENTITIES[random.nextInt(ENTITIES.length)]);
            case 4 -> {
                int skip = random.nextInt(4), index = 0;
                for (int i = 0; i < 4; i++) {
                    if (i == skip) continue;
                    tag.putInt("Slot" + index, i);
                    tag.putInt("Armor" + index++, random.nextInt(i == 0 ? 7 : 6));
                }
            }
        }
        EncounterData.setCustomData(stack, tag);
        player.sendSystemMessage(Component.literal(first ? "Generated New Treasure Trail!" : "You got a new Clue Scroll!"));
    }
}
