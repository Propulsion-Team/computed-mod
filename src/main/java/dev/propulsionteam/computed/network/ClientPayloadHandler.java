package dev.propulsionteam.computed.network;

import dev.propulsionteam.computed.client.ClientScreens;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void open(OpenComputerPayload payload, IPayloadContext context) {
        ClientScreens.openComputer(payload.pos(), payload.graph());
    }

    public static void values(NodeValuesPayload payload, IPayloadContext context) {
        ClientScreens.liveValues(payload.pos(), payload.values());
    }
}
