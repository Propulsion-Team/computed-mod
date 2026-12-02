package dev.propulsionteam.computed.content.blocks;

import java.io.IOException;

import dev.propulsionteam.computed.content.ComputedRegistries;
import dev.propulsionteam.computed.graph.ComputerGraph;

import dev.propulsionteam.computed.graph.ProgramIds;
import dev.propulsionteam.computed.runtime.GraphRuntime;
import dev.propulsionteam.computed.graph.ProgramStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ComputerBlockEntity extends BlockEntity {
    private static final String PROGRAM_TAG = "program";

    private long programId;
    private GraphRuntime runtime;
    private long runtimeProgram;

    public ComputerBlockEntity(BlockPos pos, BlockState state) {
        super(ComputedRegistries.COMPUTER_BLOCK_ENTITY.get(), pos, state);
    }

    public long programId() {
        return programId;
    }

    public void ensureProgram(MinecraftServer server) {
        if (programId != 0) {
            return;
        }
        programId = ProgramIds.get(server).next();
        ProgramStorage.of(server).save(programId, ComputerGraph.demo());
        setChanged();
    }

    public void serverTick(net.minecraft.world.level.Level level) {
        if (programId == 0 || level.getServer() == null) {
            return;
        }
        try {
            ComputerGraph graph = program(level.getServer());
            if (runtime == null || runtimeProgram != programId) {
                runtime = new GraphRuntime(programId, this);
                runtimeProgram = programId;
            }
            runtime.tick(level, graph);
            if (level.getGameTime() % 4 == 0 && !runtime.live().isEmpty()) {
                var viewer = dev.propulsionteam.computed.graph.ProgramStorage.of(level.getServer())
                        .viewerOf(programId, getBlockPos());
                if (viewer != null) {
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(viewer,
                            new dev.propulsionteam.computed.network.NodeValuesPayload(
                                    getBlockPos(), new java.util.HashMap<>(runtime.live())));
                }
            }
        } catch (IOException | RuntimeException e) {
            dev.propulsionteam.computed.Computed.LOGGER.error("Program {} failed", programId, e);
            runtime = null;
        }
    }

    private final int[] outputs = new int[6];

    public void applyOutputs(int[] next) {
        boolean changed = false;
        for (int i = 0; i < outputs.length; i++) {
            if (outputs[i] != next[i]) {
                outputs[i] = next[i];
                changed = true;
            }
        }
        if (changed && level != null) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    public int output(net.minecraft.core.Direction side) {
        return outputs[side.get3DDataValue()];
    }

    public boolean isCreative() {
        return getBlockState().is(ComputedRegistries.CREATIVE_COMPUTER_BLOCK.get());
    }

    public void runCommand(String text) {
        if (!isCreative() || text == null || text.isBlank()
                || !(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        String command = text.startsWith("/") ? text.substring(1) : text;
        if (command.isBlank()) {
            return;
        }
        MinecraftServer server = serverLevel.getServer();
        var source = server.createCommandSourceStack()
                .withLevel(serverLevel)
                .withPosition(net.minecraft.world.phys.Vec3.atCenterOf(worldPosition))
                .withPermission(4)
                .withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, command);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            dev.propulsionteam.computed.integration.create.CreateRedstoneLinks.clear(this);
        }
    }

    public boolean handleWidgetInput(java.util.UUID id, double value) {
        return runtime != null && runtime.input(id, value);
    }

    public ComputerGraph program(MinecraftServer server) throws IOException {
        return ProgramStorage.of(server).load(programId);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong(PROGRAM_TAG, programId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        programId = tag.getLong(PROGRAM_TAG);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (programId != 0) {
            builder.set(ComputedRegistries.PROGRAM_ID.get(), programId);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        Long id = input.get(ComputedRegistries.PROGRAM_ID.get());
        if (id != null) {
            programId = id;
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(PROGRAM_TAG);
    }
}
