package dev.propulsionteam.computed.network;

import dev.propulsionteam.computed.Computed;
import dev.propulsionteam.computed.graph.edit.GraphEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record EditGraphPayload(BlockPos pos, GraphEdit edit) implements CustomPacketPayload {
    public static final Type<EditGraphPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Computed.MODID, "edit_graph"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EditGraphPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                payload.edit.write(buf);
            },
            buf -> new EditGraphPayload(buf.readBlockPos(), GraphEdit.read(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
