package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.fabric.PlayerStateHolder;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.1 {
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
*///?}

/**
 * Keeps the Runescape inventory and Lunar timers of each player ({@link WildyPlayerState}) in a field, saves them with
 * the player, and drops the inventory with the rest of a dying player's items.
 */
@Mixin(Player.class)
abstract class PlayerMixin implements PlayerStateHolder {
    @Unique
    private final WildyPlayerState wildycraft$state = new WildyPlayerState();

    @Override
    public WildyPlayerState wildycraft$playerState() {
        return wildycraft$state;
    }

    //? if >=26.1 {
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void wildycraft$saveState(ValueOutput output, CallbackInfo ci) {
        wildycraft$state.save(output.child(WildyPlayerState.SAVE_KEY));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void wildycraft$loadState(ValueInput input, CallbackInfo ci) {
        input.child(WildyPlayerState.SAVE_KEY).ifPresent(wildycraft$state::load);
    }

    @Inject(method = "dropEquipment", at = @At("HEAD"))
    private void wildycraft$dropState(ServerLevel level, CallbackInfo ci) {
        wildycraft$dropOnDeath();
    }
    //?} elif >=1.20.5 {
    /*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void wildycraft$saveState(CompoundTag tag, CallbackInfo ci) {
        tag.put(WildyPlayerState.SAVE_KEY, wildycraft$state.save(((Player) (Object) this).registryAccess()));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void wildycraft$loadState(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(WildyPlayerState.SAVE_KEY, Tag.TAG_COMPOUND)) {
            wildycraft$state.load(tag.getCompound(WildyPlayerState.SAVE_KEY), ((Player) (Object) this).registryAccess());
        }
    }

    @Inject(method = "dropEquipment", at = @At("HEAD"))
    private void wildycraft$dropState(CallbackInfo ci) {
        wildycraft$dropOnDeath();
    }
    *///?} else {
    /*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void wildycraft$saveState(CompoundTag tag, CallbackInfo ci) {
        tag.put(WildyPlayerState.SAVE_KEY, wildycraft$state.save());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void wildycraft$loadState(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(WildyPlayerState.SAVE_KEY, Tag.TAG_COMPOUND)) {
            wildycraft$state.load(tag.getCompound(WildyPlayerState.SAVE_KEY));
        }
    }

    @Inject(method = "dropEquipment", at = @At("HEAD"))
    private void wildycraft$dropState(CallbackInfo ci) {
        wildycraft$dropOnDeath();
    }
    *///?}

    @Unique
    private void wildycraft$dropOnDeath() {
        if ((Object) this instanceof ServerPlayer player) {
            wildycraft$state.dropOnDeath(player);
        }
    }
}
