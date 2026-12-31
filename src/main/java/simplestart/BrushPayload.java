package simplestart;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

// Tells the game window which item is showing, and how far out it is
public record BrushPayload(BlockPos pos, Direction face, ItemStack stack, int stage) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BrushPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("simplestart", "brush"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BrushPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BrushPayload::pos,
            Direction.STREAM_CODEC, BrushPayload::face,
            ItemStack.OPTIONAL_STREAM_CODEC, BrushPayload::stack,
            ByteBufCodecs.VAR_INT, BrushPayload::stage,
            BrushPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
