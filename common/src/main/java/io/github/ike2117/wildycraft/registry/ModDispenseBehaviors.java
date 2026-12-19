package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
//? if >=1.20.5 {
import net.minecraft.core.dispenser.BlockSource;
//?} else {
/*import net.minecraft.core.BlockSource;
*///?}
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/** Dispenser behaviors for the four elemental runes, matching 1.7.10 {@code DispenserBehavior*Rune}. */
public final class ModDispenseBehaviors {
    private ModDispenseBehaviors() {
    }

    public static void register() {
        DispenserBlock.registerBehavior(ModItems.AIR_RUNE.get(), new SpellRuneDispenseBehavior(SpellElement.AIR));
        DispenserBlock.registerBehavior(ModItems.WATER_RUNE.get(), new SpellRuneDispenseBehavior(SpellElement.ICE));
        DispenserBlock.registerBehavior(ModItems.EARTH_RUNE.get(), new SpellRuneDispenseBehavior(SpellElement.EARTH));
        DispenserBlock.registerBehavior(ModItems.FIRE_RUNE.get(), new SpellRuneDispenseBehavior(SpellElement.FIRE));
    }

    private static final class SpellRuneDispenseBehavior extends DefaultDispenseItemBehavior {
        private static final float VELOCITY = 1.1F;
        private static final float UNCERTAINTY = 6.0F;
        private final SpellElement element;

        private SpellRuneDispenseBehavior(SpellElement element) {
            this.element = element;
        }

        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            //? if >=1.20.5 {
            Level level = source.level();
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            //?} else {
            /*Level level = source.getLevel();
            Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
            *///?}
            Position pos = DispenserBlock.getDispensePosition(source);
            SpellBlastEntity blast = new SpellBlastEntity(level, pos.x(), pos.y(), pos.z(), element);
            blast.pickup = SpellBlastEntity.Pickup.DISALLOWED;
            if (element == SpellElement.AIR) {
                blast.setSpellKnockback(3);
            }
            ((Projectile) blast).shoot(facing.getStepX(), facing.getStepY() + 0.1F, facing.getStepZ(), VELOCITY, UNCERTAINTY);
            level.addFreshEntity(blast);
            stack.shrink(1);
            return stack;
        }

        @Override
        protected void playSound(BlockSource source) {
            //? if >=1.20.5 {
            source.level().levelEvent(1002, source.pos(), 0);
            //?} else {
            /*source.getLevel().levelEvent(1002, source.getPos(), 0);
            *///?}
        }
    }
}
