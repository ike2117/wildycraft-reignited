package io.github.ike2117.wildycraft.world.boat;

//? if <26.1 {
/*import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/^* A boat with a chest of one of Gielinor's woods. To vanilla it is an oak one, which has the same shape and size. ^/
final class GielinorChestBoat extends ChestBoat {
    private final Supplier<Item> item;
    private final Supplier<Block> planks;

    GielinorChestBoat(EntityType<? extends Boat> type, Level level, Supplier<Item> item, Supplier<Block> planks) {
        super(type, level);
        this.item = item;
        this.planks = planks;
    }

    @Override
    public Item getDropItem() {
        return item.get();
    }

    /^* A boat that falls onto land breaks into planks, which here are those of its own wood. ^/
    @Override
    @Nullable
    public ItemEntity spawnAtLocation(ItemLike dropped) {
        return super.spawnAtLocation(dropped.asItem() == Items.OAK_PLANKS ? planks.get() : dropped);
    }
}
*///?}
