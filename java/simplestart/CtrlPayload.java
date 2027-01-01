package simplestart;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CtrlPayload(boolean held) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CtrlPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("simplestart", "ctrl"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CtrlPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, CtrlPayload::held, CtrlPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
