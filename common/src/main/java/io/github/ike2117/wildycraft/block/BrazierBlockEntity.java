package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.entity.mob.InadequacyEntity;
import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import io.github.ike2117.wildycraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Brazier ({@code TileEntityBrazier}). A Dream Potion poured on its fire starts a 200 tick countdown that greets
 * nearby players to the Arena of Dreams and then summons The Inadequacy on top of the Brazier.
 */
public class BrazierBlockEntity extends EncounterBlockEntity {
    public static final int COUNTDOWN = 200;

    private int countdown = COUNTDOWN;
    private boolean start;

    public BrazierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BRAZIER.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BrazierBlockEntity brazier) {
        if (!brazier.start) {
            return;
        }
        brazier.countdown--;
        switch (brazier.countdown) {
            case 190 -> brazier.announce(level, "Welcome to the Arena of Dreams.");
            case 130 -> brazier.announce(level, "You have chosen to battle...");
            case 60 -> brazier.announce(level, "But can you face your own Inadequacy?");
            default -> {
            }
        }
        if (brazier.countdown < 0) {
            InadequacyEntity inadequacy = new InadequacyEntity(ModEntities.THE_INADEQUACY.get(), level);
            // 1.7.10 placed it on the Brazier's corner, as the spawn position below.
            inadequacy.setPos(pos.getX(), pos.getY() + 1, pos.getZ());
            inadequacy.setYRot(level.getRandom().nextFloat() * 360.0F);
            level.addFreshEntity(inadequacy);
            brazier.start = false;
            brazier.countdown = 300;
        }
        brazier.setChanged();
    }

    private void announce(Level level, String message) {
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(12.0))) {
            player.sendSystemMessage(Component.literal(message));
        }
    }

    /** Starts the Arena of Dreams countdown, as a Dream Potion does. */
    public void startCountdown() {
        start = true;
        setChanged();
    }

    public boolean isCounting() {
        return start;
    }

    public int countdown() {
        return countdown;
    }

    @Override
    protected void read(Data data) {
        countdown = data.getInt("countdown", COUNTDOWN);
        start = data.getBoolean("start");
    }

    @Override
    protected void write(Data data) {
        data.putInt("countdown", countdown);
        data.putBoolean("start", start);
    }
}
