package dev.propulsionteam.computed.network;

import dev.propulsionteam.computed.Computed;
import dev.propulsionteam.computed.graph.ComputerGraph;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenComputerPayload(BlockPos pos, ComputerGraph graph) implements CustomPacketPayload {
    public static final Type<OpenComputerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Computed.MODID, "open_computer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenComputerPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeByteArray(payload.graph.toBytes());
            },
            buf -> new OpenComputerPayload(buf.readBlockPos(), ComputerGraph.fromBytes(buf.readByteArray())));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
