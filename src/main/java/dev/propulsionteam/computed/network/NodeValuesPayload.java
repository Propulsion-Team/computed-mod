package dev.propulsionteam.computed.network;

import java.util.HashMap;
import java.util.Map;

import dev.propulsionteam.computed.Computed;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record NodeValuesPayload(BlockPos pos, Map<Integer, double[]> values) implements CustomPacketPayload {
    public static final Type<NodeValuesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Computed.MODID, "node_values"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NodeValuesPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeVarInt(payload.values.size());
                payload.values.forEach((node, numbers) -> {
                    buf.writeVarInt(node);
                    buf.writeByte(numbers.length);
                    for (double number : numbers) {
                        buf.writeDouble(number);
                    }
                });
            },
            buf -> {
                BlockPos pos = buf.readBlockPos();
                int count = buf.readVarInt();
                Map<Integer, double[]> values = new HashMap<>();
                for (int i = 0; i < count && i < 4096; i++) {
                    int node = buf.readVarInt();
                    double[] numbers = new double[buf.readUnsignedByte()];
                    for (int j = 0; j < numbers.length; j++) {
                        numbers[j] = buf.readDouble();
                    }
                    values.put(node, numbers);
                }
                return new NodeValuesPayload(pos, values);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
