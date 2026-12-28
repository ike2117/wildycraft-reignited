package io.github.ike2117.wildycraft.mixin.client;

//? if >=26.1 {
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the home teleport hold a player still. NeoForge's movement event gives the input, whose direction cannot be set from outside. */
@Mixin(ClientInput.class)
public interface ClientInputAccessor {
    @Accessor("moveVector")
    void wildycraft$setMoveVector(Vec2 direction);
}
//?}
