package io.github.ike2117.wildycraft.world.boat;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.world.boat.platform.BoatPlatform;
import net.minecraft.core.BlockPos;
//? if <1.21 {
/^import net.minecraft.core.BlockSource;
^///?}
import net.minecraft.core.Direction;
//? if >=1.21 {
import net.minecraft.core.dispenser.BlockSource;
//?}
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

/^* Puts a boat of its own type onto the water in front of a dispenser, and throws the item where there is none. ^/
final class GielinorBoatDispenser extends DefaultDispenseItemBehavior {
    private static final double GAP = 0.5625;
    private static final double UP = 1.125;
    private final DefaultDispenseItemBehavior thrown = new DefaultDispenseItemBehavior();
    private final EntityType<? extends Boat> boat;

    GielinorBoatDispenser(EntityType<? extends Boat> boat) {
        this.boat = boat;
    }

    @Override
    public ItemStack execute(BlockSource source, ItemStack stack) {
        //? if >=1.21 {
        ServerLevel level = source.level();
        Direction facing = source.state().getValue(DispenserBlock.FACING);
        BlockPos front = source.pos().relative(facing);
        Vec3 center = source.center();
        //?} else {
        /^ServerLevel level = source.getLevel();
        Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
        BlockPos front = source.getPos().relative(facing);
        Vec3 center = new Vec3(source.x(), source.y(), source.z());
        ^///?}
        Boat made = GielinorBoatItem.create(boat, level, center, facing.toYRot(), stack, null);
        boolean afloat = BoatPlatform.floatsOn(made, level.getFluidState(front));
        if (!afloat && !(level.getBlockState(front).isAir() && BoatPlatform.floatsOn(made, level.getFluidState(front.below())))) {
            return thrown.dispense(source, stack);
        }
        double out = GAP + boat.getWidth() / 2;
        GielinorBoatItem.move(made, center.add(facing.getStepX() * out, facing.getStepY() * UP + (afloat ? 1 : 0), facing.getStepZ() * out));
        // It stays in the dispenser if another mod forbids the boat.
        if (level.addFreshEntity(made)) {
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    protected void playSound(BlockSource source) {
        //? if >=1.21 {
        source.level().levelEvent(1000, source.pos(), 0);
        //?} else {
        /^source.getLevel().levelEvent(1000, source.getPos(), 0);
        ^///?}
    }
}
*///?}
