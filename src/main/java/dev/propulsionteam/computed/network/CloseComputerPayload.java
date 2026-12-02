package dev.propulsionteam.computed.network;

import dev.propulsionteam.computed.Computed;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CloseComputerPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<CloseComputerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Computed.MODID, "close_computer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CloseComputerPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBlockPos(payload.pos),
            buf -> new CloseComputerPayload(buf.readBlockPos()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
