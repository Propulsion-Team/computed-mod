package dev.propulsionteam.computed.client;

import dev.propulsionteam.computed.graph.ComputerGraph;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class ClientScreens {
    private ClientScreens() {}

    public static void openComputer(BlockPos pos, ComputerGraph graph) {
        Minecraft.getInstance().setScreen(new ComputerScreen(pos, graph));
    }

    public static void liveValues(BlockPos pos, java.util.Map<Integer, double[]> values) {
        if (Minecraft.getInstance().screen instanceof ComputerScreen screen) {
            screen.setLive(pos, values);
        }
    }
}
