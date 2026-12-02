package dev.propulsionteam.computed.graph;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import dev.propulsionteam.computed.Computed;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

public final class ProgramStorage {
    public static final double RANGE_SQR = 16.0 * 16.0;
    private static final String EXTENSION = ".program";

    private static ProgramStorage current;

    private final MinecraftServer server;
    private final Path directory;
    private final Map<Long, ComputerGraph> cache = new HashMap<>();
    private final Map<Long, Lock> locks = new HashMap<>();

    private record Lock(UUID player, ResourceKey<Level> dimension, BlockPos pos) {
    }

    private ProgramStorage(MinecraftServer server) {
        this.server = server;
        this.directory = server.getWorldPath(LevelResource.ROOT).resolve("computed").resolve("programs");
    }

    public static synchronized ProgramStorage of(MinecraftServer server) {
        if (current == null || current.server != server) {
            current = new ProgramStorage(server);
        }
        return current;
    }

    public static synchronized void shutdown() {
        current = null;
    }

    private Path file(long id) {
        return directory.resolve(id + EXTENSION);
    }

    public boolean exists(long id) {
        return cache.containsKey(id) || Files.exists(file(id));
    }

    public ComputerGraph load(long id) throws IOException {
        ComputerGraph cached = cache.get(id);
        if (cached != null) {
            return cached;
        }
        Path path = file(id);
        if (!Files.exists(path)) {
            throw new IOException("Program " + id + " does not exist");
        }
        try {
            ComputerGraph graph = ComputerGraph.fromBase64(Files.readString(path, StandardCharsets.UTF_8).trim());
            cache.put(id, graph);
            return graph;
        } catch (RuntimeException e) {
            throw new IOException("Program " + id + " is unreadable", e);
        }
    }

    public void save(long id, ComputerGraph graph) {
        cache.put(id, graph);
        try {
            Files.createDirectories(directory);
            Path tmp = directory.resolve(id + EXTENSION + ".tmp");
            Files.writeString(tmp, graph.toBase64(), StandardCharsets.UTF_8);
            Files.move(tmp, file(id), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Computed.LOGGER.error("Failed to save program {}", id, e);
        }
    }

    public boolean tryAcquire(long id, ServerPlayer player, BlockPos pos) {
        Lock lock = locks.get(id);
        if (lock != null && !lock.player.equals(player.getUUID()) && isActive(lock)) {
            return false;
        }
        locks.put(id, new Lock(player.getUUID(), player.level().dimension(), pos));
        return true;
    }

    public boolean isViewer(long id, Player player, BlockPos pos) {
        Lock lock = locks.get(id);
        return lock != null && lock.player.equals(player.getUUID()) && lock.pos.equals(pos)
                && player.level().dimension() == lock.dimension
                && player.distanceToSqr(pos.getCenter()) <= RANGE_SQR;
    }

    public ServerPlayer viewerOf(long id, BlockPos pos) {
        Lock lock = locks.get(id);
        if (lock == null || !lock.pos.equals(pos) || !isActive(lock)) {
            return null;
        }
        return server.getPlayerList().getPlayer(lock.player);
    }

    public void release(long id, Player player) {
        Lock lock = locks.get(id);
        if (lock != null && lock.player.equals(player.getUUID())) {
            locks.remove(id);
        }
    }

    private boolean isActive(Lock lock) {
        ServerPlayer player = server.getPlayerList().getPlayer(lock.player);
        return player != null && player.level().dimension() == lock.dimension
                && player.distanceToSqr(lock.pos.getCenter()) <= RANGE_SQR;
    }
}
