package dev.propulsionteam.computed.content.projector;

import dev.propulsionteam.computed.content.ComputedRegistries;
import dev.propulsionteam.computed.content.monitors.widgets.WidgetDrawList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ProjectorBlockEntity extends BlockEntity {
    public static final int DEFAULT_DISTANCE = 5;
    public static final int MAX_DISTANCE = 15;
    /** Screen width in blocks per block of distance; the screen is always 16:9. */
    public static final double WIDTH_PER_DISTANCE = 0.9;
    public static final int PIXELS_PER_BLOCK = 64;
    public static final double MAX_WIDTH = 16.0;
    public static final float ANIMATION_SECONDS = 1.1f;

    private static final int OWNER_EXPIRY_TICKS = 5;
    private static final String NBT_OWNER = "OwnerPos";
    private static final String NBT_DRAW_LIST = "DrawList";
    private static final String NBT_DISTANCE = "Distance";

    @Nullable private BlockPos ownerComputerPos;
    private int ticksSinceOwnerRefresh = Integer.MAX_VALUE / 2;
    private WidgetDrawList drawList = WidgetDrawList.EMPTY;
    private int distance = DEFAULT_DISTANCE;
    private boolean powered;
    /** Requested screen width in blocks; 0 = derive from the distance. */
    private double requestedWidth;

    /** Client only: last non-empty content, kept so the closing animation can still show it. */
    private WidgetDrawList shownList = WidgetDrawList.EMPTY;
    /** Client only: 0 = closed, 1 = fully open. */
    private float animation;
    private long lastAnimationNanos;

    public ProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(ComputedRegistries.PROJECTOR_BLOCK_ENTITY.get(), pos, state);
    }

    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(ProjectorBlock.FACING) ? state.getValue(ProjectorBlock.FACING) : Direction.NORTH;
    }

    public int distance() {
        return distance;
    }

    public double screenWidthBlocks() {
        return requestedWidth > 0 ? Math.min(MAX_WIDTH, requestedWidth) : distance * WIDTH_PER_DISTANCE;
    }

    public double screenHeightBlocks() {
        return screenWidthBlocks() * 9.0 / 16.0;
    }

    public int logicalWidth() {
        return (int) Math.round(screenWidthBlocks() * PIXELS_PER_BLOCK);
    }

    public int logicalHeight() {
        return (int) Math.round(screenHeightBlocks() * PIXELS_PER_BLOCK);
    }

    public boolean isActive() {
        return powered && ownerComputerPos != null && !drawList.isEmpty();
    }

    public WidgetDrawList shownList() {
        return shownList;
    }

    /** Client: eases the open/close animation toward the current state and returns it (0..1). */
    public float animate() {
        long now = System.nanoTime();
        float dt = lastAnimationNanos == 0 ? 0f : Math.min(0.1f, (now - lastAnimationNanos) / 1.0e9f);
        lastAnimationNanos = now;
        float step = dt / ANIMATION_SECONDS;
        animation = isActive() ? Math.min(1f, animation + step) : Math.max(0f, animation - step);
        return animation;
    }

    public WidgetDrawList drawList() {
        return drawList;
    }

    @Nullable
    public BlockPos ownerComputerPos() {
        return ownerComputerPos;
    }

    /** Redstone is the power switch: any signal turns the projector on. */
    public void refreshPower() {
        if (level == null || level.isClientSide) {
            return;
        }
        boolean next = level.getBestNeighborSignal(worldPosition) > 0;
        if (next != powered) {
            powered = next;
            sync();
        }
    }

    public void setDistance(int blocks) {
        int next = Math.max(1, Math.min(MAX_DISTANCE, blocks));
        if (next != distance) {
            distance = next;
            sync();
        }
    }

    public void setWidth(double blocks) {
        double next = blocks > 0 ? Math.min(MAX_WIDTH, Math.max(0.5, blocks)) : 0;
        if (Math.abs(next - requestedWidth) > 1.0e-6) {
            requestedWidth = next;
            sync();
        }
    }

    public boolean isPowered() {
        return powered;
    }

    public void bindOwner(BlockPos computerPos) {
        boolean changed = !computerPos.equals(ownerComputerPos);
        ownerComputerPos = computerPos;
        ticksSinceOwnerRefresh = 0;
        if (changed) {
            sync();
        }
    }

    public void setDrawList(WidgetDrawList list) {
        WidgetDrawList next = list == null ? WidgetDrawList.EMPTY : list;
        if (!next.equals(drawList)) {
            drawList = next;
            sync();
        }
    }

    public void serverTick() {
        if (ownerComputerPos == null) {
            return;
        }
        ticksSinceOwnerRefresh++;
        if (ticksSinceOwnerRefresh > OWNER_EXPIRY_TICKS) {
            ownerComputerPos = null;
            drawList = WidgetDrawList.EMPTY;
            sync();
        }
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putInt(NBT_DISTANCE, distance);
        tag.putBoolean("Powered", powered);
        tag.putDouble("Width", requestedWidth);
        if (ownerComputerPos != null) {
            tag.putLong(NBT_OWNER, ownerComputerPos.asLong());
        }
        if (!drawList.isEmpty()) {
            tag.put(NBT_DRAW_LIST, drawList.toNbt());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        distance = tag.contains(NBT_DISTANCE) ? tag.getInt(NBT_DISTANCE) : DEFAULT_DISTANCE;
        powered = tag.getBoolean("Powered");
        requestedWidth = tag.getDouble("Width");
        ownerComputerPos = tag.contains(NBT_OWNER) ? BlockPos.of(tag.getLong(NBT_OWNER)) : null;
        drawList = tag.contains(NBT_DRAW_LIST)
                ? WidgetDrawList.fromNbt(tag.getCompound(NBT_DRAW_LIST))
                : WidgetDrawList.EMPTY;
        if (!drawList.isEmpty()) {
            shownList = drawList;
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider lookup) {
        CompoundTag tag = super.getUpdateTag(lookup);
        saveAdditional(tag, lookup);
        return tag;
    }
}
