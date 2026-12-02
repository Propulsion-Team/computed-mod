package dev.propulsionteam.computed.network;

import java.io.IOException;

import dev.propulsionteam.computed.Computed;
import dev.propulsionteam.computed.content.blocks.ComputerBlockEntity;
import dev.propulsionteam.computed.content.monitors.MonitorBlockEntity;
import dev.propulsionteam.computed.content.monitors.widgets.SliderWidget;
import dev.propulsionteam.computed.content.monitors.widgets.Widget;
import dev.propulsionteam.computed.graph.ComputerGraph;
import dev.propulsionteam.computed.graph.ProgramStorage;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ComputedNetworking {
    private static final String VERSION = "1";
    public static final int SCREEN_PX_PER_BLOCK = 64;
    public static final int BEZEL_MODEL_PIXELS = 2;
    public static final int MODEL_PIXELS_PER_BLOCK = 16;
    public static final int SCREEN_BEZEL_PX = SCREEN_PX_PER_BLOCK * BEZEL_MODEL_PIXELS / MODEL_PIXELS_PER_BLOCK;

    private ComputedNetworking() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ComputedNetworking::onRegister);
    }

    private static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(OpenComputerPayload.TYPE, OpenComputerPayload.CODEC, ClientPayloadHandler::open);
        registrar.playToClient(NodeValuesPayload.TYPE, NodeValuesPayload.CODEC, ClientPayloadHandler::values);
        registrar.playToServer(EditGraphPayload.TYPE, EditGraphPayload.CODEC, ComputedNetworking::handleEdit);
        registrar.playToServer(CloseComputerPayload.TYPE, CloseComputerPayload.CODEC, ComputedNetworking::handleClose);
        registrar.playToServer(
                MonitorClickPayload.TYPE, MonitorClickPayload.STREAM_CODEC, ComputedNetworking::handleMonitorClick);
    }

    private static ComputerBlockEntity computerAt(Player player, net.minecraft.core.BlockPos pos) {
        if (!player.level().isLoaded(pos)) {
            return null;
        }
        return player.level().getBlockEntity(pos) instanceof ComputerBlockEntity computer ? computer : null;
    }

    private static void handleEdit(EditGraphPayload payload, IPayloadContext context) {
        Player player = context.player();
        ComputerBlockEntity computer = computerAt(player, payload.pos());
        if (computer == null || player.getServer() == null) {
            return;
        }
        ProgramStorage storage = ProgramStorage.of(player.getServer());
        long id = computer.programId();
        if (id == 0 || !storage.isViewer(id, player, payload.pos())) {
            return;
        }
        try {
            ComputerGraph graph = storage.load(id);
            if (payload.edit().apply(graph)) {
                storage.save(id, graph);
            }
        } catch (IOException e) {
            Computed.LOGGER.error("Cannot update program {}", id, e);
        }
    }

    private static void handleClose(CloseComputerPayload payload, IPayloadContext context) {
        Player player = context.player();
        ComputerBlockEntity computer = computerAt(player, payload.pos());
        if (computer != null && computer.programId() != 0 && player.getServer() != null) {
            ProgramStorage.of(player.getServer()).release(computer.programId(), player);
        }
    }

    private static void handleMonitorClick(MonitorClickPayload payload, IPayloadContext context) {
        Player player = context.player();
        net.minecraft.core.BlockPos originPos = payload.originPos();
        if (!player.level().isLoaded(originPos)
                || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(originPos)) > 64.0) {
            return;
        }
        if (!(player.level().getBlockEntity(originPos) instanceof MonitorBlockEntity origin)
                || origin.getOwnerComputerPos() == null) {
            return;
        }
        ComputerBlockEntity computer = computerAt(player, origin.getOwnerComputerPos());
        if (computer == null) {
            return;
        }
        int screenW = origin.getWidth() * SCREEN_PX_PER_BLOCK;
        int screenH = origin.getHeight() * SCREEN_PX_PER_BLOCK;
        int px = Math.min(screenW - 1, Math.max(0, (int) Math.floor(payload.u() * screenW)));
        int py = Math.min(screenH - 1, Math.max(0, (int) Math.floor(payload.v() * screenH)));
        for (Widget w : origin.getDrawList().widgets()) {
            if (px < w.x() || px >= w.x() + w.w() || py < w.y() || py >= w.y() + w.h()) {
                continue;
            }
            double value = 1.0;
            if (w instanceof SliderWidget) {
                value = w.w() <= 0 ? 0.0 : (double) (px - w.x()) / (double) w.w();
            }
            if (computer.handleWidgetInput(w.id(), value)) {
                return;
            }
        }
    }
}
