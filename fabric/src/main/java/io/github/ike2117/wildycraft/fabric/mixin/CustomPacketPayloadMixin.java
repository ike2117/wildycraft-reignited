package io.github.ike2117.wildycraft.fabric.mixin;

//? if >=1.20.5 {
import io.github.ike2117.wildycraft.fabric.FabricNetworking;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the Runescape inventory payloads to each custom payload codec vanilla builds, so they are encoded and decoded
 * like vanilla's own payloads instead of being discarded.
 */
@Mixin(CustomPacketPayload.class)
interface CustomPacketPayloadMixin {
    @Inject(method = "codec(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$FallbackProvider;Ljava/util/List;)Lnet/minecraft/network/codec/StreamCodec;",
            at = @At("RETURN"), cancellable = true)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <B extends FriendlyByteBuf> void wildycraft$addPayloads(CustomPacketPayload.FallbackProvider<B> fallback,
            List<CustomPacketPayload.TypeAndCodec<? super B, ?>> types, CallbackInfoReturnable<StreamCodec<B, CustomPacketPayload>> cir) {
        if (types.stream().anyMatch(type -> FabricNetworking.PAYLOAD_TYPES.stream()
                .anyMatch(ours -> ours.type().id().equals(type.type().id())))) {
            return;
        }
        List<CustomPacketPayload.TypeAndCodec<? super B, ?>> extended = new ArrayList<>(types);
        extended.addAll((List) FabricNetworking.PAYLOAD_TYPES);
        cir.setReturnValue(CustomPacketPayload.codec(fallback, extended));
    }
}
//?}
